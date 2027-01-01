package com.daworld.nexus;

import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

import java.util.*;

/** The Assembly Hall of a Nexus: which machines stand in it and what is on its pads. It is kept with the Nexus, so breaking the desk loses nothing. */
public final class Hall {
    /** what stands on a pad. A pad without a job only shows something that was made at the table */
    public static final class Pad { public Key key; public long n, all, left; Hub.Job job; Hub.Leg leg; long since; public boolean busy() { return job != null; } }
    public final Hub hub; public GlobalPos home; public Direction facing = Direction.NORTH; /** 0: only the desk stands */ public int level; public final Map<Item, Integer> paid = new HashMap<>(); /** the machines whose chips are in the rack */ public final List<Item> machines = new ArrayList<>(); /** the patterns it knows, and what each chip is made of */ public final Map<Item, Map<Item, Integer>> patterns = new LinkedHashMap<>(); public Pad[] pads = new Pad[0];
    /** the Rune Pod at its side: how big it is, its runes, how full of magic each kind is, and what was handed in for the next size */ public int pod; public final List<Rune> runes = new ArrayList<>(); public final long[] charge = new long[Rune.values().length]; public final Map<Item, Integer> podPaid = new HashMap<>(); /** the rituals it does at once */ public Pad[] rites = new Pad[0];
    /** goes up whenever the players' games should look again */ public int version; /** it has the power it needs */ public boolean powered = true;
    private static final Map<ResourceKey<Level>, Map<Long, Hub>> CELLS = new HashMap<>();
    Hall(Hub h) { hub = h; }

    public boolean stands() { return home != null && level > 0; }
    public int room() { return level == 0 ? 0 : Halls.of(level).bays().size(); }
    public int batch() { return level == 0 ? 64 : Halls.batch(level); }
    /** how many of a thing are made at a time */ public int batch(Item m) { return Rune.of(m) == null ? batch() : pod == 0 ? 1 : Halls.podBatch(pod); }
    public boolean has(Item m) { Rune r = Rune.of(m); return r == null ? machines.contains(m) : level > 0 && pod > 0 && runes.contains(r); }
    public void setLevel(int l) { level = l; pads = grown(pads, l == 0 ? 0 : Halls.of(l).pads().size()); setPod(pod); }
    public void setPod(int p) { pod = p; rites = grown(rites, p == 0 || level == 0 ? 0 : Halls.rites(p)); changed(); }
    private static Pad[] grown(Pad[] was, int n) { Pad[] all = new Pad[n]; for (int i = 0; i < n; i++) all[i] = i < was.length ? was[i] : new Pad(); return all; }
    public int runeRoom() { return pod == 0 ? 0 : Halls.runes(pod); }
    public void changed() { version++; hub.changed(); }
    private static Pad free(Pad[] all) { for (Pad p : all) if (!p.busy()) return p; return null; }
    /** a pad for one more order, after those that wait already */ boolean open() { return spare(true, false) > 0; }
    /** the pads and rituals nobody waits for */ public int spare(boolean pad, boolean rite) { if (!stands()) return 0; long n = Integer.MAX_VALUE; if (pad) n = Math.min(n, Arrays.stream(pads).filter(p -> !p.busy()).count() - hub.jobs.stream().filter(j -> j.hall && !on(j) && j.pad()).count()); if (rite) n = Math.min(n, Arrays.stream(rites).filter(p -> !p.busy()).count() - hub.jobs.stream().filter(j -> j.hall && !on(j) && j.rite()).count()); return (int) Math.max(0, n); }
    public long waiting() { return hub.jobs.stream().filter(j -> j.hall && !on(j)).count(); }
    /** it is being worked on */ boolean on(Hub.Job j) { for (Pad p : pads) if (p.job == j) return true; for (Pad p : rites) if (p.job == j) return true; return false; }
    /** FE each tick for what is on the pads */
    public long use() { if (!stands()) return 0; long u = 0; for (Pad p : pads) if (p.busy()) u += Halls.use(level) + p.job.extra(); return u; }
    void begin(Pad p, Hub.Job j) { p.job = j; p.key = j.key; p.n = j.n; p.all = j.all; p.left = j.left; p.leg = null; look(p, false); changed(); }
    private void rite(Pad p, Hub.Job j) { p.job = j; p.key = null; p.leg = null; look(p, true); changed(); }
    /** the step it is at right now */ private void look(Pad p, boolean rite) { Hub.Leg g = p.job.leg(); if (g == null) return; if (g.rite() != rite) { if (p.key != null) { p.key = null; p.leg = null; version++; } return; } if (g != p.leg) { p.leg = g; p.key = g.key(); p.n = g.n(); p.all = Math.max(1, g.to() - g.from()); version++; } p.left = Math.max(1, g.to() - (p.job.all - p.job.left)); }
    /** something made at the table in no time is still put together on a free pad, only to be seen */
    void show(Key k, long n, long now) { if (!stands()) return; for (Pad p : pads) if (!p.busy() && p.left <= 0) { p.key = k; p.n = n; p.all = p.left = 60; p.since = now; version++; return; } }

    /** the work of one tick */
    void tick(MinecraftServer s) {
        if (!stands()) return; long use = use(); boolean can = hub.energy >= hub.use() + use; if (can != powered) { powered = can; version++; } if (can && use > 0) { hub.energy -= (int) use; hub.dirty = true; }
        for (Pad p : pads) {
            if (p.job == null) { if (p.left > 0 && --p.left <= 0) { p.key = null; version++; } } else if (can) p.left = --p.job.left;
        }
        // rituals need no power, only what stands on a pad does. An order that has both goes on in both places at once
        for (Pad p : rites) if (p.job != null) { if (!p.job.pad()) --p.job.left; p.left = p.job.left; }
        for (int k = 0; k < 2; k++) for (Pad p : k == 0 ? pads : rites) { Hub.Job j = p.job; if (j == null || k == 0 && !can) continue; if (j.left > 0) { look(p, k == 1); continue; } for (Pad q : pads) if (q.job == j) { q.job = null; q.key = null; } for (Pad q : rites) if (q.job == j) { q.job = null; q.key = null; } hub.jobs.remove(j); j.gives.forEach(this::give); changed(); }
        // whoever waits longest is first, but doesn't keep others from what it has no use for
        boolean noPad = false, noRite = false; if (!hub.jobs.isEmpty()) for (Hub.Job j : hub.jobs) { if (!j.hall || on(j)) continue; boolean a = j.pad(), b = j.rite(); Pad p = a ? free(pads) : null, q = b ? free(rites) : null; if (a && (noPad || p == null) || b && (noRite || q == null)) { noPad |= a; noRite |= b; if (noPad && (noRite || rites.length == 0)) break; continue; } if (a) begin(p, j); if (b) rite(q, j); }
        if (pod > 0 && s.getTickCount() % 20 == 11) for (Rune r : runes) fill(r);
    }

    // ---------- the magic in the runes
    public long full() { return pod == 0 ? 0 : Halls.charge(pod); }
    /** a rune that is half empty is filled up out of the Nexus */
    private void fill(Rune r) { int i = r.ordinal(); if (charge[i] * 2 > full()) return; for (Rune.Fuel f : r.fuels()) { long n = Math.min(hub.count(f.key()), (full() - charge[i]) / f.worth()); if (n <= 0) continue; n = hub.take(f.key(), n); if (n <= 0) continue; charge[i] += n * f.worth(); hub.changed(); return; } }
    /** a big order can need more than the runes hold. The rest is filled up for it, if there is enough */
    public void fund(Crafts.Plan p) {
        if (!p.ok) return; for (var e : p.charge.entrySet()) { Rune r = e.getKey(); long lack = e.getValue() - charge[r.ordinal()]; if (lack <= 0) continue; long got = 0;
            for (Rune.Fuel f : r.fuels()) { if (lack <= 0) break; long n = Math.min(hub.count(f.key()) + Math.min(0, p.change.getOrDefault(f.key(), 0L)), Math.ceilDiv(lack, f.worth())); if (n <= 0) continue; p.change.merge(f.key(), -n, (a, b) -> a + b == 0 ? null : a + b); lack -= n * f.worth(); got += n * f.worth(); }
            if (lack > 0) { p.ok = false; Rune.Fuel f = r.fuels().isEmpty() ? null : r.fuels().getFirst(); if (f != null) p.missing.put(f.key(), Math.ceilDiv(lack, f.worth())); else p.missing.put(Key.of(r.item()), 1L); } else if (got > 0) p.filled.put(r, got); }
    }
    public void spend(Crafts.Plan p) { p.charge.forEach((r, n) -> charge[r.ordinal()] += p.filled.getOrDefault(r, 0L) - n); }

    /** a new chip goes straight into the rack when there is room for it */
    private void give(Key k, long n) { Item m = k.isItem() ? Chips.machine(k.one()) : null; if (m != null && k.item == Nexus.CHIP.get() && !has(m) && machines.size() < room()) { machines.add(m); n--; } if (n > 0) hub.force(k, n); }
    /** how its chip is made: the parts of the machine, and a blank chip */
    Crafts.Way chip(Item m) { var p = patterns.get(m); if (p == null || p.isEmpty()) return null; List<Crafts.Part> in = new ArrayList<>(); in.add(new Crafts.Part(List.of(Key.of(Nexus.BLANK_CHIP.get())), 1)); p.forEach((i, n) -> in.add(new Crafts.Part(List.of(Key.of(i)), n))); return new Crafts.Way(Nexus.rl("chip"), in, Key.of(Chips.chip(m)), 1, null, 0); }
    public boolean making(Item m) { return hub.jobs.stream().anyMatch(j -> j.key.isItem() && j.key.item == Nexus.CHIP.get() && Chips.machine(j.key.one()) == m); }

    // ---------- the blocks
    public BlockPos centre(int l) { return Halls.centre(home.pos(), facing, l); }
    /** whose hall this block belongs to, or null */
    public static Hub at(Level l, BlockPos p) { var m = l.isClientSide ? null : CELLS.get(l.dimension()); return m == null ? null : m.get(p.asLong()); }
    static void forget() { CELLS.clear(); }
    void claim() { CELLS.values().forEach(m -> m.values().removeIf(h -> h == hub)); if (home == null) return; var m = CELLS.computeIfAbsent(home.dimension(), k -> new HashMap<>()); m.put(home.pos().asLong(), hub); if (level > 0) for (Towers.Cell c : cells()) m.put(Towers.turn(c, facing, centre(level)).asLong(), hub); }
    /** the hall with the Rune Pod */ List<Towers.Cell> cells() { return Halls.cells(level, pod); }
    /** what stands in the way of a hall of this size; its own old walls don't count */
    public static List<BlockPos> blocked(ServerLevel l, Hub h, BlockPos at, Direction f, int level) { return blocked(l, h, at, f, level, Halls.cells(level, h.hall.pod)); }
    private static List<BlockPos> blocked(ServerLevel l, Hub h, BlockPos at, Direction f, int level, List<Towers.Cell> cells) {
        List<BlockPos> b = new ArrayList<>(); BlockPos c = Halls.centre(at, f, level); for (Towers.Cell q : cells) { BlockPos p = Towers.turn(q, f, c); var s = l.getBlockState(p); if (s.canBeReplaced() || s.is(Nexus.HALL_SHELL.get()) && (at(l, p) == null || at(l, p) == h)) continue; b.add(p); } return b;
    }
    public static Component room(ServerLevel l, Hub h, BlockPos at, Direction f, int level) {
        Halls.Plan p = Halls.of(level); if (at.getY() + p.high() > l.getMaxBuildHeight()) return Nexus.tr("room.high"); List<BlockPos> b = blocked(l, h, at, f, level); return b.isEmpty() ? null : Nexus.tr("hall.room", b.size(), l.getBlockState(b.getFirst()).getBlock().getName(), b.getFirst().toShortString(), p.wide(), p.deep(), p.high());
    }
    public List<BlockPos> podBlocked(ServerLevel l) { return blocked(l, hub, home.pos(), facing, level, Halls.podCells(level)); }
    public Component podRoom(ServerLevel l) { if (home.pos().getY() + Halls.POD_HIGH > l.getMaxBuildHeight()) return Nexus.tr("room.high"); List<BlockPos> b = podBlocked(l); return b.isEmpty() ? null : Nexus.tr("pod.room", b.size(), l.getBlockState(b.getFirst()).getBlock().getName(), b.getFirst().toShortString()); }
    /** null when a hall may stand there, else why not */
    public static Component reach(Hub h, Level l, BlockPos at) { Tier t = h.tier(); if (t == null) return Nexus.tr("dock.none"); if (t.everywhere()) return null; if (h.home == null || h.home.dimension() != l.dimension()) return Nexus.tr("link.world"); return t.reach > 0 && !h.home.pos().closerThan(at, t.reach) ? Nexus.tr("link.far", t.reach) : null; }

    // ---------- on the disk
    CompoundTag save(HolderLookup.Provider r) {
        CompoundTag t = new CompoundTag(); t.putInt("level", level); if (home != null) { t.putString("dim", home.dimension().location().toString()); t.putLong("pos", home.pos().asLong()); } t.putInt("facing", facing.get2DDataValue()); CompoundTag p = new CompoundTag(); paid.forEach((i, n) -> p.putInt(BuiltInRegistries.ITEM.getKey(i).toString(), n)); t.put("paid", p); if (pod > 0 || !podPaid.isEmpty()) { t.putInt("pod", pod); CompoundTag d = new CompoundTag(); podPaid.forEach((i, n) -> d.putInt(BuiltInRegistries.ITEM.getKey(i).toString(), n)); t.put("podPaid", d); ListTag u = new ListTag(); runes.forEach(x -> u.add(StringTag.valueOf(x.id()))); t.put("runes", u); CompoundTag g = new CompoundTag(); for (Rune x : Rune.values()) if (charge[x.ordinal()] > 0) g.putLong(x.id(), charge[x.ordinal()]); t.put("charge", g); }
        ListTag m = new ListTag(); machines.forEach(i -> m.add(StringTag.valueOf(BuiltInRegistries.ITEM.getKey(i).toString()))); lost.forEach(i -> m.add(StringTag.valueOf(i))); t.put("machines", m); ListTag q = new ListTag(); patterns.forEach((i, n) -> { CompoundTag c = new CompoundTag(); c.putString("machine", BuiltInRegistries.ITEM.getKey(i).toString()); c.put("parts", Chips.save(n)); q.add(c); }); q.addAll(away); t.put("patterns", q); return t;
    }
    /** machines of mods that are away right now come back with the mod */ private final List<String> lost = new ArrayList<>(); private final List<CompoundTag> away = new ArrayList<>();
    void load(CompoundTag t) {
        if (t.contains("dim")) home = Link.place(t); facing = Direction.from2DDataValue(t.getInt("facing")); CompoundTag p = t.getCompound("paid"); for (String k : p.getAllKeys()) BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(k)).ifPresent(i -> paid.put(i, p.getInt(k))); pod = Math.clamp(t.getInt("pod"), 0, 3); CompoundTag d = t.getCompound("podPaid"); for (String k : d.getAllKeys()) BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(k)).ifPresent(i -> podPaid.put(i, d.getInt(k))); for (Rune x : Rune.values()) { charge[x.ordinal()] = t.getCompound("charge").getLong(x.id()); for (Tag y : t.getList("runes", 8)) if (y.getAsString().equals(x.id())) runes.add(x); }
        for (Tag x : t.getList("patterns", 10)) { CompoundTag c = (CompoundTag) x; Item i = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(c.getString("machine"))).orElse(null); var n = Chips.load(c.getCompound("parts")); if (i == null || n.isEmpty()) away.add(c); else patterns.put(i, n); }
        for (Tag x : t.getList("machines", 8)) BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(x.getAsString())).ifPresentOrElse(machines::add, () -> lost.add(x.getAsString())); setLevel(Math.clamp(t.getInt("level"), 0, 3));
    }
}
