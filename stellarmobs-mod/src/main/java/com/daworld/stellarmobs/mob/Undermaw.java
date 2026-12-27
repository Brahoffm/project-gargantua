package com.daworld.stellarmobs.mob;

import com.daworld.ironstar.Reg9;
import com.daworld.ironstar.world.*;
import com.daworld.stellarmobs.Reg;
import com.daworld.stellarmobs.StellarMobs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;

import java.util.List;

/** The Undermaw, what the fracking woke: it rises out of the Lake of Light, strikes, spits light, calls Delvers and sinks again to come up somewhere else. While its mouth is open every blow counts double. */
public class Undermaw extends Monster {
    /** what it does: it comes up, looks about, winds up for a blow, spits, calls, and goes under */
    public enum Act { DOWN(50), RISE(40), WAIT(44), STRIKE(34), SPIT(70), CALL(40), SINK(36); public final int ticks; Act(int t) { ticks = t; } public boolean open() { return this == STRIKE || this == SPIT || this == CALL; } }
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(Undermaw.class, EntityDataSerializers.INT); public static final int TALL = 11, AGAIN = 72_000, FAR = 72;
    private final ServerBossEvent bar = new ServerBossEvent(Component.translatable("entity.stellarmobs.undermaw"), BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.NOTCHED_10); private int since, turns, alone; private float mark = 1; private Vec3 aim;
    /** for the picture: when the act that is seen now began */
    public int began; private Act seen = Act.DOWN;
    public Undermaw(EntityType<? extends Undermaw> t, Level l) { super(t, l); xpReward = 400; noPhysics = true; setNoGravity(true); setPersistenceRequired(); }
    public static AttributeSupplier.Builder stats() { return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 500).add(Attributes.ATTACK_DAMAGE, 18).add(Attributes.FOLLOW_RANGE, FAR).add(Attributes.ARMOR, 10).add(Attributes.KNOCKBACK_RESISTANCE, 1); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(ACT, 0); }
    public Act act() { return Act.values()[Mth.clamp(entityData.get(ACT), 0, Act.values().length - 1)]; }
    public int since() { return level().isClientSide ? tickCount - began : since; }
    private void now(Act a) { entityData.set(ACT, a.ordinal()); since = 0; }
    /** how far it is out of the lake, 0 to 1 */
    public float out(float pt) { float t = Mth.clamp((since() + pt) / act().ticks, 0, 1); return switch (act()) { case DOWN -> 0; case RISE -> 1 - (1 - t) * (1 - t); case SINK -> 1 - t * t; default -> 1; }; }

    // ---- when it comes
    /** a place in the lake to rise from, near here */
    public static BlockPos water(ServerLevel l, Vec3 near, double from, double to) {
        var r = l.random; for (int k = 0; k < 60; k++) { double a = r.nextDouble() * Math.PI * 2, d = from + r.nextDouble() * (to - from); BlockPos q = BlockPos.containing(near.x + Math.cos(a) * d, Deep.SHORE - 1, near.z + Math.sin(a) * d); if (!l.isLoaded(q)) continue; boolean ok = true; for (BlockPos p : BlockPos.betweenClosed(q.offset(-1, -2, -1), q.offset(1, 0, 1))) if (!l.getBlockState(p).is(Reg9.LIGHT.get())) { ok = false; break; } for (int y = 1; ok && y <= TALL; y++) ok = l.getBlockState(q.above(y)).isAir(); if (ok) return q; } return null;
    }
    /** for somebody by the lake: about once an hour. "now" asks no questions */
    public static Undermaw wake(ServerPlayer p, boolean now) {
        ServerLevel l = p.serverLevel(); if (!now && (p.getY() > Deep.SHORE + 18 || p.getAbilities().instabuild || p.isSpectator() || l.getDifficulty() == Difficulty.PEACEFUL || Belt.calm(l, p.blockPosition()))) return null; CompoundTag all = p.getPersistentData(), t = all.getCompound(Player.PERSISTED_NBT_TAG);
        if (!now && t.contains(Noise.LAST) && l.getGameTime() - t.getLong(Noise.LAST) < AGAIN && l.getGameTime() >= t.getLong(Noise.LAST) || !l.getEntitiesOfClass(Undermaw.class, p.getBoundingBox().inflate(160)).isEmpty()) return null; BlockPos w = water(l, p.position(), 9, 18); if (w == null) return null;
        Undermaw m = Reg.MAW.get().create(l); if (m == null) return null; m.moveTo(w.getX() + .5, Deep.SHORE - 1, w.getZ() + .5, 0, 0); m.setTarget(p); l.addFreshEntity(m); t.putLong(Noise.LAST, l.getGameTime()); all.put(Player.PERSISTED_NBT_TAG, t);
        for (ServerPlayer q : l.getPlayers(q -> q.distanceTo(p) < FAR)) q.displayClientMessage(Component.translatable("stellarmobs.maw.wakes").withColor(0x6EFFA8), false); l.playSound(null, w, SoundEvents.WARDEN_AGITATED, SoundSource.HOSTILE, 6, .4f); return m;
    }

    // ---- what it does
    private List<ServerPlayer> near() { return ((ServerLevel) level()).getPlayers(p -> p.isAlive() && !p.isSpectator() && !p.getAbilities().instabuild && p.distanceToSqr(this) < FAR * FAR); }
    private double flat(Entity e) { return Math.hypot(e.getX() - getX(), e.getZ() - getZ()); }
    @Override public void tick() {
        super.tick(); setDeltaMovement(Vec3.ZERO); if (level().isClientSide) { if (act() != seen) { seen = act(); began = tickCount; } if (act() == Act.DOWN || act() == Act.RISE) for (int k = 0; k < 4; k++) level().addParticle(ParticleTypes.GLOW, getX() + (random.nextDouble() - .5) * 5, Deep.SHORE + .2, getZ() + (random.nextDouble() - .5) * 5, 0, .4, 0); return; }
        if (!isAlive()) return; ServerLevel l = (ServerLevel) level(); since++; bar.setProgress(getHealth() / getMaxHealth()); List<ServerPlayer> n = near(); if (n.isEmpty()) { if (++alone > 900) discard(); } else alone = 0;
        if (!(getTarget() instanceof ServerPlayer p) || !n.contains(p)) setTarget(n.isEmpty() ? null : n.get(random.nextInt(n.size()))); LivingEntity t = getTarget(); if (t != null && !(act() == Act.STRIKE && since > 14)) { float y = (float) (Mth.atan2(t.getZ() - getZ(), t.getX() - getX()) * Mth.RAD_TO_DEG) - 90; setYRot(Mth.approachDegrees(getYRot(), y, 4)); yBodyRot = yHeadRot = getYRot(); }
        play(l, t); if (since >= act().ticks) next(l, t);
    }
    private void play(ServerLevel l, LivingEntity t) {
        switch (act()) {
            case RISE -> { if (since == 1) { splash(l, 60); playSound(SoundEvents.WARDEN_EMERGE, 5, .6f); } if (since == 20) { playSound(SoundEvents.ENDER_DRAGON_GROWL, 5, .5f); for (ServerPlayer p : near()) if (flat(p) < 4) { p.hurt(damageSources().mobAttack(this), 10); p.push(0, 1, 0); p.hurtMarked = true; } } }
            // the blow lands where the target was a moment before, so whoever moves is safe
            case STRIKE -> { if (since == 14 && t != null) { aim = t.position(); if (flat(t) > 15) aim = position().add(aim.subtract(position()).multiply(1, 0, 1).normalize().scale(15)).with(net.minecraft.core.Direction.Axis.Y, aim.y); } if (aim != null && since < 24 && since % 3 == 0) ring(l, aim, 3); if (since == 24 && aim != null) { l.sendParticles(ParticleTypes.EXPLOSION, aim.x, aim.y + .5, aim.z, 6, 1.5, .3, 1.5, 0); l.playSound(null, aim.x, aim.y, aim.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 2, .6f); burst(l, aim, 3.2, (float) getAttributeValue(Attributes.ATTACK_DAMAGE), 1.1); aim = null; } }
            case SPIT -> { int k = since % 20; if (k == 6 && t != null) { aim = t.position().add(t.getDeltaMovement().multiply(6, 0, 6)); playSound(SoundEvents.LLAMA_SPIT, 4, .4f); } if (aim != null && k > 5 && k < 17 && k % 3 == 0) ring(l, aim, 2.2); if (aim != null && k == 17) { Vec3 m = mouth(); for (int q = 0; q < 24; q++) { Vec3 w = m.lerp(aim, q / 24.); l.sendParticles(ParticleTypes.GLOW, w.x, w.y, w.z, 2, .1, .1, .1, 0); } l.sendParticles(ParticleTypes.SONIC_BOOM, aim.x, aim.y + .5, aim.z, 1, 0, 0, 0, 0); l.playSound(null, aim.x, aim.y, aim.z, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.HOSTILE, 2, .5f); burst(l, aim, 2.4, 11, .4); aim = null; } }
            case CALL -> { if (since == 10) playSound(SoundEvents.WARDEN_ROAR, 5, .6f); if (since == 26 && t instanceof ServerPlayer p) for (int k = 0; k < 2; k++) if (l.getEntitiesOfClass(Delver.class, getBoundingBox().inflate(48)).size() < Noise.MOST) Noise.out(p); }
            case SINK -> { if (since == 4) { splash(l, 40); playSound(SoundEvents.WARDEN_DIG, 4, .6f); } }
            default -> { }
        }
    }
    public Vec3 mouth() { double a = yBodyRot * Mth.DEG_TO_RAD; return position().add(-Math.sin(a) * 4, 9.5, Math.cos(a) * 4); }
    private static void ring(ServerLevel l, Vec3 c, double r) { for (int k = 0; k < 20; k++) l.sendParticles(ParticleTypes.GLOW, c.x + Math.cos(k * Math.PI / 10) * r, c.y + .15, c.z + Math.sin(k * Math.PI / 10) * r, 1, 0, 0, 0, 0); }
    private void splash(ServerLevel l, int n) { l.sendParticles(ParticleTypes.GLOW, getX(), Deep.SHORE + .5, getZ(), n, 2, .6, 2, .4); l.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), Deep.SHORE + .5, getZ(), n / 3, 2, .3, 2, .03); }
    private void burst(ServerLevel l, Vec3 c, double r, float n, double up) { for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r, 2.6, r), e -> !(e instanceof Monster) && e.isAlive())) if (Math.hypot(e.getX() - c.x, e.getZ() - c.z) < r && e.hurt(damageSources().mobAttack(this), n)) { e.push((e.getX() - c.x) * .3, up * .6, (e.getZ() - c.z) * .3); e.hurtMarked = true; } }
    private void next(ServerLevel l, LivingEntity t) {
        Act a = act(); if (a == Act.DOWN) { if (t != null) { BlockPos w = water(l, t.position(), 7, 14); if (w != null) moveTo(w.getX() + .5, Deep.SHORE - 1, w.getZ() + .5, getYRot(), 0); } turns = 0; now(Act.RISE); return; } if (a == Act.SINK) { now(Act.DOWN); return; }
        // enough blows, or a fifth of its life gone: it goes under and comes up somewhere else
        float h = getHealth() / getMaxHealth(); if (a != Act.WAIT) { if (turns >= 4 || h < mark - .2f || t != null && flat(t) > 34) { mark = h; now(Act.SINK); } else now(Act.WAIT); return; }
        if (t == null) { now(Act.WAIT); return; } turns++; int r = random.nextInt(10); now(flat(t) < 15 && r < 6 ? Act.STRIKE : r == 9 || h < .5f && r == 8 ? Act.CALL : Act.SPIT);
    }
    @Override protected void customServerAiStep() { }
    @Override public boolean hurt(DamageSource s, float n) { if (!s.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) { if (act() == Act.DOWN || s.is(DamageTypeTags.IS_FALL) || s.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)) return false; if (act().open()) n *= 2; } return super.hurt(s, n); }
    @Override public void die(DamageSource s) { if (level() instanceof ServerLevel) for (ServerPlayer p : near()) StellarMobs.award(p, "undermaw"); super.die(s); bar.removeAllPlayers(); }
    /** what it drops lands by whoever killed it, not at the bottom of the lake */
    @Override public net.minecraft.world.entity.item.ItemEntity spawnAtLocation(net.minecraft.world.item.ItemStack i, float up) { var e = super.spawnAtLocation(i, up); if (e != null && getLastHurtByMob() instanceof Player p) { e.setPos(p.position().add(0, .5, 0)); e.setDeltaMovement(Vec3.ZERO); } return e; }
    @Override public void startSeenByPlayer(ServerPlayer p) { super.startSeenByPlayer(p); bar.addPlayer(p); }
    @Override public void stopSeenByPlayer(ServerPlayer p) { super.stopSeenByPlayer(p); bar.removePlayer(p); }
    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(Entity e) { }
    @Override public void knockback(double n, double x, double z) { }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean isPickable() { return act() != Act.DOWN && super.isPickable(); }
    @Override public void checkDespawn() { if (level().getDifficulty() == Difficulty.PEACEFUL) discard(); }
    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); t.putFloat("mark", mark); }
    @Override public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); mark = t.contains("mark") ? t.getFloat("mark") : 1; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.WARDEN_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENDER_DRAGON_DEATH; }
    @Override protected float getSoundVolume() { return 3; }
    @Override public float getVoicePitch() { return .5f; }
}
