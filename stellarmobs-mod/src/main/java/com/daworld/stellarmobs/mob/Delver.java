package com.daworld.stellarmobs.mob;

import com.daworld.ironstar.Reg5;
import com.daworld.ironstar.Reg9;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** The Delver: nearly blind, but it hears every drill in the Deep Fault, and no wall of Faultrock stops it. It digs through nothing else, so what somebody built is safe. */
public class Delver extends Monster {
    private static final int BITE = 9; private int stuck, next; private double lastX, lastZ;
    public Delver(EntityType<? extends Delver> t, Level l) { super(t, l); xpReward = 8; }
    public static AttributeSupplier.Builder stats() { return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.ATTACK_DAMAGE, 8).add(Attributes.MOVEMENT_SPEED, .3).add(Attributes.FOLLOW_RANGE, 48).add(Attributes.ARMOR, 4).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.SAFE_FALL_DISTANCE, 24); }
    @Override protected void registerGoals() {
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true)); goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, .6)); goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers()); targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, e -> e.distanceToSqr(this) < 14 * 14));   // it hears steps only from near
    }
    /** what it can dig: the raw rock of the Deep Fault and nothing else */
    public static boolean digs(BlockState s) { return s.is(Reg5.block("faultrock")) || s.is(Reg9.RUBBLE.get()) || s.is(Reg9.VEIN.get()); }
    @Override protected void customServerAiStep() {
        super.customServerAiStep(); LivingEntity t = getTarget(); if (t == null || distanceToSqr(t) < 4) { stuck = 0; return; } if (tickCount % 5 == 0) { stuck = Math.hypot(getX() - lastX, getZ() - lastZ) < .25 ? stuck + 5 : 0; lastX = getX(); lastZ = getZ(); }
        if (stuck >= 15 && --next <= 0) { next = BITE; dig((ServerLevel) level(), t); }
    }
    /** one bite out of the wall on the way, high enough to walk through. Says how many blocks */
    public int dig(ServerLevel l, LivingEntity t) {
        if (!net.neoforged.neoforge.event.EventHooks.canEntityGrief(l, this)) return 0; double dx = t.getX() - getX(), dz = t.getZ() - getZ(), dy = t.getY() - getY(); Direction d = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? Direction.EAST : Direction.WEST : dz > 0 ? Direction.SOUTH : Direction.NORTH;
        boolean flat = Math.hypot(dx, dz) > 1.2; BlockPos at = blockPosition(), q = flat ? at.relative(d) : at; int up = dy > 1.5 ? 1 : dy < -1.5 ? -1 : 0, n = 0; List<BlockPos> all = new java.util.ArrayList<>();
        if (up >= 0) { all.add(q.above()); if (up > 0) { all.add(at.above(2)); all.add(q.above(2)); } else all.add(q); } else { all.add(q.above()); all.add(q); all.add(q.below()); }
        for (BlockPos b : all) { BlockState s = l.getBlockState(b); if (!digs(s)) continue; l.levelEvent(2001, b, Block.getId(s)); l.removeBlock(b, false); n++; } swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        if (n > 0 || flat) getMoveControl().setWantedPosition(q.getX() + .5, q.getY() + Math.max(0, up), q.getZ() + .5, 1.1); if (n > 0) getNavigation().recomputePath(); return n;
    }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.WARDEN_SNIFF; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.RAVAGER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.RAVAGER_DEATH; }
    @Override public float getVoicePitch() { return 1.5f + random.nextFloat() * .2f; }
}
