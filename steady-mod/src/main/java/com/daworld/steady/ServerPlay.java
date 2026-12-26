package com.daworld.steady;

import com.mojang.authlib.GameProfile;
import com.sun.management.HotSpotDiagnosticMXBean;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.*;
import net.minecraft.network.protocol.game.*;
import net.minecraft.resources.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.lang.management.ManagementFactory;
import java.util.*;
import java.util.regex.Pattern;

/** Development only, on a server of its own, -Dsteadystar.server=true: players made here join, open machines, fight, travel, die and leave, some rounds in a row; then /reload; then the server stops.
 * -Dsteadystar.rounds=5, -Dsteadystar.dump=file. They are answered for like a real game would, but no real game is connected. */
final class ServerPlay {
    private record Step(String what, int ticks, Runnable run) {}
    private record Bot(ServerPlayer[] who, Connection line, EmbeddedChannel wire) {}
    private static final Pattern NOT = Pattern.compile("grave|tomb|tnt|nuke|bomb|warhead|explos|creeper|black_hole|wither|dragon|command|structure|jigsaw|spawner|portal|eater|devour|meteor|debug");
    private static final int ROUNDS = Integer.getInteger("steadystar.rounds", 5), MANY = 3;
    private static final Deque<Step> TODO = new ArrayDeque<>(); private static final List<Bot> BOTS = new ArrayList<>(); private static final List<BlockPos> PLACED = new ArrayList<>();
    private static final Set<String> REFUSED = new TreeSet<>(); private static int wait = 200, opened; private static MinecraftServer s;

    static void init() {
        if (REAL > 0) { real(); return; }
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> { s = e.getServer(); try { plan(); } catch (Throwable t) { log("FAILED {}", t.toString()); s.halt(false); } });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (s == null) return; for (Bot b : List.copyOf(BOTS)) answer(b);
            if (wait-- > 0) return; Step n = TODO.poll(); if (n == null) { s.halt(false); s = null; return; }
            SteadyStar.LOG.debug("STEADY-STEP {}", n.what); wait = n.ticks; try { n.run.run(); } catch (Throwable t) { refused(n.what, t); }
        });
    }
    /** -Dsteadystar.real=3: waits for a real game that comes and goes this often (Tour with -Dsteadystar.join), shows it around, and stops */
    private static final int REAL = Integer.getInteger("steadystar.real", 0); private static int left, old;
    private static void real() {
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> { s = e.getServer(); run("gamerule keepInventory true", "gamerule doImmediateRespawn true"); log("waiting"); });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) -> { log("{} came in", e.getEntity().getScoreboardName()); wait = 200;
            step("creative", 20, () -> run("gamemode creative @a", "effect give @a minecraft:slow_falling infinite")); for (String k : new String[]{"the_nether", "the_end", "overworld"}) step("go to " + k, 160, () -> run("execute in minecraft:" + k + " run tp @a 8 140 8"));
            List<ResourceKey<Level>> all = s.levelKeys().stream().filter(k -> !k.location().getNamespace().equals("minecraft") && !k.location().getPath().contains("orbit")).sorted(Comparator.comparing(k -> k.location().toString())).toList(); for (int i = 0; i < all.size(); i += 4) { var k = all.get(i); step("go to " + k.location(), 120, () -> run("execute in " + k.location() + " run tp @a 8 140 8")); }
            step("back", 100, () -> run("execute in overworld run tp @a 8 140 8")); step("die", 100, () -> run("gamemode survival @a", "kill @a")); step("bye", 1, () -> run("tellraw @a \"STEADY bye\"")); });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> { TODO.clear(); left++; wait = 200; step("look", 1, () -> { stage("real game left, " + left); if (left >= REAL) { write(); log("DONE"); s.halt(false); s = null; } }); });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> { if (s == null) return; if (s.getPlayerCount() > 0) old = 0; if (++old > 20 * 60 * 6) { log("FAILED nobody came"); s.halt(false); s = null; return; } if (wait-- > 0) return; Step n = TODO.poll(); if (n == null) return; SteadyStar.LOG.info("STEADY-STEP {}", n.what); wait = n.ticks; try { n.run.run(); } catch (Throwable t) { refused(n.what, t); } });
    }
    private static void plan() {
        run("gamerule doMobSpawning false", "gamerule keepInventory true", "gamerule mobGriefing false", "gamerule randomTickSpeed 0", "difficulty easy");
        step("empty", 1, () -> stage("before anyone came")); step("a floor", 20, () -> { run("forceload add 0 0 175 95"); }); step("a floor", 40, () -> { for (int x = 0; x < 176; x += 16) run("fill " + x + " 200 0 " + (x + 15) + " 200 95 minecraft:stone"); });
        Map<String, List<Block>> by = new TreeMap<>(); for (Block b : BuiltInRegistries.BLOCK) { ResourceLocation id = BuiltInRegistries.BLOCK.getKey(b); if (b instanceof EntityBlock && !NOT.matcher(id.getPath()).find()) by.computeIfAbsent(id.getNamespace(), k -> new ArrayList<>()).add(b); }
        for (var e : by.entrySet()) step("place " + e.getKey(), 1, () -> {
            ServerLevel l = s.overworld(); int got = 0, tried = 0, jump = Math.max(1, e.getValue().size() / 24);
            for (int i = 0; i < e.getValue().size() && got < 3 && tried < 24; i += jump, tried++) { int n = PLACED.size(); BlockPos p = new BlockPos(2 + n % 43 * 4, 201, 2 + n / 43 * 4);
                try { l.setBlock(p, e.getValue().get(i).defaultBlockState(), 3); if (l.getBlockEntity(p) instanceof MenuProvider || tried == 0 && l.getBlockEntity(p) != null) { got++; PLACED.add(p); } else l.setBlock(p, Blocks.AIR.defaultBlockState(), 2); } catch (Throwable t) { refused("place " + e.getValue().get(i), t); } }
        });
        List<ResourceKey<Level>> to = s.levelKeys().stream().filter(k -> !k.location().getPath().contains("orbit")).sorted(Comparator.comparing(k -> k.location().toString())).toList();
        List<EntityType<?>> mobs = new ArrayList<>(); Map<String, Integer> n = new HashMap<>(); for (EntityType<?> t : BuiltInRegistries.ENTITY_TYPE) { ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(t); if (t.getCategory() != MobCategory.MISC && !NOT.matcher(id.getPath()).find() && n.merge(id.getNamespace(), 1, Integer::sum) <= 2) mobs.add(t); }
        for (int r = 1; r <= ROUNDS; r++) { int round = r;
            for (int i = 0; i < MANY; i++) { int k = i; step("join", 20, () -> join("Guest" + k)); }
            step("open the machines", 1, () -> { List<Step> more = new ArrayList<>(); for (BlockPos p : PLACED) more.add(new Step("open " + p, 1, () -> all(w -> { w.closeContainer(); w.teleportTo(s.overworld(), p.getX() + .5, 202.2, p.getZ() - 1.2, 0, 0);
                w.gameMode.useItemOn(w, s.overworld(), w.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(p), Direction.NORTH, p, false)); if (w.containerMenu != w.inventoryMenu) opened++; }))); Collections.reverse(more); more.forEach(TODO::addFirst); });
            step("close", 20, () -> { log("machines {}, windows opened {}", PLACED.size(), opened); opened = 0; all(w -> { w.closeContainer(); w.teleportTo(s.overworld(), 160, 202, 80, 0, 0); }); });
            for (EntityType<?> t : mobs) step("creature " + t, 1, () -> { Entity e = t.create(s.overworld()); if (e == null || e instanceof LivingEntity v && v.getLootTable() == null) return;      /* a sheep of Dyenamics without a colour: the game would go down when it dies */ int q = TODO.size(); e.moveTo(120 + q * 3 % 40, 201, 60 + q * 7 % 32); s.overworld().addFreshEntity(e); });
            step("they fight", 200, () -> { }); step("they win", 40, () -> { List<Entity> all = new ArrayList<>(); s.overworld().getAllEntities().forEach(all::add); ServerPlayer w = BOTS.isEmpty() ? null : BOTS.getFirst().who[0];
                for (Entity e : all) if (e instanceof LivingEntity v && !(e instanceof ServerPlayer)) try { if (v.getLootTable() == null) v.discard(); else { if (w != null) v.hurt(s.overworld().damageSources().playerAttack(w), 100000); if (v.isAlive()) v.discard(); } } catch (Throwable t) { refused("kill " + e.getType(), t); e.discard(); } });
            step("sweep", 5, () -> { List<Entity> all = new ArrayList<>(); s.overworld().getAllEntities().forEach(all::add); for (Entity e : all) if (!(e instanceof ServerPlayer)) e.discard(); }); step("look", 1, () -> stage("round " + round + ", after machines and creatures"));
            for (ResourceKey<Level> k : to) step("go to " + k.location(), 40, () -> { ServerLevel l = s.getLevel(k); if (l != null) all(w -> w.teleportTo(l, 8, 140, 8, 0, 0)); });
            step("back", 40, () -> all(w -> w.teleportTo(s.overworld(), 160, 202, 80, 0, 0)));
            for (int i = 0; i < 2; i++) { step("die", 30, () -> all(w -> { w.setGameMode(GameType.SURVIVAL); w.hurt(w.damageSources().genericKill(), Float.MAX_VALUE); })); step("come back", 40, () -> all(w -> w.connection.handleClientCommand(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN)))); }
            step("leave", 160, () -> { for (Bot b : List.copyOf(BOTS)) { b.who[0].connection.disconnect(Component.literal("bye")); BOTS.remove(b); } }); step("look", 1, () -> stage("round " + round + ", everyone left"));
        }
        for (int i = 1; i < 4; i++) { int k = i; step("reload", 400, () -> run("reload")); step("look", 1, () -> stage("reload " + k)); }
        step("write", 1, () -> { write();
            log("refused {}: {}", REFUSED.size(), REFUSED); log("DONE"); });
    }
    private static void write() { String f = System.getProperty("steadystar.dump"); if (f != null) try { new java.io.File(f).delete(); ManagementFactory.newPlatformMXBeanProxy(ManagementFactory.getPlatformMBeanServer(), "com.sun.management:type=HotSpotDiagnostic", HotSpotDiagnosticMXBean.class).dumpHeap(f, true); log("memory written down"); } catch (Exception x) { log("FAILED {}", x.toString()); } }
    private static void join(String name) {
        CommonListenerCookie c = CommonListenerCookie.createInitial(new GameProfile(UUIDUtil.createOfflinePlayerUUID(name), name), false); ServerPlayer p = new ServerPlayer(s, s.overworld(), c.gameProfile(), c.clientInformation());
        Connection line = new Connection(PacketFlow.SERVERBOUND); EmbeddedChannel wire = new EmbeddedChannel(line); NetworkRegistry.configureMockConnection(line);
        Bot b = new Bot(new ServerPlayer[]{p}, line, wire); s.getPlayerList().placeNewPlayer(line, p, c); BOTS.add(b); p.setGameMode(GameType.CREATIVE); p.teleportTo(s.overworld(), 160, 202, 80, 0, 0);
    }
    /** what a real game sends back: I am still here, I am where you put me, more land please */
    private static void answer(Bot b) {
        ServerPlayer now = s.getPlayerList().getPlayer(b.who[0].getUUID()); if (now == null) { BOTS.remove(b); log("{} was sent away", b.who[0].getScoreboardName()); return; } b.who[0] = now; var l = now.connection;
        try { for (Object m; (m = b.wire.readOutbound()) != null; ) one(l, m); b.line.tick(); } catch (Throwable t) { refused("answer", t); }
    }
    private static void one(net.minecraft.server.network.ServerGamePacketListenerImpl l, Object m) {
        switch (m) {
            case ClientboundBundlePacket p -> p.subPackets().forEach(x -> one(l, x));
            case ClientboundKeepAlivePacket p -> l.handleKeepAlive(new ServerboundKeepAlivePacket(p.getId()));
            case ClientboundPlayerPositionPacket p -> l.handleAcceptTeleportPacket(new ServerboundAcceptTeleportationPacket(p.getId()));
            case ClientboundChunkBatchFinishedPacket p -> l.handleChunkBatchReceived(new ServerboundChunkBatchReceivedPacket(9));
            default -> { }
        }
    }
    private static void all(java.util.function.Consumer<ServerPlayer> what) { for (Bot b : List.copyOf(BOTS)) try { what.accept(b.who[0]); } catch (Throwable t) { refused("player", t); } }
    private static void refused(String what, Throwable t) { StackTraceElement[] at = t.getStackTrace(); if (REFUSED.add(what + ": " + t + (at.length > 0 ? " at " + at[0] : ""))) SteadyStar.LOG.warn("STEADY-STEP {} refused", what, t); }
    private static void step(String what, int ticks, Runnable r) { TODO.add(new Step(what, ticks, r)); }
    private static void stage(String w) { log("{}: {} MB used, still held: {}, players {}", w, used(), Leaks.short_(), s.getPlayerCount()); }
    private static long used() { for (int i = 0; i < 4; i++) { System.gc(); try { Thread.sleep(300); } catch (InterruptedException ignored) { } } var r = Runtime.getRuntime(); return (r.totalMemory() - r.freeMemory()) >> 20; }
    private static void log(String t, Object... a) { SteadyStar.LOG.info("STEADY server: " + t, a); }
    private static void run(String... c) { for (String x : c) s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), x); }
}
