package com.daworld.stellarmobs.mob;

import com.daworld.ironstar.Reg6;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** The Lumen Moth: it feeds on the light of Star Shards. Where a few of them circle, there is something to pick. */
public class Moth extends Drifter {
    public static final int SMELLS = 2; private @Nullable BlockPos shard; private int look; private double angle;
    public Moth(EntityType<? extends Moth> t, Level l) { super(t, l); angle = random.nextDouble() * 6.28; look = random.nextInt(40); }
    public static AttributeSupplier.Builder stats() { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6); }
    public @Nullable BlockPos shard() { return shard; }

    /** the nearest cluster of Star Shards, up to "chunks" chunks away. Only looks at blocks where the game knows there is one */
    public static @Nullable BlockPos seek(ServerLevel l, BlockPos from, int chunks) {
        BlockPos best = null; double d = Double.MAX_VALUE; int cx = SectionPos.blockToSectionCoord(from.getX()), cy = SectionPos.blockToSectionCoord(from.getY()), cz = SectionPos.blockToSectionCoord(from.getZ());
        for (int x = cx - chunks; x <= cx + chunks; x++) for (int z = cz - chunks; z <= cz + chunks; z++) {
            LevelChunk c = l.getChunkSource().getChunkNow(x, z); if (c == null) continue;
            for (int y = Math.max(c.getMinSection(), cy - chunks); y <= Math.min(c.getMaxSection() - 1, cy + chunks); y++) {
                var s = c.getSection(c.getSectionIndexFromSectionY(y)); if (s.hasOnlyAir() || !s.maybeHas(b -> b.is(Reg6.SHARDS.get()))) continue;
                for (int k = 0; k < 4096; k++) if (s.getBlockState(k & 15, k >> 8, k >> 4 & 15).is(Reg6.SHARDS.get())) { BlockPos q = new BlockPos((x << 4) + (k & 15), (y << 4) + (k >> 8), (z << 4) + (k >> 4 & 15)); double e = q.distSqr(from); if (e < d) { d = e; best = q; } }
            }
        }
        return best;
    }
    @Override protected void customServerAiStep() {
        if (shard != null && tickCount % 20 == 0 && !level().getBlockState(shard).is(Reg6.SHARDS.get())) { shard = null; look = 0; rethink(); }
        if (shard == null && --look <= 0) { look = 60 + random.nextInt(40); shard = seek((ServerLevel) level(), blockPosition(), SMELLS); if (shard != null) rethink(); }
        super.customServerAiStep();
    }
    @Override protected @Nullable Vec3 pick() {
        if (shard != null) for (int k = 0; k < 6; k++) { angle += .7 + random.nextDouble() * .5; double r = 1.4 + random.nextDouble() * 1.4; Vec3 to = Vec3.atCenterOf(shard).add(Math.cos(angle) * r, .6 + random.nextDouble() * 1.6, Math.sin(angle) * r); if (clear(to)) return to; if (k == 5 && distanceToSqr(Vec3.atCenterOf(shard)) > 36) { Vec3 over = new Vec3(getX(), shard.getY() + 6 + random.nextInt(6), getZ()); return clear(over) ? over : open(4, 12, 6); } }
        return open(3, 10, 3);
    }
    @Override protected double pace() { return .16; }
    @Override protected float turns() { return 14; }
    @Override public void aiStep() { super.aiStep(); if (level().isClientSide && random.nextInt(8) == 0) level().addParticle(ParticleTypes.END_ROD, getRandomX(.4), getY() + .3, getRandomZ(.4), 0, -.01, 0); }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 96 * 96; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.BAT_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.BAT_DEATH; }
    @Override protected float getSoundVolume() { return .3f; }
}
