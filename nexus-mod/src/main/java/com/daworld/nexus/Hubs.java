package com.daworld.nexus;

import com.daworld.nexus.build.Plan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

/** All the Nexuses of a world, and which blocks belong to which. */
public final class Hubs {
    private static final Map<UUID, Hub> ALL = new LinkedHashMap<>(); private static final Map<ResourceKey<Level>, Map<Long, Hub>> CELLS = new HashMap<>(); private static MinecraftServer server;
    public static MinecraftServer server() { return server; }
    public static Collection<Hub> all() { return ALL.values(); }
    public static Hub get(UUID id) { return id == null ? null : ALL.get(id); }
    /** the one whose controller or tower this block is, or null */
    public static Hub at(Level l, BlockPos p) { Map<Long, Hub> m = l.isClientSide ? null : CELLS.get(l.dimension()); return m == null ? null : m.get(p.asLong()); }
    public static Hub create(UUID owner, String name) { Hub h = new Hub(UUID.randomUUID(), owner, name); h.setLevel(0); ALL.put(h.id, h); return h; }
    static void remove(Hub h) { ALL.remove(h.id); if (server != null) { Path d = dir(h); try (Stream<Path> s = Files.exists(d) ? Files.list(d) : Stream.empty()) { for (Path p : s.toList()) Files.deleteIfExists(p); Files.deleteIfExists(d); } catch (IOException e) { Nexus.LOG.warn("The Nexus could not tidy up {}", d, e); } } }
    private static Path dir(Hub h) { return root(server).resolve(h.id.toString()); }
    private static Path root(MinecraftServer s) { return s.getWorldPath(LevelResource.ROOT).resolve("data").resolve("starnexus"); }

    /** writes down anew which blocks are this one's, and tells pipes to look again */
    public static void claim(Hub h) {
        List<GlobalPos> was = new ArrayList<>(); CELLS.forEach((d, m) -> m.entrySet().removeIf(e -> { if (e.getValue() != h) return false; was.add(GlobalPos.of(d, BlockPos.of(e.getKey()))); return true; }));
        if (h.home != null) { Map<Long, Hub> m = CELLS.computeIfAbsent(h.home.dimension(), k -> new HashMap<>()); m.put(h.home.pos().asLong(), h); if (h.level > 0) for (Towers.Cell c : Towers.of(h.level, h.style).cells()) { BlockPos p = Towers.turn(c, h.facing, h.centre(h.level)); m.put(p.asLong(), h); was.add(GlobalPos.of(h.home.dimension(), p)); } was.add(h.home); } h.hall.claim();
        if (server != null) for (GlobalPos p : was) { var l = server.getLevel(p.dimension()); if (l != null) l.invalidateCapabilities(p.pos()); }
    }
    /** true while the server has trouble keeping up */
    /** only our own checks set this, which run while the server makes new land */ public static boolean calm;
    public static boolean busy(MinecraftServer s) { return !calm && s.getAverageTickTimeNanos() > 40_000_000L; }
    static void forget(Hub h, Plan p) { try { Files.deleteIfExists(dir(h).resolve("plan_" + p.id + ".nbt")); Files.deleteIfExists(dir(h).resolve("plan_" + p.id + ".nbt.old")); } catch (IOException e) { Nexus.LOG.warn("The Nexus could not forget a plan", e); } }
    static void tick(MinecraftServer s) { Crafts.tick(s); if (s == server) { for (Hub h : ALL.values()) h.tick(s); Deeds.tick(s); } }

    static void load(MinecraftServer s) {
        ALL.clear(); CELLS.clear(); Hall.forget(); server = s; Path root = root(s); if (!Files.isDirectory(root)) return; var r = s.registryAccess(); List<Path> dirs; try (Stream<Path> q = Files.list(root)) { dirs = q.filter(Files::isDirectory).toList(); } catch (IOException e) { Nexus.LOG.error("The Nexus could not look through {}", root, e); return; }
        for (Path d : dirs) try {
            CompoundTag t = Disk.read(d.resolve("nexus.nbt")); if (t == null) continue; Hub h = Hub.load(t, r); h.vault.load(d, r); h.scouts.load(d); for (int i = 1; i < 3; i++) if (h.gates[i - 1]) h.scouts(i).load(d); h.dirty = false; ALL.put(h.id, h);
            try (Stream<Path> q = Files.list(d)) { for (Path p : q.filter(x -> x.getFileName().toString().matches("plan_.*\\.nbt")).sorted().toList()) { CompoundTag c = Disk.read(p); if (c != null) h.plans.add(Plan.load(c)); } } claim(h);
        } catch (RuntimeException | IOException e) { Nexus.LOG.error("The Nexus in {} could not be read. Its files are left as they are", d, e); }
        if (!ALL.isEmpty()) Nexus.LOG.info("{} Nexus loaded, {} kinds of things in all", ALL.size(), ALL.values().stream().mapToInt(h -> h.vault.items.size() + h.vault.fluids.size()).sum());
    }
    static void save(MinecraftServer s) { if (s != server) return; var r = s.registryAccess(); for (Hub h : ALL.values()) try { h.save(dir(h), r); } catch (RuntimeException e) { Nexus.LOG.error("The Nexus {} could not be saved", h.id, e); } }
    static void stop(MinecraftServer s) { if (s != server) return; save(s); Disk.finish(); ALL.clear(); CELLS.clear(); Hall.forget(); Crafts.forget(); com.daworld.nexus.scout.Scouts.stop(); server = null; }
}
