package com.daworld.stellarmobs.client;

import com.daworld.ironstar.Reg6;
import com.daworld.ironstar.Reg8;
import com.daworld.stellarmobs.*;
import com.daworld.ironstar.item.Goliath;
import com.daworld.ironstar.item.Goliath.Tier;
import com.daworld.stellarmobs.mob.*;
import com.daworld.ironstar.world.Belt;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.*;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import java.util.*;
import java.util.function.Consumer;

/** Development only, -PdwShowcase=tour: every creature where it lives, a ride on the whale, a hunt by a Stalker, a count of what appears by itself, and our pages in the guide. */
@Mod(value = StellarMobs.MODID, dist = Dist.CLIENT)
public final class DevTour {
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();
    private record Step(int after, Runnable job) { }
    private static final Deque<Step> STEPS = new ArrayDeque<>(); private static int wait, since; private static boolean made, planned; private static volatile boolean busy; private static volatile BlockPos o = BlockPos.ZERO;
    public DevTour(IEventBus bus) {
        if (!Boolean.getBoolean("stellarmobs.showcase")) return;
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            Minecraft mc = Minecraft.getInstance(); if (mc.player == null || mc.level == null) { world(mc); return; }
            mc.options.pauseOnLostFocus = false; mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE); mc.getToasts().clear(); if (mc.screen instanceof PauseScreen) mc.setScreen(null);
            if (!planned) { planned = true; if ("deep".equals(System.getProperty("stellarmobs.showcaseMode"))) deep(mc); else plan(mc); } if (busy) return;
            Step s = STEPS.peek(); if (s != null && ++since >= s.after) { STEPS.poll(); since = 0; try { s.job.run(); } catch (Exception x) { LOG.error("TOUR step failed", x); } }
        });
    }
    private static void world(Minecraft mc) {
        if (made || mc.getOverlay() != null || mc.screen == null || ++wait < 60) return; made = true; mc.options.onboardAccessibility = false;
        mc.createWorldOpenFlows().createFreshLevel("showcase", new LevelSettings("showcase", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT), new WorldOptions(20261222L, true, false), r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), new TitleScreen());
    }
    private static void at(int after, Runnable r) { STEPS.add(new Step(after, r)); }
    private static void log(String s, Object... a) { LOG.info("TOUR " + s, a); }
    private static void server(Consumer<ServerPlayer> job) { Minecraft mc = Minecraft.getInstance(); var srv = mc.getSingleplayerServer(); busy = true; srv.execute(() -> { try { job.accept(srv.getPlayerList().getPlayer(mc.player.getUUID())); } catch (Exception x) { LOG.error("TOUR server step failed", x); } finally { busy = false; } }); }
    private static void shot(String n) { Minecraft mc = Minecraft.getInstance(); Screenshot.grab(mc.gameDirectory, "sm_" + n + ".png", mc.getMainRenderTarget(), m -> { }); log("shot {}", n); }
    private static void view(ServerPlayer p, double x, double y, double z, float yaw, float pitch) { p.getAbilities().flying = p.getAbilities().mayfly; p.onUpdateAbilities(); p.teleportTo(p.serverLevel(), x, y, z, yaw, pitch); }

    private static Vec3 was = Vec3.ZERO; private static int id;
    private static void dress(LivingEntity e, Tier t) { for (int k = 0; k < 4; k++) { ItemStack s = new ItemStack(Reg8.piece(t, k)); if (k == 1) Goliath.fill(s, t.room); e.setItemSlot(Reg8.TYPES[k].getSlot(), s); } }
    private static <T extends Mob> T put(ServerLevel l, EntityType<T> t, double x, double y, double z, float yaw, boolean still) { T m = t.create(l); m.moveTo(o.getX() + .5 + x, y, o.getZ() + .5 + z, yaw, 0); m.setYHeadRot(yaw); m.yBodyRot = yaw; m.setNoAi(still); m.setPersistenceRequired(); l.addFreshEntity(m); return m; }
    private static int ground(ServerLevel l, double x, double z) { return l.getHeight(Heightmap.Types.MOTION_BLOCKING, o.getX() + (int) Math.floor(x + .5), o.getZ() + (int) Math.floor(z + .5)); }
    private static void clear(ServerPlayer p) { p.stopRiding(); for (Entity e : List.copyOf((Collection<Entity>) com.google.common.collect.Lists.newArrayList(p.serverLevel().getAllEntities()))) if (e instanceof Mob) e.discard(); }
    /** from "far" away towards a point, seen from this side */
    private static void eye(ServerPlayer p, Vec3 at, double far, float yaw, float pitch) { Vec3 e = at.subtract(Vec3.directionFromRotation(pitch, yaw).scale(far)); view(p, e.x, e.y - p.getEyeHeight(), e.z, yaw, pitch); }
    private static Vec3 mid(double x, double y, double z) { return new Vec3(o.getX() + .5 + x, y, o.getZ() + .5 + z); }
    // ---- -PdwShowcase=deep: the four of the Deep Fault, a fight with the Undermaw, and what comes by itself
    private static volatile Vec3 here = Vec3.ZERO, out = new Vec3(0, 0, 1); private static float yaw(Vec3 d) { return (float) Math.toDegrees(Math.atan2(-d.x, d.z)); }
    /** a place for this one, with as much room as can be had on one side */
    private static void find(ServerPlayer p, EntityType<?> t, int y) {
        ServerLevel l = p.serverLevel(); double far = 0; for (int k = 0; k < 60; k++) { Vec3 c = com.daworld.ironstar.world.Deep.spot(l, new Vec3(p.getX(), y, p.getZ()), 0, 40, t, l.random); if (c == null) continue; Vec3 e = c.add(0, 1.8, 0); for (int a = 0; a < 16; a++) { Vec3 d = Vec3.directionFromRotation(0, a * 22.5f); double n = l.clip(new net.minecraft.world.level.ClipContext(e, e.add(d.scale(14)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p)).getLocation().distanceTo(e); if (n > far) { far = n; here = c; out = d; } } } log("a place at {}, {} open", here, far);
    }
    private static <T extends Mob> T pose(ServerPlayer p, EntityType<T> t, float turn) { T m = t.create(p.serverLevel()); float y = yaw(out) + turn; m.moveTo(here.x, here.y, here.z, y, 0); m.setYHeadRot(y); m.yBodyRot = y; m.setNoAi(true); m.setPersistenceRequired(); p.serverLevel().addFreshEntity(m); return m; }
    private static void see(ServerPlayer p, double up, double far, double high) { Vec3 e = here.add(out.scale(far)).add(0, high, 0), d = here.add(0, up, 0).subtract(e); view(p, e.x, e.y - p.getEyeHeight(), e.z, yaw(d), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()))); }
    private static void count(ServerPlayer p, String where) { Map<String, Integer> all = new TreeMap<>(); for (Entity e : p.serverLevel().getAllEntities()) if (e instanceof Mob) all.merge(e.getType().toShortString(), 1, Integer::sum); log("by itself, {}: {}, {} ms a tick", where, all, p.server.getAverageTickTimeNanos() / 1e6); }
    static void deep(Minecraft mc) {
        at(20, () -> { mc.getWindow().setWindowed(1600, 900); mc.options.guiScale().set(3); mc.options.fov().set(70); mc.options.renderDistance().set(10); mc.resizeDisplay(); mc.options.hideGui = true; server(p -> {
            p.server.setDifficulty(Difficulty.NORMAL, true); p.server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, p.server); p.setGameMode(GameType.CREATIVE); dress(p, Tier.FAULT); p.teleportTo(p.server.getLevel(com.daworld.ironstar.world.Deep.KEY), 8.5, 175, 8.5, 0, 0); p.getAbilities().flying = true; p.onUpdateAbilities(); }); });
        at(160, () -> server(p -> { find(p, Reg.BRUTE.get(), 170); pose(p, Reg.DELVER.get(), 24); see(p, .9, 4.6, 1.9); })); at(60, () -> { shot("930_delver"); server(p -> { clear(p); pose(p, Reg.BRUTE.get(), -22); see(p, 1.7, 6.5, 2.4); }); });
        at(50, () -> { shot("931_brute"); server(p -> { clear(p); pose(p, Reg.BRUTE.get(), 160); see(p, 1.7, 6.5, 3); }); }); at(50, () -> { shot("931b_brute_back"); server(p -> { clear(p); Dripfang d = Reg.DRIPFANG.get().create(p.serverLevel()); d.moveTo(here.x, here.y, here.z); d.setPersistenceRequired(); log("hangs {}", d.hang()); p.serverLevel().addFreshEntity(d); double y = d.getY() - here.y; view(p, d.getX() + out.x * 4, d.getY() - 2.6, d.getZ() + out.z * 4, yaw(out.scale(-1)), -24); log("{} above the ground", y); }); });
        at(50, () -> { shot("932_dripfang"); server(p -> { clear(p); pose(p, Reg.DRIPFANG.get(), 20); see(p, 1.2, 4.6, 1.8); }); }); at(50, () -> { shot("932b_dripfang_down"); server(p -> { clear(p); p.getAbilities().flying = true; view(p, p.getX(), com.daworld.ironstar.world.Deep.SHORE + 5, p.getZ(), 0, 10); }); });
        at(80, () -> server(p -> { Undermaw m = Undermaw.wake(p, true); log("wakes: {}", m == null ? null : m.position()); if (m == null) return; here = m.position(); Vec3 d = p.position().subtract(here).multiply(1, 0, 1).normalize(); out = d; see(p, 6, 13, 6); })); at(70, () -> { shot("933_undermaw"); server(p -> { see(p, 8.5, 8, 9.5); }); }); at(30, () -> { shot("933b_undermaw_near"); mc.options.hideGui = false; server(p -> { p.setGameMode(GameType.SURVIVAL); p.setInvulnerable(true); p.getAbilities().mayfly = true; see(p, 6, 12, 5); }); });
        for (int k = 0; k < 14; k++) { int n = k; at(22, () -> { shot("934_fight" + (char) ('a' + n)); server(p -> { for (Undermaw m : p.serverLevel().getEntitiesOfClass(Undermaw.class, p.getBoundingBox().inflate(90))) { log("fight {}: {} for {}, {} away, health {}", n, m.act(), m.since(), (int) m.distanceTo(p), m.getHealth()); if (n % 2 == 1) { here = m.position(); out = p.position().subtract(here).multiply(1, 0, 1).normalize(); p.getAbilities().flying = true; see(p, 6, 12, 5); } } }); }); }
        at(5, () -> { mc.options.hideGui = true; server(p -> { for (Undermaw m : p.serverLevel().getEntitiesOfClass(Undermaw.class, p.getBoundingBox().inflate(90))) m.hurt(p.damageSources().genericKill(), 1e6f); p.setGameMode(GameType.CREATIVE); p.setInvulnerable(false); clear(p); p.server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(true, p.server); view(p, p.getX(), 175, p.getZ(), 0, 0); }); });
        at(300, () -> { shot("935_halls"); server(p -> { count(p, "halls, 15 s"); view(p, p.getX(), 100, p.getZ(), 0, 0); }); }); at(300, () -> server(p -> { count(p, "narrows, 30 s"); view(p, p.getX(), 34, p.getZ(), 0, 0); })); at(300, () -> { log("fps {}", mc.getFps()); server(p -> count(p, "lake, 45 s")); });
        at(5, () -> { mc.options.hideGui = false; log("our pages in the guide: {}", com.daworld.ironstar.client.GuideScreen.openBook(StellarMobs.MODID)); }); for (int k = 0; k < 12; k++) { int n = k; at(8, () -> { shot("940_guide" + (char) ('a' + n)); if (mc.screen != null) mc.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT, 0, 0); }); }
        at(20, () -> { log("DONE"); mc.stop(); });
    }
    static void plan(Minecraft mc) {
        at(20, () -> { mc.getWindow().setWindowed(1600, 900); mc.options.guiScale().set(3); mc.options.fov().set(70); mc.options.renderDistance().set(12); mc.resizeDisplay(); mc.options.hideGui = true; server(p -> {
            p.server.setDifficulty(Difficulty.NORMAL, true); p.server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, p.server); ServerLevel l = p.server.getLevel(Belt.KEY); o = Belt.land(l, 0, 0).above(); p.setGameMode(GameType.CREATIVE); dress(p, Tier.BELT); p.teleportTo(l, o.getX() + .5, o.getY() + 8, o.getZ() + .5, 0, 10); p.getAbilities().flying = true; p.onUpdateAbilities(); }); });
        at(200, () -> server(p -> { double y = o.getY() + 12; put(p.serverLevel(), Reg.WHALE.get(), 0, y, 0, 60, true); eye(p, mid(0, y + 1.2, 0), 13, 170, 14); }));
        at(80, () -> { shot("900_whale"); server(p -> eye(p, mid(0, o.getY() + 13, 0), 13, -30, 22)); }); at(30, () -> { shot("900b_whale"); server(p -> { clear(p); int g = ground(p.serverLevel(), 0, 0); put(p.serverLevel(), Reg.BREATHER.get(), 0, g + 3, 0, 20, true); eye(p, mid(0, g + 4, 0), 7.5, 185, 8); }); });
        at(50, () -> { shot("901_breather"); server(p -> { p.serverLevel().getEntitiesOfClass(Breather.class, new AABB(o).inflate(20)).forEach(b -> b.air(0)); }); }); at(20, () -> { shot("901b_breather_empty"); server(p -> {
            clear(p); ServerLevel l = p.serverLevel(); int g = ground(l, 0, 0); l.setBlock(new BlockPos(o.getX(), g, o.getZ()), Reg6.SHARDS.get().defaultBlockState(), 3); for (int k = 0; k < 4; k++) put(l, Reg.MOTH.get(), k - 1.5, g + 2 + k * .4, 1, k * 90, false); eye(p, mid(0, g + 1.2, 0), 5, 185, 14); }); });
        for (int k = 0; k < 3; k++) { int n = k; at(n == 0 ? 160 : 9, () -> shot("902" + (n == 0 ? "" : "bc".charAt(n - 1)) + "_moth")); }
        at(5, () -> server(p -> { clear(p); ServerLevel l = p.serverLevel(); int g = ground(l, 0, 3); put(l, Reg.STALKER.get(), 0, g, 3, 172, true); eye(p, mid(0, g + 1.9, 3), 5.5, 8, 6); })); at(50, () -> { shot("903_stalker"); server(p -> { int g = ground(p.serverLevel(), 0, 3); eye(p, mid(0, g + 1.9, 3), 5.5, 120, 6); }); });
        at(30, () -> { shot("903b_stalker"); server(p -> { clear(p); ServerLevel l = p.serverLevel(); for (int k = 0; k < 3; k++) { double x = (k - 1) * 1.7, z = 3 + (k == 1 ? -.6 : .4); put(l, Reg.MITE.get(), x, ground(l, x, z), z, 180 + (k - 1) * 28, true); } int g = ground(l, 0, 3); eye(p, mid(0, g + .4, 3), 4, 12, 22); }); });
        at(50, () -> { shot("904_mite"); server(p -> { p.serverLevel().getEntitiesOfClass(Mite.class, new AABB(o).inflate(20)).forEach(m -> m.setYRot(m.getYRot() + 150)); int g = ground(p.serverLevel(), 0, 3); eye(p, mid(0, g + .4, 3), 4, 160, 22); }); }); at(20, () -> shot("904b_mite"));
        // ---- a ride: fed, mounted, forward, up, turn, and off again
        at(5, () -> server(p -> { clear(p); ServerLevel l = p.serverLevel(); Whale w = put(l, Reg.WHALE.get(), 0, o.getY() + 30, 0, 0, false); id = w.getId(); p.getInventory().clearContent(); dress(p, Tier.BELT); p.setGameMode(GameType.SURVIVAL); view(p, w.getX(), w.getY() + 3, w.getZ(), 0, 0); p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Reg6.STAR_DUST.get(), 3)); for (int k = 0; k < 3; k++) p.interactOn(w, net.minecraft.world.InteractionHand.MAIN_HAND); p.interactOn(w, net.minecraft.world.InteractionHand.MAIN_HAND); log("riding: {}", p.getVehicle()); }));
        at(20, () -> { mc.options.hideGui = false; was = mc.player.position(); mc.player.setYRot(40); mc.player.setXRot(0); mc.options.keyUp.setDown(true); }); at(60, () -> { shot("905_ride_first"); Vec3 d = mc.player.position().subtract(was); log("ride in 60 ticks: {} blocks, {}", d.length(), d); mc.options.hideGui = true; mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); was = mc.player.position(); mc.player.setXRot(-30); });
        at(60, () -> { shot("906_ride_up"); Vec3 d = mc.player.position().subtract(was); log("ride up: {}", d); mc.player.setXRot(12); mc.player.setYRot(150); }); at(50, () -> { mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); }); at(10, () -> { shot("907_ride_front"); mc.options.keyUp.setDown(false); mc.options.setCameraType(CameraType.FIRST_PERSON); });
        at(60, () -> server(p -> { was = p.position(); log("on the server: rider {} whale {} riding {}", p.position(), p.getVehicle() == null ? null : p.getVehicle().position(), p.isPassenger()); p.stopRiding(); })); at(60, () -> server(p -> { Entity w = p.serverLevel().getEntity(id); log("got off: player y {}, back of the whale at {}, whale at {}", p.getY(), w == null ? null : w.getBoundingBox().maxY, w == null ? null : w.position()); }));
        // ---- a Stalker behind the back, then in the beam, then behind again; mites
        at(5, () -> server(p -> { clear(p); ServerLevel l = p.serverLevel(); dress(p, Tier.SEALED); p.setHealth(20); view(p, o.getX() + .5, ground(l, 0, 0), o.getZ() + .5, 180, 0); Stalker s = put(l, Reg.STALKER.get(), 0, ground(l, 0, 9), 9, 180, false); id = s.getId(); s.setTarget(p); }));
        for (int k = 0; k < 5; k++) { int n = k; at(n == 0 ? 1 : 10, () -> server(p -> { Entity s = p.serverLevel().getEntity(id); log("stalker behind, {} ticks: {} away, frozen {}, health {}", n * 10, s == null ? -1 : s.distanceTo(p), s instanceof Stalker q && q.frozen(), p.getHealth()); })); }
        at(1, () -> server(p -> { p.setHealth(20); Stalker s = (Stalker) p.serverLevel().getEntity(id); s.moveTo(o.getX() + .5, ground(p.serverLevel(), 0, 6), o.getZ() + 6.5, 180, 0); s.setTarget(p); view(p, o.getX() + .5, ground(p.serverLevel(), 0, 0), o.getZ() + .5, 0, -6); })); at(30, () -> { shot("908_beam"); server(p -> { Stalker s = (Stalker) p.serverLevel().getEntity(id); log("in the beam: {} away, frozen {}, health {}", s.distanceTo(p), s.frozen(), p.getHealth()); view(p, p.getX(), p.getY(), p.getZ(), 180, 0); }); }); at(16, () -> { server(p -> { Stalker s = (Stalker) p.serverLevel().getEntity(id); log("16 ticks after looking away: {} away, health {}", s.distanceTo(p), p.getHealth()); clear(p); p.setHealth(20); view(p, p.getX(), p.getY(), p.getZ(), 0, -6); ServerLevel l = p.serverLevel(); for (int k = 0; k < 3; k++) put(l, Reg.MITE.get(), k - 1, ground(l, k - 1, 5), 5, 180, false).setTarget(p); }); });
        at(1, () -> server(p -> log("power before the mites: {}", Goliath.charge(Goliath.core(p))))); at(25, () -> shot("909_mites")); at(75, () -> server(p -> { log("power after 5 s of mites: {}, health {}", Goliath.charge(Goliath.core(p)), p.getHealth()); clear(p); p.setGameMode(GameType.CREATIVE); dress(p, Tier.BELT); p.server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(true, p.server); view(p, o.getX() + .5, o.getY() + 12, o.getZ() + .5, 0, 20); }));
        // ---- what comes by itself
        for (int k = 1; k <= 2; k++) { int n = k; at(300, () -> { server(p -> { Map<String, Integer> all = new TreeMap<>(); double[] low = {999, 0}; for (Entity e : p.serverLevel().getAllEntities()) if (e instanceof Mob) { all.merge(e.getType().toShortString(), 1, Integer::sum); if (e instanceof Whale) log("a whale at {}, {} away", e.blockPosition(), (int) e.distanceTo(p)); } log("by itself after {} s: {}, {} ms a tick", n * 15, all, p.server.getAverageTickTimeNanos() / 1e6); }); log("fps {}", mc.getFps()); }); }
        at(5, () -> shot("910_view"));
        // ---- our pages in the Gargantua Guide, by the arrow key
        at(5, () -> { mc.options.hideGui = false; log("our pages in the guide: {}", com.daworld.ironstar.client.GuideScreen.openBook(StellarMobs.MODID)); });
        for (int k = 0; k < 7; k++) { int n = k; at(8, () -> { shot("920_guide" + n); if (mc.screen != null) mc.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT, 0, 0); }); }
        at(20, () -> { log("DONE"); mc.stop(); });
    }
}
