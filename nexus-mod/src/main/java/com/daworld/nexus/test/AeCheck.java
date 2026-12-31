package com.daworld.nexus.test;

import appeng.api.AECapabilities;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import com.daworld.nexus.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;

import java.util.UUID;

/** What Applied Energistics sees of a Nexus. */
final class AeCheck {
    static void run(GameTestHelper h) {
        ServerLevel l = h.getLevel(); Hub x = NexusTests.nexus(l, NexusTests.spot(h), 3, UUID.randomUUID()); BlockPos cell = Towers.turn(Towers.of(3, 0).cells().get(7), x.facing, x.centre(3)); var s = l.getCapability(AECapabilities.ME_STORAGE, cell, Direction.UP); NexusTests.check(s != null, "AE2 sees nothing"); var who = IActionSource.empty(); AEItemKey stone = AEItemKey.of(Items.STONE), sword = AEItemKey.of(NexusTests.worn(4)); AEFluidKey water = AEFluidKey.of(Fluids.WATER);
        NexusTests.eq(1_000_000_000L, s.insert(stone, 5_000_000_000L, Actionable.SIMULATE, who), "room"); NexusTests.eq(0L, x.vault.pieces, "only a try"); NexusTests.eq(900_000_000L, s.insert(stone, 900_000_000L, Actionable.MODULATE, who), "in"); NexusTests.eq(1L, s.insert(sword, 1, Actionable.MODULATE, who), "sword"); NexusTests.eq(5000L, s.insert(water, 5000, Actionable.MODULATE, who), "water"); KeyCounter c = new KeyCounter(); s.getAvailableStacks(c); NexusTests.eq(900_000_000L, c.get(stone), "sees stone"); NexusTests.eq(1L, c.get(sword), "sees the sword"); NexusTests.eq(5000L, c.get(water), "sees water"); NexusTests.eq(64L, s.extract(stone, 64, Actionable.MODULATE, who), "out"); NexusTests.eq(1L, s.extract(sword, 5, Actionable.MODULATE, who), "sword out"); NexusTests.eq(900_000_000L - 64, x.vault.count(Key.of(Items.STONE)), "left"); x.energy = 0; NexusTests.eq(0L, s.extract(stone, 1, Actionable.MODULATE, who), "without power"); Nexus.LOG.info("AE2 check done");
    }
    /** a real network: cable, Storage Bus against the tower, power. 20,000 kinds as a terminal would see them, each tick */
    static void network(GameTestHelper h) {
        ServerLevel l = h.getLevel(); Hub x = NexusTests.nexus(l, NexusTests.spot(h), 3, UUID.randomUUID()); NexusTests.fill(x);
        BlockPos q = null; Direction to = null; for (var c : Towers.of(3, 0).cells()) for (Direction d : Direction.Plane.HORIZONTAL) { BlockPos p = Towers.turn(c, x.facing, x.centre(3)), a = p.relative(d); if (q == null && l.isEmptyBlock(a) && l.isEmptyBlock(a.relative(d))) { q = a; to = d.getOpposite(); } }
        BlockPos at = q; Direction side = to; l.setBlockAndUpdate(at.relative(side.getOpposite()), net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("ae2:creative_energy_cell")).defaultBlockState());
        NexusTests.check(appeng.api.parts.PartHelper.setPart(l, at, null, null, appeng.core.definitions.AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT)) != null, "no cable"); var bus = appeng.api.parts.PartHelper.setPart(l, at, side, null, appeng.core.definitions.AEParts.STORAGE_BUS.asItem()); NexusTests.check(bus != null, "no bus");
        h.runAfterDelay(60, () -> { x.energy = x.maxEnergy();
            var node = bus.getGridNode(); NexusTests.check(node != null && node.isActive(), "the bus has no power or channel"); var net = node.getGrid().getStorageService().getInventory(); KeyCounter c = new KeyCounter(); net.getAvailableStacks(c); NexusTests.eq(20_000, c.size(), "kinds the network sees");
            var drive = l.getCapability(AECapabilities.ME_STORAGE, at.relative(side), side.getOpposite()); for (int i = 0; i < 300; i++) net.getAvailableStacks(new KeyCounter());
            NexusTests.time("AE2: all 20,000 kinds, as an open terminal asks each tick", 100, () -> net.getAvailableStacks(new KeyCounter())); NexusTests.time("AE2: our part of it", 100, () -> drive.getAvailableStacks(new KeyCounter())); NexusTests.time("AE2: only copying its own list of them", 100, () -> new KeyCounter().addAll(c)); AEItemKey dirt = AEItemKey.of(Items.STONE); NexusTests.eq(0L, net.insert(dirt, 0, Actionable.MODULATE, IActionSource.empty()), "nothing");
            x.vault.extract(x.vault.items.getFirst().key, Long.MAX_VALUE, false); NexusTests.eq(1000L, net.insert(dirt, 1000, Actionable.MODULATE, IActionSource.empty()), "through the network"); NexusTests.eq(1000L, x.vault.count(Key.of(Items.STONE)), "arrived"); NexusTests.eq(400L, net.extract(dirt, 400, Actionable.MODULATE, IActionSource.empty()), "back out"); Nexus.LOG.info("AE2 network check done"); h.succeed();
        });
    }
}
