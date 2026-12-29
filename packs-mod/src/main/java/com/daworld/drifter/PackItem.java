package com.daworld.drifter;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.shapes.CollisionContext;
import com.daworld.drifter.compat.Curios;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;

import java.util.List;

/** A pack. It works from anywhere on you: on the back (a Curios slot), in the place of a chestplate, or in the inventory. It can be put down like a chest as well. */
public final class PackItem extends Item {
    public final Tier tier;
    public PackItem(Properties p, Tier tier) { super(p); this.tier = tier; }

    public static void open(ServerPlayer p, ItemStack s) { open(p, s, null); }
    /** at is where it stands, or null when it is on the player */
    static void open(ServerPlayer p, ItemStack s, BlockPos at) {
        Store st = Store.of(p.server, s); Tier t = ((PackItem) s.getItem()).tier; var id = s.get(Drifter.ID.get());
        p.openMenu(new SimpleMenuProvider((w, inv, q) -> new PackMenu(w, inv, st, t, id, p).at(at), s.getHoverName()), b -> { b.writeEnum(t); b.writeUUID(id); });
        if (p.containerMenu instanceof PackMenu m) m.sync(""); p.level().playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, .6f, 1.1f);
    }
    @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
        ItemStack s = p.getItemInHand(h); if (!(p instanceof ServerPlayer sp)) return InteractionResultHolder.success(s);
        if (!p.isSecondaryUseActive()) { open(sp, s); return InteractionResultHolder.consume(p.getItemInHand(h)); }
        boolean on = Drifter.curios() && Curios.wear(p, s); if (!on && p.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) { p.setItemSlot(EquipmentSlot.CHEST, s.copy()); on = true; }
        if (!on) { sp.displayClientMessage(Component.translatable("drifterpacks.say.back_full"), true); return InteractionResultHolder.fail(s); }
        p.setItemInHand(h, ItemStack.EMPTY); l.playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 1, .9f); return InteractionResultHolder.consume(ItemStack.EMPTY);
    }
    /** sneaking and clicking a chest links the two; anywhere else it is put down */
    @Override public InteractionResult useOn(UseOnContext c) {
        Player p = c.getPlayer(); if (p == null || !p.isSecondaryUseActive()) return InteractionResult.PASS; var at = c.getClickedPos();
        if (!tier.beam() || c.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, at, c.getClickedFace()) == null && !(c.getLevel().getBlockEntity(at) instanceof PackBE)) return down(c, p); if (!(c.getLevel() instanceof ServerLevel l)) return InteractionResult.SUCCESS;
        if (l.getBlockEntity(at) instanceof BaseContainerBlockEntity b && !b.canOpen(p)) return InteractionResult.FAIL;
        Store s = Store.of(l.getServer(), c.getItemInHand()); s.link = GlobalPos.of(l.dimension(), at.immutable()); s.side = c.getClickedFace(); s.setDirty();
        p.displayClientMessage(Component.translatable("drifterpacks.say.linked", l.getBlockState(at).getBlock().getName()), true); l.playSound(null, at, SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 1, 1); return InteractionResult.SUCCESS;
    }

    private static InteractionResult down(UseOnContext on, Player p) {
        var c = new BlockPlaceContext(on); Level l = on.getLevel(); BlockPos at = c.getClickedPos(); InteractionHand hand = on.getHand(); ItemStack s = on.getItemInHand(); if (!c.canPlace() || !p.mayUseItemAt(at, c.getClickedFace(), s)) return InteractionResult.FAIL;
        BlockState b = Drifter.PLACED.get().getStateForPlacement(c); if (!l.isUnobstructed(b, at, CollisionContext.of(p)) || !l.setBlock(at, b, 11)) return InteractionResult.FAIL;
        if (l instanceof ServerLevel w && l.getBlockEntity(at) instanceof PackBE e) {
            Store.of(w.getServer(), s); e.put(s.copyWithCount(1)); l.playSound(null, at, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.BLOCKS, 1, .8f); l.gameEvent(p, GameEvent.BLOCK_PLACE, at);
            e.by(p);
        }
        s.shrink(1); return InteractionResult.sidedSuccess(l.isClientSide);
    }

    // ---------- power
    public static int power(ItemStack s) { return s.getOrDefault(Drifter.POWER.get(), 0); }
    /** takes this much power; false when there isn't enough. Packs without power in them, the first five and the last, never need any */
    public static boolean spend(ItemStack s, int n) { if (((PackItem) s.getItem()).tier.power == 0) return true; int has = power(s); if (has < n) return false; s.set(Drifter.POWER.get(), has - n); return true; }
    @Override public boolean isBarVisible(ItemStack s) { return tier.power > 0; }
    @Override public int getBarWidth(ItemStack s) { return Math.round(13f * power(s) / Math.max(1, tier.power)); }
    @Override public int getBarColor(ItemStack s) { return 0x59E8FF; }

    // ---------- nothing in it gets lost
    /** no pack in a pack, a bundle or a shulker box: it could end up inside itself */
    @Override public boolean canFitInsideContainerItems() { return false; }
    @Override public EquipmentSlot getEquipmentSlot(ItemStack s) { return EquipmentSlot.CHEST; }
    @Override public int getEntityLifespan(ItemStack s, Level l) { return Integer.MAX_VALUE; }
    @Override public boolean canBeHurtBy(ItemStack s, DamageSource d) { return d.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !tier.fireproof() && !d.is(DamageTypeTags.IS_EXPLOSION); }
    @Override public void onDestroyed(ItemEntity e, DamageSource d) {
        if (!(e.level() instanceof ServerLevel l) || !e.getItem().has(Drifter.ID.get())) return; Store s = Store.of(l.getServer(), e.getItem());
        for (int i = 0; i < s.getContainerSize(); i++) while (!s.getItem(i).isEmpty()) l.addFreshEntity(new ItemEntity(l, e.getX(), e.getY(), e.getZ(), s.removeItem(i, s.getItem(i).getMaxStackSize())));
        for (int i = 0; i < 5; i++) { if (!s.plugs[i].isEmpty()) l.addFreshEntity(new ItemEntity(l, e.getX(), e.getY(), e.getZ(), s.plugs[i])); s.plugs[i] = ItemStack.EMPTY; } s.setDirty();
    }
    @Override public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean slot) { return slot; }

    @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
        var n = s.get(Drifter.NOTE.get()); out.add((n == null ? Component.translatable("drifterpacks.tip.slots", tier.slots()) : Component.translatable("drifterpacks.tip.used", n.used(), n.slots())).withStyle(ChatFormatting.GRAY));
        if (tier.stacks > 1) out.add(Component.translatable("drifterpacks.tip.stacks", tier.stacks).withStyle(ChatFormatting.GRAY));
        if (n != null && !n.core().getPath().equals("air")) out.add(BuiltInRegistries.ITEM.get(n.core()).getDescription().copy().withColor(Core.of(new ItemStack(BuiltInRegistries.ITEM.get(n.core()))).color() & 0xFFFFFF));
        if (tier.power > 0) out.add(Component.translatable("drifterpacks.tip.power", String.format("%,d", power(s)), String.format("%,d", tier.power)).withColor(0x59E8FF));
        for (Tier t : new Tier[]{Tier.NETHERITE, Tier.NIGHTSTEEL, Tier.TIDESTEEL, Tier.BELTIUM, Tier.FAULTSTEEL, Tier.BLACK_HOLE}) if (tier.compareTo(t) >= 0) out.add(Component.translatable("drifterpacks.tip." + t.id).withStyle(t == tier ? ChatFormatting.WHITE : ChatFormatting.DARK_GRAY));
        out.add(Component.translatable("drifterpacks.tip.wear").withStyle(ChatFormatting.DARK_GRAY));
    }
}
