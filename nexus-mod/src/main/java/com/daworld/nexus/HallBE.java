package com.daworld.nexus;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.*;

/** Raises the hall block by block, keeps it whole, and tells the players' games what is on its pads. */
public final class HallBE extends BlockEntity {
    /** what a pad shows: done goes from 0 to 1 and is as it was at the time at */
    public record View(ItemStack item, long n, long all, long left, long at, long since) {
        public float done(float now, boolean runs) { return all <= 0 ? 1 : Math.clamp(1 - (left - (runs ? now - at : 0)) / all, 0, 1); }
    }
    public UUID hub; /** only for the players' games */ public int level; public boolean runs, raising; public List<View> pads = List.of(), rites = List.of(); /** how big its Rune Pod is */ public int pod; public List<ItemStack> machines = List.of(); /** the size that is outlined, or 0; 4 is the Rune Pod */ public int outline; public List<BlockPos> inWay = List.of();
    /** set by the client: this one came, changed or went */ public static java.util.function.BiConsumer<HallBE, Boolean> seen = (b, here) -> { };
    private int next = -1, check, sent = -1; private long outlineEnds; private boolean was; private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    public HallBE(BlockPos p, BlockState s) { super(Nexus.HALL_BE.get(), p, s); }
    public Direction facing() { return getBlockState().getValue(HorizontalDirectionalBlock.FACING); }
    public BlockPos centre(int l) { return Halls.centre(worldPosition, facing(), Math.max(1, l)); }

    static void lower(ServerLevel l, Hub h) { if (!h.hall.stands()) return; BlockPos c = h.hall.centre(h.hall.level); for (Towers.Cell q : h.hall.cells()) { BlockPos p = Towers.turn(q, h.hall.facing, c); if (Hall.at(l, p) == h && l.getBlockState(p).is(Nexus.HALL_SHELL.get())) l.setBlock(p, Blocks.AIR.defaultBlockState(), FLAGS); } }
    /** a new size; null when it worked */
    public static Component change(ServerLevel l, Hub h, int level) {
        if (h.hall.home == null || !(l.getBlockEntity(h.hall.home.pos()) instanceof HallBE b)) return Nexus.tr("room.high"); Component no = Hall.room(l, h, h.hall.home.pos(), h.hall.facing, level); if (no != null) { b.outline(level); return no; }
        lower(l, h); h.hall.setLevel(level); h.hall.claim(); b.outline = 0; b.raise(); return null;
    }
    /** the Rune Pod is built or grows; null when it worked */
    public static Component pod(ServerLevel l, Hub h, int size) { if (!h.hall.stands() || !(l.getBlockEntity(h.hall.home.pos()) instanceof HallBE b)) return Nexus.tr("hall.first"); if (h.hall.pod == 0) { Component no = h.hall.podRoom(l); if (no != null) { b.outline(POD); return no; } } h.hall.setPod(size); h.hall.claim(); b.outline = 0; b.next = Halls.of(h.hall.level).cells().size(); b.raising = true; b.update(); return null; }
    public static final int POD = 4;
    /** shows the room a size needs, for a while */
    public void outline(int l) { outline = l; outlineEnds = getLevel() == null ? 0 : getLevel().getGameTime() + 1200; look(); update(); }
    private void look() { Hub h = Hubs.get(hub); if (outline > 0 && h != null && getLevel() instanceof ServerLevel l) { List<BlockPos> b = outline == POD ? h.hall.podBlocked(l) : Hall.blocked(l, h, worldPosition, facing(), outline); inWay = List.copyOf(b.subList(0, Math.min(64, b.size()))); } }
    public void raise() { next = 0; raising = true; update(); }
    public void tick() {
        if (!(getLevel() instanceof ServerLevel l)) return; Hub h = Hubs.get(hub); if (h == null || h.hall.home == null || !h.hall.home.pos().equals(worldPosition) || h.hall.home.dimension() != l.dimension()) return; Hall a = h.hall; boolean run = h.running() && a.powered; if (run != was || a.version != sent) { was = run; sent = a.version; update(); }
        if (outline > 0 && l.getGameTime() % 20 == 0) { if (l.getGameTime() > outlineEnds) { outline = 0; update(); } else { List<BlockPos> b = inWay; look(); if (!b.equals(inWay)) update(); } }
        if (a.level == 0) return; var all = a.cells(); BlockPos c = a.centre(a.level);
        if (next >= 0) {
            for (int k = 0; k < 6 + a.level * 6 && next < all.size(); k++) set(l, all.get(next++), a.facing, c); if (l.getGameTime() % 4 == 0) l.playSound(null, c.above(all.get(Math.min(next, all.size() - 1)).y()), SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.BLOCKS, .8f, .8f + l.random.nextFloat() * .3f);
            if (next >= all.size()) { next = -1; raising = false; update(); l.playSound(null, c, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.4f, 1); }
        } else if (l.getGameTime() % 10 == 0) for (int k = 0; k < 16; k++) { check = (check + 1) % all.size(); set(l, all.get(check), a.facing, c); }
    }
    private void set(ServerLevel l, Towers.Cell q, Direction f, BlockPos c) {
        BlockPos p = Towers.turn(q, f, c); if (!l.isLoaded(p)) return; BlockState s = l.getBlockState(p), w = Nexus.HALL_SHELL.get().defaultBlockState().setValue(ShellBlock.HIGH, q.high()).setValue(ShellBlock.GLOW, q.glow()); if (s == w || !s.canBeReplaced() && !s.is(Nexus.HALL_SHELL.get())) return; l.setBlock(p, w, FLAGS);
        // nobody is walled in, or stuck in the new floor
        if (q.high() > 0) for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, new AABB(p))) if (q.high() < 3 && l.noCollision(e, e.getBoundingBox().move(0, 1.01 - (e.getY() - p.getY()), 0))) e.teleportTo(e.getX(), p.getY() + q.high() / 4. + .01, e.getZ()); else { BlockPos o = worldPosition.relative(f, 2); e.teleportTo(o.getX() + .5, o.getY(), o.getZ() + .5); }
    }

    // ---------- to the players' games
    public void update() { setChanged(); if (getLevel() instanceof ServerLevel l) l.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2); }
    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); if (hub != null) t.putUUID("hub", hub); }
    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.loadAdditional(t, r); if (t.hasUUID("hub")) hub = t.getUUID("hub"); if (!t.contains("shown")) return; level = t.getInt("shown"); runs = t.getBoolean("runs"); raising = t.getBoolean("raising"); outline = t.getInt("outline"); inWay = Arrays.stream(t.getLongArray("way")).mapToObj(BlockPos::of).toList();
        pads = views(t.getList("pads", 10), r); rites = views(t.getList("rites", 10), r); pod = t.getInt("pod"); List<ItemStack> m = new ArrayList<>(); for (Tag x : t.getList("machines", 8)) net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.ResourceLocation.parse(x.getAsString())).ifPresent(i -> m.add(new ItemStack(i))); machines = m;
        if (getLevel() != null && getLevel().isClientSide) seen.accept(this, true);
    }
    private static List<View> views(ListTag l, HolderLookup.Provider r) { List<View> v = new ArrayList<>(); for (Tag x : l) { CompoundTag c = (CompoundTag) x; v.add(c.contains("item") ? new View(ItemStack.parseOptional(r, c.getCompound("item")), c.getLong("n"), c.getLong("all"), c.getLong("left"), c.getLong("at"), c.getLong("since")) : null); } return v; }
    private ListTag views(Hall.Pad[] all, HolderLookup.Provider r) { ListTag l = new ListTag(); for (Hall.Pad p : all) { CompoundTag c = new CompoundTag(); if (p.key != null) { ItemStack s = p.key.look(); c.put("item", s.save(r)); c.putLong("n", p.n); c.putLong("all", p.all); c.putLong("left", p.left); c.putLong("at", getLevel().getGameTime()); c.putLong("since", p.since); } l.add(c); } return l; }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) {
        CompoundTag t = new CompoundTag(); Hub h = Hubs.get(hub); if (h == null || getLevel() == null) return t; Hall a = h.hall; t.putUUID("hub", hub); t.putInt("shown", a.level); t.putBoolean("runs", h.running() && a.powered); t.putBoolean("raising", raising); t.putInt("outline", outline); t.putLongArray("way", outline > 0 ? inWay.stream().map(BlockPos::asLong).toList() : List.of());
        t.put("pads", views(a.pads, r)); t.put("rites", views(a.rites, r)); t.putInt("pod", a.pod); ListTag m = new ListTag(); a.machines.forEach(i -> m.add(StringTag.valueOf(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(i).toString()))); t.put("machines", m); return t;
    }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public void onLoad() { super.onLoad(); if (getLevel() != null && getLevel().isClientSide) seen.accept(this, true); }
    @Override public void setRemoved() { if (getLevel() != null && getLevel().isClientSide) seen.accept(this, false); super.setRemoved(); }
}
