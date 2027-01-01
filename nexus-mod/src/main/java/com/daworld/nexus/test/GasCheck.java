package com.daworld.nexus.test;

import com.daworld.nexus.*;
import com.daworld.nexus.compat.Chemicals;
import mekanism.api.Action;
import mekanism.api.MekanismAPI;
import mekanism.api.chemical.ChemicalStack;
import mekanism.common.capabilities.Capabilities;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

import java.nio.file.Files;
import java.util.*;

import static com.daworld.nexus.test.NexusTests.*;

/** Gases with Mekanism itself: through its tubes, into its tanks, over a restart. */
final class GasCheck {
    private static ResourceLocation id(String s) { return ResourceLocation.parse("mekanism:" + s); }
    private static ChemicalStack gas(String s, long n) { return new ChemicalStack(MekanismAPI.CHEMICAL_REGISTRY.getHolder(id(s)).orElseThrow(), n); }
    /** as a player puts it down: which sides are open is written on the item */
    private static void tank(ServerLevel l, BlockPos p) { l.setBlockAndUpdate(p, BuiltInRegistries.BLOCK.get(id("basic_chemical_tank")).defaultBlockState()); l.getBlockEntity(p).applyComponentsFromItemStack(new ItemStack(BuiltInRegistries.ITEM.get(id("basic_chemical_tank")))); }
    static void run(GameTestHelper h) throws Exception {
        ServerLevel l = h.getLevel(); var r = l.registryAccess(); Hub x = nexus(l, spot(h), 3, UUID.randomUUID()); BlockPos cell = Towers.turn(Towers.of(3, 0).cells().get(7), x.facing, x.centre(3)); var c = l.getCapability(Capabilities.CHEMICAL.block(), cell, Direction.UP); check(c != null, "a tube finds nothing"); Key oxygen = Gas.key(id("oxygen")), hydrogen = Gas.key(id("hydrogen")); check(!oxygen.equals(hydrogen), "two gases are one");
        check(c.insertChemical(gas("oxygen", 5000), Action.SIMULATE).isEmpty(), "try"); eq(0L, x.vault.count(oxygen), "only a try"); check(c.insertChemical(gas("oxygen", 5000), Action.EXECUTE).isEmpty(), "in"); check(c.insertChemical(gas("hydrogen", 700), Action.EXECUTE).isEmpty(), "in"); eq(5000L, x.vault.count(oxygen), "oxygen"); eq(700L, x.vault.count(hydrogen), "hydrogen");
        check(c.extractChemical(100, Action.EXECUTE).isEmpty(), "out though it's shut"); x.pipesOut = true; long out = c.extractChemical(gas("oxygen", 1000), Action.EXECUTE).getAmount(); eq(1000L, out, "out"); eq(4000L, x.vault.count(oxygen), "left");
        // no pipe for liquids may take a gas, as nothing could hold it
        var f = l.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK, cell, Direction.UP); for (int i = 0; i < f.getTanks(); i++) check(!Gas.is(f.getFluidInTank(i)), "a gas in a liquid pipe"); check(f.drain(1000, FluidAction.SIMULATE).isEmpty(), "a pipe for liquids drains gas");
        // a tank of Mekanism, as a dock speaks to it
        BlockPos p = spot(h).above(30); tank(l, p); var t = Chemicals.tank(l, p, null); check(t != null, "a dock finds no tank"); eq(1500, t.fill(Gas.stack(id("oxygen"), 1500), FluidAction.EXECUTE), "into a tank"); var got = t.drain(400, FluidAction.EXECUTE); check(Gas.is(got) && got.getAmount() == 400 && Gas.id(got).equals(id("oxygen")), "out of a tank: " + got); eq(0, t.fill(Gas.stack(id("hydrogen"), 10), FluidAction.EXECUTE), "two gases in one tank"); l.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
        var held = Chemicals.held(new ItemStack(BuiltInRegistries.ITEM.get(id("basic_chemical_tank")))); check(held != null, "no tank in the hand"); eq(900, held.fill(Gas.stack(id("hydrogen"), 900), FluidAction.EXECUTE), "tank in the hand"); check(Chemicals.held(held.getContainer()).drain(900, FluidAction.SIMULATE).getAmount() == 900, "it doesn't stay in the tank");
        // and every other gas: by a tube in and out, and into a tank. A plain tank refuses what is radioactive
        Hub g = nexus(l, spot(h).above(60), 3, UUID.randomUUID()); g.pipesOut = true; var tube = l.getCapability(Capabilities.CHEMICAL.block(), Towers.turn(Towers.of(3, 0).cells().get(7), g.facing, g.centre(3)), Direction.UP); int n = 0; List<String> refused = new ArrayList<>(); for (Key k : HallTests.wet(l)) { if (!Gas.is(k)) continue; n++; var s = new ChemicalStack(MekanismAPI.CHEMICAL_REGISTRY.getHolder(Gas.id(k)).orElseThrow(), 1234); check(tube.insertChemical(s, Action.EXECUTE).isEmpty(), "a tube can't bring " + k.name()); eq(1234L, g.vault.count(k), k.name()); eq(1234L, tube.extractChemical(s, Action.EXECUTE).getAmount(), "a tube can't fetch " + k.name()); eq(0L, g.vault.count(k), k.name() + " left");
            tank(l, p); var q = Chemicals.tank(l, p, null); if (q.fill(Gas.stack(Gas.id(k), 500), FluidAction.EXECUTE) != 500) { refused.add(Gas.id(k).toString()); check(s.isRadioactive(), "a tank refuses " + k.name()); } else eq(500, q.drain(Gas.stack(Gas.id(k), 500), FluidAction.EXECUTE).getAmount(), "out of a tank: " + k.name()); l.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState()); }
        Nexus.LOG.info("GASES: all {} through tubes and tanks; only radioactive ones refused by a plain tank: {}", n, refused);
        x.changed(); var dir = Files.createTempDirectory("nexusgas"); x.vault.save(dir, r); Disk.write(dir.resolve("last"), new net.minecraft.nbt.CompoundTag()); for (int q = 0; q < 400 && !java.nio.file.Files.exists(dir.resolve("last")); q++) Thread.sleep(20); Hub y = Hub.load(x.save(r), r); y.vault.load(dir, r); eq(4000L, y.vault.count(oxygen), "oxygen read again"); eq(700L, y.vault.count(hydrogen), "hydrogen read again");
        check(oxygen.name().toLowerCase(Locale.ROOT).startsWith("oxygen"), "its name is " + oxygen.name()); check(!oxygen.look().isEmpty(), "no picture"); Nexus.LOG.info("GASES: in, out, tanks and a restart are fine"); h.succeed();
    }
}
