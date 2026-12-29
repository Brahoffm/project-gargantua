package com.daworld.conjunction;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Thrown at things to make stars of them; good for eight collisions. */
public final class Catalyst extends Item {
    public static final int USES = 8;
    public final int tier;
    public Catalyst(Properties p, int tier) { super(p); this.tier = tier; }
    @Override public boolean isEnchantable(ItemStack s) { return false; }
    @Override public boolean isBookEnchantable(ItemStack s, ItemStack b) { return false; }
    @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> t, TooltipFlag f) { t.add(Component.translatable("conjunction.catalyst.tip", USES - s.getDamageValue()).withStyle(ChatFormatting.GRAY)); t.add(Component.translatable("conjunction.catalyst.for." + tier).withStyle(ChatFormatting.LIGHT_PURPLE)); }
}
