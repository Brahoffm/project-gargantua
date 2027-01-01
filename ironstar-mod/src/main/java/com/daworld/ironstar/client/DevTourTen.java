package com.daworld.ironstar.client;

import com.daworld.ironstar.*;
import com.daworld.ironstar.block.RuinBlocks.*;
import com.daworld.ironstar.item.Goliath;
import com.daworld.ironstar.world.*;
import net.minecraft.client.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import static com.daworld.ironstar.client.DevTour.*;

/** Development only, mode tour10: every ruin from outside and inside, the gauge, the cracks, and the world upside down. */
final class DevTourTen {
    private static final Map<String, BoundingBox> AT = new HashMap<>(); private static final Map<String, BlockPos> DOOR = new HashMap<>();
    private static void find(ServerPlayer p, ResourceKey<Level> w, String n, int from) {
        ServerLevel l = p.server.getLevel(w); var r = l.registryAccess().registryOrThrow(Registries.STRUCTURE); var h = r.getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, IronStar.rl(n))); long t = System.nanoTime();
        var f = l.getChunkSource().getGenerator().findNearestMapStructure(l, HolderSet.direct(h), new BlockPos(from, 64, from), 60, false); if (f == null) { log("NO {}", n); return; }
        var s = l.structureManager().getStartForStructure(SectionPos.of(f.getFirst()), h.value(), l.getChunk(f.getFirst())); AT.put(n, s.getBoundingBox()); log("RUIN {} at {} in {} ms", n, s.getBoundingBox(), (System.nanoTime() - t) / 1_000_000);
    }
    /** the camera at eye, looking at to */
    private static void look(ServerPlayer p, ResourceKey<Level> w, Vec3 eye, Vec3 to) { Vec3 d = to.subtract(eye); float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z)), pitch = (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())); p.teleportTo(p.server.getLevel(w), eye.x, eye.y - p.getEyeHeight(), eye.z, yaw, pitch); }
    private static void out(String n, ResourceKey<Level> w, double far, double up, int from) {
        at(5, () -> server(p -> { p.setGameMode(GameType.SPECTATOR); p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 99999, 0, true, false)); find(p, w, n, from); var b = AT.get(n); if (b == null) return; Vec3 c = Vec3.atCenterOf(b.getCenter()); double r = Math.max(b.getXSpan(), b.getYSpan()) * far; look(p, w, c.add(r * .7, r * up, r * .7), c); }));
        at(130, () -> shot("r_" + n)); at(5, () -> server(p -> { var b = AT.get(n); if (b != null) { Vec3 c = Vec3.atCenterOf(b.getCenter()); double r = Math.max(b.getXSpan(), b.getYSpan()) * far; look(p, w, c.add(-r * .6, r * up * .5, -r * .8), c); } })); at(50, () -> shot("r_" + n + "_2"));
    }
    private static void in(String n, ResourceKey<Level> w, String tag, double x, double y, double z, double tx, double ty, double tz) { at(5, () -> server(p -> { var b = AT.get(n); if (b == null) return; Vec3 c = new Vec3(b.getCenter().getX() + .5, b.minY(), b.getCenter().getZ() + .5); look(p, w, c.add(x, y, z), c.add(tx, ty, tz)); })); at(50, () -> shot("r_" + n + "_" + tag)); }
    private static void dress(ServerPlayer p, Goliath.Tier t) { for (int k = 0; k < 4; k++) p.setItemSlot(Reg8.TYPES[k].getSlot(), new ItemStack(Reg8.piece(t, k))); Goliath.fill(Goliath.core(p), 50_000_000); }
    /** the Hollow: the first door */
    private static void gate() {
        at(5, () -> server(p -> { p.setGameMode(GameType.CREATIVE); ServerLevel l = p.server.getLevel(Weight.HOLLOW); p.server.getCommands().performPrefixedCommand(p.server.createCommandSourceStack().withSuppressedOutput().withPermission(4), "function dwrift:build_arena"); p.teleportTo(l, .5, 65, -34.5, 0, 0); })); at(160, () -> server(p -> { BlockPos g = Hollow.gate(p.serverLevel()); log("GATE {}", g); if (g != null) look(p, Weight.HOLLOW, Vec3.atCenterOf(g).add(-4.5, 1.8, 4), Vec3.atCenterOf(g)); })); at(50, () -> shot("r_gate"));
    }
    static void plan(Minecraft mc) {
        at(20, () -> { mc.getWindow().setWindowed(1600, 900); mc.options.guiScale().set(3); mc.options.fov().set(70); mc.options.renderDistance().set(10); mc.options.hideGui = true; mc.resizeDisplay(); });
        boolean all = "tour10".equals(System.getProperty("ironstar.showcaseMode")); if (!all) { gate(); at(20, () -> { log("TOUR DONE"); mc.stop(); }); return; }
        out("broken_ring", Belt.KEY, 1, .55, 0); in("broken_ring", Belt.KEY, "hub", 3, 15, 3, -2, 15, -2); in("broken_ring", Belt.KEY, "hall", 0, 15, 17, -12, 14.5, 13);
        out("first_eater", Belt.KEY, 1, .5, 0); in("first_eater", Belt.KEY, "in", -12, 17, 2, 6, 15, 0); out("last_street", Belt.KEY, 1, .5, 0); in("last_street", Belt.KEY, "street", -13, 14.5, 1, 10, 13, 0);
        out("crushed_camp", Deep.KEY, .42, .5, 0); in("crushed_camp", Deep.KEY, "desk", 6.5, 7.6, -5.5, 8, 6.4, -9); out("long_stair", Deep.KEY, .1, .4, 0); at(5, () -> server(p -> { var b = AT.get("long_stair"); if (b == null) return; Vec3 c = new Vec3(b.getCenter().getX() + .5, b.maxY(), b.getCenter().getZ() + .5); look(p, Deep.KEY, c.add(-4.5, -3, 4), c.add(1, -9, -2)); })); at(60, () -> shot("r_long_stair_head")); at(5, () -> server(p -> { var b = AT.get("long_stair"); if (b == null) return; Vec3 c = new Vec3(b.getCenter().getX() + .5, b.minY(), b.getCenter().getZ() + .5); look(p, Deep.KEY, c.add(14, 22, 14), c.add(0, 17, 0)); })); at(60, () -> shot("r_long_stair_foot"));
        out("bell_house", Deep.KEY, 1, .3, 0); in("bell_house", Deep.KEY, "in", 6, 11, 5, -2, 14, -2);
        gate();
        out("mirrored_court", Weight.HOLLOW, 1, .15, 200); in("mirrored_court", Weight.HOLLOW, "low", 8, 12, 8, 0, 14, 0); out("archive", Weight.HOLLOW, 1, .5, 200); in("archive", Weight.HOLLOW, "hall", 4, 12, 4, -3, 8, -3); in("archive", Weight.HOLLOW, "shelf", 0, 11, 15, 0, 11, 23);
        // upside down, on the ceiling of the upper court
        at(5, () -> server(p -> { p.setGameMode(GameType.SURVIVAL); dress(p, Goliath.Tier.DIVE); p.getAbilities().flying = false; p.onUpdateAbilities(); var b = AT.get("mirrored_court"); BlockPos c = b.getCenter(); look(p, Weight.HOLLOW, new Vec3(c.getX() + 3.5, b.minY() + 9 + 27, c.getZ() + 5.5), new Vec3(c.getX() - 2, b.minY() + 9 + 31, c.getZ() - 2)); mc.options.hideGui = false; }));
        at(80, () -> { shot("r_turned"); log("TURNED {} at {} speed {}", Weight.turned(mc.player), mc.player.position(), mc.player.getDeltaMovement()); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); }); at(20, () -> { shot("r_turned_third"); mc.options.setCameraType(CameraType.FIRST_PERSON); });
        // the gauge: fine, and then too deep
        at(5, () -> server(p -> { dress(p, Goliath.Tier.BELT); var b = AT.get("crushed_camp"); BlockPos c = b.getCenter(); look(p, Deep.KEY, new Vec3(c.getX() + 8.5, b.minY() + 7.6, c.getZ() + 1.5), new Vec3(c.getX() - 3, b.minY() + 9, c.getZ())); })); at(80, () -> shot("r_gauge"));
        at(5, () -> server(p -> { p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 9999, 4, true, false)); var b = AT.get("bell_house"); BlockPos c = b.getCenter(); look(p, Deep.KEY, new Vec3(c.getX() + 8.5, b.minY() + 9.7, c.getZ() + .5), new Vec3(c.getX(), b.minY() + 14, c.getZ())); })); at(130, () -> shot("r_cracks_1")); at(90, () -> shot("r_cracks_2")); at(110, () -> shot("r_cracks_3"));
        // the blocks beside each other
        at(5, () -> server(p -> { p.setGameMode(GameType.CREATIVE); ServerLevel l = p.server.overworld(); BlockPos q = new BlockPos(0, 200, 0); for (BlockPos f : BlockPos.betweenClosed(q.offset(-6, -1, -3), q.offset(6, -1, 5))) l.setBlock(f, Blocks.SMOOTH_STONE.defaultBlockState(), 3); int x = -5; for (var d : List.of(Reg10.CORE, Reg10.ANCHOR, Reg10.PUMP, Reg10.LOOSE, Reg10.HEART, Reg10.SHELF, Reg10.SEAL, Reg10.DOOR, Reg10.CLAPPER)) l.setBlock(q.offset(x++, 0, 0), d.get().defaultBlockState(), 3); ((AnchorBE) l.getBlockEntity(q.offset(-4, 0, 0))).cell.set(200_000); p.getAbilities().flying = true; p.onUpdateAbilities(); look(p, Level.OVERWORLD, new Vec3(-.5, 203, 6), new Vec3(-.5, 200, 0)); mc.options.hideGui = true; })); at(100, () -> shot("r_blocks"));
        at(20, () -> { log("TOUR DONE"); mc.stop(); });
    }
}
