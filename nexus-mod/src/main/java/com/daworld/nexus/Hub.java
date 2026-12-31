package com.daworld.nexus;

import com.daworld.nexus.build.Site;
import com.daworld.nexus.build.Plan;
import com.daworld.nexus.scout.Scouts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Path;
import java.util.*;

/** One Nexus: everything about it that isn't a block. It is kept with the world, so taking the tower down or losing the controller loses nothing. */
public final class Hub {
    public final UUID id; public UUID owner; public String ownerName = ""; public final Map<UUID, String> allowed = new LinkedHashMap<>();
    /** 0: only the controller stands, else 1 to 3 */ public int level; public long size; public int energy; public GlobalPos home; public Direction facing = Direction.NORTH;
    public int style, light; public final Look[] looks = Look.FIRST.clone(); public final boolean[] on = {true, true, true}; public final Map<Item, Integer> paid = new HashMap<>();
    /** 0 keep, 1 turn away, 2 destroy */ public int gearRule; public boolean burnExtra, pipesOut; public final Map<Key, Long> limits = new HashMap<>(), keeps = new LinkedHashMap<>();
    public final Vault vault = new Vault(); public final List<Link> links = new ArrayList<>(); public final Map<Key, Long> linked = new HashMap<>(); public long linkedVersion, linkedKinds;
    public static final class Job { public Key key; public long n, left, all; Map<Key, Long> gives = new LinkedHashMap<>(); }
    public final List<Job> jobs = new ArrayList<>(); public String lastOrder = ""; public final List<Plan> plans = new ArrayList<>(); public final List<Site> sites = new ArrayList<>(); public final Scouts scouts = new Scouts(this, -1); /** the small portals on its corners, for scouts only: the Nether and the End */ public final boolean[] gates = new boolean[2]; private final Scouts[] beyond = {new Scouts(this, 0), new Scouts(this, 1)};
    /** 0 here, 1 the Nether, 2 the End */ public Scouts scouts(int world) { return world > 0 && gates[world - 1] ? beyond[world - 1] : scouts; }
    /** the middle of a small portal */
    public Vec3 gate(int i) { BlockPos c = home.pos().relative(facing.getOpposite(), tier().r + 2).relative(facing.getCounterClockWise(), 3); var t = Towers.turn(tier().r, 1, i == 0 ? tier().r : -tier().r, facing); return new Vec3(c.getX() + t.getX() + .5, c.getY() + 1.6, c.getZ() + t.getZ() + .5); }
    boolean dirty = true; private boolean warned; private int turn, keepTurn; private final Map<Key, Integer> wait = new HashMap<>(); private int flown; long version;
    public Hub(UUID id, UUID owner, String name) { this.id = id; this.owner = owner; ownerName = name; }

    public Tier tier() { return level == 0 ? null : Tier.values()[level - 1]; }
    public void setLevel(int l) { level = l; Tier t = tier(); if (t == null) { vault.roomPieces = vault.roomLiquid = vault.roomKinds = vault.roomGear = 0; size = 0; } else { size = Math.clamp(size, t.start, t.most); limitsToVault(); } changed(); }
    private void limitsToVault() { Tier t = tier(); vault.roomPieces = size; vault.roomKinds = t.kinds; vault.roomGear = t.gear; vault.roomLiquid = t.liquid; }
    public void changed() { dirty = true; version++; }
    public boolean may(net.minecraft.world.entity.player.Player p) { return p.getUUID().equals(owner) || allowed.containsKey(p.getUUID()) || p.hasPermissions(2) && p.isCreative(); }
    /** FE each tick: more the bigger it has grown */
    public int use() { Tier t = tier(); return t == null ? 0 : (int) (t.use * Math.sqrt((double) size / t.start)); }
    public int maxEnergy() { Tier t = tier(); return t == null ? 0 : t.power; }
    public boolean running() { return level > 0 && home != null && energy >= use(); }
    public int receive(int n, boolean only) { int k = Math.clamp(maxEnergy() - energy, 0, n); if (!only && k > 0) { energy += k; dirty = true; } return k; }

    // ---------- what lies in it and in the storages linked to it
    public long count(Key k) { return vault.count(k) + linked.getOrDefault(k, 0L); }
    void linkedChanged(Map<Key, Long> was, Map<Key, Long> now) {
        if (was.equals(now)) return; linkedVersion++;
        was.forEach((k, n) -> { if (!now.containsKey(k)) add(k, -n); }); now.forEach((k, n) -> { long d = n - was.getOrDefault(k, 0L); if (d != 0) add(k, d); });
    }
    private void add(Key k, long d) { boolean had = linked.containsKey(k); linked.merge(k, d, (a, b) -> a + b <= 0 ? null : a + b); if (had != linked.containsKey(k)) linkedKinds++; }
    private boolean junk(Key k) { return gearRule > 0 && k.gear(); }
    /** how many of n a farm or a pipe may bring; some of them may be destroyed if the owner said so */
    public long wants(Key k, long n) {
        if (level == 0) return 0; if (junk(k)) return gearRule == 2 ? n : 0; Long lim = limits.get(k); if (lim != null && vault.count(k) + n > lim) { if (burnExtra) return n; n = Math.max(0, lim - vault.count(k)); } return Math.min(n, vault.room(k));
    }
    /** takes in what {@link #wants} said yes to. Whatever comes is never dropped by mistake: only the two rules above destroy anything */
    public void put(Key k, long n) {
        if (junk(k) && gearRule == 2) return; Long lim = limits.get(k); if (lim != null && burnExtra) n = Math.min(n, Math.max(0, lim - vault.count(k))); force(k, n);
    }
    /** from pipes: how many it took */
    public long offer(Key k, long n, boolean only) { if (!running()) return 0; long w = wants(k, n); if (w > 0 && !only) put(k, w); return w; }
    /** in, even past the limits, because it has nowhere else to be */
    public void force(Key k, long n) { if (n <= 0) return; long a = vault.roomPieces, b = vault.roomLiquid; int c = vault.roomKinds, d = vault.roomGear; vault.roomPieces = vault.roomLiquid = Long.MAX_VALUE; vault.roomKinds = vault.roomGear = Integer.MAX_VALUE; vault.insert(k, n, false); vault.roomPieces = a; vault.roomLiquid = b; vault.roomKinds = c; vault.roomGear = d; }
    /** out of the Nexus first, then out of what is linked */
    public long take(Key k, long n) {
        long got = vault.extract(k, n, false); MinecraftServer s = Hubs.server(); if (got < n && running()) for (Link l : List.copyOf(links)) { if (got >= n) break; if (l.state != Link.State.OK || !l.has.containsKey(k)) continue; long g = l.take(this, s, k, n - got); if (g > 0) { got += g; fly(l, k, true); } } return got;
    }

    private record Like(List<Key> all, long kinds, int at) { } private final Map<Object, Like> likes = new HashMap<>();
    /** everything there is of a group, most of it first; looked through again when there is something new, but at most once a second */
    @SuppressWarnings("deprecation") List<Key> like(net.minecraft.tags.TagKey<Item> t, MinecraftServer s) {
        Like was = likes.get(t); int now = s.getTickCount(); long kinds = vault.kindsVersion + linkedKinds; if (was != null && now >= was.at && (now - was.at < 20 || kinds == was.kinds && now - was.at < 600)) return was.all;
        List<Key> l = new ArrayList<>(); for (var e : vault.items) if (e.key.data.isEmpty() && e.key.item.builtInRegistryHolder().is(t)) l.add(e.key); for (Key k : linked.keySet()) if (k.isItem() && k.data.isEmpty() && k.item.builtInRegistryHolder().is(t) && vault.count(k) == 0) l.add(k); l.sort(Comparator.comparingLong((Key k) -> -count(k))); likes.put(t, new Like(l, kinds, now)); return l;
    }

    // ---------- orders
    public Crafts.Plan plan(Key k, long n) { return Crafts.plan(Hubs.server(), this::count, k, n, level >= 2, 64); }
    /** null when it worked or was begun, else what is wrong */
    public Component order(Key k, long n) {
        if (!running()) return Nexus.tr("order.power"); if (!on[0]) return Nexus.tr("order.off"); if (jobs.size() >= 64) return Nexus.tr("order.many"); Crafts.Plan p = plan(k, n);
        if (!p.ok) { if (p.missing.isEmpty()) return Nexus.tr(p.hard ? "order.hard" : "order.none", k.isItem() ? k.one().getHoverName() : k.fluid(1).getHoverName()); var e = p.missing.entrySet().iterator().next(); return Nexus.tr("order.missing", big(e.getValue()), name(e.getKey())); }
        Map<Key, Long> took = new LinkedHashMap<>(); for (var e : p.change.entrySet()) { if (e.getValue() >= 0) continue; long want = -e.getValue(), got = take(e.getKey(), want); if (got > 0) took.put(e.getKey(), got); if (got < want) { took.forEach(this::force); return Nexus.tr("order.changed", name(e.getKey())); } }
        Map<Key, Long> gives = new LinkedHashMap<>(); p.change.forEach((q, v) -> { if (v > 0) gives.put(q, v); }); lastOrder = n + " " + name(k).getString();
        if (p.ticks <= 0) gives.forEach(this::force); else { Job j = new Job(); j.key = k; j.n = n; j.left = j.all = p.ticks; j.gives = gives; jobs.add(j); } changed(); return null;
    }
    public static Component name(Key k) { return k.isItem() ? k.one().getHoverName() : k.fluid(1).getHoverName(); }
    public static String big(long n) { if (n < 10_000) return Long.toString(n); String[] u = {"k", "M", "B", "T"}; double d = n; int i = -1; while (d >= 1000 && i < 3) { d /= 1000; i++; } d = Math.floor(d * 10) / 10; return (d >= 100 || d == Math.floor(d) ? Long.toString((long) d) : Double.toString(d)) + u[i]; }

    // ---------- every tick
    public void tick(MinecraftServer s) {
        if (home == null || level == 0) return; boolean run = running();
        if (!links.isEmpty()) { int left = 256; for (int k = 0; k < links.size() && k < 8 && left > 0; k++) { turn = (turn + 1) % links.size(); Link l = links.get(turn); if (l.next <= s.getTickCount()) left -= l.look(this, s, left); } }
        if (!run) return;
        for (Iterator<Job> i = jobs.iterator(); i.hasNext(); ) { Job j = i.next(); if (--j.left > 0) continue; j.gives.forEach(this::force); i.remove(); changed(); }
        if (on[0] && !keeps.isEmpty() && s.getTickCount() % 20 == 7) {
            var all = new ArrayList<>(keeps.entrySet()); var e = all.get(keepTurn = (keepTurn + 1) % all.size()); Key k = e.getKey(); long n = e.getValue() - count(k); for (Job j : jobs) if (j.key.equals(k)) n -= j.n;
            // what can't be made now is asked for again after a while
            if (n > 0 && wait.getOrDefault(k, 0) <= s.getTickCount()) { String was = lastOrder; if (order(k, Math.min(n, 100_000)) != null) { wait.put(k, s.getTickCount() + 600); lastOrder = was; } }
        }
        if (on[1] && level >= 2) { scouts.tick(s); for (int i = 0; i < 2; i++) if (gates[i]) beyond[i].tick(s); } if (level >= 2) for (Site q : List.copyOf(sites)) q.tick(this, s, on[2] && !Hubs.busy(s));
        if (s.getTickCount() % 100 == 3) { boolean near = full() >= .9; if (near && !warned) { ServerPlayer p = s.getPlayerList().getPlayer(owner); if (p != null) p.sendSystemMessage(Nexus.tr("full", (int) (full() * 100)).withStyle(net.minecraft.ChatFormatting.GOLD)); } warned = near; }
    }
    /** how near it is to any of its limits, from 0 to 1 */
    public double full() { Tier t = tier(); return t == null ? 0 : Math.max(Math.max((double) vault.pieces / size, (double) vault.kinds() / t.kinds), Math.max((double) vault.gear / t.gear, t.liquid == 0 ? 0 : (double) vault.liquid / t.liquid)); }
    /** a carrier is seen going there and back. Only a picture: the things are there already */
    void fly(Link l, Key k, boolean back) { if (home != null && l.at.dimension().equals(home.dimension())) fly(0, l.at.pos().getCenter(), k); }
    public void fly(int job, Vec3 to, Key k) {
        MinecraftServer s = Hubs.server(); if (s == null || home == null || s.getTickCount() - flown < 6 && s.getTickCount() >= flown) return; flown = s.getTickCount(); ServerLevel l = s.getLevel(home.dimension()); if (l == null) return; Net.Fly f = null;
        for (ServerPlayer p : l.players()) if (p.blockPosition().closerThan(home.pos(), 128) || p.position().closerThan(to, 64)) { if (f == null) f = new Net.Fly(home.pos(), job, to, k != null && k.isItem() ? k.stack(1) : ItemStack.EMPTY); Net.send(p, f); }
    }
    /** makes it bigger with what it is fed, out of the player's pockets or its own store; returns how many went in */
    public int feed(Item i, int n) { Tier t = tier(); if (t == null || size >= t.most) return 0; int w = t.food().getOrDefault(i, 0); if (w == 0) return 0; long step = (long) t.feed * (t == Tier.THREE ? 1_000_000L : t == Tier.TWO ? 1000L : 1L) * w; int k = (int) Math.min(n, Math.ceilDiv(t.most - size, step)); size = Math.min(t.most, size + k * step); limitsToVault(); changed(); return k; }
    public static long worth(Tier t, int w) { return (long) t.feed * (t == Tier.THREE ? 1_000_000L : t == Tier.TWO ? 1000L : 1L) * w; }

    // ---------- on the disk
    private static ListTag counts(Map<Key, Long> m, HolderLookup.Provider r) { ListTag l = new ListTag(); m.forEach((k, n) -> { CompoundTag t = k.save(r); t.putLong("n", n); l.add(t); }); return l; }
    private static void counts(ListTag l, Map<Key, Long> m, HolderLookup.Provider r) { for (Tag x : l) { Key k = Key.load(r, (CompoundTag) x); if (k != null) m.put(k, ((CompoundTag) x).getLong("n")); } }
    public CompoundTag save(HolderLookup.Provider r) {
        CompoundTag t = new CompoundTag(); t.putUUID("id", id); t.putUUID("owner", owner); t.putString("ownerName", ownerName); ListTag a = new ListTag(); allowed.forEach((u, n) -> { CompoundTag q = new CompoundTag(); q.putUUID("id", u); q.putString("name", n); a.add(q); }); t.put("allowed", a);
        t.putInt("level", level); t.putLong("size", size); t.putInt("energy", energy); if (home != null) { t.putString("dim", home.dimension().location().toString()); t.putLong("pos", home.pos().asLong()); } t.putInt("facing", facing.get2DDataValue()); t.putInt("style", style); t.putInt("light", light); t.putBoolean("nether", gates[0]); t.putBoolean("end", gates[1]);
        for (int i = 0; i < 3; i++) { t.put("look" + i, looks[i].save()); t.putBoolean("on" + i, on[i]); } CompoundTag p = new CompoundTag(); paid.forEach((i, n) -> p.putInt(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(i).toString(), n)); t.put("paid", p);
        t.putInt("gearRule", gearRule); t.putBoolean("burn", burnExtra); t.putBoolean("out", pipesOut); t.put("limits", counts(limits, r)); t.put("keeps", counts(keeps, r)); ListTag l = new ListTag(); links.forEach(x -> l.add(x.save(r))); t.put("links", l);
        ListTag j = new ListTag(); for (Job q : jobs) { CompoundTag c = q.key.save(r); c.putLong("n", q.n); c.putLong("left", q.left); c.putLong("all", q.all); c.put("gives", counts(q.gives, r)); j.add(c); } t.put("jobs", j); t.putString("last", lastOrder); ListTag s = new ListTag(); sites.forEach(q -> s.add(q.save())); t.put("sites", s); return t;
    }
    public static Hub load(CompoundTag t, HolderLookup.Provider r) {
        Hub h = new Hub(t.getUUID("id"), t.getUUID("owner"), t.getString("ownerName")); for (Tag x : t.getList("allowed", 10)) h.allowed.put(((CompoundTag) x).getUUID("id"), ((CompoundTag) x).getString("name")); h.size = t.getLong("size"); h.setLevel(t.getInt("level")); h.energy = t.getInt("energy"); if (t.contains("dim")) h.home = Link.place(t); h.facing = Direction.from2DDataValue(t.getInt("facing")); h.style = t.getInt("style"); h.light = t.getInt("light"); h.gates[0] = t.getBoolean("nether"); h.gates[1] = t.getBoolean("end");
        for (int i = 0; i < 3; i++) { h.looks[i] = Look.load(t.getCompound("look" + i), Look.FIRST[i]); h.on[i] = t.getBoolean("on" + i); } CompoundTag p = t.getCompound("paid"); for (String k : p.getAllKeys()) net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.ResourceLocation.parse(k)).ifPresent(i -> h.paid.put(i, p.getInt(k)));
        h.gearRule = t.getInt("gearRule"); h.burnExtra = t.getBoolean("burn"); h.pipesOut = t.getBoolean("out"); counts(t.getList("limits", 10), h.limits, r); counts(t.getList("keeps", 10), h.keeps, r); for (Tag x : t.getList("links", 10)) h.links.add(Link.load((CompoundTag) x, r));
        for (Tag x : t.getList("jobs", 10)) { CompoundTag c = (CompoundTag) x; Job j = new Job(); j.key = Key.load(r, c); counts(c.getList("gives", 10), j.gives, r); j.n = c.getLong("n"); j.left = c.getLong("left"); j.all = c.getLong("all"); if (j.key != null) h.jobs.add(j); else j.gives.forEach(h::force); }
        h.lastOrder = t.getString("last"); for (Tag x : t.getList("sites", 10)) h.sites.add(Site.load((CompoundTag) x)); return h;
    }
    public void save(Path dir, HolderLookup.Provider r) { if (dirty) { Disk.write(dir.resolve("nexus.nbt"), save(r)); dirty = false; } vault.save(dir, r); scouts.save(dir); for (int i = 0; i < 2; i++) if (gates[i]) beyond[i].save(dir); for (Plan p : plans) if (p.dirty) { Disk.write(dir.resolve("plan_" + p.id + ".nbt"), p.save()); p.dirty = false; } }
    /** the ground its tower stands on */
    public BlockPos centre(int level) { int r = Tier.values()[level - 1].r; Direction back = facing.getOpposite(), right = facing.getCounterClockWise(); return home.pos().relative(back, r + 2).relative(right, 3); }
}
