package com.daworld.ironstar.test;

import com.daworld.ironstar.*;
import com.daworld.ironstar.block.RuinBlocks.*;
import com.daworld.ironstar.item.Goliath;
import com.daworld.ironstar.item.Goliath.Tier;
import com.daworld.ironstar.world.*;
import com.mojang.logging.LogUtils;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;

import java.util.*;


/** The ruins in real worlds: the headless tests know only the flat one. Runs on a dev server started with -Dironstar.ruins=true and stops it again. */
@net.neoforged.fml.common.EventBusSubscriber(modid = IronStar.MODID)
public final class RuinsCheck {
    private static final List<String> BAD = new ArrayList<>(); private static void check(boolean ok, String what) { if (!ok) BAD.add(what); }
    private static BoundingBox WRECK;
    private record Found(String name, ChunkPos at, StructureStart start) { }
    /** every place in the first cells around 0, 0 where this set could stand, and what stands there */
    private static List<Found> look(ServerLevel l, String set, int cells) {
        StructureSet s = l.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(IronStar.rl(set)); var p = (RandomSpreadStructurePlacement) s.placement(); var g = l.getChunkSource(); var all = l.registryAccess().registryOrThrow(Registries.STRUCTURE); List<Found> out = new ArrayList<>(); int tried = 0; Map<String, Integer> n = new TreeMap<>(), of = new TreeMap<>();
        for (int k = 0; k < cells; k++) { ChunkPos cell = Hollow.cell(k), c = p.getPotentialStructureChunk(g.getGeneratorState().getLevelSeed(), cell.x * p.spacing(), cell.z * p.spacing()); tried++;
            for (var e : s.structures()) { Structure r = e.structure().value(); String name = all.getKey(r).getPath(); of.merge(name, 1, Integer::sum); StructureStart st = r.generate(l.registryAccess(), g.getGenerator(), g.getGenerator().getBiomeSource(), g.randomState(), l.getStructureManager(), g.getGeneratorState().getLevelSeed(), c, 0, l, b -> r.biomes().contains(b)); if (st.isValid()) { n.merge(name, 1, Integer::sum); out.add(new Found(name, c, st)); } } }
        LogUtils.getLogger().info("RUINS {}: {} places tried, fits {}", set, tried, n); for (var e : s.structures()) { String name = all.getKey(e.structure().value()).getPath(); check(n.getOrDefault(name, 0) * 12 >= tried || n.getOrDefault(name, 0) >= 3, name + " fits at " + n.getOrDefault(name, 0) + " of " + tried); } return out;
    }
    /** sets one down for real and sees whether it is all there */
    private static void stand(ServerLevel l, Found f) {
        if (f.name.equals("wreck")) WRECK = f.start.getBoundingBox();
        var b = f.start.getBoundingBox(); for (int x = b.minX() >> 4; x <= b.maxX() >> 4; x++) for (int z = b.minZ() >> 4; z <= b.maxZ() >> 4; z++) { ChunkPos c = new ChunkPos(x, z); l.getChunk(x, z); f.start.placeInChunk(l, l.structureManager(), l.getChunkSource().getGenerator(), l.random, new BoundingBox(c.getMinBlockX(), l.getMinBuildHeight(), c.getMinBlockZ(), c.getMaxBlockX(), l.getMaxBuildHeight() - 1, c.getMaxBlockZ()), c); }
        int barrels = 0, books = 0; for (BlockPos q : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ())) { BlockEntity e = l.getBlockEntity(q); if (e instanceof BarrelBlockEntity r && r.getLootTable() != null) { barrels++; r.unpackLootTable(null); check(!r.isEmpty(), f.name + ": an empty barrel"); } if (e instanceof LecternBlockEntity t && t.hasBook()) books++; }
        LogUtils.getLogger().info("RUINS {} stands at {} {} {}: {} barrels, {} books", f.name, b.getCenter().getX(), b.getCenter().getY(), b.getCenter().getZ(), barrels, books); if (!f.name.startsWith("islet")) check(barrels > 0 && books > 0, f.name + ": " + barrels + " barrels, " + books + " books");
    }
    /** the shelves take one order only, and then the floor opens */
    private static void shelves(ServerLevel l, Found f) {
        var b = f.start.getBoundingBox(); BlockPos[] at = new BlockPos[5]; List<BlockPos> seals = new ArrayList<>(); for (BlockPos q : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ())) { var s = l.getBlockState(q); if (s.is(Reg10.SHELF.get())) at[s.getValue(Shelf.MARK)] = q.immutable(); else if (s.is(Reg10.SEAL.get())) seals.add(q.immutable()); }
        for (int k = 1; k < 5; k++) if (at[k] == null) { check(false, "no shelf " + k); return; } check(seals.size() == 9, "seals: " + seals.size()); ServerPlayer p = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(l); java.util.function.IntConsumer read = k -> l.getBlockState(at[k]).useWithoutItem(l, p, new BlockHitResult(Vec3.atCenterOf(at[k]), Direction.UP, at[k], false)); java.util.function.IntPredicate lit = k -> l.getBlockState(at[k]).getValue(com.daworld.ironstar.block.HeatBlock.LIT);
        int[] order = {1, 2, 3, 4}; for (int k = 2; k < 5; k++) { read.accept(k); check(!lit.test(k), "shelf " + k + " first"); } read.accept(1); read.accept(3); check(!lit.test(1) && !lit.test(3), "1 and then 3"); read.accept(1); read.accept(2); read.accept(4); check(!lit.test(1) && !lit.test(2) && !lit.test(4), "4 without 3"); check(seals.stream().allMatch(q -> l.getBlockState(q).is(Reg10.SEAL.get())), "open too early");
        for (int k : order) { read.accept(k); check(lit.test(k), "shelf " + k + " in its turn"); } check(seals.stream().allMatch(q -> l.getBlockState(q).isAir()), "the floor stays shut"); LogUtils.getLogger().info("RUINS the archive opens");
    }
    /** some of the cracked steps go when the rock shifts, and only those */
    private static void steps(ServerLevel l, Found f) {
        var b = f.start.getBoundingBox(); List<BlockPos> all = new ArrayList<>(); for (BlockPos q : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ())) if (l.getBlockState(q).is(Reg10.LOOSE.get())) all.add(q.immutable());
        check(all.size() > 5, "loose steps: " + all.size()); if (all.isEmpty()) return; int n = com.daworld.ironstar.block.RuinBlocks.loosen(l, all.get(all.size() / 2)); long left = all.stream().filter(q -> l.getBlockState(q).is(Reg10.LOOSE.get())).count(); check(n > 0 && left == all.size() - n, n + " fell, " + left + " of " + all.size() + " left"); LogUtils.getLogger().info("RUINS {} of {} loose steps fell", n, all.size());
    }
    private static void bell(ServerLevel l, Found f) {
        var b = f.start.getBoundingBox(); for (BlockPos q : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ())) if (l.getBlockState(q).is(Reg10.CLAPPER.get())) {
            ServerPlayer p = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(l); p.moveTo(q.getX() + 2.5, b.minY() + 9, q.getZ() + .5); check(Deep.rung(l, q, p), "nothing answers the bell"); long n = java.util.stream.StreamSupport.stream(l.getAllEntities().spliterator(), false).filter(e -> e.getType().toString().contains("undermaw")).count(); LogUtils.getLogger().info("RUINS the bell woke {}", n); check(n == 1, "woke " + n); check(!Deep.rung(l, q, p), "a second one at once"); return; } check(false, "no clapper in the bell house");
    }
    private static void hollow(ServerLevel l) {
        ServerPlayer p = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(l); check(Hollow.cell(1).x == 1, "spiral"); BlockPos at = new BlockPos(0, 65, -35); Set<BlockPos> seen = new HashSet<>();
        for (int k = 0; k < 6; k++) { BlockPos d = Hollow.next(l, at); check(d != null && seen.add(d), "door " + k + " leads nowhere or back"); if (d == null) return; l.getChunk(d); var s = l.getBlockState(d); check(s.is(Reg10.DOOR.get()), "no door at " + d + ": " + s); if (s.is(Reg10.DOOR.get())) { BlockPos f = d.relative(s.getValue(com.daworld.ironstar.block.HeatBlock.FACING)); check(l.getBlockState(f).isAir() && l.getBlockState(f.above()).isAir() && !l.getBlockState(f.below()).isAir(), "no floor before the door at " + d); } boolean on = false; for (BlockPos q : BlockPos.betweenClosed(d.offset(-30, -30, -30), d.offset(30, 40, 30))) on |= l.getBlockState(q).is(Reg10.DOOR.get()) && l.getBlockState(q).getValue(Door.ONWARD); check(on, "no way on from " + d); at = d; }
    }
    @net.neoforged.bus.api.SubscribeEvent public static void started(net.neoforged.neoforge.event.server.ServerStartedEvent e) {
        if (!Boolean.getBoolean("ironstar.ruins")) return; var s = e.getServer();
        try {
            for (var w : Map.of(Belt.KEY, "belt_ruins", Deep.KEY, "fault_ruins", Weight.HOLLOW, "hollow_ruins").entrySet()) { ServerLevel l = s.getLevel(w.getKey()); if (l == null) { BAD.add("no world " + w.getKey().location()); continue; } long t = System.currentTimeMillis(); var all = look(l, w.getValue(), w.getValue().startsWith("hollow") ? 25 : 81); Set<String> done = new HashSet<>(); for (Found f : all) if (done.add(f.name)) stand(l, f); for (Found f : all) if (f.name.equals("archive")) { shelves(l, f); break; } for (Found f : all) if (f.name.equals("long_stair")) { steps(l, f); break; } if (l.dimension() == Deep.KEY) for (Found f : all) if (f.name.equals("bell_house")) { bell(l, f); break; } LogUtils.getLogger().info("RUINS {} took {} ms", w.getValue(), System.currentTimeMillis() - t); }
            ServerLevel v = s.getLevel(Weight.HOLLOW); if (v != null) { hollow(v); look(v, "hollow_islets", 49); }
        } catch (Throwable x) { LogUtils.getLogger().error("RUINS broke", x); BAD.add(String.valueOf(x)); }
        if (WRECK != null) { ShipCheck.begin(s, BAD, WRECK); return; } BAD.add("no wreck");
        LogUtils.getLogger().info("RUINS done, {} problems: {}", BAD.size(), BAD); s.halt(false);
    }
}
