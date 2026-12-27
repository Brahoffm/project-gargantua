package com.daworld.stellarmobs.mob;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** What drifts between the slabs: it has no weight, picks a place, goes there slowly, and picks the next. */
public abstract class Drifter extends FlyingMob {
    /** how far it stays from the bottom and the top of the world, so nothing drifts out of the world */
    protected static final int EDGE = 8, TOP = 26;
    private int low() { return level().getMinBuildHeight() + EDGE; }
    private int high() { return level().getMaxBuildHeight() - TOP; }
    protected @Nullable Vec3 way; private int left;
    protected Drifter(EntityType<? extends Drifter> t, Level l) { super(t, l); setNoGravity(true); }

    /** the next place to go, or null to stay where it is */
    protected abstract @Nullable Vec3 pick();
    protected abstract double pace();
    /** degrees it can turn in a tick, and whether it only moves the way it faces */
    protected abstract float turns();
    protected boolean glides() { return false; }

    protected boolean clear(Vec3 to) {
        return to.y > low() && to.y < high() && level().isLoaded(BlockPos.containing(to)) && level().noCollision(this, getBoundingBox().move(to.subtract(position())))
                && level().clip(new ClipContext(getBoundingBox().getCenter(), to.add(0, getBbHeight() / 2, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }
    /** somewhere in the open, between near and far away, not much higher or lower */
    protected @Nullable Vec3 open(double near, double far, double height) {
        for (int k = 0; k < 12; k++) { double a = random.nextDouble() * Math.PI * 2, d = Mth.lerp(random.nextDouble(), near, far); Vec3 to = position().add(Math.cos(a) * d, (random.nextDouble() * 2 - 1) * height, Math.sin(a) * d); if (clear(to)) return to; }
        return null;
    }
    protected void rethink() { left = 0; }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        double near = glides() ? getBbWidth() * 2 : .8;
        if (--left <= 0 || way == null && left % 20 == 0 || way != null && (horizontalCollision || verticalCollision || way.distanceToSqr(position()) < near * near)) { way = pick(); left = way == null ? 40 : 60 + (int) (way.distanceTo(position()) / pace() * 1.6); }
        if (way == null) { setDeltaMovement(getDeltaMovement().scale(.9)); return; }
        Vec3 to = way.subtract(position()); double flat = to.horizontalDistance(); if (flat > .3) setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90, turns()));
        float tilt = glides() ? Mth.clamp((float) (-Mth.atan2(to.y, flat) * Mth.RAD_TO_DEG), -25, 25) : 0; setXRot(Mth.approachDegrees(getXRot(), tilt, 1)); yHeadRot = yBodyRot = getYRot();
        Vec3 want = (glides() ? calculateViewVector(getXRot(), getYRot()) : to.normalize()).scale(pace()); setDeltaMovement(getDeltaMovement().lerp(want, glides() ? .06 : .1));
    }
    @Override public void travel(Vec3 in) {
        if (isControlledByLocalInstance()) { Vec3 v = getDeltaMovement(); if (getY() < low() && v.y < .05) setDeltaMovement(v.x, .05, v.z); else if (getY() > high() && v.y > 0) setDeltaMovement(v.x, 0, v.z); move(MoverType.SELF, getDeltaMovement()); }
        calculateEntityAnimation(true);
    }
    /** they make room for new ones, but only where nobody sees them go */
    @Override public boolean removeWhenFarAway(double d) { return d > 110 * 110; }
    @Override public boolean isPushable() { return false; }
}
