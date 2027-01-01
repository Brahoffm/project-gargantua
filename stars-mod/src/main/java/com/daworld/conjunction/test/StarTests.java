package com.daworld.conjunction.test;

import com.daworld.conjunction.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Headless checks: what collides, how fast stars give, and that nothing is lost or doubled on the way. */
@GameTestHolder(Conjunction.MODID)
@PrefixGameTestTemplate(false)
public final class StarTests {
    private static final BlockPos AT = new BlockPos(6, 2, 6);
    static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    static void eq(Object want, Object got, String what) { if (!want.equals(got)) throw new IllegalStateException(what + ": wanted " + want + ", got " + got); }
    static void near(double want, double got, double by, String what) { if (Math.abs(want - got) > by) throw new IllegalStateException(what + ": wanted about " + want + ", got " + got); }
    /** the game's own stand-in for a player, but one that other mods may send anything to */
    static ServerPlayer mock(GameTestHelper h) {
        var k = net.minecraft.server.network.CommonListenerCookie.createInitial(new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "test-mock-player"), false);
        ServerPlayer p = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), k.gameProfile(), k.clientInformation()) { @Override public boolean isSpectator() { return false; } @Override public boolean isCreative() { return true; } };
        var c = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND); new io.netty.channel.embedded.EmbeddedChannel(c); net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(c); h.getLevel().getServer().getPlayerList().placeNewPlayer(c, p, k); return p;
    }
    static ServerPlayer player(GameTestHelper h) { ServerPlayer p = mock(h); p.setGameMode(GameType.SURVIVAL); Vec3 at = h.absoluteVec(new Vec3(6.5, 3, 4.5)); p.moveTo(at.x, at.y, at.z, 0, 0); p.getInventory().clearContent(); return p; }
    /** a heart in its floor, all orbits open */
    static HeartBE heart(GameTestHelper h) { for (BlockPos q : BlockPos.betweenClosed(AT.offset(-2, 0, -2), AT.offset(2, 4, 2))) h.setBlock(q, Blocks.AIR); for (int n = 0; n < 24; n++) h.setBlock(HeartBE.tile(AT, n), Conjunction.TILE.get()); h.setBlock(AT, Conjunction.HEART.get()); HeartBE b = h.getBlockEntity(AT); b.orbits = 3; b.missing = 0; b.formed = true; return b; }
    static void put(HeartBE b, int i, Star s) { b.stars.setItem(i, Star.stack(s)); }
    static Star star(String k, int r) { return new Star(k, r, 0, ""); }
    static ItemStack cat(int t) { return new ItemStack(Conjunction.CATALYSTS.get(t - 1).get()); }
    static void use(GameTestHelper h, ServerPlayer p, ItemStack s) { p.setItemInHand(InteractionHand.MAIN_HAND, s); BlockPos q = h.absolutePos(AT); p.gameMode.useItemOn(p, p.level(), s, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(q), Direction.UP, q, false)); }
    /** hours pass for the stars alone */
    static void hours(HeartBE b, double n) { for (int t = 0; t < n * 72000; t += 200) b.grow(200); }

    @GameTest(template = "arena") public static void everyKindIsReal(GameTestHelper h) {
        eq(77, Kinds.all().size(), "kinds of stars"); Set<Item> by = new HashSet<>();
        for (var k : Kinds.all().values()) { check(by.add(k.make()), "two stars from " + k.make()); check(k.count() <= k.make().getDefaultMaxStackSize(), k.id() + " needs more than a stack"); check(k.tier() >= 1 && k.tier() <= 6, k.id()); Set<Item> d = new HashSet<>(); for (var x : k.drops()) { check(d.add(x.item()), k.id() + " gives twice " + x.item()); if (!k.id().equals("wishing")) check(x.hourly() > 0, x.key()); } }
        eq(12L, Kinds.all().values().stream().filter(k -> k.type() == Kinds.Type.WORLD).count(), "World Stars"); int n = 0; for (var k : Kinds.all().values()) n += k.drops().size(); eq(339, n, "things"); h.succeed();
    }
    /** power, experience and what creatures drop are not for stars */
    @GameTest(template = "arena") public static void nothingFromMobs(GameTestHelper h) {
        Set<Item> no = Set.of(Items.BONE, Items.ROTTEN_FLESH, Items.STRING, Items.SPIDER_EYE, Items.GUNPOWDER, Items.ENDER_PEARL, Items.BLAZE_ROD, Items.BLAZE_POWDER, Items.GHAST_TEAR, Items.SLIME_BALL, Items.MAGMA_CREAM, Items.LEATHER, Items.FEATHER, Items.BEEF, Items.PORKCHOP, Items.MUTTON, Items.CHICKEN, Items.RABBIT, Items.RABBIT_FOOT, Items.INK_SAC, Items.GLOW_INK_SAC, Items.PHANTOM_MEMBRANE, Items.SHULKER_SHELL, Items.WITHER_SKELETON_SKULL, Items.NETHER_STAR, Items.PRISMARINE_SHARD, Items.PRISMARINE_CRYSTALS, Items.BREEZE_ROD, Items.TOTEM_OF_UNDYING, Items.EGG, Items.ARROW, Items.EXPERIENCE_BOTTLE);
        for (var k : Kinds.all().values()) for (var d : k.drops()) check(!no.contains(d.item()), k.id() + " gives " + d.item()); h.succeed();
    }
    @GameTest(template = "arena") public static void everyRecipeLoads(GameTestHelper h) {
        Set<Item> made = new HashSet<>(); for (var r : h.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) if (r.id().getNamespace().equals("conjunction")) { made.add(r.value().getResultItem(h.getLevel().registryAccess()).getItem()); r.value().getIngredients().forEach(i -> check(i.isEmpty() || i.getItems().length > 0 && !i.hasNoItems() && !i.getItems()[0].is(Items.BARRIER), r.id() + " has an ingredient that isn't there")); }
        for (Item i : BuiltInRegistries.ITEM) if (BuiltInRegistries.ITEM.getKey(i).getNamespace().equals("conjunction") && i != Conjunction.STAR_ITEM.get()) check(made.contains(i), "no recipe for " + i); eq(11, made.size(), "recipes"); h.succeed();
    }
    @GameTest(template = "arena") public static void whatCollides(GameTestHelper h) {
        for (var k : Kinds.all().values()) {
            ItemStack m = new ItemStack(k.make(), k.count()); for (int t = 1; t <= 6; t++) { Collide c = Collide.of(m, cat(t)), d = Collide.of(cat(t), m); eq(t >= k.tier(), c != null, k.id() + " with catalyst " + t); eq(c != null, d != null, "the other way round"); if (c != null) { eq(star(k.id(), 1), c.out(), k.id()); eq(k.count(), c.useA(), "cost"); eq(k.count(), d.useB(), "cost"); check(c.hurtB() && !c.hurtA() && d.hurtA() && !d.hurtB(), "wear"); } }
            if (k.count() > 1) check(Collide.of(m.copyWithCount(k.count() - 1), cat(6)) == null, k.id() + " for less");
            for (int r = 1; r <= 6; r++) { Collide c = Collide.of(Star.stack(k.id(), r), Star.stack(k.id(), r)); eq(r < 6, c != null, "merging rank " + r); if (c != null) eq(r + 1, c.out().rank(), "rank"); }
        }
        eq(new Star("gold", 3, 0, "iron"), Collide.of(Star.stack("iron", 3), Star.stack("gold", 3)).out(), "binary"); eq(Collide.of(Star.stack("gold", 3), Star.stack("iron", 3)).out(), Collide.of(Star.stack("iron", 3), Star.stack("gold", 3)).out(), "the same both ways");
        check(Collide.of(Star.stack("iron", 2), Star.stack("gold", 3)) == null, "ranks differ"); check(Collide.of(Star.stack("iron", 1), Star.stack("tide", 1)) == null, "ore and world"); check(Collide.of(Star.stack("echo", 1), Star.stack("iron", 1)) == null, "ore and wonder"); Star b = new Star("gold", 1, 0, "iron"); eq(new Star("gold", 2, 0, "iron"), Collide.of(Star.stack(b), Star.stack(b)).out(), "two binaries"); check(Collide.of(Star.stack(b), Star.stack("iron", 1)) == null, "three kinds");
        eq(star("iron", 2), Collide.of(Star.stack("iron", 1).copyWithCount(2), ItemStack.EMPTY).out(), "two in one stack"); check(Collide.of(Star.stack("iron", 1), ItemStack.EMPTY) == null, "one alone"); check(Collide.of(new ItemStack(Items.STICK, 64), cat(6)) == null, "a stick"); h.succeed();
    }
    @GameTest(template = "arena", timeoutTicks = 400) public static void theColliderRuns(GameTestHelper h) {
        h.setBlock(AT, Conjunction.COLLIDER.get()); ColliderBE b = h.getBlockEntity(AT); IItemHandler p = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(AT), Direction.UP); check(p != null, "pipes");
        ItemStack c = cat(1); eq(1, p.insertItem(0, c, false).getCount(), "a catalyst on the wrong side"); check(p.insertItem(1, c, false).isEmpty(), "a catalyst"); eq(64, p.insertItem(1, new ItemStack(Items.IRON_INGOT, 64), false).getCount(), "iron on the wrong side"); check(p.insertItem(0, new ItemStack(Items.IRON_INGOT, 64), false).isEmpty(), "iron"); eq(5, p.insertItem(0, new ItemStack(Items.STICK, 5), false).getCount(), "sticks"); check(p.extractItem(0, 64, false).isEmpty(), "nothing comes out of the sides");
        h.succeedWhen(() -> { h.assertTrue(b.c.getItem(2).getCount() == 2, "two stars"); check(b.c.getItem(0).isEmpty(), "iron used up"); eq(2, b.c.getItem(1).getDamageValue(), "wear of the catalyst"); check(ItemStack.isSameItemSameComponents(Star.stack("iron", 1), p.extractItem(2, 1, true)), "stars come out"); eq(2, p.extractItem(2, 64, false).getCount(), "both"); });
    }
    @GameTest(template = "arena", timeoutTicks = 300) public static void catalystsWearOut(GameTestHelper h) {
        h.setBlock(AT, Conjunction.COLLIDER.get()); ColliderBE b = h.getBlockEntity(AT); ItemStack c = cat(1); c.setDamageValue(7); b.c.setItem(1, c); b.c.setItem(0, new ItemStack(Items.IRON_INGOT, 64)); h.runAfterDelay(140, () -> { check(b.c.getItem(1).isEmpty(), "the catalyst is gone"); eq(1, b.c.getItem(2).getCount(), "one star"); eq(32, b.c.getItem(0).getCount(), "iron left"); h.succeed(); });
    }
    /** what a star says it gives in an hour is what it gives */
    @GameTest(template = "arena", timeoutTicks = 200) public static void everyRateIsTrue(GameTestHelper h) {
        HeartBE b = heart(h); b.grow(20); int i = 0;
        for (var k : Kinds.all().values()) for (int d = 0; d < k.drops().size(); d++) {
            var x = k.drops().get(d); if (k.type() == Kinds.Type.WONDER || x.liquid()) continue; if (i++ % 3 != 0) continue; b.stars.clearContent(); int r = 1 + i % 6; put(b, 20, new Star(k.id(), r, d, "")); double want = x.hourly() * (1 << r - 1), n = Math.max(1, Math.ceil(12 / want)); long was = b.count(x.item()); hours(b, n); near(want * n, b.count(x.item()) - was, 1.01 + want * HeartBE.period(new Star(k.id(), r, d, "")) / 3600, k.id() + " giving " + x.item()); b.take(x.item(), Integer.MAX_VALUE, false);
        }
        check(i > 200, "checked"); h.succeed();
    }
    @GameTest(template = "arena") public static void theFirstOrbitIsTwiceAsFast(GameTestHelper h) {
        HeartBE b = heart(h); put(b, 0, star("iron", 1)); hours(b, 2); near(100, b.count(Items.IRON_INGOT), 5, "iron from the first orbit"); b.stars.clearContent(); b.take(Items.IRON_INGOT, 9999, false); put(b, 4, star("iron", 1)); hours(b, 2); near(50, b.count(Items.IRON_INGOT), 3, "iron from the second");
        // a whole galaxy at its best: four at double speed and 28 more, all Quasars
        b.stars.clearContent(); b.take(Items.IRON_INGOT, 9999, false); for (int i = 0; i < 32; i++) put(b, i, star("iron", 6)); hours(b, .2529); near(28800 / 4., b.count(Items.IRON_INGOT), 400, "a full galaxy in a quarter of an hour"); h.succeed();
    }
    @GameTest(template = "arena") public static void onlyWhenItStands(GameTestHelper h) {
        HeartBE b = heart(h); b.formed = false; b.missing = 9; put(b, 0, star("iron", 6)); h.runAfterDelay(45, () -> { check(b.formed, "it found its floor"); h.setBlock(AT.offset(2, 0, 2), Blocks.AIR); check(!b.formed && b.missing == 1, "a tile is gone"); double g = b.grown[0]; b.grow(2000); eq(g, b.grown[0], "it waits"); h.setBlock(AT.offset(2, 0, 2), Conjunction.TILE.get()); check(b.formed, "whole again"); h.setBlock(AT.offset(1, 3, 1), Blocks.STONE); h.runAfterDelay(45, () -> { check(!b.formed && b.blocked == 1, "a stone in the way"); h.succeed(); }); });
    }
    @GameTest(template = "arena") public static void aFullHeartWaits(GameTestHelper h) {
        HeartBE b = heart(h); put(b, 0, star("coal", 6)); hours(b, 12); eq(16384L, b.count(Items.COAL), "coal"); eq(1., b.grown[0], "it waits, grown"); eq(64, b.take(Items.COAL, 64, false), "taken"); b.grow(20); check(b.count(Items.COAL) > 16320, "it goes on"); h.succeed();
    }
    @GameTest(template = "arena") public static void wonders(GameTestHelper h) {
        HeartBE b = heart(h); eq(1., b.wander(), "no Wanderer"); put(b, 30, star("wanderer", 2)); put(b, 31, star("wanderer", 6)); near(1.3, b.wander(), 1e-9, "only the best Wanderer"); put(b, 10, star("iron", 1)); near(1.3, b.speed(10, b.wander()), 1e-9, "faster"); b.stars.clearContent();
        // an Echo copies the one before it on the ring, and the first of a ring the last one
        put(b, 13, star("gold", 6)); put(b, 4, star("echo", 2)); var g = b.gifts(4); eq(1, g.size(), "a copy"); eq(Items.GOLD_INGOT, g.getFirst().drop().item(), "of gold"); near(16.7, g.getFirst().hourly(), .01, "half of rank 2"); put(b, 5, star("echo", 6)); check(b.gifts(5).isEmpty(), "no echo of an echo"); hours(b, 1); near(16.7 + 534.4, b.count(Items.GOLD_INGOT), 60, "gold of both"); b.stars.clearContent();
        put(b, 6, new Star("gold", 3, 0, "iron")); hours(b, 2); near(200, b.count(Items.IRON_INGOT), 12, "iron of a Binary"); b.stars.clearContent();
        put(b, 7, star("wishing", 3)); long was = b.store().values().stream().mapToLong(x -> x).sum(); hours(b, 1.01); eq(9L, b.store().values().stream().mapToLong(x -> x).sum() - was, "wishes in three days"); b.stars.clearContent();
        put(b, 8, star("eclipse", 1)); long day = h.getLevel().getDayTime(); h.getLevel().setDayTime(6000); eq(0., b.speed(8, 1), "by day"); h.getLevel().setDayTime(18000); eq(1., b.speed(8, 1), "by night"); h.getLevel().setDayTime(day); h.succeed();
    }
    @GameTest(template = "arena") public static void supernova(GameTestHelper h) {
        HeartBE b = heart(h); put(b, 0, star("iron", 5)); check(!b.nova(0), "a Pulsar can't"); put(b, 0, star("iron", 6)); check(!b.nova(0), "a new Quasar can't"); hours(b, .9); check(!b.nova(0), "too young"); b.take(Items.IRON_INGOT, Integer.MAX_VALUE, false); b.shone[0] = 2; check(b.nova(0), "one that has shone can"); eq(1600L, b.count(Items.IRON_INGOT), "as many hours as it shone"); b.take(Items.IRON_INGOT, 9999, false); put(b, 0, star("iron", 6)); eq(0., b.shone[0], "the next begins anew"); b.shone[0] = 50; check(b.nova(0), "an old one"); eq(3200L, b.count(Items.IRON_INGOT), "four hours at once"); check(b.stars.getItem(0).isEmpty(), "the star is gone"); check(!b.nova(0), "not twice"); check(b.formed, "nothing broke"); h.assertBlockPresent(Conjunction.TILE.get(), AT.offset(1, 0, 0));
        put(b, 0, star("tide", 6)); b.shone[0] = 9; check(!b.nova(0), "not water"); put(b, 0, star("eclipse", 6)); b.shone[0] = 9; check(!b.nova(0), "not a Wonder Star"); put(b, 0, new Star("gold", 6, 0, "iron")); b.shone[0] = 9; check(b.nova(0), "a Binary"); eq(6400L, b.count(Items.IRON_INGOT), "iron"); eq(2138L, b.count(Items.GOLD_INGOT), "gold"); h.succeed();
    }
    /** every advancement is there, and is given for the stars one carries and the galaxy one looks into */
    @GameTest(template = "arena") public static void deeds(GameTestHelper h) {
        ServerPlayer p = player(h); var all = h.getLevel().getServer().getAdvancements(); java.util.function.Predicate<String> has = id -> { var v = all.get(Conjunction.rl(id)); check(v != null, "no advancement " + id); return p.getAdvancements().getOrStartProgress(v).isDone(); };
        HeartBE b = heart(h); Deeds.look(p, b); check(!has.test("galaxy"), "no star yet"); put(b, 0, star("iron", 1)); Deeds.look(p, b); check(has.test("galaxy") && !has.test("sun"), "a first star");
        p.getInventory().add(Star.stack(star("iron", 4))); Deeds.look(p); check(has.test("sun") && has.test("giant") && !has.test("quasar"), "a Giant"); p.getInventory().add(Star.stack(star("tide", 1))); p.getInventory().add(Star.stack(star("wishing", 1))); p.getInventory().add(Star.stack(new Star("gold", 6, 0, "iron"))); check(!has.test("world"), "not before it looks"); Deeds.look(p);
        for (String id : List.of("world", "wonder", "binary", "quasar")) check(has.test(id), id); check(!has.test("full"), "one star isn't all"); b.orbits = 3; for (int i = 0; i < HeartBE.STARS; i++) put(b, i, star("iron", 1)); Deeds.look(p, b); check(has.test("full"), "all 32");
        put(b, 0, star("iron", 6)); b.shone[0] = 2; HeartMenu m = new HeartMenu(1, p.getInventory(), b); m.act("nova", 1, 0); check(!has.test("nova"), "a Dwarf can't"); m.act("nova", 0, 0); check(has.test("nova"), "blown up"); h.succeed();
    }
    @GameTest(template = "arena") public static void waterAndLava(GameTestHelper h) {
        HeartBE b = heart(h); put(b, 0, star("tide", 3)); put(b, 1, new Star("inferno", 3, 0, "")); hours(b, .2); check(b.water.getFluidAmount() >= 50_000, "water"); check(b.lava.getFluidAmount() > 20_000, "lava"); hours(b, 1); eq(64_000, b.water.getFluidAmount(), "no more than fits");
        IFluidHandler f = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(AT.offset(2, 0, 1)), Direction.UP); check(f != null, "through a tile"); eq(1000, f.drain(new net.neoforged.neoforge.fluids.FluidStack(Fluids.LAVA, 1000), IFluidHandler.FluidAction.EXECUTE).getAmount(), "drained"); eq(0, f.fill(new net.neoforged.neoforge.fluids.FluidStack(Fluids.LAVA, 1000), IFluidHandler.FluidAction.EXECUTE), "nothing goes in");
        ServerPlayer p = player(h); use(h, p, new ItemStack(Items.BUCKET)); check(p.getInventory().contains(new ItemStack(Items.WATER_BUCKET)), "a bucket of water"); h.succeed();
    }
    @GameTest(template = "arena") public static void pipesAtEveryTile(GameTestHelper h) {
        HeartBE b = heart(h); put(b, 0, star("iron", 6)); hours(b, .2); long n = b.count(Items.IRON_INGOT); check(n > 100, "iron"); for (int k = 0; k < 24; k++) { IItemHandler i = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(HeartBE.tile(AT, k)), Direction.NORTH); check(i != null, "tile " + k); eq(1, i.getSlots(), "one thing"); eq(1, i.extractItem(0, 1, false).getCount(), "one"); eq(5, i.insertItem(0, new ItemStack(Items.IRON_INGOT, 5), false).getCount(), "nothing goes in"); } eq(n - 24, b.count(Items.IRON_INGOT), "taken once each");
        h.setBlock(AT, Blocks.AIR); check(h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(HeartBE.tile(AT, 3)), Direction.NORTH) == null, "no heart, nothing"); h.succeed();
    }
    @GameTest(template = "arena") public static void brokenAndPlacedAgain(GameTestHelper h) {
        HeartBE b = heart(h); b.orbits = 2; put(b, 0, star("iron", 4)); put(b, 9, new Star("prism", 2, 7, "")); put(b, 3, star("tide", 2)); hours(b, .5); long iron = b.count(Items.IRON_INGOT); int water = b.water.getFluidAmount(); double g = b.grown[9]; check(iron > 0 && water > 0, "something in it");
        List<ItemStack> d = Block.getDrops(b.getBlockState(), h.getLevel(), h.absolutePos(AT), b); eq(1, d.size(), "one thing drops"); check(d.getFirst().has(DataComponents.BLOCK_ENTITY_DATA), "with all in it"); h.setBlock(AT, Blocks.AIR); ServerPlayer p = player(h); ItemStack s = d.getFirst().copy(); p.setItemInHand(InteractionHand.MAIN_HAND, s); BlockPos under = h.absolutePos(AT.below()); if (h.getLevel().getBlockState(under).isAir()) h.setBlock(AT.below(), Blocks.STONE); p.gameMode.useItemOn(p, p.level(), s, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(under), Direction.UP, under, false));
        HeartBE n = h.getBlockEntity(AT); check(n != b, "a new one"); eq(2, n.orbits, "orbits"); eq(iron, n.count(Items.IRON_INGOT), "iron"); eq(water, n.water.getFluidAmount(), "water"); eq(new Star("prism", 2, 7, ""), n.star(9), "a star and its pick"); eq(g, n.grown[9], "how far it had grown"); check(s.isEmpty(), "placed once");
        h.setBlock(AT, Blocks.AIR); h.setBlock(AT, Conjunction.HEART.get()); eq(false, Block.getDrops(h.getBlockState(AT), h.getLevel(), h.absolutePos(AT), h.getBlockEntity(AT)).getFirst().has(DataComponents.BLOCK_ENTITY_DATA), "an unused one stacks with new ones"); h.succeed();
    }
    @GameTest(template = "arena") public static void builtByHand(GameTestHelper h) {
        heart(h); for (int n = 0; n < 24; n++) h.setBlock(HeartBE.tile(AT, n), Blocks.AIR); h.setBlock(AT, Blocks.AIR); h.setBlock(AT, Conjunction.HEART.get()); HeartBE b = h.getBlockEntity(AT); ServerPlayer p = player(h); ItemStack t = new ItemStack(Conjunction.TILE_ITEM.get(), 30); use(h, p, t); eq(6, t.getCount(), "24 tiles used"); check(b.formed, "it stands");
        ItemStack s = Star.stack("iron", 1).copyWithCount(6); for (int i = 0; i < 6; i++) use(h, p, s); eq(2, s.getCount(), "four fit"); ItemStack o3 = new ItemStack(Conjunction.ORBIT_3.get()), o2 = new ItemStack(Conjunction.ORBIT_2.get(), 2); use(h, p, o3); eq(1, b.orbits, "the second comes first"); eq(1, o3.getCount(), "not used up"); use(h, p, o2); use(h, p, o2); eq(2, b.orbits, "second"); eq(1, o2.getCount(), "used once"); use(h, p, s); check(!b.stars.getItem(4).isEmpty(), "a fifth star"); use(h, p, o3); eq(3, b.orbits, "third"); h.succeed();
    }
    @GameTest(template = "arena") public static void theWindow(GameTestHelper h) {
        HeartBE b = heart(h); b.orbits = 1; put(b, 0, star("iron", 6)); hours(b, .3); long n = b.count(Items.IRON_INGOT); ServerPlayer p = player(h); HeartMenu m = new HeartMenu(1, p.getInventory(), b); p.containerMenu = m; int iron = Item.getId(Items.IRON_INGOT);
        m.act("take", iron, 0); eq(64, m.getCarried().getCount(), "a stack"); m.act("take", iron, 0); eq(64, m.getCarried().getCount(), "no more on the pointer"); m.setCarried(ItemStack.EMPTY); m.act("take", iron, 1); eq(64, p.getInventory().countItem(Items.IRON_INGOT), "to the bag"); eq(n - 128, b.count(Items.IRON_INGOT), "left"); m.act("take", Item.getId(Items.DIAMOND), 0); check(m.getCarried().isEmpty(), "nothing out of nothing");
        for (int i = 0; i < 36; i++) p.getInventory().setItem(i, new ItemStack(Items.STICK, 64)); m.act("take", iron, 1); eq(n - 128, b.count(Items.IRON_INGOT), "a full bag takes nothing"); p.getInventory().clearContent();
        put(b, 1, star("prism", 1)); m.act("pick", 1, 20); eq(20, b.star(1).pick(), "picked"); m.act("pick", 1, 999); m.act("pick", 1, -1); m.act("pick", 99, 0); m.act("pick", 7, 0); eq(20, b.star(1).pick(), "nonsense"); m.act("nova", 77, 0); m.act("nova", 1, 0); eq(20, b.star(1).pick(), "no supernova of a Dwarf"); m.act("what", 0, 0);
        // stars go in by shift, only as many as there are places, one each, and only stars
        p.getInventory().setItem(9, Star.stack("coal", 1).copyWithCount(5)); p.getInventory().setItem(10, new ItemStack(Items.DIRT, 5)); m.clicked(32, 0, ClickType.QUICK_MOVE, p); eq(3, p.getInventory().getItem(9).getCount(), "two went in"); eq(1, b.stars.getItem(2).getCount(), "one each"); check(b.stars.getItem(4).isEmpty(), "not on a closed orbit"); m.quickMoveStack(p, 33); eq(5, p.getInventory().getItem(10).getCount(), "dirt stays"); m.setCarried(Star.stack("coal", 1)); m.clicked(10, 0, ClickType.PICKUP, p); eq(1, m.getCarried().getCount(), "a closed place takes nothing"); m.setCarried(ItemStack.EMPTY); m.quickMoveStack(p, 0); check(b.star(0) == null && p.getInventory().countItem(Conjunction.STAR_ITEM.get()) == 4, "taken off its orbit"); h.succeed();
    }
    @GameTest(template = "arena", timeoutTicks = 200) public static void notTooClose(GameTestHelper h) {
        HeartBE b = heart(h); h.setBlock(AT.offset(3, 0, 0), Conjunction.HEART.get()); h.runAfterDelay(45, () -> { check(!b.formed && b.blocked == 1, "another heart in reach"); h.setBlock(AT.offset(3, 0, 0), Blocks.AIR); h.setBlock(AT.offset(5, 0, 0), Conjunction.HEART.get()); h.runAfterDelay(45, () -> { check(b.formed, "side by side is fine"); h.succeed(); }); });
    }
    @GameTest(template = "arena") public static void swappingStartsAnew(GameTestHelper h) {
        HeartBE b = heart(h); put(b, 0, star("iron", 1)); b.grow(500); check(b.grown[0] > .1, "grows"); double g = b.grown[0]; put(b, 0, new Star("iron", 1, 0, "")); eq(g, b.grown[0], "the same star goes on"); put(b, 0, star("gold", 1)); eq(0., b.grown[0], "another starts as dust"); h.succeed();
    }
}
