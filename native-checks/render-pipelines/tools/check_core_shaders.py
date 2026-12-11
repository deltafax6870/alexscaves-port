from pathlib import Path
import hashlib,json,re,subprocess,time,zipfile
root=Path(__file__).resolve().parents[3];shader_root=root/'src/main/resources/assets';out=root/'.local/core-shader-checks';out.mkdir(parents=True,exist_ok=True)
candidates=[root/'build/moddev/artifacts/minecraft-patched-26.1.2.122-merged.jar',root/'native-checks/render-pipelines/build/moddev/artifacts/minecraft-patched-26.1.2.122-merged.jar']
archive=next((path for path in candidates if path.is_file()),None)
if archive is None:raise SystemExit('Prepare native game artifacts before checking shader sources')
start=time.monotonic();results=[]
with zipfile.ZipFile(archive) as native:
 def expanded(text, seen):
  def include(match):
   identifier=match[1];namespace,path=identifier.split(':',1) if ':' in identifier else ('minecraft',identifier)
   if identifier in seen:return ''
   seen.add(identifier)
   source=native.read('assets/minecraft/shaders/include/'+path).decode() if namespace=='minecraft' else (shader_root/namespace/'shaders/include'/path).read_text()
   return expanded(re.sub(r'(?m)^#version[^\n]*\n?','',source),seen)
  return re.sub(r'^\s*#moj_import\s+<([^>]+)>',include,text,flags=re.M)
 for vertex in sorted((shader_root/'alexscaves/shaders/core').glob('*.vsh')):
  fragment=vertex.with_suffix('.fsh');paths=[]
  for source,extension in [(vertex,'.vert'),(fragment,'.frag')]:
   target=out/(source.stem+extension);target.write_text(expanded(source.read_text(),set()));paths.append(target)
  process=subprocess.run(['glslangValidator','-l',*[str(p) for p in paths]],capture_output=True,text=True)
  (out/(vertex.stem+'.log')).write_text(process.stdout+process.stderr)
  results.append({'program':vertex.stem,'linked':process.returncode==0,'vertex_sha256':hashlib.sha256(vertex.read_bytes()).hexdigest(),'fragment_sha256':hashlib.sha256(fragment.read_bytes()).hexdigest()})
  print(vertex.stem,'linked' if process.returncode==0 else 'FAILED')
  if process.returncode:print(process.stdout+process.stderr)
report={'target':'Minecraft 26.1.2','tool':'glslangValidator','scope':'native-include GLSL compilation and pair linking; in-game pipeline validation is separate','elapsed_seconds':round(time.monotonic()-start,3),'native_shader_archive_sha256':hashlib.sha256(archive.read_bytes()).hexdigest(),'programs':results,'passed':all(r['linked'] for r in results)}
(out/'report.json').write_text(json.dumps(report,indent=2)+'\n')
raise SystemExit(0 if report['passed'] else 1)
