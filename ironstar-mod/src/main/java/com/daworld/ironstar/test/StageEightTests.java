package com.daworld.ironstar.test;

import com.daworld.ironstar.*;
import com.daworld.ironstar.block.BeltBlocks;
import com.daworld.ironstar.item.*;
import com.daworld.ironstar.item.Goliath.Switch;
import com.daworld.ironstar.item.Goliath.Tier;
import com.daworld.ironstar.machine.*;
import com.daworld.ironstar.world.Belt;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.*;
import com.daworld.ironstar.machine.OxygenBE;

import java.util.*;

import static com.daworld.ironstar.test.StageOneTests.*;
import static com.daworld.ironstar.test.StageTwoTests.*;

/** Headless checks of the Goliath Suit: what a whole suit can do in each tier, what it costs, what happens without power, and that every piece can be made out of the one before it. */
@GameTestHolder(IronStar.MODID)
@PrefixGameTestTemplate(false)
public final class StageEightTests {
    private static void dress(ServerPlayer p, Tier t, int power) { for (int k = 0; k < 4; k++) p.setItemSlot(Reg8.TYPES[k].getSlot(), new ItemStack(Reg8.piece(t, k))); if (power > 0) Goliath.fill(Goliath.core(p), power); }
    /** a second of the suit's own ticking */
    private static void run(ServerPlayer p, int ticks) { for (int k = 0; k < ticks; k++) { p.tickCount++; EventHooks.firePlayerTickPost(p); } }
    private static double flight(ServerPlayer p) { return p.getAttributeValue(NeoForgeMod.CREATIVE_FLIGHT); }

    @GameTest(template = "arena") public static void suitTiers(GameTestHelper h) {
        ServerPlayer p = player(h); check(h, Goliath.whole(p) == null && !Goliath.on(p), "a suit out of nothing");
        double last = 6; float speed = 5;                                          // three by three as fast as an iron pickaxe digs one, and faster with every tier
        for (Tier t : Tier.values()) {
            dress(p, t, 1000); eq(h, t, Goliath.whole(p), "tier"); check(h, Goliath.on(p) && Goliath.powered(p) && Suits.sealed(p) && Belt.breathes(p), t + " does not protect"); eq(h, t != Tier.SEALED, Suits.ember(p), t + " in the heat"); run(p, 1);
            check(h, flight(p) > 0 == t.compareTo(Tier.BELT) >= 0, t + " flight " + flight(p)); check(h, Goliath.drills(p), t + " has no drill"); double hit = p.getAttributeValue(Attributes.ATTACK_DAMAGE); check(h, hit >= last, t + " hits softer: " + hit); last = hit; float dig = p.getDigSpeed(Blocks.STONE.defaultBlockState(), null); check(h, dig > speed, t + " digs no faster: " + dig); speed = dig;
            for (Switch s : Switch.values()) { boolean was = Goliath.set(Goliath.core(p), s), may = t.compareTo(s.from) >= 0; Goliath.flip(p, s.ordinal()); eq(h, may != was, Goliath.set(Goliath.core(p), s), t + " switch " + s); if (may) Goliath.flip(p, s.ordinal()); }
        }
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Reg8.piece(Tier.SEALED, 3))); eq(h, Tier.SEALED, Goliath.whole(p), "the lowest piece counts"); run(p, 1); check(h, flight(p) == 0, "flies with plain boots");
        p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY); check(h, Goliath.whole(p) == null && !Belt.breathes(p), "works without a helmet"); h.succeed();
    }
    @GameTest(template = "arena") public static void suitPower(GameTestHelper h) {
        ServerPlayer p = player(h); for (Tier t : Tier.values()) { ItemStack c = new ItemStack(Reg8.piece(t, 1)); var cell = c.getCapability(Capabilities.EnergyStorage.ITEM); if (t == Tier.HOLE) { check(h, cell == null, "the black hole takes power"); continue; } eq(h, t.room, cell.getMaxEnergyStored(), t + " room"); check(h, cell.receiveEnergy(1000, false) == 1000 && Goliath.charge(c) == 1000, t + " does not charge"); }
        h.setBlock(new BlockPos(6, 2, 6), Reg4.GLOAM_BATTERY.get()); BatteryBE cell = (BatteryBE) h.getBlockEntity(new BlockPos(6, 2, 6)); cell.set(5_000_000); ItemStack held = new ItemStack(Reg8.piece(Tier.SEALED, 1)); cell.click(p, held); check(h, Goliath.charge(held) == 2_000_000 && cell.energy() == 3_000_000, "one click at a battery: " + Goliath.charge(held) + ", left " + cell.energy());
        dress(p, Tier.SEALED, 50_000); int full = Goliath.charge(Goliath.core(p)); run(p, 40); eq(h, full, Goliath.charge(Goliath.core(p)), "standing on dry land costs power");
        check(h, !p.causeFallDamage(30, 1, p.damageSources().fall()), "a fall hurts"); eq(h, full - Goliath.LANDS, Goliath.charge(Goliath.core(p)), "power after a fall");
        // under water: it pays, runs out, uses up the reserve, and only then stops
        BlockPos a = new BlockPos(2, 2, 2); for (BlockPos q : BlockPos.betweenClosed(a.offset(-1, -1, -1), a.offset(1, 3, 1))) h.setBlock(q, Blocks.GLASS); for (int y = 0; y < 3; y++) h.setBlock(a.above(y), Blocks.WATER);
        h.runAfterDelay(5, () -> {
            check(h, p.isUnderWater() || p.level().getFluidState(BlockPos.containing(p.getEyePosition())).is(net.minecraft.tags.FluidTags.WATER), "no water there"); p.doTick(); p.doTick(); check(h, Goliath.needed(p), "not needed under water");
            int was = Goliath.charge(Goliath.core(p)); run(p, 20); eq(h, was - 20 * Goliath.AIR, Goliath.charge(Goliath.core(p)), "a second under water"); Goliath.core(p).set(Reg.CHARGE.get(), 0); check(h, Goliath.on(p) && !Goliath.powered(p), "no reserve"); run(p, 600); eq(h, Goliath.RESERVE - 600, Goliath.reserve(Goliath.core(p)), "reserve after half a minute"); check(h, !Goliath.lamp(p), "the lamp shines without power");
            run(p, 700); check(h, Goliath.reserve(Goliath.core(p)) == 0 && !Goliath.on(p), "the reserve never ends"); Goliath.fill(Goliath.core(p), 100_000); run(p, 20); eq(h, Goliath.RESERVE, Goliath.reserve(Goliath.core(p)), "reserve after charging"); h.succeed();
        });
    }
    @GameTest(template = "arena") public static void suitChargesInAir(GameTestHelper h) {
        ServerPlayer p = player(h); BlockPos a = h.absolutePos(MID); p.moveTo(a.getX() + 2.5, a.getY(), a.getZ() + .5); h.setBlock(MID, Reg6.AIR_MAKER.get()); BeltBlocks.AirBE b = (BeltBlocks.AirBE) h.getBlockEntity(MID); b.onLoad(); b.cell.set(50_000); b.serverTick(); dress(p, Tier.SEALED, 0);
        int had = b.cell.getEnergyStored(); run(p, 20); int got = Goliath.charge(Goliath.core(p)); check(h, got > 0, "an Air Maker charges nothing"); check(h, had - b.cell.getEnergyStored() == got, "power out of nowhere: " + got + " for " + (had - b.cell.getEnergyStored())); h.succeed();
    }
    @GameTest(template = "arena") public static void suitDrills(GameTestHelper h) {
        ServerPlayer p = player(h); dress(p, Tier.FAULT, 100_000); BlockPos m = MID; for (BlockPos q : BlockPos.betweenClosed(m.offset(-1, 0, -1), m.offset(1, 0, 1))) h.setBlock(q, Blocks.DEEPSLATE_DIAMOND_ORE); BlockPos a = h.absolutePos(m); p.moveTo(a.getX() + .5, a.getY() + 1, a.getZ() + .5, 0, 90);
        run(p, 1); var s = h.getBlockState(m); check(h, p.hasCorrectToolForDrops(s, p.level(), a), "can't harvest diamonds"); check(h, p.getDigSpeed(s, a) == 16, "digs the wide way at " + p.getDigSpeed(s, a)); p.setShiftKeyDown(true); check(h, p.getDigSpeed(s, a) == 32, "digs one block at " + p.getDigSpeed(s, a)); p.setShiftKeyDown(false); check(h, p.getAttributeValue(Attributes.ATTACK_DAMAGE) >= 10, "hits softly");
        Goliath.flip(p, Switch.WIDE.ordinal()); p.gameMode.destroyBlock(a); check(h, h.getBlockState(m).isAir() && !h.getBlockState(m.east()).isAir(), "one block"); eq(h, 100_000 - Goliath.DIGS, Goliath.charge(Goliath.core(p)), "power for one block");
        h.setBlock(m, Blocks.DEEPSLATE_DIAMOND_ORE); Goliath.flip(p, Switch.WIDE.ordinal()); p.gameMode.destroyBlock(a); int left = 0; for (BlockPos q : BlockPos.betweenClosed(m.offset(-1, 0, -1), m.offset(1, 0, 1))) if (!h.getBlockState(q).isAir()) left++; eq(h, 0, left, "left of nine"); eq(h, 100_000 - 10 * Goliath.DIGS, Goliath.charge(Goliath.core(p)), "power for nine more");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK)); run(p, 1); check(h, !Goliath.drills(p) && p.getAttributeValue(Attributes.ATTACK_DAMAGE) < 5, "drills with a stick in the way"); p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        int was = Goliath.charge(Goliath.core(p)); Goliath.scan(p); eq(h, was - Goliath.SCANS, Goliath.charge(Goliath.core(p)), "power for a scan"); Goliath.scan(p); eq(h, was - Goliath.SCANS, Goliath.charge(Goliath.core(p)), "a second scan right away"); h.succeed();
    }
    /** 3 by 3, then 5 by 5, then 7 by 7; in a wall it leaves the floor alone, and with Sneak it takes one */
    @GameTest(template = "arena") public static void drillGrows(GameTestHelper h) {
        ServerPlayer p = player(h); BlockPos c = new BlockPos(8, 2, 8);
        for (Tier t : Tier.values()) {
            int n = new int[]{3, 5, 5, 5, 7, 7}[t.ordinal()]; eq(h, n, Goliath.side(t), t + " size"); dress(p, t, 100_000); p.setShiftKeyDown(false);
            var floor = BlockPos.betweenClosed(c.offset(-4, 0, -4), c.offset(4, 0, 4)); for (BlockPos q : floor) h.setBlock(q, Blocks.DEEPSLATE_DIAMOND_ORE); BlockPos a = h.absolutePos(c); p.moveTo(a.getX() + .5, a.getY() + 1, a.getZ() + .5, 0, 90); run(p, 1); check(h, p.hasCorrectToolForDrops(h.getBlockState(c), p.level(), a), t + " can't harvest diamonds");
            p.setShiftKeyDown(true); p.gameMode.destroyBlock(a); int left = 0; for (BlockPos q : floor) if (!h.getBlockState(q).isAir()) left++; eq(h, 80, left, t + " with Sneak"); p.setShiftKeyDown(false); h.setBlock(c, Blocks.STONE); p.gameMode.destroyBlock(a); left = 0; for (BlockPos q : floor) if (!h.getBlockState(q).isAir()) left++;
            eq(h, 81 - n * n, left, t + " left in the floor"); if (t != Tier.HOLE) eq(h, 100_000 - (n * n + 1) * Goliath.DIGS, Goliath.charge(Goliath.core(p)), t + " power"); for (BlockPos q : floor) h.setBlock(q, Blocks.STONE);
            var wall = BlockPos.betweenClosed(c.offset(-4, 1, 3), c.offset(4, 9, 3)); for (BlockPos q : wall) h.setBlock(q, Blocks.STONE); p.moveTo(a.getX() + .5, a.getY() + 1, a.getZ() + 1.5, 0, 0); p.gameMode.destroyBlock(a.offset(0, 2, 3)); left = 0; for (BlockPos q : wall) if (!h.getBlockState(q).isAir()) left++; eq(h, 81 - n * n, left, t + " left in the wall"); for (BlockPos q : floor) check(h, !h.getBlockState(q).isAir(), t + " took the floor away"); for (BlockPos q : wall) h.setBlock(q, Blocks.AIR);
        } h.succeed();
    }
    /** the tank empties under water only, lets its wearer drown when nothing is left, and only a station fills it */
    @GameTest(template = "arena") public static void oxygenRunsOut(GameTestHelper h) {
        ServerPlayer p = player(h); BlockPos a = new BlockPos(2, 2, 2); for (BlockPos q : BlockPos.betweenClosed(a.offset(-1, -1, -1), a.offset(1, 3, 1))) h.setBlock(q, Blocks.GLASS); for (int y = 0; y < 3; y++) h.setBlock(a.above(y), Blocks.WATER); int last = 0;
        for (Tier t : Tier.values()) { ItemStack c = new ItemStack(Reg8.piece(t, 1)); check(h, Goliath.oxygen(c) > last && Goliath.breath(c) == 1, t + " tank " + Goliath.oxygen(c)); last = Goliath.oxygen(c); }
        dress(p, Tier.SEALED, 1_000_000); ItemStack c = Goliath.core(p); var bag = p.getInventory(); 
        h.runAfterDelay(5, () -> {
            p.doTick(); p.doTick(); check(h, Goliath.airless(p) && p.isUnderWater(), "there is air under water"); int was = Goliath.used(c); run(p, 200); eq(h, was + 200, Goliath.used(c), "ten seconds under water"); check(h, Goliath.air(p) && Suits.airtight(p), "no air from a full tank");
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WATER_BREATHING, 200)); run(p, 40); eq(h, was + 200, Goliath.used(c), "uses the tank with Water Breathing"); p.removeAllEffects();
            dress(p, Tier.SEALED, 1_000_000); ItemStack d = Goliath.core(p); d.set(Reg8.BREATHED.get(), Tier.SEALED.tank); run(p, 20); check(h, Goliath.on(p) && !Goliath.air(p) && !Suits.airtight(p) && Suits.sealed(p), "an empty tank gives air, or takes the rest of the suit with it");
            p.setAirSupply(50); run(p, 5); eq(h, 50, p.getAirSupply(), "air out of an empty tank"); java.util.function.BooleanSupplier spared = () -> net.neoforged.neoforge.common.CommonHooks.onEntityIncomingDamage(p, new net.neoforged.neoforge.common.damagesource.DamageContainer(p.damageSources().drown(), 2)); check(h, !spared.getAsBoolean(), "nobody drowns"); d.set(Reg8.BREATHED.get(), 100); check(h, spared.getAsBoolean(), "drowns with oxygen left"); run(p, 1); eq(h, p.getMaxAirSupply(), p.getAirSupply(), "breath with oxygen left");
            for (int y = 0; y < 3; y++) h.setBlock(a.above(y), Blocks.AIR); p.doTick(); p.doTick(); check(h, !Goliath.airless(p), "no air on land"); d.set(Reg8.BREATHED.get(), 5000); run(p, 400); eq(h, 5000, Goliath.used(d), "good air fills or empties the tank");
            for (int y = 0; y < 3; y++) h.setBlock(a.above(y), Blocks.WATER); p.doTick(); p.doTick(); dress(p, Tier.EMBER, 1000); run(p, 1); double slow = p.getAttributeValue(NeoForgeMod.SWIM_SPEED); dress(p, Tier.DIVE, 1000); run(p, 1); check(h, p.getAttributeValue(NeoForgeMod.SWIM_SPEED) > slow * 2, "the Dive tier swims at " + p.getAttributeValue(NeoForgeMod.SWIM_SPEED) + ", Ember at " + slow);
            // only the black hole never runs out
            dress(p, Tier.HOLE, 0); run(p, 100); check(h, Goliath.airless(p) && Goliath.used(Goliath.core(p)) == 0 && Goliath.air(p), "the last tier runs out"); h.succeed();
        });
    }
    /** the station: no power, nothing; then a minute of oxygen a second for its price, up to full and no further, near only; and a core in the hand */
    @GameTest(template = "arena", timeoutTicks = 260) public static void oxygenStation(GameTestHelper h) {
        BlockPos at = new BlockPos(8, 2, 8); h.setBlock(at, Reg8.OXYGEN.get()); OxygenBE b = (OxygenBE) h.getBlockEntity(at); BlockPos a = h.absolutePos(at); ServerPlayer p = player(h); int[] n = {0};
        var side = h.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, a, null); check(h, side != null && side.receiveEnergy(1000, true) == 1000, "takes no power"); for (Tier t : Tier.values()) eq(h, new int[]{10, 12, 15, 20, 30, 0}[t.ordinal()] * 1200, Goliath.tank(new ItemStack(Reg8.piece(t, 1))), t + " tank"); eq(h, 0, Goliath.tank(new ItemStack(Reg8.piece(Tier.SEALED, 0))), "a tank in the helmet");
        for (Tier t : Tier.values()) { if (t == Tier.HOLE) continue; ItemStack c = new ItemStack(Reg8.piece(t, 1)); c.set(Reg8.BREATHED.get(), 3000); b.cell.set(100_000); b.click(p, c); eq(h, 0, Goliath.used(c), t + " by hand"); eq(h, 100_000 - 12_500, b.cell.getEnergyStored(), t + " power"); }
        dress(p, Tier.SEALED, 1000); p.moveTo(a.getX() + 2.5, a.getY(), a.getZ() + .5); ItemStack c = Goliath.core(p); c.set(Reg8.BREATHED.get(), 6000); b.cell.set(0);
        h.onEachTick(() -> p.moveTo(p.getX(), p.getY(), p.getZ()));
        h.runAfterDelay(25, () -> { eq(h, 6000, Goliath.used(c), "oxygen without power"); check(h, !h.getBlockState(at).getValue(com.daworld.ironstar.block.HeatBlock.LIT), "shines without power"); b.cell.set(200_000); });
        h.runAfterDelay(65, () -> { int left = Goliath.used(c); check(h, left >= 3000 && left <= 4200, "after two seconds " + left); eq(h, 200_000 - (6000 - left) * 5000 / 1200, b.cell.getEnergyStored(), "power for it"); check(h, h.getBlockState(at).getValue(com.daworld.ironstar.block.HeatBlock.LIT), "dark with power"); p.moveTo(a.getX() + 7.5, a.getY(), a.getZ() + .5); });
        h.runAfterDelay(68, () -> n[0] = Goliath.used(c)); h.runAfterDelay(90, () -> { eq(h, n[0], Goliath.used(c), "fills from too far away"); check(h, n[0] > 0, "full too early"); p.moveTo(a.getX() + 2.5, a.getY(), a.getZ() + .5); });
        h.runAfterDelay(190, () -> { eq(h, 0, Goliath.used(c), "not full"); eq(h, 200_000 - 25_000, b.cell.getEnergyStored(), "power for all of it"); h.succeed(); });
    }
    /** a dark hall: the lamp lights the wall it looks at, nothing behind, follows the look, and leaves nothing when it goes out; the same in water */
    @GameTest(template = "arena", timeoutTicks = 200) public static void headlampPoints(GameTestHelper h) {
        ServerPlayer p = player(h); var l = h.getLevel(); BlockPos c = new BlockPos(8, 2, 8); for (Vec3 w : Headlamp.rays(new Vec3(0, 0, 1))) check(h, Math.abs(w.length() - 1) < .001 && w.z > Math.cos(Math.PI / 4), "a ray outside of the 90 degrees: " + w);
        var hall = BlockPos.betweenClosed(c.offset(-6, -1, -6), c.offset(6, 5, 6)); for (BlockPos q : hall) { BlockPos d = q.subtract(c); h.setBlock(q, Math.abs(d.getX()) == 6 || Math.abs(d.getZ()) == 6 || d.getY() == -1 || d.getY() == 5 ? Blocks.STONE : Blocks.AIR); }
        BlockPos a = h.absolutePos(c); java.util.function.IntSupplier lights = () -> { int n = 0; for (BlockPos q : BlockPos.betweenClosed(a.offset(-6, -1, -6), a.offset(6, 5, 6))) if (l.getBlockState(q).getBlock() instanceof com.daworld.ironstar.block.BeamBlock) n++; return n; };
        java.util.function.IntPredicate side = z -> { boolean any = false; for (BlockPos q : BlockPos.betweenClosed(a.offset(-5, 0, z < 0 ? -5 : 1), a.offset(5, 4, z < 0 ? -1 : 5))) any |= l.getBlockState(q).getBlock() instanceof com.daworld.ironstar.block.BeamBlock; return any; };
        dress(p, Tier.SEALED, 100_000); p.moveTo(a.getX() + .5, a.getY(), a.getZ() + .5, 0, 0); int before = Goliath.charge(Goliath.core(p)); Runnable shine = () -> run(p, 2);
        h.onEachTick(() -> { p.moveTo(a.getX() + .5, a.getY(), a.getZ() + .5, p.getYRot(), 0); shine.run(); });
        h.runAfterDelay(30, () -> { int n = lights.getAsInt(); check(h, side.test(1) && !side.test(-1), "shines the wrong way"); check(h, n >= 3 && n <= 14, n + " lights"); check(h, l.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, a.offset(0, 1, 5)) >= 12, "the wall is dark: " + l.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, a.offset(0, 1, 5))); p.setYRot(180); });
        h.runAfterDelay(70, () -> { check(h, side.test(-1) && !side.test(1), "doesn't follow the look"); eq(h, before, Goliath.charge(Goliath.core(p)), "the lamp costs power"); Goliath.flip(p, Switch.LAMP.ordinal()); });
        h.runAfterDelay(110, () -> { eq(h, 0, lights.getAsInt(), "lights left"); for (BlockPos q : BlockPos.betweenClosed(c.offset(-5, 0, -5), c.offset(5, 4, 5))) h.setBlock(q, Blocks.WATER); Goliath.flip(p, Switch.LAMP.ordinal()); });
        h.runAfterDelay(140, () -> { check(h, side.test(-1), "no light in water"); Goliath.flip(p, Switch.LAMP.ordinal()); });
        h.runAfterDelay(180, () -> { eq(h, 0, lights.getAsInt(), "lights left in the water"); for (BlockPos q : BlockPos.betweenClosed(c.offset(-5, 0, -5), c.offset(5, 4, 5))) { check(h, h.getBlockState(q).is(Blocks.WATER) && h.getBlockState(q).getFluidState().isSource(), "a hole in the water"); h.setBlock(q, Blocks.AIR); } h.succeed(); });
    }
    /** every step at the bench, with what the recipe asks for and nothing else; the old piece's power, enchantment and name go on */
    @GameTest(template = "arena") public static void suitIsMadeAgain(GameTestHelper h) {
        ServerPlayer p = player(h); BlockPos at = h.absolutePos(new BlockPos(2, 2, 3)); h.getLevel().setBlockAndUpdate(at, Reg.BENCH.get().defaultBlockState()); BenchMenu b = new BenchMenu(1, p.getInventory(), at); var prot = h.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.PROTECTION);
        String[] part = {"helm", "core", "legs", "boots"}; boolean forge = net.neoforged.fml.ModList.get().isLoaded("starwrought");
        for (int k = 0; k < 4; k++) {
            ItemStack old = ItemStack.EMPTY;
            for (Tier t : Tier.values()) {
                var id = IronStar.rl((t == Tier.HOLE ? "forging/" : "bench/") + t.id + "_" + part[k] + (t == Tier.HOLE ? "_alone" : "")); var r = h.getLevel().getRecipeManager().byKey(id).orElse(null); if (t == Tier.HOLE && forge) { check(h, r == null && h.getLevel().getRecipeManager().byKey(IronStar.rl("forging/" + t.id + "_" + part[k])).isPresent(), "the Star Forge can't make " + part[k]); continue; } check(h, r != null, "no recipe " + id);
                p.getInventory().clearContent(); boolean used = old.isEmpty(); for (var i : ((Making) r.value()).in()) { ItemStack s = i.getItems()[0].copyWithCount(1); if (s.getItem() instanceof Goliath) { check(h, s.is(old.getItem()), id + " wants " + s); s = old; used = true; } int n = i.count(); if (s == old) p.getInventory().add(old); else for (; n > 0; n -= s.getMaxStackSize()) p.getInventory().add(s.copyWithCount(Math.min(n, s.getMaxStackSize()))); }
                check(h, used, id + " does not use the piece before it"); b.craft(p, id, 1); ItemStack made = ItemStack.EMPTY; for (int n = 0; n < p.getInventory().getContainerSize(); n++) if (p.getInventory().getItem(n).is(Reg8.piece(t, k))) made = p.getInventory().getItem(n).copy(); check(h, !made.isEmpty(), id + " makes nothing");
                if (t == Tier.SEALED) { made.enchant(prot, 4); made.set(DataComponents.CUSTOM_NAME, Component.literal("Old Friend")); if (k == 1) Goliath.fill(made, 12_345); } else { eq(h, 4, made.getEnchantmentLevel(prot), id + " enchantment"); eq(h, "Old Friend", made.getHoverName().getString(), id + " name"); eq(h, k == 1 && t != Tier.HOLE ? 12_345 : 0, Goliath.charge(made), id + " power"); }
                check(h, made.is(Reg8.GOLIATH), "not in the tag"); old = made;
            }
        }
        h.succeed();
    }
}
