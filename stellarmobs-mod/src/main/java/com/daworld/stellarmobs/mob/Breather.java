package com.daworld.stellarmobs.mob;

import com.daworld.ironstar.item.Goliath;
import com.daworld.stellarmobs.StellarMobs;
import com.daworld.ironstar.world.Belt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** The Breather: a sleepy bell full of air. Whoever is under it can breathe, and the tank of their suit fills up, until it has given all it had. Then it needs a few minutes. */
public class Breather extends Drifter implements Belt.Air {
    /** ticks of oxygen it holds and gives in a second; a second of breathing without a suit; how far it reaches to the side, down and up */
    public static final int HOLDS = 6000, GIVES = 400, BREATH = 20; private static final double SIDE = 3, DOWN = 8, UP = 4;
    private static final EntityDataAccessor<Integer> AIR = SynchedEntityData.defineId(Breather.class, EntityDataSerializers.INT);
    public Breather(EntityType<? extends Breather> t, Level l) { super(t, l); }
    public static AttributeSupplier.Builder stats() { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 30); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(AIR, HOLDS); }
    public int air() { return entityData.get(AIR); }
    public void air(int n) { entityData.set(AIR, Math.max(0, Math.min(HOLDS, n))); }

    @Override public void onAddedToLevel() { super.onAddedToLevel(); Belt.air(level(), this); }
    @Override public void onRemovedFromLevel() { super.onRemovedFromLevel(); Belt.noAir(level(), this); }
    private boolean near(double x, double y, double z) { double a = x - getX(), b = z - getZ(); return a * a + b * b <= SIDE * SIDE && y > getY() - DOWN && y < getY() + UP; }
    @Override public boolean covers(double x, double y, double z) { return isAlive() && air() > 0 && near(x, y, z); }

    @Override protected void customServerAiStep() {
        super.customServerAiStep(); if (tickCount % 20 != 0) return; int has = air();
        for (Player p : level().players()) {
            if (has <= 0 || !p.isAlive() || p.isSpectator() || p.hasInfiniteMaterials() || !near(p.getX(), p.getEyeY(), p.getZ())) continue;
            boolean suit = Goliath.whole(p) != null; int in = suit ? Goliath.breatheIn(Goliath.core(p), Math.min(has, GIVES)) : Belt.here(level()) ? Math.min(has, BREATH) : 0; has -= in;
            if (suit && in > 0) { level().playSound(null, p.blockPosition(), SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, SoundSource.NEUTRAL, .5f, 1.3f); ((ServerLevel) level()).sendParticles(ParticleTypes.BUBBLE_POP, p.getX(), p.getY() + 2, p.getZ(), 12, .4, .6, .4, .02); StellarMobs.award((ServerPlayer) p, "breather"); }
        }
        air(has == air() ? has + 20 : has);
    }
    /** it comes to whoever is short of air, and stays above them */
    @Override protected @Nullable Vec3 pick() {
        if (air() > HOLDS / 10) for (Player p : level().players()) if (p.isAlive() && !p.isSpectator() && !p.hasInfiniteMaterials() && p.distanceToSqr(this) < 24 * 24 && short_(p)) { Vec3 to = p.position().add(0, 3.6, 0); if (to.distanceToSqr(position()) < 1.5) return null; if (clear(to)) return to; }
        int floor = floor(); Vec3 to = open(5, 18, 3); if (to != null && floor >= 0 && to.y - floor > 9) to = new Vec3(to.x, Math.max(floor + 5, getY() - 6), to.z); return to != null && clear(to) ? to : null;
    }
    private static boolean short_(Player p) { return Goliath.whole(p) == null ? p.getAirSupply() < p.getMaxAirSupply() : Goliath.used(Goliath.core(p)) > Goliath.tank(Goliath.core(p)) / 4; }
    private int floor() { BlockPos.MutableBlockPos q = blockPosition().mutable(); for (int k = 0; k < 40; k++, q.move(0, -1, 0)) if (!level().getBlockState(q).getCollisionShape(level(), q).isEmpty()) return q.getY() + 1; return -1; }
    @Override protected double pace() { return .09; }
    @Override protected float turns() { return 2; }
    @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor l, DifficultyInstance d, MobSpawnType t, @Nullable SpawnGroupData g) { if (t == MobSpawnType.NATURAL && l.noCollision(this, getBoundingBox().move(0, 4, 0))) moveTo(getX(), getY() + 4, getZ(), getYRot(), 0); return super.finalizeSpawn(l, d, t, g); }
    @Override public void aiStep() { super.aiStep(); if (level().isClientSide && air() > HOLDS / 20 && random.nextInt(3) == 0) level().addParticle(ParticleTypes.BUBBLE_POP, getRandomX(.7), getY() + random.nextDouble(), getRandomZ(.7), 0, -.03, 0); }
    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); t.putInt("air", air()); }
    @Override public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); if (t.contains("air")) air(t.getInt("air")); }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 128 * 128; }
    @Override public int getAmbientSoundInterval() { return 160; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.PUFFER_FISH_BLOW_OUT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.PUFFER_FISH_BLOW_OUT; }
}
