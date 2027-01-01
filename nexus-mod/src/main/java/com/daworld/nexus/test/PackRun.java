package com.daworld.nexus.test;

import com.daworld.nexus.Nexus;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.*;

/** Development only: /nexuschecks runs our checks on a real server with a whole pack, where the game leaves its own test command out. */
@EventBusSubscriber(modid = "starnexus")
public final class PackRun {
    private static List<GameTestInfo> all = List.of(); private static boolean told;
    @SubscribeEvent static void on(RegisterCommandsEvent e) {
        if (!Boolean.getBoolean("starnexus.checks")) return;
        e.getDispatcher().register(Commands.literal("nexuschecks").requires(s -> s.hasPermission(2)).executes(c -> {
            ServerLevel l = c.getSource().getLevel(); GameTestRegistry.register(NexusTests.class); GameTestRegistry.register(HallTests.class); told = false; all = GameTestRegistry.getAllTestFunctions().stream().filter(f -> f.structureName().startsWith("starnexus")).map(f -> new GameTestInfo(f, Rotation.NONE, l, RetryOptions.noRetries())).toList();
            if (Boolean.getBoolean("starnexus.scouts")) { told = true; return 1; } GameTestRunner r = GameTestRunner.Builder.fromInfo(all, l).newStructureSpawner(new StructureGridSpawner(new BlockPos(3000, 230, 3000), 4, false)).build(); r.start(); Nexus.LOG.info("CHECKS begun: {}", all.size()); return all.size();
        }));
    }
    /** every tick that takes long, and what the server was busy with in it */
    private static volatile long began; private static Thread watch;
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST) static void began(ServerTickEvent.Pre e) {
        began = System.nanoTime(); if (watch != null || !Boolean.getBoolean("starnexus.checks")) return; Thread main = Thread.currentThread(); watch = new Thread(() -> { long of = 0; int n = 0; Map<String, Integer> in = new HashMap<>();
            while (true) { try { Thread.sleep(20); } catch (InterruptedException x) { return; } long b = began; if (b != of) { if (n >= 15) Nexus.LOG.info("STALL {} ms and more: {}", n * 20, in.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(14).map(x -> x.getValue() * 100 / Math.max(1, in.getOrDefault("", 1)) + "% " + x.getKey()).toList()); of = b; n = 0; in.clear(); }
                if (System.nanoTime() - b < 60_000_000) continue; n++; in.merge("", 1, Integer::sum); Set<String> had = new HashSet<>(); for (var f : main.getStackTrace()) { String c = f.getClassName(); if (!c.startsWith("java") && !c.startsWith("jdk") && !c.startsWith("net.minecraft.server.MinecraftServer") && had.add(c + "." + f.getMethodName())) in.merge(c + "." + f.getMethodName(), 1, Integer::sum); } } }, "stall watch"); watch.setDaemon(true); watch.start();
    }
    /** what scouts find beside what the game's own search finds */
    private static final String[] LOOK = {"minecraft:village_plains", "minecraft:pillager_outpost", "minecraft:ancient_city", "minecraft:desert_pyramid", "minecraft:trial_chambers", "~minecraft:desert", "~minecraft:deep_dark", "~minecraft:mushroom_fields", "1|minecraft:fortress", "1|minecraft:bastion_remnant", "1|~minecraft:warped_forest", "2|minecraft:end_city", "2|~minecraft:end_highlands"}; private static final Map<String, Double> NEAR = new HashMap<>(); private static int look = -1; private static com.daworld.nexus.Hub scout; private static long since;
    private static void scouts(net.minecraft.server.MinecraftServer s) {
        ServerLevel l = s.overworld(); if (look < 0) { BlockPos at = new BlockPos(1000 + 64 * (int) (System.currentTimeMillis() / 60_000 % 500), 250, 2000); l.getChunk(at); scout = NexusTests.nexus(l, at, 3, java.util.UUID.randomUUID()); com.daworld.nexus.Hubs.all().forEach(h -> h.on[1] = h == scout); scout.gates[0] = scout.gates[1] = true; for (String w : LOOK) if (!w.contains("~")) { int g = w.charAt(1) == '|' ? w.charAt(0) - '0' : 0; var q = scout.scouts(g); truth(s.getLevel(q.world()), q.mid(), w.substring(w.indexOf('|') + 1)); } look = 0; ask(s); return; } if (look >= LOOK.length) return; scout.energy = scout.maxEnergy();
        boolean over = cur().scouts.stream().noneMatch(q -> !q.seeks.isEmpty() && !q.found); if (!over && System.nanoTime() - since < 60e9) return; var got = over ? cur().last : null; double took = (System.nanoTime() - since) / 1e9; BlockPos h = cur().mid(); Double near = NEAR.get(what()); Nexus.LOG.info("SCOUT {}: {} blocks away after {} s{}; nearest real one among the places looked at: {}", LOOK[look], got == null ? "none" : (int) Math.hypot(got.x() - h.getX(), got.z() - h.getZ()), String.format("%.1f", took), over ? "" : " (not done)", near == null ? "none" : near.intValue()); if (got != null && what().startsWith("~")) { var k = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, net.minecraft.resources.ResourceLocation.parse(what().substring(1))); var g = s.getLevel(cur().world()).findClosestBiome3d(x -> x.is(k), h, 4096, 32, 64); Nexus.LOG.info("SCOUT the game's own search: {}", g == null ? "none" : (int) Math.hypot(g.getFirst().getX() - h.getX(), g.getFirst().getZ() - h.getZ())); } look++; if (look < LOOK.length) ask(s); else Nexus.LOG.info("SCOUT over, {} tiles mapped", cur().tiles);
    }
    /** the nearest places one by one: what scouts say, and what really stands there once the game has worked it out */
    private static void truth(ServerLevel l, BlockPos at, String what) {
        int right = 0, wrong = 0, skipped = 0, real = 0, n = 0; long quick = 0, full = 0, t; int hx = at.getX() >> 4, hz = at.getZ() >> 4; var reg = l.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE); var want = reg.get(net.minecraft.resources.ResourceLocation.parse(what));
        for (var h : com.daworld.nexus.scout.Scouts.sets(l)) { if (h.value().structures().stream().noneMatch(e -> e.structure().value() == want)) continue; var cs = new ArrayList<>(com.daworld.nexus.scout.Scouts.chunks(l, h.value(), hx - 400, hz - 400, 800)); cs.sort(Comparator.comparingDouble(c -> Math.hypot(net.minecraft.world.level.ChunkPos.getX(c) - hx, net.minecraft.world.level.ChunkPos.getZ(c) - hz)));
            for (long c : cs.subList(0, Math.min(60, cs.size()))) { var p = new net.minecraft.world.level.ChunkPos(c); t = System.nanoTime(); boolean m = com.daworld.nexus.scout.Scouts.might(l, h.value(), p, what); quick += System.nanoTime() - t; t = System.nanoTime(); boolean st = com.daworld.nexus.scout.Scouts.real(l, h.value(), p, what) != null; full += System.nanoTime() - t; var start = l.getChunk(p.x, p.z, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS).getStartForStructure(want); boolean is = start != null && start.isValid(); n++; if (is) { real++; NEAR.merge(what, Math.hypot(p.getMiddleBlockX() - at.getX(), p.getMiddleBlockZ() - at.getZ()), Math::min); } if (is != st) Nexus.LOG.info("SCOUT differs {}: at {}, {} the scout says {}, the world {}", what, p.getMiddleBlockX(), p.getMiddleBlockZ(), st, is); if (is && !m) skipped++; if (st == is) right++; else wrong++; } }
        Nexus.LOG.info("SCOUT truth {}: {} places, {} real; quick look missed {}; full look right {}, wrong {}; {} ms and {} ms each", what, n, real, skipped, right, wrong, String.format("%.2f", quick / 1e6 / Math.max(1, n)), String.format("%.2f", full / 1e6 / Math.max(1, n)));
    }
    private static com.daworld.nexus.scout.Scouts cur() { String w = LOOK[Math.min(look, LOOK.length - 1)]; return scout.scouts(w.charAt(1) == '|' ? w.charAt(0) - '0' : 0); }
    private static String what() { return LOOK[look].substring(LOOK[look].indexOf('|') + 1); }
    private static void ask(net.minecraft.server.MinecraftServer s) { since = System.nanoTime(); cur().last = null; cur().scouts.forEach(q -> { q.seeks = ""; q.found = q.flies = false; }); var no = cur().seek(s, what()); if (no != null) Nexus.LOG.info("SCOUT {}: {}", LOOK[look], no.getString()); }
    @SubscribeEvent static void tick(ServerTickEvent.Post e) {
        if (told) { scouts(e.getServer()); return; }
        if (all.isEmpty() || told) return; if (FMLLoader.isProduction()) GameTestTicker.SINGLETON.tick();
        if (all.stream().allMatch(GameTestInfo::isDone)) { told = true; for (GameTestInfo i : all) if (i.hasFailed()) Nexus.LOG.error("CHECKS failed {}", i.getTestName(), i.getError()); Nexus.LOG.info("CHECKS over: {} passed, {} failed", all.stream().filter(GameTestInfo::hasSucceeded).count(), all.stream().filter(GameTestInfo::hasFailed).count()); }
    }
    /** says what a server waits for when it doesn't close */
    @SubscribeEvent static void stopping(net.neoforged.neoforge.event.server.ServerStoppingEvent e) {
        var s = e.getServer(); Thread t = new Thread(() -> { try { Thread.sleep(15000); for (ServerLevel l : s.getAllLevels()) { var m = l.getChunkSource().chunkMap; StringBuilder b = new StringBuilder(); for (Class<?> c = m.getClass(); c != null && c != Object.class; c = c.getSuperclass()) for (var f : c.getDeclaredFields()) { if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue; try { f.setAccessible(true); Object o = f.get(m); int n = o instanceof Map<?, ?> q ? q.size() : o instanceof Collection<?> q ? q.size() : -1; if (n > 0) { b.append(f.getName()).append(' ').append(n).append("; "); if (n < 40 && o instanceof it.unimi.dsi.fastutil.longs.Long2ObjectMap<?> q) for (long k : q.keySet()) { var p = new net.minecraft.world.level.ChunkPos(k); b.append(p).append(' ').append(l.getChunkSource().getChunkDebugData(p)).append(", "); } } } catch (ReflectiveOperationException | RuntimeException x) { b.append(f.getName()).append(" ? "); } }
            Nexus.LOG.error("CLOSING still waits, {}: {}", l.dimension().location(), b); } } catch (InterruptedException x) { } }, "Nexus closing check"); t.setDaemon(true); t.start();
    }
}
