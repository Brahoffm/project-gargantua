package com.daworld.stellarmobs.test;

import com.daworld.ironstar.*;
import com.daworld.ironstar.item.Goliath;
import com.daworld.ironstar.item.Goliath.Tier;
import com.daworld.ironstar.world.Deep;
import com.daworld.stellarmobs.*;
import com.daworld.stellarmobs.Reg;
import com.daworld.stellarmobs.mob.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;

import java.util.*;

import static com.daworld.stellarmobs.test.MobTests.*;

/** Headless checks of the creatures of the Deep Fault. */
@GameTestHolder(StellarMobs.MODID)
@PrefixGameTestTemplate(false)
public final class DeepTests {
    private static void clear(GameTestHelper h) { for (Mob m : h.getLevel().getEntitiesOfClass(Mob.class, new AABB(h.absolutePos(MID)).inflate(9))) m.discard(); }
    private static float hit(Mob m, DamageSource s, float n) { m.setHealth(m.getMaxHealth()); m.invulnerableTime = 0; m.hurt(s, n); return m.getMaxHealth() - m.getHealth(); }

    /** through raw rock it digs a way as high as itself; what somebody built stays */
    @GameTest(template = "arena", timeoutTicks = 400) public static void delverDigs(GameTestHelper h) {
        Block rock = Reg5.block("faultrock"); List<BlockPos> wall = new ArrayList<>(); for (BlockPos p : BlockPos.betweenClosed(2, 2, 5, 8, 6, 11)) if (p.getX() < 4 || p.getX() > 6 || p.getZ() < 7 || p.getZ() > 9 || p.getY() > 4) { wall.add(p.immutable()); h.setBlock(p, rock); }
        Delver d = put(h, Reg.DELVER.get(), 5.5, 2, 8.5); Mob cow = put(h, EntityType.COW, 13, 2, 8.5); cow.setNoAi(true); cow.setInvulnerable(true); d.targetSelector.removeAllGoals(g -> true); d.setTarget(cow); d.setPersistenceRequired();
        check(h, !Delver.digs(Reg9.UMBRITE.get().defaultBlockState()) && !Delver.digs(Blocks.STONE.defaultBlockState()) && !Delver.digs(Reg9.LIGHT.get().defaultBlockState()), "digs what it should not");
        h.succeedWhen(() -> { d.setTarget(cow); check(h, d.distanceTo(cow) < 3, "still " + d.distanceTo(cow) + " away"); int gone = 0; for (BlockPos p : wall) if (h.getBlockState(p).isAir()) gone++; check(h, gone >= 4 && gone <= 16, "blocks dug: " + gone); for (BlockPos p : wall) h.setBlock(p, Blocks.AIR); d.discard(); cow.discard(); });
    }
    @GameTest(template = "arena", timeoutTicks = 200) public static void delverRespectsWalls(GameTestHelper h) {
        for (int y = 2; y < 7; y++) for (int z = 1; z < 16; z++) h.setBlock(new BlockPos(8, y, z), Blocks.GLASS); Delver d = put(h, Reg.DELVER.get(), 4.5, 2, 8.5); Mob cow = put(h, EntityType.COW, 12, 2, 8.5); cow.setNoAi(true); cow.setInvulnerable(true); d.targetSelector.removeAllGoals(g -> true); h.onEachTick(() -> { if (d.isAlive()) d.setTarget(cow); });
        h.runAfterDelay(120, () -> { for (int y = 2; y < 7; y++) for (int z = 1; z < 16; z++) { check(h, h.getBlockState(new BlockPos(8, y, z)).is(Blocks.GLASS), "a hole in the glass"); h.setBlock(new BlockPos(8, y, z), Blocks.AIR); } d.discard(); cow.discard(); h.succeed(); });
    }
    /** it hangs from the ceiling, stays there in the beam, falls on whoever is below, and never without somebody */
    @GameTest(template = "arena", timeoutTicks = 200) public static void dripfangDrops(GameTestHelper h) {
        for (int x = 6; x < 11; x++) for (int z = 6; z < 11; z++) h.setBlock(new BlockPos(x, 12, z), Blocks.STONE); Dripfang d = put(h, Reg.DRIPFANG.get(), 8.5, 3, 8.5); check(h, d.hang() && d.hangs(), "no ceiling found"); check(h, Math.abs(d.getY() - h.absoluteVec(new Vec3(0, 9.55, 0)).y) < .01, "hangs at " + d.getY()); d.lurk(); check(h, d.hangs(), "falls on nobody");
        ServerPlayer p = player(h); for (int k = 0; k < 4; k++) p.setItemSlot(Reg8.TYPES[k].getSlot(), new ItemStack(Reg8.piece(Tier.SEALED, k))); Goliath.fill(Goliath.core(p), 100_000); Vec3 under = h.absoluteVec(new Vec3(8.5, 2, 8.5)); // a new player can't be hurt for three seconds
        h.runAfterDelay(70, () -> { check(h, d.hangs(), "fell on nobody"); p.moveTo(under.x, under.y, under.z, 0, -89); p.setYHeadRot(0); d.lurk(); check(h, d.hangs(), "falls through the beam"); p.setXRot(20); d.lurk(); check(h, !d.hangs(), "does not fall"); float was = p.getHealth();
            h.runAfterDelay(40, () -> { check(h, d.onGround() && d.isAlive(), "never came down"); check(h, p.getHealth() < was || p.isDeadOrDying(), "it missed"); d.discard(); for (int x = 6; x < 11; x++) for (int z = 6; z < 11; z++) h.setBlock(new BlockPos(x, 12, z), Blocks.AIR); h.succeed(); }); });
    }
    @GameTest(template = "arena") public static void bruteHasABack(GameTestHelper h) {
        Brute b = put(h, Reg.BRUTE.get(), 8.5, 2, 8.5); b.setNoAi(true); b.setYRot(0); b.yBodyRot = 0; ServerPlayer p = player(h); var s = h.getLevel().damageSources().playerAttack(p); Vec3 c = b.position(); p.moveTo(c.x, c.y, c.z + 3); float front = hit(b, s, 20); p.moveTo(c.x + 3, c.y, c.z); float side = hit(b, s, 20); p.moveTo(c.x, c.y, c.z - 3); float back = hit(b, s, 20);
        check(h, front > 0 && front < side * .35f && back > side * 1.6f, "front " + front + ", side " + side + ", back " + back); hit(b, s, 1000); check(h, b.isDeadOrDying() && p.getAdvancements().getOrStartProgress(p.server.getAdvancements().get(StellarMobs.rl("brute"))).isDone(), "no advancement"); clear(h); h.succeed();
    }
    /** it can only be hurt when it is up, and twice as much with its mouth open; it plays all of its acts and gives its core */
    @GameTest(template = "arena", timeoutTicks = 700) public static void undermawActs(GameTestHelper h) {
        ServerPlayer p = player(h); Undermaw m = put(h, Reg.MAW.get(), 8.5, 2, 8.5); var s = h.getLevel().damageSources().playerAttack(p); eq(h, 0f, hit(m, s, 50), "hurt under the lake"); p.setInvulnerable(true); float[] n = new float[2]; Set<Undermaw.Act> seen = EnumSet.noneOf(Undermaw.Act.class); boolean[] over = {false};
        h.onEachTick(() -> { if (over[0]) return; m.setTarget(p); seen.add(m.act()); if (m.act() == Undermaw.Act.WAIT && n[0] == 0) n[0] = hit(m, s, 50); if (m.act() == Undermaw.Act.STRIKE && n[1] == 0) n[1] = hit(m, s, 50);
            if (n[0] > 0 && n[1] > 0 && seen.contains(Undermaw.Act.SINK)) { over[0] = true; check(h, n[1] > n[0] * 1.8f, "mouth shut " + n[0] + ", open " + n[1]); check(h, seen.contains(Undermaw.Act.RISE), "acts: " + seen); m.moveTo(m.getX(), m.getY(), m.getZ()); while (m.act() == Undermaw.Act.DOWN) m.tick(); m.invulnerableTime = 0; m.hurt(s, 10_000); check(h, m.isDeadOrDying(), "it does not die");
                int core = 0, teeth = 0; for (var e : h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(4))) { if (e.getItem().is(Reg.CORE.get())) core += e.getItem().getCount(); if (e.getItem().is(Reg.TOOTH.get())) teeth += e.getItem().getCount(); e.discard(); } eq(h, 1, core, "cores beside its killer"); check(h, teeth >= 4, "teeth " + teeth); m.discard(); clear(h); h.succeed(); } });
    }
    /** six Delvers and a Brute, all after somebody who stands there; nothing on peaceful is the game's own rule */
    @GameTest(template = "arena") public static void whatTheBreachBrings(GameTestHelper h) {
        clear(h); ServerPlayer p = player(h); Vec3 c = h.absoluteVec(new Vec3(8.5, 2, 8.5)); p.setInvulnerable(true); Deep.breach(h.getLevel(), c); var all = h.getLevel().getEntitiesOfClass(Monster.class, new AABB(c, c).inflate(14)); long d = all.stream().filter(m -> m instanceof Delver).count(), b = all.stream().filter(m -> m instanceof Brute).count(); check(h, d >= 4 && d <= 6 && b <= 1 && all.size() == d + b, d + " Delvers, " + b + " Brutes of " + all.size()); check(h, all.stream().allMatch(m -> m.getTarget() != null), "one of them doesn't care"); all.forEach(Entity::discard); h.succeed();
    }
    @GameTest(template = "arena") public static void cleaverAndUpgrade(GameTestHelper h) {
        ServerPlayer p = player(h); Mob cow = put(h, EntityType.COW, 8.5, 2, 8.5); cow.setNoAi(true); ItemStack s = new ItemStack(Reg.CLEAVER.get()); var by = h.getLevel().damageSources().playerAttack(p); double n = 0; for (var e : s.getAttributeModifiers().modifiers()) if (e.attribute().is(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)) n += e.modifier().amount(); check(h, n == 17, "damage " + n); eq(h, 0f, s.getItem().getAttackDamageBonus(cow, 10, by), "bonus by day");
        var r = h.getLevel().getRecipeManager(); for (String id : List.of("deep_upgrade", "umbral_cleaver")) check(h, r.byKey(StellarMobs.rl(id)).isPresent(), "no recipe " + id); check(h, r.byKey(IronStar.rl("bench/deep_upgrade_alone")).isEmpty(), "the way without the Undermaw is still open");
        List<BlockPos> hut = new ArrayList<>(); for (BlockPos q : BlockPos.betweenClosed(6, 2, 6, 10, 5, 10)) if (q.getX() == 6 || q.getX() == 10 || q.getZ() == 6 || q.getZ() == 10 || q.getY() == 5) { hut.add(q.immutable()); h.setBlock(q, Blocks.STONE); }
        h.runAfterDelay(20, () -> { eq(h, 5f, s.getItem().getAttackDamageBonus(cow, 10, by), "bonus in the dark"); h.setBlock(new BlockPos(7, 2, 7), Blocks.GLOWSTONE); h.runAfterDelay(20, () -> { check(h, !Cleaver.dark(cow), "dark beside Glowstone"); hut.forEach(q -> h.setBlock(q, Blocks.AIR)); h.setBlock(new BlockPos(7, 2, 7), Blocks.AIR); cow.discard(); h.succeed(); }); });
    }
    @GameTest(template = "arena") public static void theyLiveInTheDeep(GameTestHelper h) {
        var reg = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME); Map<String, Integer> n = Map.of("broken_halls", 3, "narrows", 2, "lake_of_light", 3); n.forEach((b, k) -> { var m = reg.getOrThrow(ResourceKey.create(Registries.BIOME, IronStar.rl(b))).getMobSettings(); eq(h, k, m.getMobs(MobCategory.MONSTER).unwrap().size(), b); eq(h, 0, m.getMobs(MobCategory.AMBIENT).unwrap().size(), b + " friendly"); });
        for (var t : List.of(Reg.DELVER.get(), Reg.DRIPFANG.get(), Reg.BRUTE.get(), Reg.MAW.get())) check(h, h.getLevel().getServer().reloadableRegistries().getLootTable(t.getDefaultLootTable()) != net.minecraft.world.level.storage.loot.LootTable.EMPTY, t + " drops nothing"); h.succeed();
    }
}
