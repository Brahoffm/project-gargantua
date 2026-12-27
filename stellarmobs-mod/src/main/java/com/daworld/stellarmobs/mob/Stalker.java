package com.daworld.stellarmobs.mob;

import com.daworld.ironstar.item.Goliath;
import com.daworld.ironstar.item.Headlamp;
import com.daworld.stellarmobs.StellarMobs;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The Rift Stalker: tall, fast and hits hard, but it freezes while the beam of a headlamp is on it. Frozen, it is hard as rock. Never turn your back. */
public class Stalker extends Monster {
    private static final double WIDE = Math.cos(Math.toRadians(45)); private static final EntityDataAccessor<Boolean> FROZEN = SynchedEntityData.defineId(Stalker.class, EntityDataSerializers.BOOLEAN);
    /** how far its limbs were when it froze; only for the picture */
    public float held = Float.NaN, heldSwing, heldAmount;
    public Stalker(EntityType<? extends Stalker> t, Level l) { super(t, l); xpReward = 20; }
    public static AttributeSupplier.Builder stats() { return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 60).add(Attributes.ATTACK_DAMAGE, 9).add(Attributes.MOVEMENT_SPEED, .34).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.ARMOR, 6).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.KNOCKBACK_RESISTANCE, .5).add(Attributes.SAFE_FALL_DISTANCE, 12); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(FROZEN, false); }
    @Override protected void registerGoals() {
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1, true)); goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, .5)); goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 24)); goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this)); targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }
    public boolean frozen() { return entityData.get(FROZEN); }
    /** does this player's lamp shine on it? */
    public boolean lit(Player p) { return shines(p, this); }
    static boolean shines(Player p, net.minecraft.world.entity.Entity e) {
        if (!p.isAlive() || p.isSpectator() || !Goliath.lamp(p)) return false; Vec3 to = e.getBoundingBox().getCenter().subtract(p.getEyePosition()); double d = to.length();
        return d <= Headlamp.REACH && (d < 1 || to.scale(1 / d).dot(p.getLookAngle()) >= WIDE) && p.hasLineOfSight(e);
    }
    public void look() { boolean now = false; for (Player p : level().players()) if (lit(p)) { now = true; break; } if (now == frozen()) return; entityData.set(FROZEN, now); if (now) getNavigation().stop(); else if (getTarget() != null) getNavigation().moveTo(getTarget(), 1); playSound(now ? SoundEvents.SCULK_CLICKING_STOP : SoundEvents.WARDEN_TENDRIL_CLICKS, 1.6f, now ? .5f : .8f); }
    @Override public void tick() { if (!level().isClientSide && isAlive()) look(); super.tick(); if (frozen()) { Vec3 v = getDeltaMovement(); setDeltaMovement(0, Math.min(0, v.y), 0); } }
    /** no thought, no step and no blow while it is frozen */
    @Override protected boolean isImmobile() { return super.isImmobile() || frozen(); }
    @Override public boolean hurt(DamageSource s, float n) { return super.hurt(s, frozen() && !s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) ? n / 2 : n); }
    @Override public void knockback(double n, double x, double z) { if (!frozen()) super.knockback(n, x, z); }
    @Override public void die(DamageSource s) { super.die(s); if (s.getEntity() instanceof ServerPlayer p) StellarMobs.award(p, "stalker"); }
    @Override protected SoundEvent getAmbientSound() { return frozen() ? null : SoundEvents.WARDEN_NEARBY_CLOSEST; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return frozen() ? SoundEvents.DEEPSLATE_HIT : SoundEvents.ENDERMAN_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENDERMAN_DEATH; }
    @Override public float getVoicePitch() { return .6f + random.nextFloat() * .1f; }
}
