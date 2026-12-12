package com.github.alexmodguy.alexscaves.client.render.state;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent;
import java.util.*;

/** Native numeric model properties backed by the mod's existing item/context predicates. */
@EventBusSubscriber(modid="alexscaves",value=Dist.CLIENT)
public final class ACItemModelProperties {
    public static final Identifier TYPE=Identifier.parse("alexscaves:item_property");
    @FunctionalInterface public interface Value {float get(ItemStack stack,ClientLevel level,LivingEntity entity,int seed);}
    private static final Map<Item,Map<Identifier,Value>> VALUES=new IdentityHashMap<>();
    private ACItemModelProperties(){}
    public static void register(Item item,Identifier name,Value value){VALUES.computeIfAbsent(item,key->new HashMap<>()).put(name,value);}
    @SubscribeEvent public static void registerTypes(RegisterRangeSelectItemModelPropertyEvent event){event.register(TYPE,Numeric.CODEC);}
    public record Numeric(Identifier name) implements RangeSelectItemModelProperty {
        public static final MapCodec<Numeric> CODEC=Identifier.CODEC.fieldOf("name").xmap(Numeric::new,Numeric::name);
        @Override public float get(ItemStack stack,ClientLevel level,ItemOwner owner,int seed){
            var item=VALUES.get(stack.getItem());var value=item==null?null:item.get(name);
            // Unavailable legacy predicates never match an override, including a zero threshold.
            return value==null?Float.NEGATIVE_INFINITY:value.get(stack,level,owner instanceof LivingEntity living?living:null,seed);
        }
        @Override public MapCodec<Numeric> type(){return CODEC;}
    }
}
