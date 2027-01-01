package com.daworld.ironstar.world;

import com.daworld.ironstar.*;
import com.daworld.ironstar.block.DeepBlocks.CapsuleBE;
import com.daworld.ironstar.item.Goliath;
import com.daworld.ironstar.machine.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.*;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.*;

/** The Deep Fault, under the well of a Faultbreaker that dug too deep: three layers, no air, no light and a weight that only the best suits bear. */
public final class Deep {
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, IronStar.rl("deep_fault"));
    public static final ResourceKey<DamageType> WEIGHT = ResourceKey.create(Registries.DAMAGE_TYPE, IronStar.rl("deep_weight"));
    /** below the first line the Narrows begin, below the second the Lake of Light, whose surface is the third */
    public static final int NARROWS = 140, LAKE = 62, SHORE = 26, TOP = 256;
    public static boolean here(Level l) { return l.dimension() == KEY; }

    // ---- the breach
    /** The rock under a Faultbreaker has given way. Whoever cancels it sends its own creatures up the well */
    public static final class Breach extends Event implements ICancellableEvent {
        public final ServerLevel level; public final Vec3 well; public final List<ServerPlayer> near;
        public Breach(ServerLevel l, Vec3 w, List<ServerPlayer> n) { level = l; well = w; near = n; }
    }
    /** somebody struck the bell over the lake. Whoever answers cancels it */
    public static final class Rung extends Event implements ICancellableEvent { public final ServerLevel level; public final BlockPos bell; public final ServerPlayer by; public Rung(ServerLevel l, BlockPos b, ServerPlayer p) { level = l; bell = b; by = p; } }
    public static boolean rung(ServerLevel l, BlockPos b, ServerPlayer p) { return l.getDifficulty() != Difficulty.PEACEFUL && NeoForge.EVENT_BUS.post(new Rung(l, b, p)).isCanceled(); }
    /** a place to stand for this kind of creature, between two distances from here, a little above or below; null when there is none */
    public static Vec3 spot(ServerLevel l, Vec3 c, double from, double to, EntityType<?> t, RandomSource r) {
        for (int k = 0; k < 40; k++) {
            double a = r.nextDouble() * Math.PI * 2, d = from + r.nextDouble() * (to - from); BlockPos.MutableBlockPos q = BlockPos.containing(c.x + Math.cos(a) * d, c.y + 5, c.z + Math.sin(a) * d).mutable();
            if (!l.isLoaded(q)) continue; for (int y = 0; y < 14; y++, q.move(Direction.DOWN)) { Vec3 at = Vec3.atBottomCenterOf(q); if (l.getBlockState(q.below()).isFaceSturdy(l, q.below(), Direction.UP) && l.noCollision(t.getSpawnAABB(at.x, at.y, at.z))) return at; }
        } return null;
    }
    public static void breach(ServerLevel l, Vec3 well) {
        if (l.getDifficulty() == Difficulty.PEACEFUL) return; List<ServerPlayer> near = l.getPlayers(p -> p.position().distanceTo(well) < 64 && !p.isSpectator() && !p.getAbilities().instabuild); if (NeoForge.EVENT_BUS.post(new Breach(l, well, near)).isCanceled()) return;
        for (int k = 0; k < 8; k++) { Vec3 at = spot(l, well, 4, 10, EntityType.CAVE_SPIDER, l.random); if (at != null && EntityType.CAVE_SPIDER.spawn(l, BlockPos.containing(at), MobSpawnType.EVENT) instanceof Mob m && !near.isEmpty()) m.setTarget(near.get(l.random.nextInt(near.size()))); }
    }
    /** what stays behind where the Faultbreaker stood: a hatch, level with the ground, in a ring of concrete */
    public static BlockPos hatch(ServerLevel l, BlockPos from) {
        BlockPos.MutableBlockPos q = from.mutable(); for (int k = 0; k < 16 && l.getBlockState(q).canBeReplaced() && q.getY() > l.getMinBuildHeight() + 1; k++) q.move(Direction.DOWN); while (l.getBlockEntity(q) != null || l.getBlockState(q).getDestroySpeed(l, q) < 0) q.move(Direction.UP); BlockPos at = q.immutable();
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, 0, -1), at.offset(1, 0, 1))) { BlockState s = l.getBlockState(p); if (p.equals(at)) l.setBlock(p, Reg9.HATCH.get().defaultBlockState(), 3); else if (s.canBeReplaced() || s.is(FaultBE.GROUND)) l.setBlock(p, Reg7.CONCRETE.get().defaultBlockState(), 3); } return at;
    }

    // ---- down and up again
    /** where the capsule from each hatch comes to rest */
    private static final class Docks extends SavedData {
        private final Map<String, BlockPos> all = new HashMap<>();
        static Docks of(ServerLevel l) { return l.getDataStorage().computeIfAbsent(new Factory<>(Docks::new, (t, r) -> { Docks p = new Docks(); for (String k : t.getAllKeys()) p.all.put(k, BlockPos.of(t.getLong(k))); return p; }), IronStar.MODID + "_docks"); }
        @Override public CompoundTag save(CompoundTag t, HolderLookup.Provider r) { all.forEach((k, p) -> t.putLong(k, p.asLong())); return t; }
    }
    /** the suit that bears the weight at this height */
    public static Goliath.Tier needs(double y) { return y < NARROWS - 4 ? Goliath.Tier.FAULT : Goliath.Tier.BELT; }
    public static boolean bears(Player p, double y) { return p.hasInfiniteMaterials() || p.isSpectator() || Goliath.on(p) && Weight.bears(p) >= Weight.pressure(y); }
    private static void say(ServerPlayer p, String k, int color, Object... a) { p.displayClientMessage(Component.translatable("ironstar.deep." + k, a).withColor(color), true); }
    public static boolean descend(ServerPlayer p, CapsuleBE c) {
        ServerLevel l = p.server.getLevel(KEY); if (l == null || here(p.level())) return false; if (!bears(p, TOP)) { say(p, "suit", 0xFF7460); return false; }
        if (!p.hasInfiniteMaterials()) { if (c.tank.getFluidAmount() < CapsuleBE.TRIP) { say(p, "no_fuel", 0xFF7460); return false; } c.tank.drain(CapsuleBE.TRIP, IFluidHandler.FluidAction.EXECUTE); }
        BlockPos hatch = c.getBlockPos(); String key = c.getLevel().dimension().location() + "|" + hatch.asLong(); BlockPos dock = dock(l, key, hatch); int n = 0;
        for (ServerPlayer q : p.serverLevel().getPlayers(q -> q == p || q.distanceToSqr(Vec3.atCenterOf(hatch)) < 9 && bears(q, TOP) && !q.isSpectator())) {
            CompoundTag k = Belt.kept(q); k.putString("ironstar_deep_dim", q.level().dimension().location().toString()); k.putLong("ironstar_deep_hatch", hatch.asLong());
            Direction d = Direction.from2DDataValue(n++); Belt.move(q, l, Vec3.atBottomCenterOf(dock).add(d.getStepX() * 2, 0, d.getStepZ() * 2), d.toYRot()); q.displayClientMessage(Component.translatable("ironstar.deep.hello").withColor(0x6EFFA8), false); GateBE.award(q, "deep_fault");
        }
        l.playSound(null, dock, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.4f, .5f); return true;
    }
    /** up to the hatch this player came through, or to their bed when there is none */
    public static void home(ServerPlayer p) {
        CompoundTag k = Belt.kept(p); ResourceLocation d = ResourceLocation.tryParse(k.getString("ironstar_deep_dim")); ServerLevel l = d == null || !k.contains("ironstar_deep_hatch") ? null : p.server.getLevel(ResourceKey.create(Registries.DIMENSION, d)); if (l == null || here(l)) { Belt.bed(p); return; }
        BlockPos h = BlockPos.of(k.getLong("ironstar_deep_hatch")); l.getChunk(h); Vec3 to = null;
        for (int y = 0; y < 4 && to == null; y++) for (BlockPos q : BlockPos.betweenClosed(h.offset(-2, y - 1, -2), h.offset(2, y - 1, 2))) { Vec3 at = Vec3.atBottomCenterOf(q); double far = Math.max(Math.abs(q.getX() - h.getX()), Math.abs(q.getZ() - h.getZ())); if (far > 0 && l.noCollision(EntityType.PLAYER.getSpawnAABB(at.x, at.y, at.z)) && !l.getBlockState(q.below()).getCollisionShape(l, q.below()).isEmpty() && (to == null || at.distanceTo(Vec3.atBottomCenterOf(h)) < to.distanceTo(Vec3.atBottomCenterOf(h)))) to = at; }
        Belt.move(p, l, to == null ? Vec3.atBottomCenterOf(h.above(2)) : to, 0);
    }
    private static BlockPos dock(ServerLevel l, String key, BlockPos near) {
        Docks all = Docks.of(l); BlockPos p = all.all.get(key); if (p == null) { p = land(l, near.getX(), near.getZ()); all.all.put(key, p); all.setDirty(); }
        l.getChunk(p); if (!l.getBlockState(p).is(Reg9.DOCK.get())) lay(l, p); return p;
    }
    /** the floor of a tall hall, searched for in a spiral; the block the capsule will stand in */
    public static BlockPos land(ServerLevel l, int x, int z) {
        var g = l.getChunkSource().getGenerator(); var rs = l.getChunkSource().randomState(); int step = 20; BlockPos best = null; int most = 5;
        for (int r = 0; r < 9; r++) for (int a = -r; a <= r; a++) for (int b = -r; b <= r; b += Math.abs(a) == r ? 1 : Math.max(1, 2 * r)) {
            int cx = x + a * step, cz = z + b * step, floor = -1; var c = g.getBaseColumn(cx, cz, l, rs);
            for (int y = NARROWS + 4; y < TOP - 8; y++) { boolean air = c.getBlock(y).isAir(); if (!air) { if (floor > 0 && y - floor > most) { most = y - floor; best = new BlockPos(cx, floor, cz); } floor = -1; } else if (floor < 0 && !c.getBlock(y - 1).isAir()) floor = y; } if (most >= 26) return best;
        }
        return best != null ? best : new BlockPos(x, NARROWS + 20, z);
    }
    /** a platform with the capsule on it, and the cable it came down on, up to a hole in the ceiling */
    private static void lay(ServerLevel l, BlockPos p) {
        BlockState deck = Reg5.block("deck_plating").defaultBlockState(), rim = Reg5.block("hazard_hull").defaultBlockState(), lamp = Reg7.LAMP.get().defaultBlockState(), rock = Reg5.block("faultrock").defaultBlockState();
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-4, -1, -4), p.offset(4, 6, 4))) { int a = Math.abs(q.getX() - p.getX()), b = Math.abs(q.getZ() - p.getZ()), d = Math.max(a, b); if (q.getY() >= p.getY()) { if (!l.getBlockState(q).isAir()) l.setBlock(q, Blocks.AIR.defaultBlockState(), 2); } else { l.setBlock(q, a == 3 && b == 3 ? lamp : d == 4 ? rim : deck, 3); BlockPos u = q.below(); if (l.getBlockState(u).canBeReplaced()) l.setBlock(u, rim, 3); } }
        l.setBlock(p, Reg9.DOCK.get().defaultBlockState(), 3); BlockPos.MutableBlockPos q = p.above(2).mutable(); BlockState chain = Blocks.CHAIN.defaultBlockState(); while (q.getY() < TOP - 6 && (l.getBlockState(q).isAir() || q.getY() < p.getY() + 7)) { l.setBlock(q, chain, 2); q.move(Direction.UP); }
        // the hole it all came down through: wide at the bottom, narrow at the top, and lit from inside
        for (int y = 0; y < 14 && q.getY() < TOP - 6; y++, q.move(Direction.UP)) { double w = 4.4 - y * .24; for (int a = -5; a <= 5; a++) for (int b = -5; b <= 5; b++) { double d = Math.hypot(a, b) + l.random.nextDouble() * .7; BlockPos u = q.offset(a, 0, b); if (l.getBlockState(u).isAir()) continue; if (d < w) l.setBlock(u, a == 0 && b == 0 ? chain : Blocks.AIR.defaultBlockState(), 2); else if (d < w + 1.1 && l.random.nextInt(3) == 0) l.setBlock(u, Reg9.VEIN.get().defaultBlockState(), 2); } }
    }

    // ---- what it is like down there
    private static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !here(p.level()) || p.isSpectator() || p.tickCount % 10 != 0) return; boolean crushed = Weight.press(p); if (p.tickCount % 40 != 0 || p.getAbilities().invulnerable) return; double y = p.getY(); boolean low = needs(y) == Goliath.Tier.FAULT;
        if (crushed) { say(p, low ? "heavy.low" : "heavy", 0xFF7460); p.hurt(p.level().damageSources().source(WEIGHT), low ? 5 : 3); p.level().playSound(null, p.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, .4f, .5f); }
        else if (Weight.felt(p) > Weight.bears(p)) say(p, !Goliath.on(p) ? "heavy" : Weight.strain(p) >= Weight.CRACKED ? "cracks" : "groans", 0xF2A33A);
        else if (!Belt.breathes(p) && !Goliath.on(p)) say(p, "no_air", 0xFF7460); if (y < LAKE) GateBE.award(p, "lake_of_light");
    }
    private static void shifts(LevelTickEvent.Post e) { if (e.getLevel() instanceof ServerLevel l && here(l) && l.getGameTime() % 100 == 0) for (ServerPlayer p : l.players()) if (!p.isSpectator() && p.getY() < NARROWS && p.getY() > LAKE - 10 && l.random.nextInt(24) == 0) shift(l, p.blockPosition()); }
    /** the rock moves: a crack near by closes with rubble. Never on top of somebody, never where somebody built. Says how much came down */
    public static int shift(ServerLevel l, BlockPos c) {
        RandomSource r = l.random; l.playSound(null, c, SoundEvents.WARDEN_EMERGE, SoundSource.AMBIENT, 1.4f, .5f); for (ServerPlayer p : l.getPlayers(p -> p.blockPosition().closerThan(c, 32))) say(p, "shift", 0xF2A33A); Block rock = Reg5.block("faultrock"); com.daworld.ironstar.block.RuinBlocks.loosen(l, c);
        for (int k = 0; k < 500; k++) {
            BlockPos at = c.offset(r.nextInt(61) - 30, r.nextInt(25) - 12, r.nextInt(61) - 30); if (at.closerThan(c, 9) || !l.isLoaded(at) || !l.getBlockState(at).isAir() || Belt.calm(l, at) || l.hasNearbyAlivePlayer(at.getX(), at.getY(), at.getZ(), 7)) continue;
            boolean narrow = false; for (Direction d : List.of(Direction.EAST, Direction.SOUTH)) { int w = 0; for (int s : new int[]{1, -1}) for (int n = 1; n < 6; n++) if (natural(l.getBlockState(at.relative(d, s * n)))) { w++; break; } narrow |= w == 2; } if (!narrow) continue; int fell = 0;
            List<BlockPos> all = new ArrayList<>(); boolean built = false; for (BlockPos q : BlockPos.withinManhattan(at, 4, 4, 4)) { BlockState s = l.getBlockState(q); if (s.isAir()) all.add(q.immutable()); else if (l.getBlockEntity(q) != null || !natural(s)) { built = true; break; } } if (built) continue;
            for (BlockPos q : all) if (q.distSqr(at) < 12 + r.nextInt(5) && l.getEntitiesOfClass(LivingEntity.class, new AABB(q)).isEmpty()) { l.setBlock(q, Reg9.RUBBLE.get().defaultBlockState(), 2); fell++; }
            if (fell > 0) { l.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, rock.defaultBlockState()), at.getX(), at.getY() + 2, at.getZ(), 60, 3, 2, 3, 0); return fell; }
        } return 0;
    }
    private static final net.minecraft.tags.TagKey<Block> OWN = net.minecraft.tags.TagKey.create(Registries.BLOCK, IronStar.rl("deep_ground"));
    private static boolean natural(BlockState s) { return s.is(OWN); }
    public static void init() { NeoForge.EVENT_BUS.addListener(Deep::tick); NeoForge.EVENT_BUS.addListener(Deep::shifts); }
    private Deep() { }
}
