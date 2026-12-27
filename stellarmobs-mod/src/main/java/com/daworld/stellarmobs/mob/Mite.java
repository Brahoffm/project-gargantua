package com.daworld.stellarmobs.mob;

import com.daworld.ironstar.item.Goliath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** The Leech Mite: small, and never alone. Its bite is weak, but it sucks power out of a Goliath Suit. Kill it, and the power comes back. */
public class Mite extends Monster {
    public static final int SUCKS = 40_000; private int stolen; private static final EntityDataAccessor<Boolean> FULL = SynchedEntityData.defineId(Mite.class, EntityDataSerializers.BOOLEAN);
    public Mite(EntityType<? extends Mite> t, Level l) { super(t, l); xpReward = 4; }
    public static AttributeSupplier.Builder stats() { return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.MOVEMENT_SPEED, .3).add(Attributes.FOLLOW_RANGE, 28).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.SAFE_FALL_DISTANCE, 16); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(FULL, false); }
    @Override protected void registerGoals() {
        goalSelector.addGoal(2, new LeapAtTargetGoal(this, .35f)); goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.1, true)); goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, .7)); goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers()); targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }
    public boolean full() { return entityData.get(FULL); }
    public int stolen() { return stolen; }
    private void holds(int n) { stolen = n; entityData.set(FULL, n > 0); }
    @Override public boolean doHurtTarget(Entity e) { boolean b = super.doHurtTarget(e); if (b && e instanceof Player p) suck(p); return b; }
    public void suck(Player p) {
        int n = Goliath.sapped(p, SUCKS); if (n <= 0) return; holds(stolen + n); playSound(SoundEvents.RESPAWN_ANCHOR_CHARGE, .5f, 1.8f);
        if (level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY(.5), p.getZ(), 10, .3, .5, .3, .1);
    }
    @Override public void die(DamageSource s) {
        super.die(s); if (stolen > 0 && s.getEntity() instanceof Player p && Goliath.whole(p) != null) { Goliath.fill(Goliath.core(p), stolen); level().playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, getSoundSource(), .5f, 1.6f); holds(0); }
    }
    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); t.putInt("stolen", stolen); }
    @Override public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); holds(t.getInt("stolen")); }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENDERMITE_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.ENDERMITE_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENDERMITE_DEATH; }
    @Override protected void playStepSound(BlockPos p, BlockState s) { playSound(SoundEvents.ENDERMITE_STEP, .15f, .8f); }
}
