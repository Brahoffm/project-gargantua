package com.daworld.ironstar.test;

import com.daworld.ironstar.*;
import com.daworld.ironstar.block.GiantBlocks;
import com.daworld.ironstar.block.DeepBlocks.*;
import com.daworld.ironstar.item.Goliath;
import com.daworld.ironstar.item.Goliath.Tier;
import com.daworld.ironstar.machine.*;
import com.daworld.ironstar.world.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.*;

import java.util.*;

import static com.daworld.ironstar.test.StageOneTests.*;
import static com.daworld.ironstar.test.StageTwoTests.*;
import static com.daworld.ironstar.test.StageSevenTests.*;

/** Headless checks of the way to the Deep Fault: the button and when it is there, the breach, what stays behind, the capsule, Umbrite and what it is good for. */
@GameTestHolder(IronStar.MODID)
@PrefixGameTestTemplate(false)
public final class StageNineTests {
    private static List<BlockPos> hatches(ServerLevel l, BlockPos c) { List<BlockPos> n = new ArrayList<>(); for (BlockPos p : BlockPos.betweenClosed(c.offset(-42, -9, -42), c.offset(42, 10, 42))) if (l.getBlockState(p).is(Reg9.HATCH.get())) n.add(p.immutable()); return n; }
    private static void surge(FaultBE b) { b.burst(.01f); for (int k = 0; k < 30; k++) b.serverTick(); }
    private static BlockState at(GameTestHelper h, BlockPos p) { return h.getBlockState(p); }

    /** the machine works on through the breach and after it, loses no block, and what happened is still known after a restart */
    @GameTest(template = "arena", timeoutTicks = 600) public static void digDeeper(GameTestHelper h) {
        ServerLevel l = h.getLevel(); BlockPos c = meadow(l, 6); FaultBE b = start(l, c, Direction.NORTH); ServerPlayer p = worker(h, c); done(b, p, 2); com.daworld.ironstar.test.Rigged.sunk(b); for (int k = 0; k < 4; k++) surge(b); check(h, !b.mayDig() && !b.dig(p), "digs deeper without its pumps");
        done(b, p, 4); b.head.setStackInSlot(0, new ItemStack(Reg7.PERFORATOR.get())); com.daworld.ironstar.test.Rigged.deposit(b, 100_000); feed(b); check(h, b.mayDig(), "no button after enough surges"); int was = fixed(l, c); FaultMenu m = (FaultMenu) b.createMenu(1, p.getInventory(), p);
        check(h, m.clickMenuButton(p, FaultMenu.DEEP) && b.quaking() > 0 && !b.mayDig(), "the button does nothing"); check(h, !b.dig(p), "twice at once"); for (int k = 0; k < FaultBE.QUAKE + 5; k++) b.serverTick();
        check(h, b.deep() && b.quaking() == 0 && !b.mayDig(), "no breach"); eq(h, was, fixed(l, c), "blocks of the machine"); feed(b); empty(b); for (int k = 0; k < 100; k++) b.serverTick(); eq(h, HeatBE.Status.WORKING, b.status(), "after the breach"); check(h, won(p, "too_deep"), "no advancement"); check(h, hatches(l, c).isEmpty(), "a hatch under a machine that still stands");
        var t = b.saveWithoutMetadata(l.registryAccess()); FaultBE d = new FaultBE(c, b.getBlockState()); d.loadWithComponents(t, l.registryAccess()); check(h, d.deep(), "forgot the breach"); clean(l, c);
        b.fold(p); for (int k = 0; k < 9000 && b.folding(); k++) b.serverTick(); for (int k = 0; k < 3; k++) b.serverTick(); check(h, !b.begun() && !b.deep(), "not taken down"); var n = hatches(l, c); eq(h, 1, n.size(), "hatches left"); check(h, l.getBlockState(n.getFirst().above()).isAir() && l.getBlockState(n.getFirst().east()).is(Reg7.CONCRETE.get()), "the hatch is buried or bare"); check(h, l.getBlockState(n.getFirst()).getDestroySpeed(l, n.getFirst()) < 0, "the hatch can be dug up");
        // nothing on top of it, but the same controller works beside it
        check(h, !b.load(p) && !b.building(), "a machine right on top of its hatch"); b.gone(); l.removeBlock(c, false); eq(h, 1, hatches(l, c).size(), "a second hatch"); clean(l, c); h.succeed();
    }
    private static boolean won(ServerPlayer p, String id) { return p.getAdvancements().getOrStartProgress(p.server.getAdvancements().get(IronStar.rl(id))).isDone(); }
    private static void clean(ServerLevel l, BlockPos c) { for (Entity e : l.getEntities((Entity) null, new net.minecraft.world.phys.AABB(c).inflate(70), e -> !(e instanceof ServerPlayer))) e.discard(); }

    /** nothing happens by itself, however many surges; and a controller broken off in the middle leaves the way down too */
    @GameTest(template = "arena", timeoutTicks = 600) public static void onlyByTheButton(GameTestHelper h) {
        ServerLevel l = h.getLevel(); BlockPos c = meadow(l, 7); FaultBE b = start(l, c, Direction.EAST); ServerPlayer p = worker(h, c); done(b, p, 3); com.daworld.ironstar.test.Rigged.sunk(b); check(h, !b.mayDig(), "without a surge"); for (int k = 0; k < 2; k++) surge(b); check(h, !b.mayDig(), "after two"); for (int k = 0; k < 6; k++) surge(b); check(h, b.mayDig() && !b.deep() && b.quaking() == 0, "it broke through by itself");
        check(h, b.dig(p), "no"); for (int k = 0; k < 20; k++) b.serverTick(); for (int n = 0; n < 11; n++) for (BlockPos q : com.daworld.ironstar.test.Rigged.places(b, n)) if (GiantBlocks.fixed(l.getBlockState(q))) l.setBlock(q, Blocks.AIR.defaultBlockState(), 2 | 16); b.gone(); l.removeBlock(c, false); eq(h, 1, hatches(l, c).size(), "hatches"); clean(l, c); h.succeed();
    }
    @GameTest(template = "arena") public static void capsuleTakesFuel(GameTestHelper h) {
        ServerLevel l = h.getLevel(); BlockPos a = new BlockPos(8, 2, 8); ServerPlayer p = player(h); check(h, !Reg9.CAPSULE.get().defaultBlockState().canSurvive(l, h.absolutePos(a)), "stands on plain ground"); h.setBlock(a.below(), Reg9.HATCH.get()); check(h, Reg9.CAPSULE.get().defaultBlockState().canSurvive(l, h.absolutePos(a)), "does not fit on its hatch"); h.setBlock(a, Reg9.CAPSULE.get()); CapsuleBE b = (CapsuleBE) h.getBlockEntity(a);
        var side = l.getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(a), null); check(h, side != null && side.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 0, "takes water"); eq(h, 4000, side.fill(new FluidStack(Reg7.FAULT_FUEL.still().get(), 9000), IFluidHandler.FluidAction.EXECUTE), "Fault Fuel");
        check(h, !Deep.descend(p, b) && b.tank.getFluidAmount() == 4000, "without a suit"); var t = b.saveWithoutMetadata(l.registryAccess()); CapsuleBE d = new CapsuleBE(b.getBlockPos(), b.getBlockState()); d.loadWithComponents(t, l.registryAccess()); eq(h, 4000, d.tank.getFluidAmount(), "after a restart"); h.setBlock(a, Blocks.AIR); h.setBlock(a.below(), Blocks.STONE); h.succeed();
    }
    /** pieces of the three old suits load as the first tiers of the Goliath Suit */
    @GameTest(template = "arena") public static void oldSuits(GameTestHelper h) {
        String[] was = {"hood", "jacket", "trousers", "boots"}, tier = {"sealed", "ember", "dive"}; Tier[] now = {Tier.SEALED, Tier.EMBER, Tier.DIVE};
        for (int t = 0; t < 3; t++) for (int k = 0; k < 4; k++) { var tag = new net.minecraft.nbt.CompoundTag(); tag.putString("id", "ironstar:" + tier[t] + "_" + was[k]); tag.putInt("count", 1); check(h, ItemStack.parseOptional(h.getLevel().registryAccess(), tag).is(Reg8.piece(now[t], k)), tier[t] + " " + was[k] + " is lost"); }
        h.succeed();
    }
    /** which suit bears which depth */
    @GameTest(template = "arena") public static void theWeight(GameTestHelper h) {
        ServerPlayer p = player(h); int halls = 180, low = 100; check(h, !Deep.bears(p, halls), "bare skin"); for (Tier t : Tier.values()) { StageEightTests.dress(p, t, t == Tier.HOLE ? 0 : 100_000); eq(h, t.compareTo(Tier.BELT) >= 0, Deep.bears(p, halls), t + " in the halls"); eq(h, t.compareTo(Tier.FAULT) >= 0, Deep.bears(p, low), t + " in the Narrows"); }
        StageEightTests.dress(p, Tier.FAULT, 100_000); p.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY); check(h, !Deep.bears(p, halls), "without boots"); h.succeed();
    }
    /** in a batch of its own, because it takes the helmet off everybody */
    @GameTest(template = "arena", batch = "helmets", timeoutTicks = 260) public static void umbriteShowsInTheBeam(GameTestHelper h) {
        ServerLevel l = h.getLevel(); BlockPos a = new BlockPos(8, 2, 10); for (int k = 0; k < 3; k++) h.setBlock(a.offset(k, 0, 0), Reg9.UMBRITE.get()); ServerPlayer p = player(h); BlockPos r = h.absolutePos(a); p.moveTo(r.getX() + 1.5, r.getY() - 1, r.getZ() - 5, 0, 0); p.setYHeadRot(0); StageEightTests.dress(p, Tier.SEALED, 100_000);
        check(h, !at(h, a).getValue(Umbrite.SEEN), "seen from the start"); Umbrite.shine(l, r); for (int k = 0; k < 3; k++) check(h, at(h, a.offset(k, 0, 0)).getValue(Umbrite.SEEN), "part " + k + " of the vein stays hidden");
        h.runAfterDelay(110, () -> { check(h, at(h, a).getValue(Umbrite.SEEN), "gone while the lamp is on it"); p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY); for (ServerPlayer o : List.copyOf(l.players())) o.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY); });
        h.runAfterDelay(210, () -> { for (int k = 0; k < 3; k++) { check(h, !at(h, a.offset(k, 0, 0)).getValue(Umbrite.SEEN), "still there without a light"); h.setBlock(a.offset(k, 0, 0), Blocks.AIR); } h.succeed(); });
    }
    /** made at the bench, with everything that was in the old piece; less damage, and hard to see */
    @GameTest(template = "arena") public static void plating(GameTestHelper h) {
        ServerPlayer p = player(h); BlockPos at = h.absolutePos(new BlockPos(2, 2, 3)); h.getLevel().setBlockAndUpdate(at, Reg.BENCH.get().defaultBlockState()); BenchMenu b = new BenchMenu(1, p.getInventory(), at); String[] part = {"helm", "core", "legs", "boots"}; ItemStack[] made = new ItemStack[4];
        for (int k = 0; k < 4; k++) { p.getInventory().clearContent(); ItemStack old = new ItemStack(Reg8.piece(Tier.FAULT, k)); if (k == 1) { Goliath.fill(old, 1_234_567); old.set(Reg8.BREATHED.get(), 777); } p.getInventory().add(old); p.getInventory().add(new ItemStack(Reg.part("umbrite_plate"), 8)); b.craft(p, IronStar.rl("bench/plated_goliath_fault_" + part[k]), 1); ItemStack got = ItemStack.EMPTY; for (ItemStack s : p.getInventory().items) if (s.getItem() instanceof Goliath) got = s.copy(); check(h, got.getOrDefault(Reg9.PLATED.get(), false), part[k] + " is not plated: " + got); made[k] = got; }
        eq(h, 1_234_567, Goliath.charge(made[1]), "its power"); eq(h, 777, made[1].get(Reg8.BREATHED.get()), "its oxygen"); p.getInventory().clearContent(); for (int k = 0; k < 4; k++) { p.setItemSlot(Reg8.TYPES[k].getSlot(), made[k]); eq(h, k == 3 ? 4 : 0, Goliath.plated(p), "plated pieces of a suit with " + (k + 1)); }
        ItemStack omni = new ItemStack(Reg8.piece(Tier.HOLE, 0)); Goliath.inherit(made[0], omni); check(h, omni.getOrDefault(Reg9.PLATED.get(), false), "the next tier loses it"); check(h, Math.abs(p.getVisibilityPercent(null) - .5) < .11, "seen from " + p.getVisibilityPercent(null));
        var in = new net.neoforged.neoforge.common.damagesource.DamageContainer(p.damageSources().magic(), 100); net.neoforged.neoforge.common.CommonHooks.onEntityIncomingDamage(p, in); check(h, Math.abs(in.getNewDamage() - 80) < .1, "damage of 100: " + in.getNewDamage()); h.getLevel().removeBlock(at, false); h.succeed();
    }
    /** only a Faultbreaker takes it, and its surges last twice as long */
    @GameTest(template = "arena", timeoutTicks = 400) public static void deepUpgrade(GameTestHelper h) {
        ServerLevel l = h.getLevel(); BlockPos c = meadow(l, 8); FaultBE b = start(l, c, Direction.NORTH); ServerPlayer p = worker(h, c); done(b, p, 1); ItemStack card = new ItemStack(Reg3.UPGRADE.get(Upgrade.DEEP).get()); check(h, !Upgrade.slots(4, () -> { }).isItemValid(0, card), "fits any machine"); b.burst(1); int plain = b.surging(); b.burst(0); check(h, b.ups.insertItem(0, card, false).isEmpty(), "does not fit"); b.burst(1); eq(h, plain * 2, b.surging(), "its surge"); b.gone(); l.removeBlock(c, false); h.succeed();
    }
}
