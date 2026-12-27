package com.daworld.ironstar.item;

import com.daworld.ironstar.Reg8;
import com.daworld.ironstar.block.BeamBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

import java.util.*;

/**
 * The headlamp of the Goliath Suit: a beam 90 degrees wide that goes where its wearer looks. Rays go out in rings, and where they land there is
 * light as bright as the game has it. It is real light, so everyone sees it, shaders know it, and no monster appears in it.
 */
public final class Headlamp {
    public static final int REACH = 40, EVERY = 2; private static final int NEAR = 4, LINGER = 8, DARK = 11;
    /** angle from the middle of the view, rays at that angle */
    private static final double[][] RINGS = {{0, 1}, {9, 4}, {24, 8}, {42, 10}};
    private record Beam(ResourceKey<Level> where, Map<BlockPos, Long> lights) { }
    private static final Map<UUID, Beam> BEAMS = new HashMap<>();
    /** does someone's lamp still shine on this place? */
    public static boolean points(ServerLevel l, BlockPos p) { long now = l.getGameTime(); for (Beam b : BEAMS.values()) { Long t = b.where == l.dimension() ? b.lights.get(p) : null; if (t != null && t > now) return true; } return false; }
    public static List<Vec3> rays(Vec3 look) {
        Vec3 side = Math.abs(look.y) > .99 ? new Vec3(1, 0, 0) : look.cross(new Vec3(0, 1, 0)).normalize(), up = side.cross(look).normalize(); List<Vec3> all = new ArrayList<>();
        for (double[] r : RINGS) for (int k = 0; k < r[1]; k++) { double a = Math.toRadians(r[0]), b = (k + .5) * 2 * Math.PI / r[1]; all.add(look.scale(Math.cos(a)).add(side.scale(Math.sin(a) * Math.cos(b))).add(up.scale(Math.sin(a) * Math.sin(b)))); }
        return all;
    }
    static void tick(ServerPlayer p) {
        if (p.tickCount % EVERY != 0) return; if (!p.isAlive() || p.isSpectator() || !Goliath.lamp(p)) { BEAMS.remove(p.getUUID()); return; }
        ServerLevel l = p.serverLevel(); long now = l.getGameTime(), until = now + LINGER; Beam b = BEAMS.get(p.getUUID()); if (b == null || b.where != l.dimension()) BEAMS.put(p.getUUID(), b = new Beam(l.dimension(), new HashMap<>()));
        b.lights.values().removeIf(t -> t < now - BeamBlock.STAY); int day = l.getSkyDarken(); Vec3 eye = p.getEyePosition(); Set<BlockPos> kept = new HashSet<>();
        for (Vec3 way : rays(p.getLookAngle())) {
            var hit = l.clip(new ClipContext(eye, eye.add(way.scale(REACH)), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)); if (hit.getType() == HitResult.Type.MISS) continue;
            BlockPos at = hit.getBlockPos().relative(hit.getDirection()); if (!l.isLoaded(at) || l.getBrightness(LightLayer.SKY, at) - day > DARK) continue;
            // a light that already shines close by does as well: fewer changes, and nothing flickers while the wearer looks around
            BlockPos near = null; for (BlockPos q : b.lights.keySet()) if (q.distManhattan(at) <= NEAR && (near == null || q.distManhattan(at) < near.distManhattan(at)) && l.getBlockState(q).getBlock() instanceof BeamBlock) near = q;
            if (near != null) { kept.add(near); continue; }
            BlockState s = l.getBlockState(at); if (l.getBrightness(LightLayer.BLOCK, at) > DARK) continue; BeamBlock glow = s.isAir() ? Reg8.BEAM.get() : s.is(Blocks.WATER) && s.getFluidState().isSource() ? Reg8.WET_BEAM.get() : null; if (glow == null) continue;
            b.lights.put(at, until); kept.add(at); l.setBlock(at, glow.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE); l.scheduleTick(at, glow, BeamBlock.STAY);
        }
        for (BlockPos q : kept) b.lights.put(q, until);
        // Umbrite shows itself in the beam: a few looks at random places in it every time find all there is
        if (com.daworld.ironstar.world.Deep.here(l)) { var r = l.random; Vec3 look = p.getLookAngle(); for (int k = 0; k < 14; k++) { Vec3 way = look.add(r.nextGaussian() * .4, r.nextGaussian() * .4, r.nextGaussian() * .4).normalize(); if (way.dot(look) < .69) continue; var hit = l.clip(new ClipContext(eye, eye.add(way.scale(REACH)), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)); if (hit.getType() != HitResult.Type.MISS && l.isLoaded(hit.getBlockPos())) com.daworld.ironstar.block.DeepBlocks.Umbrite.shine(l, hit.getBlockPos()); } }
    }
    static void forget(UUID who) { BEAMS.remove(who); }
    private Headlamp() { }
}
