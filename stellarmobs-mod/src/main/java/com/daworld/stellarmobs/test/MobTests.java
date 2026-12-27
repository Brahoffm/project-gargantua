package com.daworld.stellarmobs.test;

import com.daworld.ironstar.IronStar;
import com.daworld.ironstar.Reg6;
import com.daworld.ironstar.Reg8;
import com.daworld.stellarmobs.*;
import com.daworld.ironstar.item.Goliath;
import com.daworld.ironstar.item.Goliath.Switch;
import com.daworld.ironstar.item.Goliath.Tier;
import com.daworld.stellarmobs.mob.*;
import com.daworld.ironstar.world.Belt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;

import java.util.*;

/** Headless checks of the creatures of the Belt: each one does what the guide says about it, and they only appear where they should. */
@GameTestHolder(StellarMobs.MODID)
@PrefixGameTestTemplate(false)
public final class MobTests {
    static final BlockPos MID = new BlockPos(8, 3, 8);
    static void check(GameTestHelper h, boolean ok, String what) { if (!ok) h.fail(what); }
    static void eq(GameTestHelper h, Object want, Object got, String what) { check(h, want.equals(got), what + ": wanted " + want + ", got " + got); }
    static ServerPlayer player(GameTestHelper h) { ServerPlayer p = h.makeMockServerPlayerInLevel(); p.setGameMode(GameType.SURVIVAL); BlockPos a = h.absolutePos(new BlockPos(2, 2, 2)); p.moveTo(a.getX() + .5, a.getY(), a.getZ() + .5); p.getInventory().clearContent(); return p; }
    private static void dress(ServerPlayer p, Tier t, int power) { for (int k = 0; k < 4; k++) p.setItemSlot(Reg8.TYPES[k].getSlot(), new ItemStack(Reg8.piece(t, k))); if (power > 0) Goliath.fill(Goliath.core(p), power); }
    private static <T extends Mob> T put(GameTestHelper h, EntityType<T> t, double x, double y, double z) { T m = t.create(h.getLevel()); Vec3 at = h.absoluteVec(new Vec3(x, y, z)); m.moveTo(at.x, at.y, at.z, 0, 0); h.getLevel().addFreshEntity(m); return m; }
    private static void place(GameTestHelper h, ServerPlayer p, double x, double y, double z, float yaw, float pitch) { Vec3 at = h.absoluteVec(new Vec3(x, y, z)); p.moveTo(at.x, at.y, at.z, yaw, pitch); p.setYHeadRot(yaw); }
    private static void faces(ServerPlayer p, Vec3 at, boolean away) { Vec3 d = at.subtract(p.getEyePosition()); if (away) d = d.scale(-1); p.setYRot((float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90); p.setXRot((float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()))); p.setYHeadRot(p.getYRot()); }
    private static boolean done(ServerPlayer p, String id) { return p.getAdvancements().getOrStartProgress(p.server.getAdvancements().get(StellarMobs.rl(id))).isDone(); }

    @GameTest(template = "arena") public static void eggsHatch(GameTestHelper h) {
        eq(h, 5, Reg.EGGS.size(), "eggs"); int k = 0;
        for (var e : Reg.EGGS.entrySet()) { ItemStack s = new ItemStack(e.getValue().get()); Entity m = e.getValue().get().getType(s).spawn(h.getLevel(), s, null, h.absolutePos(new BlockPos(3 + 2 * k++, 4, 8)), MobSpawnType.SPAWN_EGG, false, false); check(h, m instanceof Mob && m.isAlive() && ((Mob) m).getHealth() > 0, e.getKey() + " did not hatch"); m.discard(); }
        h.succeed();
    }
    @GameTest(template = "arena") public static void whaleTamesAndCarries(GameTestHelper h) {
        Whale w = put(h, Reg.WHALE.get(), 8, 5, 8); w.setNoAi(true); ServerPlayer[] p = new ServerPlayer[4]; for (int k = 0; k < 4; k++) p[k] = player(h);
        p[0].interactOn(w, InteractionHand.MAIN_HAND); check(h, p[0].getVehicle() == null, "a wild whale let itself be ridden"); p[0].setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COD, 3)); p[0].interactOn(w, InteractionHand.MAIN_HAND); eq(h, 3, p[0].getMainHandItem().getCount(), "it ate fish");
        p[0].setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Reg6.STAR_DUST.get(), 5)); for (int k = 0; k < 3; k++) { check(h, !w.tame(), "tame after " + k); p[0].interactOn(w.getParts()[0], InteractionHand.MAIN_HAND); } check(h, w.tame() && w.isPersistenceRequired() && !w.removeWhenFarAway(1e6), "not tame"); eq(h, 2, p[0].getMainHandItem().getCount(), "dust left");
        for (int k = 0; k < 4; k++) { p[k].getInventory().clearContent(); p[k].interactOn(w.getParts()[k % 3], InteractionHand.MAIN_HAND); eq(h, k < 3, p[k].getVehicle() == w, "rider " + k); } check(h, done(p[0], "whale"), "no advancement"); check(h, w.getControllingPassenger() == p[0], "the first one doesn't steer");
        w.setYRot(90); Vec3 a = w.getPassengerRidingPosition(p[0]).subtract(w.position()); check(h, a.x < -2.5 && Math.abs(a.z) < .2, "the seat did not turn with the whale: " + a);
        var t = new net.minecraft.nbt.CompoundTag(); w.addAdditionalSaveData(t); Whale b = Reg.WHALE.get().create(h.getLevel()); b.readAdditionalSaveData(t); check(h, b.tame(), "forgot its friends"); w.discard(); h.succeed();
    }
    @GameTest(template = "arena", timeoutTicks = 200) public static void whaleDrifts(GameTestHelper h) {
        Whale w = put(h, Reg.WHALE.get(), 8, 60, 8); Vec3 from = w.position(); double[] top = {0};
        h.onEachTick(() -> top[0] = Math.max(top[0], w.position().distanceTo(new Vec3(w.xo, w.yo, w.zo)))); h.runAfterDelay(120, () -> { double d = w.position().distanceTo(from); check(h, d > 4, "drifted only " + d); check(h, top[0] < .5, "too fast: " + top[0]); Vec3 head = w.getParts()[0].position().subtract(w.position()); check(h, head.length() > 2.5 && head.length() < 4, "its head is elsewhere: " + head); w.discard(); h.succeed(); });
    }
    @GameTest(template = "arena", timeoutTicks = 200) public static void breatherFillsSuits(GameTestHelper h) {
        ServerPlayer p = player(h); dress(p, Tier.SEALED, 100_000); ItemStack c = Goliath.core(p); c.set(Reg8.BREATHED.get(), 9000); place(h, p, 8, 2, 8, 0, 0); Breather b = put(h, Reg.BREATHER.get(), 8, 5.6, 8); int had = Goliath.oxygen(c);
        h.runAfterDelay(70, () -> {
            int got = Goliath.oxygen(Goliath.core(p)) - had; check(h, got >= 800 && got <= 1600, "oxygen from it: " + got); check(h, Math.abs(Breather.HOLDS - b.air() - got) <= 60, "it gave " + (Breather.HOLDS - b.air()) + " for " + got); check(h, Belt.aired(p), "no air under it"); check(h, done(p, "breather"), "no advancement");
            b.air(0); check(h, !Belt.aired(p), "an empty one gives air"); place(h, p, 2, 2, 2, 0, 0); h.runAfterDelay(41, () -> { check(h, b.air() >= 20 && b.air() <= 80, "fills itself: " + b.air()); b.air(6000); place(h, p, 8, 2, 8, 0, 0); b.setPos(p.position().add(0, 3.5, 0)); check(h, Belt.aired(p), "air is back"); b.discard(); h.runAfterDelay(1, () -> { check(h, !Belt.aired(p), "air from one that is gone"); h.succeed(); }); });
        });
    }
    @GameTest(template = "arena", timeoutTicks = 400) public static void mothsFindShards(GameTestHelper h) {
        BlockPos at = new BlockPos(12, 2, 12); h.setBlock(at.below(), Blocks.STONE); h.setBlock(at, Reg6.SHARDS.get()); Moth m = put(h, Reg.MOTH.get(), 4, 5, 4); BlockPos real = h.absolutePos(at);
        eq(h, real, Moth.seek(h.getLevel(), m.blockPosition(), 1), "nearest shard"); h.runAfterDelay(300, () -> { eq(h, real, m.shard(), "it did not smell it"); double d = m.position().distanceTo(Vec3.atCenterOf(real)); check(h, d < 6, "it is " + d + " away"); h.setBlock(at, Blocks.AIR); h.runAfterDelay(30, () -> { check(h, !real.equals(m.shard()), "it still circles what is gone"); m.discard(); h.succeed(); }); });
    }
    @GameTest(template = "arena") public static void stalkerFreezes(GameTestHelper h) {
        ServerPlayer p = player(h); dress(p, Tier.SEALED, 100_000); place(h, p, 4, 2, 8, 0, 0); Stalker s = put(h, Reg.STALKER.get(), 12, 2, 8); s.setNoAi(true); Vec3 mid = s.getBoundingBox().getCenter(); check(h, Goliath.lamp(p), "the lamp is off");
        faces(p, mid, false); s.look(); check(h, s.frozen(), "not frozen in the beam"); faces(p, mid, true); s.look(); check(h, !s.frozen(), "frozen behind the back"); faces(p, mid, false); p.setYRot(p.getYRot() + 40); s.look(); check(h, s.frozen(), "not frozen at the edge of the beam"); p.setYRot(p.getYRot() + 15); s.look(); check(h, !s.frozen(), "frozen beside the beam");
        faces(p, mid, false); for (int y = 2; y < 7; y++) for (int z = 5; z < 12; z++) h.setBlock(new BlockPos(8, y, z), Blocks.STONE); s.look(); check(h, !s.frozen(), "frozen through a wall"); for (int y = 2; y < 7; y++) for (int z = 5; z < 12; z++) h.setBlock(new BlockPos(8, y, z), Blocks.AIR);
        Goliath.flip(p, Switch.LAMP.ordinal()); s.look(); check(h, !s.frozen(), "frozen without the lamp"); float full = s.getHealth(); s.hurt(h.getLevel().damageSources().magic(), 10); float soft = full - s.getHealth(); s.setHealth(full); s.invulnerableTime = 0; Goliath.flip(p, Switch.LAMP.ordinal()); s.look(); s.hurt(h.getLevel().damageSources().magic(), 10); float hard = full - s.getHealth(); check(h, Math.abs(soft - 2 * hard) < .1, "damage free " + soft + ", frozen " + hard);
        s.invulnerableTime = 0; s.hurt(h.getLevel().damageSources().playerAttack(p), 1000); check(h, s.isDeadOrDying() && done(p, "stalker"), "no advancement for it"); s.discard(); h.succeed();
    }
    @GameTest(template = "arena", timeoutTicks = 200, batch = "stalker") public static void stalkerComesOnlyUnseen(GameTestHelper h) {
        for (ServerPlayer o : List.copyOf(h.getLevel().players())) o.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);          // the lamps of players from other tests would freeze it
        ServerPlayer p = player(h); dress(p, Tier.SEALED, 1_000_000); place(h, p, 3, 2, 8, 0, 0); Stalker s = put(h, Reg.STALKER.get(), 13, 2, 8); Mob cow = put(h, EntityType.COW, 3, 2, 10); cow.setNoAi(true); s.targetSelector.removeAllGoals(g -> true); s.setTarget(cow); faces(p, s.getBoundingBox().getCenter(), false); Vec3 from = s.position();
        h.runAfterDelay(30, () -> { double moved = s.position().subtract(from).horizontalDistance(); check(h, moved < .4, "it moved " + moved + " in the beam"); faces(p, s.getBoundingBox().getCenter(), true); s.setTarget(cow); h.runAfterDelay(30, () -> { double now = s.position().subtract(from).horizontalDistance(); check(h, now > 3, "unseen it moved only " + now); s.discard(); cow.discard(); h.succeed(); }); });
    }
    @GameTest(template = "arena") public static void mitesSuckAndGiveBack(GameTestHelper h) {
        ServerPlayer p = player(h); dress(p, Tier.SEALED, 100_000); Mite m = put(h, Reg.MITE.get(), 8, 2, 8); m.setNoAi(true); m.suck(p); m.suck(p); eq(h, 20_000, Goliath.charge(Goliath.core(p)), "left after two bites"); check(h, m.full(), "it doesn't show"); m.suck(p); m.suck(p); eq(h, 0, Goliath.charge(Goliath.core(p)), "left after four bites"); eq(h, 100_000, m.stolen(), "stolen");
        m.hurt(h.getLevel().damageSources().playerAttack(p), 100); eq(h, 100_000, Goliath.charge(Goliath.core(p)), "given back"); Mite n = put(h, Reg.MITE.get(), 8, 2, 8); dress(p, Tier.HOLE, 0); n.suck(p); eq(h, 0, n.stolen(), "stolen from a black hole"); for (int k = 0; k < 4; k++) p.setItemSlot(Reg8.TYPES[k].getSlot(), ItemStack.EMPTY); n.suck(p); eq(h, 0, n.stolen(), "stolen from bare skin"); n.discard(); h.succeed();
    }
    @GameTest(template = "arena") public static void onlyInTheDark(GameTestHelper h) {
        ServerLevel l = h.getLevel(); var r = l.random; BlockPos at = h.absolutePos(new BlockPos(8, 2, 8)); var how = MobSpawnType.SPAWNER; check(h, Spawns.mite(Reg.MITE.get(), l, how, at, r) && Spawns.stalker(Reg.STALKER.get(), l, how, at, r), "none in the dark");
        List<Mite> all = new ArrayList<>(); for (int k = 0; k < 4; k++) all.add(put(h, Reg.MITE.get(), 5 + k, 2, 5)); check(h, !Spawns.mite(Reg.MITE.get(), l, how, at, r), "no end to them"); all.forEach(Entity::discard);
        h.setBlock(new BlockPos(3, 2, 3), Reg6.RETURN_PAD.get()); h.runAfterDelay(3, () -> { check(h, !Spawns.mite(Reg.MITE.get(), l, how, at, r) && Belt.calm(l, at.offset(30, 0, 0)) && !Belt.calm(l, at.offset(80, 0, 0)), "they come to the pad"); h.setBlock(new BlockPos(3, 2, 3), Blocks.AIR); h.setBlock(new BlockPos(8, 2, 10), Blocks.GLOWSTONE); h.runAfterDelay(10, () -> { check(h, !Belt.calm(l, at), "calm without a pad"); check(h, !Spawns.mite(Reg.MITE.get(), l, how, at, r) && !Spawns.stalker(Reg.STALKER.get(), l, how, at, r), "they come to the light"); h.succeed(); }); });
    }
    @GameTest(template = "arena") public static void theyLiveInTheBelt(GameTestHelper h) {
        var reg = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        for (String b : List.of("shattered_belt", "lost_meadow", "lost_depths", "lost_nether", "lost_end")) { var m = reg.getOrThrow(ResourceKey.create(Registries.BIOME, IronStar.rl(b))).getMobSettings(); eq(h, 3, m.getMobs(MobCategory.AMBIENT).unwrap().size(), b + " friendly"); eq(h, 2, m.getMobs(MobCategory.MONSTER).unwrap().size(), b + " hostile"); }
        for (var t : List.of(Reg.WHALE.get(), Reg.BREATHER.get(), Reg.MOTH.get(), Reg.STALKER.get(), Reg.MITE.get())) check(h, h.getLevel().getServer().reloadableRegistries().getLootTable(t.getDefaultLootTable()) != net.minecraft.world.level.storage.loot.LootTable.EMPTY, t + " drops nothing");
        ServerPlayer p = player(h); int n = 0; for (int k = 0; k < 6; k++) { Stalker s = put(h, Reg.STALKER.get(), 8, 2, 8); s.hurt(h.getLevel().damageSources().playerAttack(p), 1000); } for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(MID)).inflate(8))) { if (e.getItem().is(Reg6.SHARD.get())) n += e.getItem().getCount(); e.discard(); } check(h, n >= 6 && n <= 12, "shards from six Stalkers: " + n); h.succeed();
    }
}
