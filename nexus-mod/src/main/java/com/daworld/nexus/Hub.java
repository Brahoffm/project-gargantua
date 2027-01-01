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
    public static final class Job { public Key key; public long n, left, all, fe; /** for the Assembly Hall; it waits until a pad is free */ public boolean hall; long extra() { return all <= 0 ? 0 : Math.ceilDiv(fe, all); } Map<Key, Long> gives = new LinkedHashMap<>(); public void put(Key k, long n) { gives.merge(k, n, Long::sum); } /** what its pad works on, one after the other */ public List<Leg> legs = List.of();
        /** what it has to stand on */ boolean pad() { return legs.isEmpty() || legs.stream().anyMatch(g -> !g.rite); } boolean rite() { return legs.stream().anyMatch(Leg::rite); } /** what is on the pad at that time */ Leg leg() { long t = all - left; Leg last = null; for (Leg g : legs) { if (g.from > t) break; last = g; } return last; } }
    /** one block of the time plan: n of a thing, from and to in ticks since the pad began */
    public record Leg(Key key, long n, long from, long to, /** a ritual of the Rune Pod */ boolean rite) { }
    /** Shares the steps of an order out over the pads. Each stage begins when the one before it is done, and all pads are always at work, so it takes exactly as long as all work divided by the pads. */
    public static List<List<Leg>> legs(Crafts.Plan p, Key k, long n, long total, int pads) {
        List<List<Leg>> all = new ArrayList<>(); for (int i = 0; i < pads; i++) all.add(new ArrayList<>()); List<Crafts.Step> l = new ArrayList<>(p.steps.stream().filter(q -> q.work() > 0).toList()); long sum = l.stream().mapToLong(Crafts.Step::work).sum();
        // what only needs the table takes no time. Just the finished thing is put together where one can see it
        if (l.stream().noneMatch(q -> q.key().equals(k))) l.add(new Crafts.Step(k, n, Integer.MAX_VALUE, Math.max(1, sum / 10), false)); double least = Math.max(1, sum) * .03, whole = 0; for (Crafts.Step q : l) whole += Math.max(least, q.work()); double from = 0;
        for (int i = 0; i < l.size(); ) {
            int e = i; double w = 0; while (e < l.size() && l.get(e).stage() == l.get(i).stage()) w += Math.max(least, l.get(e++).work()); double wide = total * w / whole, at = 0; int pad = 0;
            for (; i < e; i++) { Crafts.Step q = l.get(i); double len = wide * pads * Math.max(least, q.work()) / w, left = len; while (left > .01 && pad < pads) { double part = Math.min(left, wide - at); long a = Math.round(from + at), b = Math.round(from + at + part); if (b > a) all.get(pad).add(new Leg(q.key(), Math.max(1, Math.round(q.n() * part / len)), a, b, q.rite())); left -= part; at += part; if (wide - at < .01) { at = 0; pad++; } } } from += wide;
        } return all;
    }
    public final List<Job> jobs = new ArrayList<>(); public String lastOrder = ""; public final List<Plan> plans = new ArrayList<>(); public final List<Site> sites = new ArrayList<>(); public final Scouts scouts = new Scouts(this, -1); /** the small portals on its corners, for scouts only: the Nether and the End */ public final boolean[] gates = new boolean[2]; private final Scouts[] beyond = {new Scouts(this, 0), new Scouts(this, 1)};
    /** 0 here, 1 the Nether, 2 the End */ public Scouts scouts(int world) { return world > 0 && gates[world - 1] ? beyond[world - 1] : scouts; }
    /** the middle of a small portal */
    public Vec3 gate(int i) { BlockPos c = home.pos().relative(facing.getOpposite(), tier().r + 2).relative(facing.getCounterClockWise(), 3); var t = Towers.turn(tier().r, 1, i == 0 ? tier().r : -tier().r, facing); return new Vec3(c.getX() + t.getX() + .5, c.getY() + 1.6, c.getZ() + t.getZ() + .5); }
    public final Hall hall = new Hall(this);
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
    private Crafts.Guide guide = new Crafts.Guide(); private long guideAt;
    public Crafts.Plan plan(Key k, long n) {
        // what can be made changes with what is there; looked at again at most every two seconds
        long now = Hubs.server().getTickCount(), v = 31 * (31 * (vault.version + linkedVersion) + hall.version) + level + (count(k) > 0 ? 7919L * k.hashCode() : 0); if (guide.of != v && (guide.cost == null || now - guideAt > 40 || now < guideAt)) { guide = new Crafts.Guide(); guide.of = v; guideAt = now; } Crafts.Plan p = Crafts.plan(Hubs.server(), this::count, k, n, level >= 2, 64, hall, guide); hall.fund(p); return p;
    }
    /** null when it worked or was begun, else what is wrong */
    public Component order(Key k, long n) { return order(k, n, false); }
    /** in ticks, on one pad */
    private long lasts(Crafts.Plan p, int least) { return Math.max(Math.max(least, p.ticks), Math.ceilDiv(p.fe, Math.max(1, maxEnergy() / 40))); }
    /** over how many pads an order can be spread: only free ones, and none that would save no time */
    public int parts(Crafts.Plan p, long n) { if (p.machines.isEmpty() || p.slow <= 0) return 1; return (int) Math.max(1, Math.min(Math.min(hall.spare(p.pad, p.rite), 64 - jobs.size()), Math.min(Math.max(n, p.steps.stream().filter(q -> q.work() > 0).mapToLong(Crafts.Step::n).sum()), Math.ceilDiv(lasts(p, HALL_TICKS), HALL_TICKS)))); }
    /** on a pad, and not by the Nexus itself */ private boolean padded(Crafts.Plan p) { return hall.stands() && (p.guest || !p.own || level < 2 || hall.open()); }
    /** how long it takes when it is ordered now, once its pads begin */
    public long time(Crafts.Plan p, int parts) { return p.machines.isEmpty() || p.slow <= 0 ? 0 : padded(p) ? Math.max(HALL_TICKS, Math.ceilDiv(lasts(p, HALL_TICKS), parts)) : p.slow; }
    /** spread: shared out over all pads that are free now */
    public Component order(Key k, long n, boolean spread) {
        if (!running()) return Nexus.tr("order.power"); if (!on[0]) return Nexus.tr("order.off"); if (jobs.size() >= 64) return Nexus.tr("order.many"); Crafts.Plan p = plan(k, n);
        if (!p.ok) { if (p.missing.isEmpty()) return Nexus.tr(p.hard ? "order.hard" : "order.none", k.isItem() ? k.one().getHoverName() : k.fluid(1).getHoverName()); var e = p.missing.entrySet().iterator().next(); return Nexus.tr("order.missing", amount(e.getKey(), e.getValue()), name(e.getKey())); }
        Map<Key, Long> took = new LinkedHashMap<>(); for (var e : p.change.entrySet()) { if (e.getValue() >= 0) continue; long want = -e.getValue(), got = take(e.getKey(), want); if (got > 0) took.put(e.getKey(), got); if (got < want) { took.forEach(this::force); return Nexus.tr("order.changed", name(e.getKey())); } }
        hall.spend(p); Map<Key, Long> gives = new LinkedHashMap<>(); p.change.forEach((q, v) -> { if (v > 0) gives.put(q, v); }); lastOrder = n + " " + name(k).getString();
        boolean chip = k.isItem() && k.item == Nexus.CHIP.get(); if (!chip && (p.machines.isEmpty() || p.slow <= 0)) { gives.forEach(this::force); hall.show(k, n, Hubs.server().getTickCount()); } else {
            // on a pad of the hall. When all are taken, what the Nexus can do by itself doesn't wait for one
            Job j = new Job(); j.key = k; j.n = n; j.gives = gives; j.hall = hall.stands() && chip || padded(p); j.fe = p.fe; j.all = j.hall ? lasts(p, chip ? 240 : HALL_TICKS) : p.slow; j.left = j.all; int parts = spread && j.hall && !chip ? parts(p, n) : 1;
            var legs = j.hall ? legs(p, k, n, parts == 1 ? j.all : Math.max(HALL_TICKS, Math.ceilDiv(j.all, parts)), parts) : null; if (legs != null) j.legs = legs.getFirst();
            if (parts == 1) jobs.add(j); else for (int i = 0; i < parts; i++) { Job q = new Job(); q.legs = legs.get(i); q.key = k; q.hall = true; q.n = share(n, i, parts); q.fe = share(p.fe, i, parts); q.all = q.left = Math.max(HALL_TICKS, Math.ceilDiv(j.all, parts)); for (var e : gives.entrySet()) { long v = share(e.getValue(), i, parts); if (v > 0) q.gives.put(e.getKey(), v); } jobs.add(q); }
        } changed(); return null;
    }
    /** all shares together are exactly n */ private static long share(long n, int i, int of) { return n / of + (i < n % of ? 1 : 0); }
    /** long enough to see it take shape */ private static final int HALL_TICKS = 60;
    public static Component name(Key k) { return k.isItem() ? k.one().getHoverName() : k.fluid(1).getHoverName(); }
    /** liquids and gases in millibuckets and buckets */ public static String amount(Key k, long n) { return k.isItem() ? big(n) : n < 1000 ? n + "mB" : big(n / 1000) + "B"; }
    public static String big(long n) { if (n < 10_000) return Long.toString(n); String[] u = {"k", "M", "B", "T"}; double d = n; int i = -1; while (d >= 1000 && i < 3) { d /= 1000; i++; } d = Math.floor(d * 10) / 10; return (d >= 100 || d == Math.floor(d) ? Long.toString((long) d) : Double.toString(d)) + u[i]; }

    // ---------- every tick
    public void tick(MinecraftServer s) {
        if (home == null || level == 0) return; boolean run = running();
        if (!links.isEmpty()) { int left = 256; for (int k = 0; k < links.size() && k < 8 && left > 0; k++) { turn = (turn + 1) % links.size(); Link l = links.get(turn); if (l.next <= s.getTickCount()) left -= l.look(this, s, left); } }
        if (!run) return;
        for (Iterator<Job> i = jobs.iterator(); i.hasNext(); ) { Job j = i.next(); if (j.hall || --j.left > 0) continue; j.gives.forEach(this::force); i.remove(); changed(); } hall.tick(s);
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
    static ListTag legs(List<Leg> l, HolderLookup.Provider r) { ListTag t = new ListTag(); for (Leg q : l) { CompoundTag c = q.key.save(r); c.putLong("n", q.n); c.putLong("from", q.from); c.putLong("to", q.to); if (q.rite) c.putBoolean("r", true); t.add(c); } return t; }
    private static ListTag counts(Map<Key, Long> m, HolderLookup.Provider r) { ListTag l = new ListTag(); m.forEach((k, n) -> { CompoundTag t = k.save(r); t.putLong("n", n); l.add(t); }); return l; }
    private static void counts(ListTag l, Map<Key, Long> m, HolderLookup.Provider r) { for (Tag x : l) { Key k = Key.load(r, (CompoundTag) x); if (k != null) m.put(k, ((CompoundTag) x).getLong("n")); } }
    public CompoundTag save(HolderLookup.Provider r) {
        CompoundTag t = new CompoundTag(); t.putUUID("id", id); t.putUUID("owner", owner); t.putString("ownerName", ownerName); ListTag a = new ListTag(); allowed.forEach((u, n) -> { CompoundTag q = new CompoundTag(); q.putUUID("id", u); q.putString("name", n); a.add(q); }); t.put("allowed", a);
        t.putInt("level", level); t.putLong("size", size); t.putInt("energy", energy); if (home != null) { t.putString("dim", home.dimension().location().toString()); t.putLong("pos", home.pos().asLong()); } t.putInt("facing", facing.get2DDataValue()); t.putInt("style", style); t.putInt("light", light); t.putBoolean("nether", gates[0]); t.putBoolean("end", gates[1]);
        for (int i = 0; i < 3; i++) { t.put("look" + i, looks[i].save()); t.putBoolean("on" + i, on[i]); } CompoundTag p = new CompoundTag(); paid.forEach((i, n) -> p.putInt(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(i).toString(), n)); t.put("paid", p);
        t.putInt("gearRule", gearRule); t.putBoolean("burn", burnExtra); t.putBoolean("out", pipesOut); t.put("limits", counts(limits, r)); t.put("keeps", counts(keeps, r)); ListTag l = new ListTag(); links.forEach(x -> l.add(x.save(r))); t.put("links", l);
        ListTag j = new ListTag(); for (Job q : jobs) { CompoundTag c = q.key.save(r); c.putLong("n", q.n); c.putLong("left", q.left); c.putLong("all", q.all); c.putLong("fe", q.fe); c.putBoolean("hall", q.hall); c.put("gives", counts(q.gives, r)); c.put("legs", legs(q.legs, r)); j.add(c); } t.put("jobs", j); t.put("hall", hall.save(r)); t.putString("last", lastOrder); ListTag s = new ListTag(); sites.forEach(q -> s.add(q.save())); t.put("sites", s); return t;
    }
    public static Hub load(CompoundTag t, HolderLookup.Provider r) {
        Hub h = new Hub(t.getUUID("id"), t.getUUID("owner"), t.getString("ownerName")); for (Tag x : t.getList("allowed", 10)) h.allowed.put(((CompoundTag) x).getUUID("id"), ((CompoundTag) x).getString("name")); h.size = t.getLong("size"); h.setLevel(t.getInt("level")); h.energy = t.getInt("energy"); if (t.contains("dim")) h.home = Link.place(t); h.facing = Direction.from2DDataValue(t.getInt("facing")); h.style = t.getInt("style"); h.light = t.getInt("light"); h.gates[0] = t.getBoolean("nether"); h.gates[1] = t.getBoolean("end");
        for (int i = 0; i < 3; i++) { h.looks[i] = Look.load(t.getCompound("look" + i), Look.FIRST[i]); h.on[i] = t.getBoolean("on" + i); } CompoundTag p = t.getCompound("paid"); for (String k : p.getAllKeys()) net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.ResourceLocation.parse(k)).ifPresent(i -> h.paid.put(i, p.getInt(k)));
        h.gearRule = t.getInt("gearRule"); h.burnExtra = t.getBoolean("burn"); h.pipesOut = t.getBoolean("out"); counts(t.getList("limits", 10), h.limits, r); counts(t.getList("keeps", 10), h.keeps, r); for (Tag x : t.getList("links", 10)) h.links.add(Link.load((CompoundTag) x, r));
        for (Tag x : t.getList("jobs", 10)) { CompoundTag c = (CompoundTag) x; Job j = new Job(); j.key = Key.load(r, c); counts(c.getList("gives", 10), j.gives, r); j.n = c.getLong("n"); j.left = c.getLong("left"); j.all = c.getLong("all"); j.fe = c.getLong("fe"); j.hall = c.getBoolean("hall"); List<Leg> g = new ArrayList<>(); for (Tag y : c.getList("legs", 10)) { CompoundTag z = (CompoundTag) y; Key k = Key.load(r, z); if (k != null) g.add(new Leg(k, z.getLong("n"), z.getLong("from"), z.getLong("to"), z.getBoolean("r"))); } j.legs = g; if (j.key != null) h.jobs.add(j); else j.gives.forEach(h::force); }
        if (t.contains("hall")) h.hall.load(t.getCompound("hall")); h.lastOrder = t.getString("last"); for (Tag x : t.getList("sites", 10)) h.sites.add(Site.load((CompoundTag) x)); return h;
    }
    public void save(Path dir, HolderLookup.Provider r) { if (dirty) { Disk.write(dir.resolve("nexus.nbt"), save(r)); dirty = false; } vault.save(dir, r); scouts.save(dir); for (int i = 0; i < 2; i++) if (gates[i]) beyond[i].save(dir); for (Plan p : plans) if (p.dirty) { Disk.write(dir.resolve("plan_" + p.id + ".nbt"), p.save()); p.dirty = false; } }
    /** the ground its tower stands on */
    public BlockPos centre(int level) { int r = Tier.values()[level - 1].r; Direction back = facing.getOpposite(), right = facing.getCounterClockWise(); return home.pos().relative(back, r + 2).relative(right, 3); }
}
