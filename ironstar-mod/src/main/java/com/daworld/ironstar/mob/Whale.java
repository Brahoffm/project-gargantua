package com.daworld.ironstar.mob;

import com.daworld.ironstar.IronStar;
import com.daworld.ironstar.Reg9;
import com.daworld.ironstar.machine.GateBE;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

import javax.annotation.Nullable;

/** The Drift Whale: 13 blocks long and gentle. Three helpings of Shard Dust and it lets itself be ridden, by up to three, and goes where the first one looks. */
public class Whale extends Drifter {
    public static final int MEALS = 3; public static final double PIVOT = 1.25;
    /** the first sits on the head, the others behind, before the crystals */
    private static final Vec3[] SEATS = {new Vec3(0, 2.15, 3.1), new Vec3(.75, 2.3, 1.95), new Vec3(-.75, 2.3, 1.95)};
    private static final EntityDataAccessor<Integer> FED = SynchedEntityData.defineId(Whale.class, EntityDataSerializers.INT);
    private int fright;
    private final Part[] parts = {new Part(this, 2.6f, 2.2f), new Part(this, 2.2f, 1.6f), new Part(this, 2.2f, 1)}; private static final double[] ALONG = {3.2, -3.1, -5.1}; private static final double[] UP = {.1, .3, .7};
    public Whale(EntityType<? extends Whale> t, Level l) { super(t, l); setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1); }
    public static AttributeSupplier.Builder stats() { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 80).add(Attributes.KNOCKBACK_RESISTANCE, 1); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(FED, 0); }

    /** head and tail reach out of the box around the body: they can be fed, ridden and hit as well */
    public static final class Part extends PartEntity<Whale> {
        private final EntityDimensions size;
        Part(Whale w, float wide, float high) { super(w); size = EntityDimensions.scalable(wide, high); refreshDimensions(); }
        @Override protected void defineSynchedData(SynchedEntityData.Builder b) { }
        @Override protected void readAdditionalSaveData(CompoundTag t) { }
        @Override protected void addAdditionalSaveData(CompoundTag t) { }
        @Override public boolean isPickable() { return getParent().isPickable(); }
        @Override public ItemStack getPickResult() { return getParent().getPickResult(); }
        @Override public boolean hurt(DamageSource s, float n) { return !isInvulnerableTo(s) && getParent().hurt(s, n); }
        @Override public InteractionResult interact(Player p, InteractionHand h) { return getParent().interact(p, h); }
        @Override public boolean is(Entity e) { return this == e || getParent() == e; }
        @Override public EntityDimensions getDimensions(Pose p) { return size; }
        @Override public boolean shouldBeSaved() { return false; }
    }
    @Override public boolean isMultipartEntity() { return true; }
    @Override public PartEntity<?>[] getParts() { return parts; }
    @Override public void setId(int n) { super.setId(n); if (parts != null) for (int k = 0; k < parts.length; k++) parts[k].setId(n + k + 1); }
    private void carry() { for (int k = 0; k < parts.length; k++) { Part q = parts[k]; Vec3 a = turned(new Vec3(0, UP[k], ALONG[k])); q.xo = q.getX(); q.yo = q.getY(); q.zo = q.getZ(); q.xOld = q.xo; q.yOld = q.yo; q.zOld = q.zo; q.setPos(position().add(a)); } }
    /** a place on the whale, turned and tilted as it is */
    private Vec3 turned(Vec3 a) { return a.subtract(0, PIVOT, 0).xRot(-getXRot() * Mth.DEG_TO_RAD).add(0, PIVOT, 0).yRot(-getYRot() * Mth.DEG_TO_RAD); }

    public boolean tame() { return entityData.get(FED) >= MEALS; }
    @Override protected InteractionResult mobInteract(Player p, InteractionHand h) {
        ItemStack s = p.getItemInHand(h); boolean food = s.is(Reg9.WHALE_FOOD);
        if (food && (!tame() || getHealth() < getMaxHealth())) {
            if (level() instanceof ServerLevel l) {
                s.consume(1, p); heal(20); boolean was = tame(); entityData.set(FED, Math.min(MEALS, entityData.get(FED) + 1)); playSound(SoundEvents.DOLPHIN_EAT, 1, .6f); fright = 0; way = null;
                Vec3 at = position().add(turned(new Vec3(0, 2.6, 3.2))); l.sendParticles(tame() ? ParticleTypes.HEART : ParticleTypes.HAPPY_VILLAGER, at.x, at.y, at.z, 8, 1, .5, 1, 0);
                if (!was) p.displayClientMessage(tame() ? Component.translatable("ironstar.whale.tame").withColor(0x8CF3FF) : Component.translatable("ironstar.whale.more", MEALS - entityData.get(FED)).withColor(0x8CF3FF), true); if (tame()) setPersistenceRequired();
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (p.isSecondaryUseActive()) return super.mobInteract(p, h);
        if (!tame()) { if (!level().isClientSide && h == InteractionHand.MAIN_HAND) p.displayClientMessage(Component.translatable("ironstar.whale.wild").withColor(0xF2A33A), true); return InteractionResult.sidedSuccess(level().isClientSide); }
        if (!level().isClientSide && p.startRiding(this) && p instanceof ServerPlayer sp) GateBE.award(sp, "whale"); return InteractionResult.sidedSuccess(level().isClientSide);
    }

    // ---- riding
    @Override protected boolean canAddPassenger(Entity e) { return getPassengers().size() < SEATS.length && tame(); }
    @Override public @Nullable LivingEntity getControllingPassenger() { return tame() && getFirstPassenger() instanceof Player p ? p : super.getControllingPassenger(); }
    @Override protected Vec3 getPassengerAttachmentPoint(Entity e, EntityDimensions d, float scale) { return turned(SEATS[Mth.clamp(getPassengers().indexOf(e), 0, SEATS.length - 1)]); }
    @Override public Vec3 getDismountLocationForPassenger(LivingEntity p) { return new Vec3(getX(), getBoundingBox().maxY + .05, getZ()); }
    @Override protected void tickRidden(Player p, Vec3 in) {
        super.tickRidden(p, in); boolean going = p.zza > 0; setYRot(Mth.approachDegrees(getYRot(), p.getYRot(), going ? 3.5f : 1.5f)); setXRot(Mth.approachDegrees(getXRot(), going ? Mth.clamp(p.getXRot(), -38, 38) : 0, 2)); yHeadRot = yBodyRot = getYRot();
        if (!isControlledByLocalInstance()) return; Vec3 want = p.zza > 0 ? calculateViewVector(getXRot(), getYRot()).scale(.62) : p.zza < 0 ? calculateViewVector(0, getYRot()).scale(-.12) : Vec3.ZERO; setDeltaMovement(getDeltaMovement().lerp(want, .07));
    }
    @Override protected Vec3 getRiddenInput(Player p, Vec3 in) { return Vec3.ZERO; }
    /** solid, so whoever gets off stands on its back */
    @Override public boolean canBeCollidedWith() { return isAlive(); }
    @Override public boolean canCollideWith(Entity e) { return !isPassengerOfSameVehicle(e) && !(e instanceof Player) && super.canCollideWith(e); }

    // ---- drifting
    @Override protected @Nullable Vec3 pick() { if (tame()) return null; Vec3 to = open(24, 60, 14); return to != null ? to : open(8, 24, 24); }
    @Override protected double pace() { return fright > 0 ? .42 : .13; }
    @Override protected float turns() { return fright > 0 ? 3 : 1; }
    @Override protected boolean glides() { return true; }
    @Override protected void customServerAiStep() { if (fright > 0) fright--; if (getControllingPassenger() == null) { super.customServerAiStep(); if (tame()) setXRot(Mth.approachDegrees(getXRot(), 0, 1)); } if (tickCount % 200 == 0) heal(1); }
    @Override public boolean hurt(DamageSource s, float n) { boolean b = super.hurt(s, n); if (b && !level().isClientSide) { fright = 200; rethink(); } return b; }
    @Override public void aiStep() { super.aiStep(); carry(); if (level().isClientSide && random.nextInt(6) == 0) { Vec3 a = position().add(turned(new Vec3(random.nextDouble() * 2 - 1, 2.6, -random.nextDouble() * 4))); level().addParticle(ParticleTypes.END_ROD, a.x, a.y, a.z, 0, .01, 0); } }
    /** a wild one starts high in the open, wherever the game wanted it */
    @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor l, DifficultyInstance d, MobSpawnType t, @Nullable SpawnGroupData g) {
        if (t == MobSpawnType.NATURAL) for (int k = 0; k < 16; k++) { Vec3 at = new Vec3(getX(), 60 + random.nextInt(130), getZ()); if (l.noCollision(this, getBoundingBox().move(at.subtract(position())).inflate(3))) { moveTo(at.x, at.y, at.z, getYRot(), 0); break; } }
        return super.finalizeSpawn(l, d, t, g);
    }
    @Override public boolean removeWhenFarAway(double d) { return !tame() && super.removeWhenFarAway(d); }
    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); t.putInt("fed", entityData.get(FED)); }
    @Override public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); entityData.set(FED, t.getInt("fed")); }
    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(6, 3, 6); }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 224 * 224; }
    @Override public int getAmbientSoundInterval() { return 500; }
    @Override public float getVoicePitch() { return .5f + random.nextFloat() * .06f; }
    @Override protected float getSoundVolume() { return 2.4f; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.DOLPHIN_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.DOLPHIN_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.DOLPHIN_DEATH; }
}
