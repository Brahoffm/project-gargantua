package com.daworld.ironstar.ship;

import com.daworld.ironstar.IronStar;
import com.daworld.ironstar.Reg11;
import com.daworld.ironstar.block.HeatBlock;
import com.daworld.ironstar.machine.GateBE;
import com.daworld.ironstar.world.Belt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.*;
import java.util.function.Consumer;

/** All ships there are: where each was last, and the cabin that belongs to it. Cabins lie in a world of their own, so that they keep still while the ship flies. */
public final class Yard extends SavedData {
    public static final ResourceKey<Level> CABINS = ResourceKey.create(Registries.DIMENSION, IronStar.rl("ship_cabins"));
    /** which ship a player sat in last */
    static final String LAST = "ironstar_ship";
    /** the yaw that leads away from the dark disc in the sky of the belt, and the way to it */
    public static final Vec3 DISC = new Vec3(Math.cos(.44), 0, Math.sin(.44)); public static final float AWAY = (float) Math.toDegrees(Math.atan2(DISC.x, -DISC.z));
    public static final class Rec { public UUID id, owner; public String name = ""; public ResourceKey<Level> dim = Belt.KEY; public BlockPos at = BlockPos.ZERO; public int cabin; }
    private final Map<UUID, Rec> all = new LinkedHashMap<>(); private int next;
    public static Yard of(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(new Factory<>(Yard::new, Yard::read), IronStar.MODID + "_ships"); }
    private static Yard read(CompoundTag t, HolderLookup.Provider r) {
        Yard y = new Yard(); y.next = t.getInt("next"); for (Tag k : t.getList("all", Tag.TAG_COMPOUND)) { CompoundTag c = (CompoundTag) k; Rec e = new Rec(); e.id = c.getUUID("id"); if (c.hasUUID("owner")) e.owner = c.getUUID("owner"); e.name = c.getString("name"); ResourceLocation d = ResourceLocation.tryParse(c.getString("dim")); if (d != null) e.dim = ResourceKey.create(Registries.DIMENSION, d); e.at = BlockPos.of(c.getLong("at")); e.cabin = c.getInt("cabin"); y.all.put(e.id, e); } return y;
    }
    @Override public CompoundTag save(CompoundTag t, HolderLookup.Provider r) { t.putInt("next", next); ListTag l = new ListTag(); for (Rec e : all.values()) { CompoundTag c = new CompoundTag(); c.putUUID("id", e.id); if (e.owner != null) c.putUUID("owner", e.owner); c.putString("name", e.name); c.putString("dim", e.dim.location().toString()); c.putLong("at", e.at.asLong()); c.putInt("cabin", e.cabin); l.add(c); } t.put("all", l); return t; }
    public Rec rec(UUID id) { return all.get(id); }
    public static Rec saw(Ship s) { Yard y = of(s.getServer()); Rec e = y.all.computeIfAbsent(s.getUUID(), k -> { Rec n = new Rec(); n.id = k; n.cabin = y.next++; return n; }); e.owner = s.owner; e.name = s.hasCustomName() ? s.getCustomName().getString() : ""; e.dim = s.level().dimension(); e.at = s.blockPosition(); y.setDirty(); return e; }
    public static void award(ServerPlayer p, String id) { GateBE.award(p, id); }

    // ---- finding one, wherever it is
    private static final TicketType<UUID> TICKET = TicketType.create("ironstar_ship", UUID::compareTo, 240);
    private record Wait(UUID id, ServerLevel level, Consumer<Ship> then, Runnable not, int[] left) { }
    private static final List<Wait> WAITS = new ArrayList<>(); private record Later(int[] in, Runnable what) { } private static final List<Later> LATER = new ArrayList<>();
    public static Ship loaded(MinecraftServer s, UUID id) { for (ServerLevel l : s.getAllLevels()) if (l.getEntity(id) instanceof Ship f && !f.isRemoved()) return f; return null; }
    public static void fetch(MinecraftServer s, UUID id, Consumer<Ship> then, Runnable not) {
        Ship f = id == null ? null : loaded(s, id); if (f != null) { then.accept(f); return; } Rec r = id == null ? null : of(s).rec(id); ServerLevel l = r == null ? null : s.getLevel(r.dim); if (l == null) { not.run(); return; }
        l.getChunkSource().addRegionTicket(TICKET, new ChunkPos(r.at), 2, id); WAITS.add(new Wait(id, l, then, not, new int[]{200}));
    }
    static void later(int ticks, Runnable what) { LATER.add(new Later(new int[]{ticks}, what)); }
    private static void tick(ServerTickEvent.Post e) {
        if (!LATER.isEmpty()) { List<Later> due = new ArrayList<>(); LATER.removeIf(k -> { if (--k.in[0] > 0) return false; due.add(k); return true; }); due.forEach(k -> k.what.run()); }
        if (WAITS.isEmpty()) return; List<Runnable> go = new ArrayList<>(); WAITS.removeIf(w -> { Ship f = loaded(e.getServer(), w.id); if (f != null) { go.add(() -> w.then.accept(f)); return true; } if (--w.left[0] > 0) return false; go.add(w.not); return true; }); go.forEach(Runnable::run);
    }

    // ---- moving one, with everybody in it
    /** a free place at or above this */
    public static Vec3 free(ServerLevel l, Ship s, Vec3 to) { for (double wide : new double[]{5, 2.7}) for (int k = 0; k < 64; k += 2) for (int d = 1; d > -2; d -= 2) { if (k == 0 && d < 0 || d < 0 && k > 12) continue; double y = Math.clamp(to.y + k * d, l.getMinBuildHeight() + 10, l.getMaxBuildHeight() - 10); AABB b = new AABB(to.x - wide, y - .5, to.z - wide, to.x + wide, y + 6, to.z + wide); if (l.noBlockCollision(s, b)) return new Vec3(to.x, y, to.z); } return new Vec3(to.x, l.getMaxBuildHeight() - 10, to.z); }
    public static void move(Ship s, ServerLevel l, Vec3 to) {
        List<Entity> on = List.copyOf(s.getPassengers()); l.getChunkSource().addRegionTicket(TICKET, new ChunkPos(BlockPos.containing(to)), 2, s.getUUID()); l.getChunk(BlockPos.containing(to)); Vec3 at = free(l, s, to); out(s::ejectPassengers); s.setDeltaMovement(Vec3.ZERO); s.moveTo(at.x, at.y, at.z, s.getYRot(), 0); s.hasImpulse = true; saw(s); s.from = at;
        for (Entity e : on) if (e instanceof ServerPlayer p) { p.resetFallDistance(); p.teleportTo(l, at.x, at.y + 2, at.z, p.getYRot(), p.getXRot()); } if (!on.isEmpty()) later(8, () -> { for (Entity e : on) if (e.isAlive() && !e.isRemoved() && !s.isRemoved() && e.level() == s.level() && e.distanceToSqr(s) < 900) { e.startRiding(s, true); e.resetFallDistance(); } s.from = s.position(); });
    }
    private static boolean letting;
    private static void out(Runnable r) { letting = true; try { r.run(); } finally { letting = false; } }
    /** sneaking means sinking; people get out by the button or its key */
    private static void mount(EntityMountEvent e) { if (e.isDismounting() && !letting && !e.getLevel().isClientSide && e.getEntityBeingMounted() instanceof Ship s && !s.isRemoved() && e.getEntityMounting() instanceof Player p && p.isAlive() && !p.isRemoved() && p.isShiftKeyDown()) e.setCanceled(true); }
    public static void getOut(Player p) { if (p.getVehicle() instanceof Ship) out(p::stopRiding); }

    // ---- cabins
    private static final int APART = 64, ROW = 64; public static final int WIDE = 5, LONG = 9, HIGH = 6;
    public static BlockPos cabin(int n) { return new BlockPos(n % ROW * APART, 64, n / ROW * APART); }
    private static int number(BlockPos p) { int x = Math.floorDiv(p.getX() + APART / 2, APART), z = Math.floorDiv(p.getZ() + APART / 2, APART); return x < 0 || x >= ROW || z < 0 ? -1 : z * ROW + x; }
    private Rec byCabin(int n) { for (Rec r : all.values()) if (r.cabin == n) return r; return null; }
    public static boolean aboard(Player p, Ship s) { if (p.level().dimension() != CABINS || p.getServer() == null) return false; Rec r = of(p.getServer()).rec(s.getUUID()); return r != null && number(p.blockPosition()) == r.cabin; }
    /** what belongs at this place of a cabin, or null for the room itself; x to the sides, y up, z to the bow */
    static BlockState shell(int x, int y, int z) {
        int ax = Math.abs(x), az = Math.abs(z); if (ax < WIDE && y > 0 && y < HIGH && az < LONG) return null; boolean side = ax == WIDE, end = az == LONG, floor = y == 0, roof = y == HIGH; int edges = (side ? 1 : 0) + (end ? 1 : 0) + (floor || roof ? 1 : 0);
        if (z == -LONG && ax == 0 && (y == 1 || y == 2)) return Reg11.HATCH.get().defaultBlockState().setValue(HeatBlock.FACING, Direction.SOUTH); if (edges > 1) return Reg11.TRIM.get().defaultBlockState();
        if (floor) return ax == 0 && az < LONG - 1 && az % 4 == 0 ? Reg11.LIGHT.get().defaultBlockState() : Reg11.FLOOR.get().defaultBlockState(); if (roof) return ax < 3 && az % 6 != 3 ? Reg11.GLASS.get().defaultBlockState() : ax == 3 && az % 6 == 0 ? Reg11.LIGHT.get().defaultBlockState() : Reg11.WALL.get().defaultBlockState();
        if (side) return y > 1 && y < 5 && az % 6 != 3 && az < 8 ? Reg11.GLASS.get().defaultBlockState() : az % 6 == 3 && y == 3 ? Reg11.LIGHT.get().defaultBlockState() : az % 6 == 3 ? Reg11.TRIM.get().defaultBlockState() : Reg11.WALL.get().defaultBlockState();
        return z > 0 && ax < 4 && y > 1 && y < 5 ? Reg11.GLASS.get().defaultBlockState() : ax == 1 && y < 4 || ax == 0 && y == 3 ? Reg11.TRIM.get().defaultBlockState() : Reg11.WALL.get().defaultBlockState();
    }
    public static void build(ServerLevel l, BlockPos c) { if (l.getBlockState(c.offset(0, 1, -LONG)).is(Reg11.HATCH.get())) return; for (int x = -WIDE; x <= WIDE; x++) for (int y = 0; y <= HIGH; y++) for (int z = -LONG; z <= LONG; z++) { BlockState s = shell(x, y, z); if (s != null) l.setBlock(c.offset(x, y, z), s, Block.UPDATE_CLIENTS); } }
    public static boolean enter(ServerPlayer p, Ship s) {
        ServerLevel l = p.server.getLevel(CABINS); if (l == null) return false; BlockPos c = cabin(saw(s).cabin); l.getChunk(c); l.getChunk(c.offset(0, 0, -LONG)); l.getChunk(c.offset(-WIDE, 0, 0)); build(l, c); getOut(p); go(p, l, inside(c), 0); award(p, "cabin"); return true;
    }
    private static Vec3 inside(BlockPos c) { return Vec3.atBottomCenterOf(c.offset(0, 1, -LONG + 2)); }
    private static void go(ServerPlayer p, ServerLevel l, Vec3 to, float yaw) { p.resetFallDistance(); p.changeDimension(new net.minecraft.world.level.portal.DimensionTransition(l, to, Vec3.ZERO, yaw, 0, net.minecraft.world.level.portal.DimensionTransition.DO_NOTHING)); l.playSound(null, BlockPos.containing(to), SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, .6f, 1.3f); }
    /** out through the hatch, back to where the ship is now */
    public static void leave(ServerPlayer p) {
        Rec r = of(p.server).byCabin(number(p.blockPosition())); if (r == null) { Belt.home(p); return; }
        fetch(p.server, r.id, s -> { if (p.isRemoved() || p.level().dimension() != CABINS) return; Vec3 at = s.position(); go(p, (ServerLevel) s.level(), at.add(0, s.getBbHeight() + .1, 0), s.getYRot()); later(3, () -> { if (!p.isRemoved() && p.level() == s.level() && !s.isRemoved()) { p.startRiding(s, true); } }); }, () -> { if (!p.isRemoved() && p.level().dimension() == CABINS) { Ship.say(p, "away", 0xF2A33A); Belt.home(p); } });
    }
    private static void player(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return; if (p.level().dimension() == CABINS && !p.isSpectator() && p.getY() < 50) { int n = number(p.blockPosition()); if (n < 0) Belt.home(p); else { BlockPos c = cabin(n); build(p.serverLevel(), c); Vec3 t = inside(c); p.resetFallDistance(); p.teleportTo(p.serverLevel(), t.x, t.y, t.z, 0, 0); } }
        if (p.tickCount % 40 == 0) Hints.tick(p);
    }
    public static void init() { var b = NeoForge.EVENT_BUS; b.addListener(Yard::tick); b.addListener(Yard::mount); b.addListener(Yard::player); }
    public static void clear() { WAITS.clear(); LATER.clear(); Hints.clear(); }
    private Yard() { }
}
