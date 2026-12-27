package com.daworld.hollowvoid.rift;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

/** The Hollow Mark. Held up for two seconds it takes its owner to the Hollow, from any world. It is not used up, and the way back leads to where they stood. */
public final class MarkItem extends Item {
    static final int HOLD = 40;
    public MarkItem(Properties p) { super(p); }
    @Override public int getUseDuration(ItemStack s, LivingEntity e) { return HOLD; }
    @Override public UseAnim getUseAnimation(ItemStack s) { return UseAnim.BOW; }
    @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
        if (l.dimension() == HollowRift.DIM) { if (!l.isClientSide) p.displayClientMessage(Component.translatable("dwquests.mark.here").withStyle(ChatFormatting.GRAY), true); return InteractionResultHolder.fail(p.getItemInHand(h)); }
        if (!l.isClientSide) { p.level().playSound(null, p.blockPosition(), SoundEvents.PORTAL_TRIGGER, p.getSoundSource(), 0.4f, 1.4f); HollowRift.ready(p.getServer()); }
        return ItemUtils.startUsingInstantly(l, p, h);
    }
    @Override public ItemStack finishUsingItem(ItemStack s, Level l, LivingEntity e) {
        if (e instanceof ServerPlayer p && !p.isSpectator()) { p.getCooldowns().addCooldown(this, 100); HollowRift.byMark(p); }
        return s;
    }
    @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) { out.add(Component.translatable("dwquests.mark.tip").withStyle(ChatFormatting.LIGHT_PURPLE)); }
}
