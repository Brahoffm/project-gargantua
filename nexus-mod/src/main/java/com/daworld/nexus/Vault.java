package com.daworld.nexus;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;

import java.nio.file.Path;
import java.util.*;

/**
 * What lies in a Nexus. Each kind is one number, however many there are of it. Items are counted in pieces, liquids in millibuckets.
 * It is saved in 64 parts beside the world, and only the parts that changed are written.
 */
public final class Vault {
    public static final int PARTS = 64;
    public static final class Entry { public final Key key; public long n; int at; final int part; Entry(Key k) { key = k; part = (k.id().hashCode() * 31 >>> 7) & PARTS - 1; } }
    private final Object2ObjectOpenHashMap<Key, Entry> map = new Object2ObjectOpenHashMap<>(); public final List<Entry> items = new ArrayList<>(), fluids = new ArrayList<>();
    private final List<List<CompoundTag>> lost = new ArrayList<>(); private final List<Set<Entry>> parts = new ArrayList<>(); private final BitSet dirty = new BitSet(PARTS);
    /** pieces and millibuckets in it, and how many of the kinds are gear */ public long pieces, liquid; public int gear;
    /** goes up with every change of a number, and only with new or vanished kinds */ public long version, kindsVersion;
    /** what it may hold; set from the tier */ public long roomPieces = Long.MAX_VALUE, roomLiquid = Long.MAX_VALUE; public int roomKinds = Integer.MAX_VALUE, roomGear = Integer.MAX_VALUE;
    public Vault() { for (int i = 0; i < PARTS; i++) { parts.add(new HashSet<>()); lost.add(new ArrayList<>()); } }

    public long count(Key k) { Entry e = map.get(k); return e == null ? 0 : e.n; }
    public int kinds() { return map.size() - gear; }
    /** how many of this still fit */
    public long room(Key k) {
        if (!map.containsKey(k) && (k.gear() ? gear >= roomGear : kinds() >= roomKinds)) return 0; return Math.max(0, k.isItem() ? roomPieces - pieces : roomLiquid - liquid);
    }
    /** returns how many went in */
    public long insert(Key k, long n, boolean only) {
        n = Math.min(n, room(k)); if (n <= 0 || only) return Math.max(0, n); Entry e = map.get(k);
        if (e == null) { e = new Entry(k); map.put(k, e); List<Entry> l = k.isItem() ? items : fluids; e.at = l.size(); l.add(e); parts.get(e.part).add(e); if (k.gear()) gear++; kindsVersion++; }
        e.n += n; if (k.isItem()) pieces += n; else liquid += n; changed(e); return n;
    }
    /** returns how many came out */
    public long extract(Key k, long n, boolean only) {
        Entry e = map.get(k); if (e == null || n <= 0) return 0; n = Math.min(n, e.n); if (only) return n;
        e.n -= n; if (k.isItem()) pieces -= n; else liquid -= n; changed(e);
        if (e.n == 0) { map.remove(k); List<Entry> l = k.isItem() ? items : fluids; Entry last = l.removeLast(); if (last != e) { l.set(e.at, last); last.at = e.at; } parts.get(e.part).remove(e); if (k.gear()) gear--; kindsVersion++; }
        return n;
    }
    private void changed(Entry e) { version++; dirty.set(e.part); }
    public boolean isEmpty() { return map.isEmpty(); }

    // ---------- on the disk
    public int save(Path dir, HolderLookup.Provider r) {
        int n = 0; for (int i = dirty.nextSetBit(0); i >= 0; i = dirty.nextSetBit(i + 1)) {
            ListTag l = new ListTag(); for (Entry e : parts.get(i)) { CompoundTag q = e.key.save(r); q.putLong("n", e.n); l.add(q); } l.addAll(lost.get(i)); CompoundTag t = new CompoundTag(); t.put("all", l); Disk.write(dir.resolve("store_" + i + ".nbt"), t); n++;
        }
        dirty.clear(); return n;
    }
    public void load(Path dir, HolderLookup.Provider r) {
        for (int i = 0; i < PARTS; i++) {
            CompoundTag t = Disk.read(dir.resolve("store_" + i + ".nbt")); if (t == null) continue;
            for (Tag x : t.getList("all", Tag.TAG_COMPOUND)) { CompoundTag q = (CompoundTag) x; Key k = Key.load(r, q); long n = q.getLong("n"); if (k == null) lost.get(i).add(q); else { long a = roomPieces, b = roomLiquid; int c = roomKinds, d = roomGear; roomPieces = roomLiquid = Long.MAX_VALUE; roomKinds = roomGear = Integer.MAX_VALUE; insert(k, n, false); roomPieces = a; roomLiquid = b; roomKinds = c; roomGear = d; } }
        }
        dirty.clear();
    }
    /** kinds whose mod is gone; they come back with it */ public int lost() { return lost.stream().mapToInt(List::size).sum(); }
}
