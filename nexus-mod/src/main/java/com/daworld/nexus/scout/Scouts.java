package com.daworld.nexus.scout;

import com.daworld.nexus.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Path;
import java.util.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import java.util.concurrent.*;

/**
 * The scouts read the land from the seed of the world, on a thread of their own, so nothing is loaded and nobody waits for them.
 * What others have built out there they can't see. The map is made of tiles of 8 by 8 chunks with 4 by 4 dots each.
 */
public final class Scouts {
    public static final int TILE = 8, DOTS = 4; public record Spot(String what, int x, int z) { }
    public static final class Scout { public int tx, tz, wait; public double head; public String seeks = ""; public boolean flies, found; public int until, whole; }
    private final Hub hub; public int side; /** which biome each dot is, 0 unknown */ public byte[] map = new byte[0]; public final List<String> palette = new ArrayList<>(List.of("")); public final List<Spot> spots = new ArrayList<>(); public final List<Scout> scouts = new ArrayList<>(); public String dim = ""; public int cx, cz, tiles; public long version; private boolean dirty; private final Queue<Runnable> results = new ConcurrentLinkedQueue<>(); private int working; private boolean[] taken = new boolean[0];
    /** tiles that changed, oldest first, for whoever has the map open */ public final ArrayList<Integer> log = new ArrayList<>(); public Spot last; public String nothing = "";
    /** the world behind which small portal they look at: 0 the Nether, 1 the End, -1 the world the Nexus stands in */ public final int gate;
    public Scouts(Hub h, int gate) { hub = h; this.gate = gate; }
    public static final List<ResourceKey<Level>> BEYOND = List.of(Level.NETHER, Level.END);
    private static final String[] COST = {"minecraft:obsidian 14, minecraft:nether_bricks 16, minecraft:crying_obsidian 4, ironstar:nightsteel_plate 8, ironstar:dusk_processor 2", "minecraft:end_stone_bricks 16, minecraft:purpur_block 8, minecraft:ender_eye 4, starwrought:void_alloy 4, ironstar:dusk_processor 4"};
    /** what a portal is made of */
    public static Map<net.minecraft.world.item.Item, Integer> cost(int gate) { return com.daworld.nexus.Tier.list(COST[gate]); }
    public ResourceKey<Level> world() { return gate < 0 ? hub.home.dimension() : BEYOND.get(gate); }
    /** the middle of their map: the Nexus, where one would come out in the Nether, or the island of the dragon */
    public BlockPos mid() {
        BlockPos h = hub.home.pos(); if (gate < 0) return h; if (gate == 1) return new BlockPos(0, 64, 0); MinecraftServer s = com.daworld.nexus.Hubs.server(); ServerLevel a = s == null ? null : s.getLevel(hub.home.dimension()), b = s == null ? null : s.getLevel(world()); if (a == null || b == null) return h;
        double q = net.minecraft.world.level.dimension.DimensionType.getTeleportationScale(a.dimensionType(), b.dimensionType()); return BlockPos.containing(h.getX() * q, 64, h.getZ() * q);
    }
    /** they fly to the far place itself, or through their portal */
    private void fly(Vec3 to) { hub.fly(1, gate < 0 ? to : hub.gate(gate).add(0, -1.1, 0), null); }

    private static ExecutorService mind; private static volatile boolean busy, over;
    private static synchronized ExecutorService mind() { if (mind == null || mind.isShutdown()) { mind = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "Nexus scouts"); t.setDaemon(true); t.setPriority(Thread.MIN_PRIORITY); return t; }); } return mind; }
    /** The game can hang when it closes while a chunk is still being planned. So nothing new is asked for once it closes, and all that was asked for is finished first; the worlds need their own work done for that */
    private static final Set<CompletableFuture<?>> ASKING = new HashSet<>();
    private static <T> CompletableFuture<T> ask(java.util.function.Supplier<CompletableFuture<T>> what) { synchronized (ASKING) { if (over) return null; var a = what.get(); ASKING.removeIf(CompletableFuture::isDone); ASKING.add(a); return a; } }
    public static void closing(MinecraftServer s) {
        List<CompletableFuture<?>> left; synchronized (ASKING) { over = true; left = List.copyOf(ASKING); } if (left.isEmpty()) return; long end = System.nanoTime() + 15_000_000_000L, calm = 0;
        while (System.nanoTime() < end) { boolean did = false; for (ServerLevel l : s.getAllLevels()) while (l.getChunkSource().pollTask()) did = true; if (did || !left.stream().allMatch(CompletableFuture::isDone)) calm = 0; else if (++calm > 20) return; if (!did) java.util.concurrent.locks.LockSupport.parkNanos(2_000_000L); }
        Nexus.LOG.warn("A scout of the Nexus still waits for the world while it closes");
    }
    public static synchronized void stop() { over = true; if (mind != null) { mind.shutdownNow(); try { mind.awaitTermination(5, TimeUnit.SECONDS); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } } mind = null; SEARCHES.clear(); ASKED.clear(); over = false; synchronized (ASKING) { ASKING.clear(); } }
    private static void breathe() { while (busy && !over) try { Thread.sleep(50); } catch (InterruptedException e) { return; } }

    /** Working out one building can be heavy with many mods, for the memory more than for the time. So it rests much longer than it worked: at most an eighth of one core, or a third while someone waits for an answer */
    private static void rest(long began, int times) { long ms = (System.nanoTime() - began) * times / 1_000_000; if (ms <= 0) return; try { for (long left = Math.min(ms, 2000); left > 0 && (searching || SEARCHES.isEmpty()); left -= 25) Thread.sleep(Math.min(left, 25)); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } }
    /** what players wait for goes before the mapping, which steps aside in the middle of a tile */
    private static final Queue<Runnable> SEARCHES = new ConcurrentLinkedQueue<>(); private static volatile boolean searching;
    private static void searches() { if (searching) return; for (Runnable r; !over && (r = SEARCHES.poll()) != null; ) { searching = true; try { r.run(); } finally { searching = false; } } }
    /** a quick look whether any of these could stand in that chunk at all, by the land in and around it from deep down to high up. Around it, as the middle of a wide building may lie beside its chunk */
    public static boolean might(ServerLevel l, StructureSet s, ChunkPos c, String only) {
        var src = l.getChunkSource().getGenerator().getBiomeSource(); var smp = l.getChunkSource().randomState().sampler(); Set<Holder<Biome>> land = new HashSet<>(); int low = QuartPos.fromBlock(l.getMinBuildHeight() + 16), high = QuartPos.fromBlock(high(l)); for (int i = -3; i <= 4; i++) for (int j = -3; j <= 4; j++) for (int y : new int[]{low, 0, QuartPos.fromBlock(40), QuartPos.fromBlock(70), high}) land.add(src.getNoiseBiome(QuartPos.fromSection(c.x) + i * 3, y, QuartPos.fromSection(c.z) + j * 3, smp));
        for (var e : s.structures()) if ((only == null || e.structure().unwrapKey().filter(x -> x.location().toString().equals(only)).isPresent()) && land.stream().anyMatch(e.structure().value().biomes()::contains)) return true; return false;
    }
    public int across() { return side * DOTS; }
    /** starts anew when the Nexus was moved, and grows with the tier */
    private void fit() {
        int want = hub.tier().map * 2 / TILE, x = Math.floorDiv(mid().getX() >> 4, TILE), z = Math.floorDiv(mid().getZ() >> 4, TILE); String d = world().location().toString(); if (side == want && d.equals(dim) && x == cx && z == cz) { crew(); return; }
        byte[] old = map; int os = side, dx = x - cx, dz = z - cz; boolean same = d.equals(dim); side = want; map = new byte[across() * across()]; taken = new boolean[side * side]; tiles = 0;
        if (same && os > 0) for (int tz = 0; tz < side; tz++) for (int tx = 0; tx < side; tx++) { int ox = tx - side / 2 + dx + os / 2, oz = tz - side / 2 + dz + os / 2; if (ox < 0 || oz < 0 || ox >= os || oz >= os || old[(oz * DOTS) * os * DOTS + ox * DOTS] == 0) continue; for (int k = 0; k < 16; k++) map[(tz * DOTS + k / 4) * across() + tx * DOTS + k % 4] = old[(oz * DOTS + k / 4) * os * DOTS + ox * DOTS + k % 4]; taken[tz * side + tx] = true; tiles++; }
        else { palette.clear(); palette.add(""); spots.clear(); last = null; } dim = d; cx = x; cz = z; scouts.clear(); log.clear(); version++; dirty = true; crew();
    }
    private void crew() { int n = gate >= 0 ? 2 : hub.level == 3 ? 6 : 3; while (scouts.size() < n) { Scout s = new Scout(); s.head = scouts.size() * Math.PI * 2 / n + .4; s.tx = s.tz = side / 2; s.wait = 20 * scouts.size(); scouts.add(s); } if (taken.length != side * side) { taken = new boolean[side * side]; tiles = 0; for (int i = 0; i < taken.length; i++) if (map[(i / side * DOTS) * across() + i % side * DOTS] != 0) { taken[i] = true; tiles++; } } }
    public void tick(MinecraftServer s) {
        fit(); busy = Hubs.busy(s); for (Runnable r; (r = results.poll()) != null; ) r.run(); if (busy) return; ServerLevel l = s.getLevel(world()); if (l == null) return;
        for (Scout q : scouts) {
            if (!q.seeks.isEmpty()) { if (q.found && s.getTickCount() >= q.until) { if (last != null) { tell(s, last); } else nothing = q.seeks; q.seeks = ""; q.flies = q.found = false; q.wait = 40; version++; } continue; }
            if (--q.wait > 0 || working >= 4) continue; int t = next(q); if (t < 0) { q.flies = false; q.wait = 200; continue; } if (!q.flies || s.getTickCount() % 60 == 0) fly(new Vec3((cx + t % side - side / 2 + .5) * TILE * 16, hub.home.pos().getY() + 30, (cz + t / side - side / 2 + .5) * TILE * 16)); q.flies = true; q.wait = 20; q.tx = t % side; q.tz = t / side; taken[t] = true; working++; read(l, t);
        }
    }
    /** the nearest tile nobody has been to, near home first and then along its own way */
    private int next(Scout q) {
        int best = -1; double b = 1e9, hx = Math.cos(q.head), hz = Math.sin(q.head); for (int i = 0; i < taken.length; i++) { if (taken[i]) continue; double x = i % side - side / 2., z = i / side - side / 2., r = Math.hypot(x, z); if (r > side / 2.) continue; double d = r - (x * hx + z * hz) * .55 + Math.hypot(i % side - q.tx, i / side - q.tz) * .35; if (d < b) { b = d; best = i; } } return best;
    }
    private void read(ServerLevel l, int t) {
        int bx = (cx + t % side - side / 2) * TILE, bz = (cz + t / side - side / 2) * TILE; long at = version; String d = dim; int sd = side;
        mind().execute(() -> {
            String[] got = new String[16]; List<Spot> seen = new ArrayList<>(); try {
                breathe(); var gen = l.getChunkSource().getGenerator(); var src = gen.getBiomeSource(); var smp = l.getChunkSource().randomState().sampler(); int y = QuartPos.fromBlock(high(l));
                for (int k = 0; k < 16; k++) got[k] = src.getNoiseBiome(QuartPos.fromSection(bx + k % 4 * 2 + 1), y, QuartPos.fromSection(bz + k / 4 * 2 + 1), smp).unwrapKey().map(q -> q.location().toString()).orElse("minecraft:plains");
                for (Holder<StructureSet> h : sets(l)) for (long c : chunks(l, h.value(), bx, bz, TILE)) { if (over) return; if (!hub.on[1]) { results.add(() -> { working--; if (d.equals(dim) && sd == side) taken[t] = false; }); return; } searches(); breathe(); long b = System.nanoTime(); Spot p = might(l, h.value(), new ChunkPos(c), null) ? real(l, h.value(), new ChunkPos(c), null) : null; if (p != null) seen.add(p); rest(b, 7); }
            } catch (RuntimeException e) { Nexus.LOG.warn("A scout of the Nexus could not read the land at {}, {}", bx * 16, bz * 16, e); if (got[0] == null) Arrays.fill(got, "minecraft:plains"); for (int k = 0; k < 16; k++) if (got[k] == null) got[k] = got[0]; }
            results.add(() -> { working--; if (!d.equals(dim) || sd != side) return; int px = t % side * DOTS, pz = t / side * DOTS; for (int k = 0; k < 16; k++) { int c = palette.indexOf(got[k]); if (c < 0) { if (palette.size() < 250) { palette.add(got[k]); c = palette.size() - 1; } else c = 1; } map[(pz + k / 4) * across() + px + k % 4] = (byte) c; } for (Spot p : seen) if (!spots.contains(p) && spots.size() < 4000) spots.add(p); tiles++; log.add(t); version++; dirty = true; });
        });
    }
    /** how high to ask for the biome: over the hills where there is a sky, in the middle where there is a roof */
    private static int high(ServerLevel l) { return l.dimensionType().hasCeiling() ? 64 : Math.min(l.getMaxBuildHeight() - 16, 180); }
    public static List<Holder<StructureSet>> sets(ServerLevel l) { return l.getChunkSource().getGeneratorState().possibleStructureSets().stream().filter(h -> h.value().placement() instanceof RandomSpreadStructurePlacement).toList(); }
    public static List<Long> chunks(ServerLevel l, StructureSet s, int bx, int bz, int n) {
        var p = (RandomSpreadStructurePlacement) s.placement(); var st = l.getChunkSource().getGeneratorState(); long seed = st.getLevelSeed(); int sp = p.spacing(); List<Long> r = new ArrayList<>();
        for (int z = Math.floorDiv(bz, sp); z <= Math.floorDiv(bz + n - 1, sp); z++) for (int x = Math.floorDiv(bx, sp); x <= Math.floorDiv(bx + n - 1, sp); x++) { ChunkPos c = p.getPotentialStructureChunk(seed, x * sp, z * sp); if (c.x >= bx && c.z >= bz && c.x < bx + n && c.z < bz + n && p.isStructureChunk(st, c.x, c.z)) r.add(c.toLong()); } return r;
    }
    /** which of the set stands in this chunk, worked out just as the world does it when it is made */
    public static Spot stands(ServerLevel l, StructureSet s, ChunkPos c, Set<String> not) {
        List<StructureSet.StructureSelectionEntry> all = new ArrayList<>(s.structures()); var gen = l.getChunkSource().getGenerator(); long seed = l.getChunkSource().getGeneratorState().getLevelSeed(); WorldgenRandom r = new WorldgenRandom(new LegacyRandomSource(0)); r.setLargeFeatureSeed(seed, c.x, c.z); int sum = 0; for (var e : all) sum += e.weight();
        while (!all.isEmpty()) {
            int k = 0; if (all.size() > 1 || s.structures().size() > 1) { int v = r.nextInt(sum); for (var e : all) { if ((v -= e.weight()) < 0) break; k++; } } var e = all.get(k); Structure q = e.structure().value(); HolderSet<Biome> ok = q.biomes(); String id = e.structure().unwrapKey().map(x -> x.location().toString()).orElse("?");
            if (!not.contains(id) && q.findValidGenerationPoint(new Structure.GenerationContext(l.registryAccess(), gen, gen.getBiomeSource(), l.getChunkSource().randomState(), l.getStructureManager(), seed, c, l, ok::contains)).isPresent()) return new Spot(id, c.getMiddleBlockX(), c.getMiddleBlockZ());
            all.remove(k); sum -= e.weight();
        } return null;
    }
    /** how often the world agreed and refused, for each kind of building; only the scouts' own thread uses it */
    private static final Map<String, int[]> ASKED = new ConcurrentHashMap<>();
    /** What really stands there. Some mods refuse a building, and the world then puts the next one of the set in its place. So the first few of each kind are asked for, and one that is always refused is passed over from then on. With only, just that kind counts, and it is always asked for */
    public static Spot real(ServerLevel l, StructureSet s, ChunkPos c, String only) {
        String d = l.dimension().location() + " "; Set<String> not = new HashSet<>(); for (var e : s.structures()) e.structure().unwrapKey().map(x -> x.location().toString()).ifPresent(id -> { int[] n = ASKED.get(d + id); if (n != null && n[0] == 0 && n[1] >= 3 && !id.equals(only)) not.add(id); });
        while (!over) {
            Spot p = stands(l, s, c, not); if (p == null) return null; boolean mine = p.what.equals(only); int[] n = ASKED.computeIfAbsent(d + p.what, k -> new int[2]);
            if (!mine && (n[0] >= 3 && n[1] == 0 || only == null && n[0] + n[1] >= 6) || sure(l, p, n)) return only == null || mine ? p : null; not.add(p.what);
        } return null;
    }
    /** Some mods keep a building away that would stand there. So the one a scout names is asked for from the world itself, which only plans that one chunk and does so beside the server's own work */
    private static boolean sure(ServerLevel l, Spot p, int[] n) {
        try { var ask = ask(() -> l.getChunkSource().getChunkFuture(p.x >> 4, p.z >> 4, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS, true)); if (ask == null) return true; var c = ask.get(10, TimeUnit.SECONDS).orElse(null); if (c == null) return true; var q = l.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).get(net.minecraft.resources.ResourceLocation.parse(p.what)); var st = q == null ? null : c.getStartForStructure(q); boolean yes = st != null && st.isValid(); n[yes ? 0 : 1]++; return yes; }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); return true; } catch (ExecutionException | TimeoutException e) { return true; }
    }
    /** every building a scout can look for in this world */
    public List<String> kinds(MinecraftServer s) { ServerLevel l = hub.home == null ? null : s.getLevel(world()); if (l == null) return List.of(); return sets(l).stream().flatMap(h -> h.value().structures().stream()).map(e -> e.structure().unwrapKey().map(x -> x.location().toString()).orElse("")).filter(x -> !x.isEmpty()).distinct().sorted(Comparator.comparing((String x) -> x.substring(x.indexOf(':') + 1))).toList(); }
    /** every kind of land in this world, with a ~ in front to tell it from a building */
    public List<String> lands(MinecraftServer s) { ServerLevel l = hub.home == null ? null : s.getLevel(world()); if (l == null) return List.of(); return l.getChunkSource().getGenerator().getBiomeSource().possibleBiomes().stream().map(b -> b.unwrapKey().map(k -> "~" + k.location()).orElse("")).filter(x -> !x.isEmpty()).distinct().sorted(Comparator.comparing((String x) -> x.substring(x.indexOf(':') + 1))).toList(); }
    /** the nearest place with this land, in circles outwards, on the ground first and in the caves below it as well */
    private static Spot land(ServerLevel l, String what, int hx, int hz, int far) {
        var src = l.getChunkSource().getGenerator().getBiomeSource(); var smp = l.getChunkSource().randomState().sampler(); var want = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, net.minecraft.resources.ResourceLocation.parse(what.substring(1))); int[] ys = {QuartPos.fromBlock(high(l)), QuartPos.fromBlock(64), QuartPos.fromBlock(20), QuartPos.fromBlock(-24), QuartPos.fromBlock(l.getMinBuildHeight() + 12)}; double best = 1e18; Spot at = null; int step = 2;
        for (int r = 0; r <= far && r <= best; r += step) {
            if (over) return null; breathe(); long b = System.nanoTime();
            for (int i = -r; i <= r; i += step) for (int side = 0; side < (r == 0 ? 1 : 4); side++) {
                if (side > 1 && Math.abs(i) == r) continue; int x = side == 0 ? i : side == 1 ? i : side == 2 ? -r : r, z = side == 0 ? -r : side == 1 ? r : i; double d = Math.hypot(x, z); if (d >= best || d > far) continue;
                for (int y : ys) if (src.getNoiseBiome(QuartPos.fromSection(hx + x) + 2, y, QuartPos.fromSection(hz + z) + 2, smp).is(want)) { best = d; at = new Spot(what, (hx + x) * 16 + 8, (hz + z) * 16 + 8); break; }
            } rest(b, 2);
        } return at;
    }
    /** sends one scout to look for the nearest of these; null when it is on its way */
    public net.minecraft.network.chat.Component seek(MinecraftServer s, String what) {
        if (!hub.running()) return Nexus.tr("order.power"); if (!hub.on[1]) return Nexus.tr("scouts.off"); fit(); ServerLevel l = s.getLevel(world()); if (l == null || !(what.startsWith("~") ? lands(s) : kinds(s)).contains(what)) return Nexus.tr("scouts.unknown"); Scout q = scouts.stream().filter(x -> x.seeks.isEmpty()).findFirst().orElse(null); if (q == null) return Nexus.tr("scouts.busy");
        q.seeks = what; q.found = false; q.flies = true; q.until = q.whole = 0; nothing = ""; version++; int far = hub.tier().map, hx = mid().getX() >> 4, hz = mid().getZ() >> 4;
        SEARCHES.add(() -> {
            Spot[] best = {null}; try { if (what.startsWith("~")) best[0] = land(l, what, hx, hz, far); else {
                record At(StructureSet s, long c, double d) { } List<At> l2 = new ArrayList<>(); for (Holder<StructureSet> h : sets(l)) if (h.value().structures().stream().anyMatch(e -> e.structure().unwrapKey().filter(x -> x.location().toString().equals(what)).isPresent())) for (long c : chunks(l, h.value(), hx - far, hz - far, far * 2)) l2.add(new At(h.value(), c, Math.hypot(ChunkPos.getX(c) - hx, ChunkPos.getZ(c) - hz)));
                l2.sort(Comparator.comparingDouble(At::d)); for (At a : l2) { if (over) return; breathe(); long b = System.nanoTime(); if (might(l, a.s, new ChunkPos(a.c), what) && (best[0] = real(l, a.s, new ChunkPos(a.c), what)) != null) break; rest(b, 2); } }
            } catch (RuntimeException e) { Nexus.LOG.warn("A scout of the Nexus could not look for {}", what, e); }
            results.add(() -> { q.found = true; last = best[0]; double d = last == null ? far * 16 : Math.hypot(last.x - mid().getX(), last.z - mid().getZ()); q.whole = (int) Math.clamp(d / 12, 40, 400); q.until = s.getTickCount() + q.whole; if (last != null && !spots.contains(last)) spots.add(last); fly(last == null ? hub.home.pos().getCenter().add(200, 30, 0) : new Vec3(last.x, hub.home.pos().getY() + 30, last.z)); version++; dirty = true; });
        }); mind().execute(Scouts::searches); return null;
    }
    private void tell(MinecraftServer s, Spot p) { var who = s.getPlayerList().getPlayer(hub.owner); if (who != null) who.sendSystemMessage(gate < 0 ? Nexus.tr("scouts.found", label(p.what), p.x, p.z) : Nexus.tr("scouts.found.beyond", label(p.what), p.x, p.z, Nexus.tr("gui.world." + (gate + 1)))); }
    /** "minecraft:village_plains" becomes "Village Plains" */
    public static String label(String id) { StringBuilder b = new StringBuilder(); for (String w : id.substring(Math.max(id.indexOf(':'), id.lastIndexOf('/')) + 1).split("_")) if (!w.isEmpty()) b.append(b.isEmpty() ? "" : " ").append(Character.toUpperCase(w.charAt(0))).append(w.substring(1)); return b.toString(); }
    private String file() { return gate < 0 ? "scouts.nbt" : gate == 0 ? "scouts_nether.nbt" : "scouts_end.nbt"; }
    public void save(Path dir) { if (!dirty) return; dirty = false; CompoundTag t = new CompoundTag(); t.putInt("side", side); t.putString("dim", dim); t.putInt("x", cx); t.putInt("z", cz); t.putByteArray("map", map.clone()); ListTag p = new ListTag(); palette.forEach(q -> p.add(StringTag.valueOf(q))); t.put("palette", p); ListTag l = new ListTag(); for (Spot q : spots) { CompoundTag c = new CompoundTag(); c.putString("w", q.what); c.putInt("x", q.x); c.putInt("z", q.z); l.add(c); } t.put("spots", l); Disk.write(dir.resolve(file()), t); }
    public void load(Path dir) { CompoundTag t = Disk.read(dir.resolve(file())); if (t == null) return; side = t.getInt("side"); dim = t.getString("dim"); cx = t.getInt("x"); cz = t.getInt("z"); map = t.getByteArray("map"); if (map.length != across() * across()) { side = 0; map = new byte[0]; return; } palette.clear(); for (Tag q : t.getList("palette", 8)) palette.add(q.getAsString()); for (Tag q : t.getList("spots", 10)) { CompoundTag c = (CompoundTag) q; spots.add(new Spot(c.getString("w"), c.getInt("x"), c.getInt("z"))); } }
}
