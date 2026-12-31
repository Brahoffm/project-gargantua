package com.daworld.hungrymimics;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A finished dish. How good it turned out is kept with it, and its plate comes back when it is eaten. */
public final class MealItem extends Item {
    static final ChatFormatting[] LOOK = {ChatFormatting.DARK_RED, ChatFormatting.GRAY, ChatFormatting.GREEN, ChatFormatting.AQUA, ChatFormatting.GOLD};
    private final boolean drink; private final Kitchen.Food food; private final FoodProperties[] eaten = new FoodProperties[5];
    MealItem(Kitchen.Food f) { super(new Properties().stacksTo(16).food(Kitchen.eaten(f, f == null ? Kitchen.POOR : Kitchen.GOOD))); food = f; drink = f != null && f.dish().matches("mug|jar"); }
    public static int quality(ItemStack s) { return Math.clamp(s.getOrDefault(HungryMimics.QUALITY.get(), -1), -1, 4); }
    /** worked out from the quality, not stored in the stack, so that equal meals always stack */
    @Override public FoodProperties getFoodProperties(ItemStack s, @Nullable LivingEntity who) { int q = quality(s); if (q < 0) q = food == null ? Kitchen.POOR : Kitchen.GOOD; if (eaten[q] == null) eaten[q] = Kitchen.eaten(food, q); return eaten[q]; }
    @Override public UseAnim getUseAnimation(ItemStack s) { return drink ? UseAnim.DRINK : UseAnim.EAT; }
    @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) { int q = quality(s); if (q >= 0) l.add(Component.translatable("quality.hungrymimics." + q).withStyle(LOOK[q])); }
}
