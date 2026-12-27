package com.daworld.stellarmobs.mob;

import com.daworld.stellarmobs.StellarMobs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

/** The Dripfang: hangs from the ceiling like a piece of dripstone and falls on whoever walks below. The beam of a headlamp holds it where it is. On the ground it is slow. */
public class Dripfang extends Monster {
    private static final EntityDataAccessor<Boolean> HANGS = SynchedEntityData.defineId(Dripfang.class, EntityDataSerializers.BOOLEAN); public static final int DEEP = 26, FALL = 14; private boolean falling;
    public Dripfang(EntityType<? extends Dripfang> t, Level l) { super(t, l); xpReward = 8; }
    public static AttributeSupplier.Builder stats() { return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 34).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.MOVEMENT_SPEED, .17).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.ARMOR, 8).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.KNOCKBACK_RESISTANCE, .7).add(Attributes.SAFE_FALL_DISTANCE, 200); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(HANGS, false); }
    @Override protected void registerGoals() {
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1, true)); goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, .7)); goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this)); targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }
    public boolean hangs() { return entityData.get(HANGS); }
    /** where its lower end is when it hangs from the first ceiling above here, or null without one */
    public static Vec3 roof(LevelReader l, BlockPos p, int far) { for (int y = 0; y < far; y++) { BlockPos q = p.above(y); if (!l.getBlockState(q).isAir()) return y < 3 ? null : l.getBlockState(q).isFaceSturdy(l, q, Direction.DOWN) ? new Vec3(p.getX() + .5, q.getY() - 2.45, p.getZ() + .5) : null; } return null; }
    public boolean hang() { Vec3 r = roof(level(), blockPosition(), 48); if (r == null) return false; moveTo(r.x, r.y, r.z, random.nextInt(4) * 90, 0); entityData.set(HANGS, true); setNoGravity(true); setDeltaMovement(Vec3.ZERO); return true; }
    @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor l, DifficultyInstance d, MobSpawnType how, SpawnGroupData g) { g = super.finalizeSpawn(l, d, how, g); hang(); return g; }
    private boolean below(Player p) { return !p.isSpectator() && !p.getAbilities().invulnerable && p.isAlive() && p.getY() < getY() && p.getY() > getY() - DEEP && Math.hypot(p.getX() - getX(), p.getZ() - getZ()) < 1.9 && p.hasLineOfSight(this); }
    public void drop() { if (!hangs()) return; entityData.set(HANGS, false); setNoGravity(false); falling = true; setDeltaMovement(0, -.6, 0); playSound(SoundEvents.POINTED_DRIPSTONE_FALL, 1.6f, .7f); }
    /** whoever walks below brings it down, but not while a lamp shines on it */
    public void lurk() { if (!hangs()) return; if (level().getBlockState(BlockPos.containing(getX(), getY() + 2.6, getZ())).isAir()) { drop(); return; } for (Player p : level().players()) if (Stalker.shines(p, this)) return; for (Player p : level().players()) if (below(p)) { setTarget(p); drop(); return; } }
    @Override public void tick() {
        if (!level().isClientSide && isAlive() && tickCount % 4 == 0) lurk(); super.tick(); if (hangs()) setDeltaMovement(Vec3.ZERO);
        if (falling && onGround() && level() instanceof ServerLevel l) { falling = false; l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DRIPSTONE_BLOCK.defaultBlockState()), getX(), getY() + .2, getZ(), 40, .8, .2, .8, .1); playSound(SoundEvents.POINTED_DRIPSTONE_LAND, 2, .6f); for (Player p : l.getEntitiesOfClass(Player.class, getBoundingBox().inflate(1, .6, 1))) p.hurt(damageSources().mobAttack(this), FALL); }
    }
    @Override protected boolean isImmobile() { return super.isImmobile() || hangs(); }
    @Override public void knockback(double n, double x, double z) { if (!hangs()) super.knockback(n, x, z); }
    @Override public boolean isPushable() { return !hangs() && super.isPushable(); }
    @Override public boolean hurt(DamageSource s, float n) { boolean was = hangs(), b = super.hurt(s, n); if (b && was) drop(); return b; }
    @Override public boolean causeFallDamage(float f, float m, DamageSource s) { return false; }
    @Override public void die(DamageSource s) { super.die(s); if (s.getEntity() instanceof ServerPlayer p) StellarMobs.award(p, "dripfang"); }
    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); t.putBoolean("hangs", hangs()); }
    @Override public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); entityData.set(HANGS, t.getBoolean("hangs")); }
    @Override protected SoundEvent getAmbientSound() { return hangs() ? SoundEvents.POINTED_DRIPSTONE_DRIP_WATER : SoundEvents.SPIDER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.DRIPSTONE_BLOCK_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.DRIPSTONE_BLOCK_BREAK; }
}
