package com.daworld.nexus;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;

/** Raises the tower block by block, keeps it whole, and tells the players' games how it looks. */
public final class ControllerBE extends BlockEntity {
    public UUID hub; /** only for the players' games */ public int level, style, light; public int gates; public boolean runs, raising; public Look[] looks = Look.FIRST.clone(); public boolean[] on = {true, true, true};
    private Towers.Tower tower; private int next = -1, check; private boolean was; private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** set by the client: this one came, changed or went */ public static java.util.function.BiConsumer<ControllerBE, Boolean> seen = (b, here) -> { };
    public ControllerBE(BlockPos p, BlockState s) { super(Nexus.CONTROLLER_BE.get(), p, s); }
    void is(Hub h) { hub = h.id; update(); }
    public Direction facing() { return getBlockState().getValue(HorizontalDirectionalBlock.FACING); }
    public BlockPos centre() { int r = Tier.values()[Math.max(1, level) - 1].r; return worldPosition.relative(facing().getOpposite(), r + 2).relative(facing().getCounterClockWise(), 3); }

    /** null when the tower fits there, else what is in its way */
    public static Component room(ServerLevel l, Hub h, BlockPos at, Direction f, int level, int style) {
        int r = Tier.values()[level - 1].r; BlockPos c = at.relative(f.getOpposite(), r + 2).relative(f.getCounterClockWise(), 3); int n = 0; BlockPos first = null; Towers.Tower t = Towers.of(level, style); if (c.getY() + t.high() > l.getMaxBuildHeight()) return Nexus.tr("room.high");
        for (Towers.Cell q : t.cells()) { BlockPos p = Towers.turn(q, f, c); BlockState s = l.getBlockState(p); if (s.canBeReplaced() || s.is(Nexus.SHELL.get()) && (Hubs.at(l, p) == null || Hubs.at(l, p) == h)) continue; if (first == null) first = p; n++; }
        return first == null ? null : Nexus.tr("room", n, l.getBlockState(first).getBlock().getName(), first.toShortString(), 2 * r + 3, t.high());
    }
    /** takes every block of its tower away, but those the new one keeps */
    static void lower(ServerLevel l, Hub h, Set<BlockPos> keep) {
        if (h.level == 0 || h.home == null) return; BlockPos c = h.centre(h.level); for (int s = 0; s < 4; s++) for (Towers.Cell q : Towers.of(h.level, s).cells()) { BlockPos p = Towers.turn(q, h.facing, c); if ((keep == null || !keep.contains(p)) && Hubs.at(l, p) == h && l.getBlockState(p).is(Nexus.SHELL.get())) l.setBlock(p, Blocks.AIR.defaultBlockState(), FLAGS); }
    }
    /** a new size or style; null when it worked */
    public static Component change(ServerLevel l, Hub h, int level, int style) {
        if (h.home == null || !(l.getBlockEntity(h.home.pos()) instanceof ControllerBE b)) return Nexus.tr("room.high"); Component no = room(l, h, h.home.pos(), h.facing, level, style); if (no != null) return no;
        if (h.level > 0) lower(l, h, null); h.style = style; h.setLevel(level); Hubs.claim(h); b.raise(); return null;
    }
    public void raise() { next = 0; tower = null; raising = true; update(); }
    public void tick() {
        Hub h = Hubs.get(hub); if (!(getLevel() instanceof ServerLevel l)) return; if (h == null || h.home == null || !h.home.pos().equals(worldPosition)) { if (hub == null && l.getGameTime() % 40 == 0) { h = Hubs.create(net.minecraft.Util.NIL_UUID, ""); ControllerBlock.settle(l, worldPosition, getBlockState(), this, h); } return; }
        if (h.level == 0) return; boolean run = h.running(); if (run) { h.energy -= h.use(); h.dirty = true; } if (run != was) { was = run; update(); }
        if (tower == null) tower = Towers.of(h.level, h.style); BlockPos c = h.centre(h.level); var all = tower.cells();
        if (next >= 0) {
            for (int k = 0; k < 14 && next < all.size(); k++) set(l, all.get(next++), h.facing, c); if (l.getGameTime() % 4 == 0) l.playSound(null, c.above(all.get(Math.min(next, all.size() - 1)).y()), SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.BLOCKS, .8f, .8f + l.random.nextFloat() * .3f);
            if (next >= all.size()) { next = -1; raising = false; update(); l.playSound(null, c, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.4f, .8f); }
        } else if (l.getGameTime() % 10 == 0) for (int k = 0; k < 16; k++) { check = (check + 1) % all.size(); set(l, all.get(check), h.facing, c); }
    }
    private static void set(ServerLevel l, Towers.Cell q, Direction f, BlockPos c) {
        BlockPos p = Towers.turn(q, f, c); if (!l.isLoaded(p)) return; BlockState s = l.getBlockState(p), w = Nexus.SHELL.get().defaultBlockState().setValue(ShellBlock.HIGH, q.high()).setValue(ShellBlock.GLOW, q.glow()); if (s == w || !s.canBeReplaced() && !s.is(Nexus.SHELL.get())) return; l.setBlock(p, w, FLAGS);
        // nobody is walled in
        if (q.high() > 2) for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(p))) { Hub h = Hubs.at(l, p); if (h == null || h.home == null) continue; BlockPos o = h.home.pos().relative(f, 2); e.teleportTo(o.getX() + .5, o.getY(), o.getZ() + .5); }
    }

    // ---------- to the players' games
    public void update() { setChanged(); if (getLevel() instanceof ServerLevel l) l.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2); }
    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); if (hub != null) t.putUUID("hub", hub); }
    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.loadAdditional(t, r); if (t.hasUUID("hub")) hub = t.getUUID("hub"); if (!t.contains("shown")) return; level = t.getInt("shown"); style = t.getInt("style"); light = t.getInt("light"); gates = t.getInt("gates"); runs = t.getBoolean("runs"); raising = t.getBoolean("raising"); int f = t.getInt("on"); for (int i = 0; i < 3; i++) { looks[i] = Look.load(t.getCompound("look" + i), Look.FIRST[i]); on[i] = (f & 1 << i) > 0; } if (getLevel() != null && getLevel().isClientSide) seen.accept(this, true);
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { CompoundTag t = new CompoundTag(); Hub h = Hubs.get(hub); if (h == null) return t; t.putUUID("hub", hub); t.putInt("shown", h.level); t.putInt("style", h.style); t.putInt("light", h.light); t.putInt("gates", (h.gates[0] ? 1 : 0) | (h.gates[1] ? 2 : 0)); t.putBoolean("runs", h.running()); t.putBoolean("raising", raising); int f = 0; for (int i = 0; i < 3; i++) { t.put("look" + i, h.looks[i].save()); if (h.on[i]) f |= 1 << i; } t.putInt("on", f); return t; }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public void onLoad() { super.onLoad(); if (getLevel() != null && getLevel().isClientSide) seen.accept(this, true); }
    @Override public void setRemoved() { if (getLevel() != null && getLevel().isClientSide) seen.accept(this, false); super.setRemoved(); }
}
