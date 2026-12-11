package com.github.alexmodguy.alexscaves.server.item;

import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Item;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import java.util.*;
import java.util.function.Supplier;

public class ACFoods {
    // Equal nutritional values may carry different effects, so definition identity matters.
    private static final Map<FoodProperties, Consumption> CONSUMPTION = new IdentityHashMap<>();

    public static Consumable consumable(FoodProperties food) {
        Consumption definition = CONSUMPTION.get(food);
        return definition == null ? Consumables.DEFAULT_FOOD : definition.component();
    }

    public static Item useRemainder(FoodProperties food) {
        Consumption definition = CONSUMPTION.get(food);
        if (definition == null || definition.remainder == null) throw new IllegalArgumentException("Food has no declared use remainder");
        return definition.remainder;
    }

    private record Effect(Supplier<MobEffectInstance> instance, float probability) {}
    private static final class Consumption {
        private final List<Effect> effects;
        private final Item remainder;
        private Consumable compiled;
        private final Holder<SoundEvent> drinkSound;
        private final float consumeSeconds;
        private Consumption(List<Effect> effects, Item remainder, Holder<SoundEvent> drinkSound, float consumeSeconds) {
            this.effects = List.copyOf(effects);
            this.remainder = remainder;
            this.drinkSound = drinkSound;
            this.consumeSeconds = consumeSeconds;
        }
        private synchronized Consumable component() {
            if (compiled == null) {
                var builder = Consumable.builder();
                if (drinkSound != null) builder.animation(ItemUseAnimation.DRINK).sound(drinkSound).consumeSeconds(consumeSeconds).hasConsumeParticles(false);
                // Resolve deferred effect holders during item construction, rather than catalog initialization.
                for (Effect effect : effects) builder.onConsume(new ApplyStatusEffectsConsumeEffect(effect.instance.get(), effect.probability));
                compiled = builder.build();
            }
            return compiled;
        }
    }

    private static final class Builder {
        private final FoodProperties.Builder nutrition = new FoodProperties.Builder();
        private final List<Effect> effects = new ArrayList<>();
        private Item remainder;
        private Holder<SoundEvent> drinkSound;
        private float consumeSeconds = 1.6F;
        private Builder nutrition(int amount) { nutrition.nutrition(amount); return this; }
        private Builder saturationModifier(float modifier) { nutrition.saturationModifier(modifier); return this; }
        private Builder alwaysEdible() { nutrition.alwaysEdible(); return this; }
        private Builder effect(Supplier<MobEffectInstance> instance, float probability) {
            effects.add(new Effect(instance, probability)); return this;
        }
        private Builder drink(float seconds, Holder<SoundEvent> sound) { consumeSeconds = seconds; drinkSound = sound; return this; }
        private Builder usingConvertsTo(Item item) { remainder = item; return this; }
        private FoodProperties build() {
            FoodProperties food = nutrition.build();
            if (!effects.isEmpty() || remainder != null || drinkSound != null) CONSUMPTION.put(food, new Consumption(effects, remainder, drinkSound, consumeSeconds));
            return food;
        }
    }

    public static final FoodProperties TRILOCARIS_TAIL = (new Builder()).nutrition(2).saturationModifier(0.3F).build();
    public static final FoodProperties TRILOCARIS_TAIL_COOKED = (new Builder()).nutrition(5).saturationModifier(0.5F).build();
    public static final FoodProperties PINE_NUTS = (new Builder()).nutrition(2).saturationModifier(0.175F).build();
    public static final FoodProperties DINOSAUR_NUGGETS = (new Builder()).nutrition(3).saturationModifier(0.3F).build();
    public static final FoodProperties SERENE_SALAD = (new Builder()).nutrition(5).saturationModifier(0.35F).build();
    public static final FoodProperties SEETHING_STEW = (new Builder()).nutrition(6).saturationModifier(0.6F).effect(() -> new MobEffectInstance(ACEffectRegistry.RAGE, 2200), 1.0F).build();
    public static final FoodProperties PRIMORDIAL_SOUP = (new Builder()).nutrition(6).saturationModifier(0.6F).effect(() -> new MobEffectInstance(MobEffects.HASTE, 800), 1.0F).build();
    public static final FoodProperties RADGILL = (new Builder()).nutrition(2).saturationModifier(0.2F).effect(() -> new MobEffectInstance(ACEffectRegistry.IRRADIATED, 2000), 1.0F).build();
    public static final FoodProperties RADGILL_COOKED = (new Builder()).nutrition(5).saturationModifier(0.3F).effect(() -> new MobEffectInstance(ACEffectRegistry.IRRADIATED, 1000), 0.1F).build();
    public static final FoodProperties SPELUNKIE = (new Builder()).nutrition(2).saturationModifier(0.1F).build();
    public static final FoodProperties SLAM = (new Builder()).nutrition(4).saturationModifier(0.5F).effect(() -> new MobEffectInstance(MobEffects.STRENGTH, 400), 1.0F).build();
    public static final FoodProperties SOYLENT_GREEN = (new Builder()).nutrition(3).saturationModifier(0.35F).alwaysEdible().drink(1.6F, SoundEvents.HONEY_DRINK).build();
    public static final FoodProperties LANTERNFISH = (new Builder()).nutrition(1).saturationModifier(0.175F).build();
    public static final FoodProperties LANTERNFISH_COOKED = (new Builder()).nutrition(2).saturationModifier(0.3F).build();
    public static final FoodProperties TRIPODFISH = (new Builder()).nutrition(2).saturationModifier(0.2F).build();
    public static final FoodProperties TRIPODFISH_COOKED = (new Builder()).nutrition(5).saturationModifier(0.34F).build();
    public static final FoodProperties SEA_PIG = (new Builder()).nutrition(1).saturationModifier(0.2F).effect(() -> new MobEffectInstance(MobEffects.HUNGER, 1200), 0.7F).build();
    public static final FoodProperties MUSSEL_COOKED = (new Builder()).nutrition(4).saturationModifier(0.3F).build();
    public static final FoodProperties DEEP_SEA_SUSHI_ROLL = (new Builder()).nutrition(7).saturationModifier(0.4F).build();
    public static final FoodProperties STINKY_FISH = (new Builder()).nutrition(1).saturationModifier(0.1F).effect(() -> new MobEffectInstance(ACEffectRegistry.STUNNED, 100), 1.0F).build();
    public static final FoodProperties VESPER_WING = (new Builder()).nutrition(3).saturationModifier(0.2F).effect(() -> new MobEffectInstance(MobEffects.HUNGER, 1200), 1.0F).build();
    public static final FoodProperties VESPER_SOUP = (new Builder()).nutrition(5).saturationModifier(0.3F).alwaysEdible().effect(() -> new MobEffectInstance(MobEffects.NIGHT_VISION, 2400), 1.0F).usingConvertsTo(Items.BOWL).build();
    public static final FoodProperties DARKENED_APPLE = (new Builder()).nutrition(4).saturationModifier(0.35F).alwaysEdible().build();

    public static final FoodProperties BLOCK_OF_CHOCOLATE = (new Builder()).nutrition(2).saturationModifier(0.1F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.01F).build();
    public static final FoodProperties BLOCK_OF_FROSTING = (new Builder()).nutrition(1).saturationModifier(0.1F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.02F).build();
    public static final FoodProperties SWEET_PUFF = (new Builder()).nutrition(1).saturationModifier(0.1F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.02F).build();
    public static final FoodProperties CAKE_LAYER = (new Builder()).nutrition(1).saturationModifier(0.1F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.02F).build();
    public static final FoodProperties COOKIE = (new Builder()).nutrition(2).saturationModifier(0.1F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.01F).build();
    public static final FoodProperties COOKIE_HALF = (new Builder()).nutrition(1).saturationModifier(0.05F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.01F).build();
    public static final FoodProperties DOUGH = (new Builder()).nutrition(2).saturationModifier(0.1F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.01F).build();
    public static final FoodProperties LICOROOT = (new Builder()).nutrition(3).saturationModifier(0.1F).effect(() -> new MobEffectInstance(MobEffects.NAUSEA, 200), 0.1F).build();
    public static final FoodProperties LICOROOT_VINE = (new Builder()).nutrition(1).saturationModifier(0.1F).effect(() -> new MobEffectInstance(MobEffects.NAUSEA, 200), 0.1F).build();
    public static final FoodProperties SMALL_PEPPERMINT = (new Builder()).nutrition(3).saturationModifier(0.15F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.01F).build();
    public static final FoodProperties LARGE_PEPPERMINT = (new Builder()).nutrition(5).saturationModifier(0.15F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.01F).build();
    public static final FoodProperties VANILLA_ICE_CREAM = (new Builder()).nutrition(4).saturationModifier(0.2F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.03F).build();
    public static final FoodProperties CHOCOLATE_ICE_CREAM = (new Builder()).nutrition(4).saturationModifier(0.2F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.03F).build();
    public static final FoodProperties SWEETBERRY_ICE_CREAM = (new Builder()).nutrition(4).saturationModifier(0.2F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.03F).build();
    public static final FoodProperties SUNDAE = (new Builder()).nutrition(12).saturationModifier(0.35F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 400), 0.2F).usingConvertsTo(Items.BOWL).build();
    public static final FoodProperties SPRINKLES = (new Builder()).nutrition(1).saturationModifier(0.1F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.01F).build();
    public static final FoodProperties GIANT_SWEETBERRY = (new Builder()).nutrition(5).saturationModifier(0.2F).build();
    public static final FoodProperties CANDY_CANE = (new Builder()).nutrition(2).saturationModifier(0.1F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.01F).build();
    public static final FoodProperties CANDY_CANE_POLE = (new Builder()).nutrition(1).saturationModifier(0.1F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.01F).build();
    public static final FoodProperties LOLLIPOP_BUNCH = (new Builder()).nutrition(1).saturationModifier(0.1F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.01F).build();
    public static final FoodProperties FROSTMINT = (new Builder()).nutrition(3).saturationModifier(0.1F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.01F).build();
    public static final FoodProperties SUGAR_GLASS = (new Builder()).nutrition(1).saturationModifier(0.1F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.01F).build();
    public static final FoodProperties SUNDROP = (new Builder()).nutrition(5).saturationModifier(0.2F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.05F).build();
    public static final FoodProperties GUMMY_RING = (new Builder()).nutrition(3).saturationModifier(0.15F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.01F).build();
    public static final FoodProperties ROCK_CANDY = (new Builder()).nutrition(2).saturationModifier(0.1F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.01F).build();
    public static final FoodProperties JELLY_BEAN = (new Builder()).nutrition(1).saturationModifier(0.05F).drink(0.8F, SoundEvents.GENERIC_EAT).build();
    public static final FoodProperties GINGERBREAD = (new Builder()).nutrition(4).saturationModifier(0.1F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.01F).build();
    public static final FoodProperties GINGERBREAD_HALF = (new Builder()).nutrition(2).saturationModifier(0.1F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.01F).build();
    public static final FoodProperties GINGERBREAD_CRUMBS = (new Builder()).nutrition(1).saturationModifier(0.1F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.01F).build();
    public static final FoodProperties PURPLE_SODA_BOTTLE = (new Builder()).nutrition(2).saturationModifier(0.1F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.01F).drink(2.0F, SoundEvents.GENERIC_DRINK).build();
    public static final FoodProperties SWEETISH_FISH = (new Builder()).nutrition(2).saturationModifier(0.2F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.01F).build();
    public static final FoodProperties GELATIN = (new Builder()).nutrition(3).saturationModifier(0.25F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.01F).build();
    public static final FoodProperties HOT_CHOCOLATE_BOTTLE = (new Builder()).nutrition(4).saturationModifier(0.25F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.02F).drink(2.0F, SoundEvents.GENERIC_DRINK).build();
    public static final FoodProperties PEPPERMINT_POWDER = (new Builder()).nutrition(1).saturationModifier(0.1F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.01F).build();
    public static final FoodProperties CARAMEL = (new Builder()).nutrition(2).saturationModifier(0.3F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.04F).build();
    public static final FoodProperties CARAMEL_APPLE = (new Builder()).nutrition(6).saturationModifier(0.2F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.02F).build();
    public static final FoodProperties GUMBALL_PILE = (new Builder()).nutrition(3).saturationModifier(0.2F).effect(() -> new MobEffectInstance(ACEffectRegistry.SUGAR_RUSH, 200), 0.01F).build();
    public static final FoodProperties ALEX_MEAL = (new Builder()).nutrition(40).saturationModifier(5.0F).effect(() -> new MobEffectInstance(MobEffects.NAUSEA, 200), 1.0F).effect(() -> new MobEffectInstance(MobEffects.BAD_OMEN, 48000), 1.0F).build();
    public static final FoodProperties BIOME_TREAT = (new Builder()).nutrition(20).saturationModifier(0.1F).drink(1.6F, SoundEvents.GENERIC_EAT).build();
    public static final FoodProperties BIOME_TREAT_DONE = (new Builder()).nutrition(1).saturationModifier(0.1F).drink(1.6F, SoundEvents.GENERIC_EAT).build();

}
