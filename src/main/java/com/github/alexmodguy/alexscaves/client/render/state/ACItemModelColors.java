package com.github.alexmodguy.alexscaves.client.render.state;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import java.util.*;

/** Native tint sources retain authored item/layer color callbacks. */
public final class ACItemModelColors {
    public static final Identifier TYPE=Identifier.parse("alexscaves:item_color");
    @FunctionalInterface public interface Color {int get(ItemStack stack,int index,ClientLevel level,LivingEntity owner);}
    private static final Map<Item,Color> COLORS=new IdentityHashMap<>();
    private ACItemModelColors(){}
    public static void register(Item item,Color color){COLORS.put(item,color);}
    public record Source(int index) implements ItemTintSource {
        public static final MapCodec<Source> CODEC=ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("index",0).xmap(Source::new,Source::index);
        @Override public int calculate(ItemStack stack,ClientLevel level,LivingEntity owner){var color=COLORS.get(stack.getItem());return color==null?-1:color.get(stack,index,level,owner);}
        @Override public MapCodec<Source> type(){return CODEC;}
    }
}
