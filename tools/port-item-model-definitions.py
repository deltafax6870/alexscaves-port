#!/usr/bin/env python3
"""Generate native item definitions from regular authored models and ordered predicate overrides."""
import argparse,json,re
from pathlib import Path
from functools import lru_cache
ROOT=Path(__file__).resolve().parents[1]/'src/main/resources/assets/alexscaves'
MODELS=ROOT/'models'
TYPE='alexscaves:item_property'
TINTED={'cave_tablet','cave_codex','gazing_pearl','jelly_bean','biome_treat'}
# Retained upstream orphan: neither a block nor an item is registered for this removed leaf type.
ORPHANED={'alexscaves:item/thornwood_leaves','alexscaves:item/native_spawn_egg'}
REGISTRY=(Path(__file__).resolve().parents[1]/'src/main/java/com/github/alexmodguy/alexscaves/server/item/ACItemRegistry.java').read_text()
EGG_COLORS={name:(int(base,16),int(spots,16)) for name,base,spots in re.findall(r'spawnEgg\("([^"]+)",\s*[^,]+,\s*(0[Xx][0-9A-Fa-f]+),\s*(0[Xx][0-9A-Fa-f]+)',REGISTRY)}
def identifier(value):return value if ':' in value else 'minecraft:'+value
@lru_cache(None)
def custom(reference):
    reference=identifier(reference)
    if reference=='minecraft:builtin/entity':return True
    namespace,path=reference.split(':',1)
    if namespace!='alexscaves':return False
    file=MODELS/(path+'.json')
    if not file.exists():raise ValueError('Missing authored parent model: '+reference)
    parent=json.loads(file.read_text()).get('parent')
    return bool(parent and custom(parent))
def model(reference):return {'type':'minecraft:model','model':identifier(reference)}
def definition(file):
    reference='alexscaves:'+str(file.relative_to(MODELS).with_suffix(''))
    if reference in ORPHANED:return None
    if file.stem.startswith('spawn_egg_'):
        colors=EGG_COLORS[file.stem[len('spawn_egg_'):]]
        return {'model':{**model('alexscaves:item/native_spawn_egg'),'tints':[{'type':'minecraft:custom_model_data','index':index,'default':color} for index,color in enumerate(colors)]}}
    if custom(reference):return None
    authored=json.loads(file.read_text());selected=model(reference)
    # Later legacy overrides win; every predicate in an override must meet its threshold.
    for override in authored.get('overrides',[]):
        replacement=model(override['model'])
        for name,threshold in reversed(list(override.get('predicate',{}).items())):
            replacement={'type':'minecraft:range_dispatch','property':TYPE,'name':identifier(name),'fallback':selected,'entries':[{'threshold':threshold,'model':replacement}]}
        selected=replacement
    if file.stem in TINTED:
        def tint(node):
            if node['type']=='minecraft:model':node['tints']=[{'type':'alexscaves:item_color','index':index} for index in [0,1]]
            else:
                tint(node['fallback'])
                for entry in node['entries']:tint(entry['model'])
        tint(selected)
    return {'model':selected}
def main():
    parser=argparse.ArgumentParser();parser.add_argument('--check',action='store_true');args=parser.parse_args();written=skipped=0;missing=[]
    for file in sorted((MODELS/'item').rglob('*.json')):
        data=definition(file)
        if data is None:skipped+=1;continue
        target=ROOT/'items'/file.relative_to(MODELS/'item');text=json.dumps(data,indent=2)+'\n'
        if args.check:
            if not target.exists() or target.read_text()!=text:missing.append(str(target.relative_to(ROOT)))
        else:target.parent.mkdir(parents=True,exist_ok=True);target.write_text(text)
        written+=1
    if missing:raise SystemExit('Native definitions out of date: '+', '.join(missing))
    print(f'Native regular definitions: {written}; custom-renderer/orphan/template source models retained for their appropriate paths: {skipped}.')
if __name__=='__main__':main()
