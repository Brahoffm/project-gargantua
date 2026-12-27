package com.daworld.ironstar.client;

import com.daworld.ironstar.*;
import com.daworld.ironstar.block.DeepBlocks;
import com.daworld.ironstar.block.FaultBlocks.Shed;
import com.daworld.ironstar.item.Goliath;
import com.daworld.ironstar.machine.*;
import com.daworld.ironstar.world.*;
import net.minecraft.client.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.*;
import static com.daworld.ironstar.client.DevTour.*;

/** Development only, -PdwShowcase=tour9: breaks through under a Faultbreaker, takes the machine down, goes down the hatch and looks at all three layers of the Deep Fault. */
final class DevTourNine {
    private static BlockPos hatch, dock = BlockPos.ZERO, crack, lake, ore, vein; private static final BlockPos[] at = new BlockPos[4];
    private static double left() { return cx() - 146; } private static double top() { return cy() - 126; }
    private static void section(ServerPlayer p) {
        ServerLevel l = p.server.getLevel(Deep.KEY); var g = l.getChunkSource().getGenerator(); var rs = l.getChunkSource().randomState(); int w = 360; var im = new java.awt.image.BufferedImage(w * 2, 512, 1); int[] open = new int[3], all = new int[3];
        for (int cut = 0; cut < 2; cut++) for (int x = 0; x < w; x++) { var c = g.getBaseColumn(cut == 0 ? x - w / 2 : 40, cut == 0 ? 40 : x - w / 2, l, rs); for (int y = 0; y < 256; y++) { BlockState s = c.getBlock(y); int k = y < Deep.LAKE ? 0 : y < Deep.NARROWS ? 1 : 2; if (y > 8 && y < 244) { all[k]++; if (s.isAir() || s.is(Reg9.LIGHT.get())) open[k]++; } im.setRGB(cut * w + x, 255 - y, s.isAir() ? k == 0 ? 0x5A7A68 : k == 1 ? 0x9AA0A6 : 0xD0D4D8 : s.is(Reg9.LIGHT.get()) ? 0x60FF90 : 0x202830); } }
        for (int h = 0; h < 2; h++) for (int x = 0; x < w; x++) for (int z = 0; z < 250; z++) if ((x + z) % 1 == 0) { int y = h == 0 ? 175 : 105; if (x % 3 == 0 && z % 3 == 0) { var c = g.getBaseColumn(x - w / 2, z - 125, l, rs); int col = c.getBlock(y).isAir() ? 0xD0D4D8 : 0x202830; for (int q = 0; q < 9; q++) im.setRGB(Math.min(w * 2 - 1, h * w + x + q % 3), Math.min(511, 260 + z + q / 3), col); } }
        try { javax.imageio.ImageIO.write(im, "png", new java.io.File("screenshots/sb_deep_section.png")); } catch (java.io.IOException e) { log("no section: {}", e.toString()); } log("DEEP open: lake {}%, narrows {}%, halls {}%", open[0] * 100 / all[0], open[1] * 100 / all[1], open[2] * 100 / all[2]);
    }
    private static void look(ServerPlayer p) {
        ServerLevel l = p.server.getLevel(Deep.KEY); long t = System.nanoTime(); ChunkPos c = new ChunkPos(dock); Map<String, Integer> n = new TreeMap<>(); BlockPos best = null; crack = lake = ore = vein = null; int r = 4;
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) { var ch = l.getChunk(c.x + x, c.z + z); for (int y = 1; y < 250; y++) for (int i = 0; i < 256; i++) { BlockPos q = ch.getPos().getBlockAt(i & 15, y, i >> 4); BlockState s = ch.getBlockState(q); if (s.isAir()) continue; n.merge(BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath() + (y < Deep.LAKE ? ".lake" : y < Deep.NARROWS ? ".narrows" : ".halls"), 1, Integer::sum); boolean up = ch.getBlockState(q.above()).isAir(); if (!up) continue;
            if (s.is(Reg9.UMBRITE.get()) && y > 142 && ch.getBlockState(q.above(4)).isAir() && (ore == null || q.distSqr(dock) < ore.distSqr(dock))) ore = q; if (s.is(Reg9.LIGHT.get()) && y == 25 && ch.getBlockState(q.above(10)).isAir() && (lake == null || q.distSqr(dock) < lake.distSqr(dock))) lake = q; if (y > 80 && y < 125 && s.is(Reg5.block("faultrock")) && ch.getBlockState(q.above(12)).isAir() && (crack == null || q.distSqr(dock) < crack.distSqr(dock))) crack = q; } }
        log("DEEP {} chunks in {} ms, a chunk: {}", (2 * r + 1) * (2 * r + 1), (System.nanoTime() - t) / 1_000_000, n.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue() / ((2 * r + 1) * (2 * r + 1))).toList()); log("DEEP dock {} ore {} crack {} lake {}", dock, ore, crack, lake);
    }
    private static void to(ServerPlayer p, BlockPos q, double up, float pitch) { if (q == null) { log("NOWHERE to go"); return; } ServerLevel l = p.server.getLevel(Deep.KEY); float best = 0; double far = -1; var e = net.minecraft.world.phys.Vec3.atBottomCenterOf(q).add(0, up + 1.6, 0); for (int a = 0; a < 24; a++) { double w = Math.toRadians(a * 15); var h = l.clip(new ClipContext(e, e.add(-Math.sin(w) * 90, 0, Math.cos(w) * 90), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)); double d = h.getLocation().distanceTo(e); if (d > far) { far = d; best = a * 15; } } p.getAbilities().flying = true; p.onUpdateAbilities(); p.teleportTo(l, e.x, e.y - 1.6, e.z, best, pitch); log("looks {} blocks far", (int) far); }
    static void plan(Minecraft mc) {
        at(20, () -> { mc.getWindow().setWindowed(1600, 900); mc.options.guiScale().set(3); mc.options.fov().set(75); mc.options.renderDistance().set(12); mc.options.hideGui = false; mc.resizeDisplay(); server(p -> { p.setGameMode(GameType.CREATIVE); p.serverLevel().setDayTime(3000); p.serverLevel().setWeatherParameters(100_000, 0, false, false); section(p); DevTourSeven.find(p); }); });
        at(100, () -> server(p -> { p.level().setBlock(o, Reg7.CONTROLLER.get().defaultBlockState(), 3); FaultBE b = DevTourSeven.it(p); for (int s = 0; s < 4; s++) { if (!b.load(p)) log("NO START {}", s); DevTourSeven.quick(p); } b.head.setStackInSlot(0, new ItemStack(Reg7.PERFORATOR.get())); com.daworld.ironstar.test.Rigged.sunk(b); DevTourSeven.feed(b); if (b.below() == 0) com.daworld.ironstar.test.Rigged.deposit(b, 8000); log("may dig before a surge: {}", b.mayDig()); for (int k = 0; k < 3; k++) { b.burst(.01f); for (int q = 0; q < 40; q++) b.serverTick(); } log("may dig after three: {}", b.mayDig()); }));
        at(30, () -> server(DevTourSeven::open));
        at(25, () -> { shot("900_button"); mouse(left() + 118 + 136, top() + 79); }); at(10, () -> { shot("901_button_tip"); press(left() + 118 + 136, top() + 79); }); at(10, () -> { shot("902_sure"); press(left() + 118 + 136, top() + 79); }); at(15, () -> shot("903_quake_window")); at(5, () -> { mc.player.closeContainer(); mc.options.hideGui = true; server(p -> { p.setGameMode(GameType.CREATIVE); log("quaking {}", DevTourSeven.it(p).quaking()); }); stand(16, 5, -4, 40, 8); });
        at(40, () -> shot("904_quake")); at(260, () -> { shot("905_after"); server(p -> { FaultBE b = DevTourSeven.it(p); log("deep {}, still {} at stage {}", b.deep(), b.status(), b.stage()); b.fold(p); DevTourSeven.quick(p); }); });
        at(40, () -> server(p -> { for (BlockPos q : BlockPos.betweenClosed(o.offset(-24, -8, -24), o.offset(24, 6, 42))) if (p.level().getBlockState(q).is(Reg9.HATCH.get())) hatch = q.immutable(); log("hatch {} (machine {})", hatch, o); for (var i : p.serverLevel().getAllEntities()) if (i instanceof net.minecraft.world.entity.item.ItemEntity) i.discard(); if (hatch != null) view(p, hatch.getX() + 4.5, hatch.getY() + 2.5, hatch.getZ() - 3.5, 45, 28); }));
        at(50, () -> { shot("906_hatch"); server(p -> { p.level().setBlock(hatch.above(), Reg9.CAPSULE.get().defaultBlockState(), 3); var c = (DeepBlocks.CapsuleBE) p.level().getBlockEntity(hatch.above()); c.tank.fill(new FluidStack(Reg7.FAULT_FUEL.still().get(), 4000), IFluidHandler.FluidAction.EXECUTE); view(p, hatch.getX() + 3.2, hatch.getY() + 1.2, hatch.getZ() - 2.2, 45, 14); }); }); at(30, () -> shot("907_capsule"));
        at(5, () -> server(p -> { for (int k = 0; k < 4; k++) p.setItemSlot(Reg8.TYPES[k].getSlot(), new ItemStack(Reg8.piece(Goliath.Tier.FAULT, k))); Goliath.fill(Goliath.core(p), 50_000_000); log("down: {}", Deep.descend(p, (DeepBlocks.CapsuleBE) p.level().getBlockEntity(hatch.above()))); dock = p.blockPosition(); for (BlockPos q : BlockPos.betweenClosed(dock.offset(-3, -2, -3), dock.offset(3, 2, 3))) if (p.level().getBlockState(q).is(Reg9.DOCK.get())) { dock = q.immutable(); break; } o = dock; look(p); }));
        at(100, () -> { stand(-9, 4, -9, -45, 10); }); at(60, () -> { shot("910_dock"); stand(1.5, 1, 2.5, 170, -70); }); at(40, () -> { shot("911_cable"); server(p -> to(p, dock.north(6), 6, 0)); }); at(60, () -> { shot("912_halls"); server(p -> to(p, dock.south(6), 5, 14)); }); at(60, () -> { shot("913_halls_floor"); server(p -> { if (ore != null) { p.teleportTo(p.serverLevel(), ore.getX() + .5, ore.getY() + 3.2, ore.getZ() + .5, 0, 75); p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, ItemStack.EMPTY); p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 200, 0, false, false)); } }); });
        at(80, () -> { shot("914_ore_hidden"); server(p -> { p.removeAllEffects(); p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Reg8.piece(Goliath.Tier.FAULT, 0))); }); }); at(60, () -> { shot("915_ore_seen"); server(p -> to(p, crack, 1, -8)); }); at(80, () -> { shot("916_narrows"); server(p -> to(p, crack, 1, 45)); }); at(60, () -> { shot("917_narrows_down"); server(p -> log("rubble: {}", Deep.shift(p.serverLevel(), p.blockPosition()))); }); at(60, () -> { shot("918_shift"); server(p -> to(p, lake, 4, 8)); });
        at(100, () -> { shot("919_lake"); server(p -> to(p, lake, 14, 22)); }); at(60, () -> { shot("920_lake_above"); server(p -> to(p, lake, -2, 0)); }); at(60, () -> { shot("921_in_lake"); log("fps {}", mc.getFps()); server(p -> { Deep.home(p); log("home at {} in {}, hatch {}", p.blockPosition(), p.level().dimension().location(), hatch); }); }); at(60, () -> { shot("922_home"); }); at(20, () -> { log("DONE"); mc.stop(); });
    }
}
