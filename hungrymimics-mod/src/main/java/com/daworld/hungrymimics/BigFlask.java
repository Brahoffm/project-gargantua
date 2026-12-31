package com.daworld.hungrymimics;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

import java.util.List;

/** One bottle that holds eight drinks of the same potion. */
public final class BigFlask extends Item {
    public static final int MOST = 8;
    BigFlask() { super(new Properties().stacksTo(1)); }
    public static int left(ItemStack s) { return s.getOrDefault(HungryMimics.DRINKS.get(), 0); }
    public static ItemStack inside(ItemStack s) { return left(s) == 0 ? ItemStack.EMPTY : s.getOrDefault(HungryMimics.FILLING.get(), ItemContainerContents.EMPTY).copyOne(); }
    /** pours one potion in; false when it does not fit or is another one */
    public static boolean pour(ItemStack flask, ItemStack potion) {
        if (!Brews.potion(potion) || left(flask) >= MOST) return false; ItemStack one = potion.copyWithCount(1); if (left(flask) > 0 && !ItemStack.isSameItemSameComponents(one, inside(flask))) return false;
        flask.set(HungryMimics.FILLING.get(), ItemContainerContents.fromItems(List.of(one))); flask.set(HungryMimics.DRINKS.get(), left(flask) + 1); return true;
    }
    private static void sip(ItemStack s) { int n = left(s) - 1; if (n > 0) s.set(HungryMimics.DRINKS.get(), n); else { s.remove(HungryMimics.DRINKS.get()); s.remove(HungryMimics.FILLING.get()); } }

    /** right click with a potion on the flask, or with the flask on a potion */
    @Override public boolean overrideOtherStackedOnMe(ItemStack flask, ItemStack held, Slot slot, ClickAction a, Player p, SlotAccess hand) {
        if (a != ClickAction.SECONDARY || !slot.allowModification(p) || !pour(flask, held)) return false; held.shrink(1); ItemStack b = new ItemStack(Items.GLASS_BOTTLE); if (held.isEmpty()) hand.set(b); else MimicBE.give(p, b); p.playSound(SoundEvents.BOTTLE_EMPTY, .8f, 1); return true;
    }
    @Override public boolean overrideStackedOnOther(ItemStack flask, Slot slot, ClickAction a, Player p) {
        if (a != ClickAction.SECONDARY || !slot.allowModification(p) || !Brews.potion(slot.getItem()) || !pour(flask, slot.getItem())) return false; slot.remove(1); ItemStack b = new ItemStack(Items.GLASS_BOTTLE); if (!slot.hasItem() && slot.mayPlace(b)) slot.setByPlayer(b); else MimicBE.give(p, b); p.playSound(SoundEvents.BOTTLE_EMPTY, .8f, 1); return true;
    }
    @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) { return left(p.getItemInHand(h)) > 0 ? ItemUtils.startUsingInstantly(l, p, h) : InteractionResultHolder.pass(p.getItemInHand(h)); }
    @Override public int getUseDuration(ItemStack s, LivingEntity who) { return 32; }
    @Override public UseAnim getUseAnimation(ItemStack s) { return UseAnim.DRINK; }
    @Override public ItemStack finishUsingItem(ItemStack s, Level l, LivingEntity who) {
        if (!l.isClientSide) Brews.inside(inside(s)).forEachEffect(e -> { if (e.getEffect().value().isInstantenous()) e.getEffect().value().applyInstantenousEffect(who, who, who, e.getAmplifier(), 1); else who.addEffect(e); }); if (!who.hasInfiniteMaterials()) sip(s); return s;
    }
    @Override public boolean isBarVisible(ItemStack s) { return left(s) > 0; }
    @Override public int getBarWidth(ItemStack s) { return Math.round(13f * left(s) / MOST); }
    @Override public int getBarColor(ItemStack s) { return Brews.inside(inside(s)).getColor() & 0xFFFFFF; }
    @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) {
        if (left(s) == 0) { l.add(Component.translatable("gui.hungrymimics.flask_empty").withStyle(ChatFormatting.GRAY)); l.add(Component.translatable("gui.hungrymimics.flask_fill").withStyle(ChatFormatting.DARK_GRAY)); return; }
        ItemStack in = inside(s); l.add(in.getHoverName().copy().withStyle(ChatFormatting.GOLD)); l.add(Component.translatable("gui.hungrymimics.flask_left", left(s), MOST).withStyle(ChatFormatting.GRAY)); Brews.inside(in).addPotionTooltip(l::add, 1, c.tickRate());
    }
}
