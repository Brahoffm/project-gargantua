package com.daworld.stellarmobs.mob;

import com.daworld.stellarmobs.StellarMobs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The Rubble Brute: a walking pile of rock. In front nearly nothing gets through; the light on its back is where it hurts. It turns slowly. */
public class Brute extends Monster {
    public static final float FRONT = .2f, BACK = 2;
    public Brute(EntityType<? extends Brute> t, Level l) {
        super(t, l); xpReward = 30;
        moveControl = new MoveControl(this) { @Override protected float rotlerp(float from, float to, float most) { return super.rotlerp(from, to, Math.min(most, 5)); } };
    }
    public static AttributeSupplier.Builder stats() { return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.ATTACK_DAMAGE, 16).add(Attributes.ATTACK_KNOCKBACK, 1.6).add(Attributes.MOVEMENT_SPEED, .22).add(Attributes.FOLLOW_RANGE, 28).add(Attributes.ARMOR, 6).add(Attributes.STEP_HEIGHT, 1.6).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.SAFE_FALL_DISTANCE, 40); }
    @Override protected void registerGoals() {
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1, true)); goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, .6)); goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12)); goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this)); targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }
    /** 1 right in front of it, -1 right behind it */
    public double side(Vec3 from) { Vec3 d = new Vec3(from.x - getX(), 0, from.z - getZ()).normalize(); double a = yBodyRot * Mth.DEG_TO_RAD; return d.x * -Math.sin(a) + d.z * Math.cos(a); }
    public float part(DamageSource s) { Vec3 from = s.getSourcePosition(); if (from == null || s.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return 1; double w = side(from); return w < -.35 ? BACK : w > .1 ? FRONT : 1; }
    @Override public boolean hurt(DamageSource s, float n) {
        float f = part(s); boolean b = super.hurt(s, n * f); if (b && level() instanceof ServerLevel l) { if (f < 1) playSound(SoundEvents.ANVIL_LAND, .5f, 1.6f); else if (f > 1) { l.sendParticles(ParticleTypes.CRIT, getX(), getY(.7), getZ(), 16, .6, .5, .6, .2); playSound(SoundEvents.AMETHYST_BLOCK_BREAK, 1.4f, .7f); } } return b;
    }
    @Override public boolean doHurtTarget(Entity e) { boolean b = super.doHurtTarget(e); if (b) { e.setDeltaMovement(e.getDeltaMovement().add(0, .35, 0)); e.hurtMarked = true; } playSound(SoundEvents.DEEPSLATE_BREAK, 1.6f, .5f); return b; }
    @Override public int getMaxHeadYRot() { return 40; }
    @Override public void die(DamageSource s) { super.die(s); if (s.getEntity() instanceof ServerPlayer p) StellarMobs.award(p, "brute"); }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.RAVAGER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.DEEPSLATE_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.IRON_GOLEM_DEATH; }
    @Override protected void playStepSound(BlockPos p, BlockState s) { playSound(SoundEvents.DEEPSLATE_STEP, .8f, .5f); }
    @Override public float getVoicePitch() { return .55f + random.nextFloat() * .1f; }
}
