package com.daworld.stellarmobs.mob;

import com.daworld.ironstar.item.Goliath;
import com.daworld.ironstar.world.Belt;
import com.daworld.ironstar.world.Deep;
import com.daworld.stellarmobs.Reg;
import com.daworld.stellarmobs.StellarMobs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.*;

/** What the Deep Fault hears. Every blow of a drill makes noise; noise wakes the Delvers near by, and much of it brings new ones out of the rock. The breach under a Faultbreaker is the loudest of all. */
public final class Noise {
    /** how far a drill is heard, how loud it has to get before one digs itself out, and how many there can be */
    public static final int FAR = 48, LOUD = 45, MOST = 5;
    private static final Map<UUID, double[]> LEVEL = new HashMap<>();
    public static double level(Player p) { double[] n = LEVEL.get(p.getUUID()); return n == null ? 0 : n[0]; }

    /** one swing, however many blocks it takes */
    public static void made(ServerPlayer p, double much) {
        ServerLevel l = p.serverLevel(); double[] n = LEVEL.computeIfAbsent(p.getUUID(), k -> new double[]{0, -1}); if (n[1] == l.getGameTime()) return; n[1] = l.getGameTime(); n[0] += Goliath.plated(p) == 4 ? much / 2 : much; if (l.getDifficulty() == Difficulty.PEACEFUL || p.isSpectator() || p.getAbilities().instabuild) return;
        if (l.random.nextInt(4) == 0) for (Delver d : l.getEntitiesOfClass(Delver.class, new AABB(p.blockPosition()).inflate(Goliath.plated(p) == 4 ? FAR / 2 : FAR))) if (d.getTarget() == null && !Belt.calm(l, p.blockPosition())) { d.setTarget(p); d.playSound(SoundEvents.WARDEN_LISTENING_ANGRY, 1.4f, 1.3f); }
        if (n[0] >= LOUD) { n[0] = 0; if (l.getEntitiesOfClass(Delver.class, new AABB(p.blockPosition()).inflate(FAR)).size() < MOST && !Belt.calm(l, p.blockPosition())) out(p); }
    }
    /** one of them digs its way to whoever makes the noise */
    public static Delver out(ServerPlayer p) {
        ServerLevel l = p.serverLevel(); Vec3 at = Deep.spot(l, p.position(), 7, 15, Reg.DELVER.get(), l.random); if (at == null) return null; Delver d = Reg.DELVER.get().spawn(l, BlockPos.containing(at), MobSpawnType.EVENT); if (d == null) return null; d.setTarget(p);
        l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, l.getBlockState(BlockPos.containing(at).below())), at.x, at.y + .3, at.z, 60, .5, .3, .5, .2); l.playSound(null, at.x, at.y, at.z, SoundEvents.WARDEN_DIG, SoundSource.HOSTILE, 1.6f, 1.4f); return d;
    }
    private static void breach(Deep.Breach e) {
        e.setCanceled(true); ServerLevel l = e.level;
        for (int k = 0; k < 7; k++) { var t = k == 6 ? Reg.BRUTE.get() : Reg.DELVER.get(); Vec3 at = Deep.spot(l, e.well, 3, k == 6 ? 12 : 9, t, l.random); if (at == null || !(t.spawn(l, BlockPos.containing(at), MobSpawnType.EVENT) instanceof net.minecraft.world.entity.Mob m)) continue; m.setPersistenceRequired(); if (!e.near.isEmpty()) m.setTarget(e.near.get(l.random.nextInt(e.near.size()))); l.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y + .5, at.z, 12, .5, .5, .5, .02); }
    }
    static final String LAST = "stellarmobs_maw";
    public static void init() {
        var bus = NeoForge.EVENT_BUS; bus.addListener((BlockEvent.BreakEvent e) -> { if (e.getPlayer() instanceof ServerPlayer p && Deep.here(p.level())) made(p, 1); }); bus.addListener(Noise::breach); bus.addListener((Deep.Rung e) -> { if (Undermaw.wake(e.by, true) != null) e.setCanceled(true); }); bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> LEVEL.remove(e.getEntity().getUUID()));
        bus.addListener((PlayerTickEvent.Post e) -> { if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 20 != 0 || !Deep.here(p.level())) return; double[] n = LEVEL.get(p.getUUID()); if (n != null && n[0] > 0) n[0] = Math.max(0, n[0] - .5); if (p.tickCount % 100 == 0 && p.getRandom().nextInt(8) == 0) Undermaw.wake(p, false); });
    }
    private Noise() { }
}
