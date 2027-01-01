package com.daworld.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.HashMap;
import java.util.Map;

/**
 * A storage somewhere that belongs to a Nexus. What lies in it is looked through a few slots at a time and remembered, so a search never opens it.
 * "farm" ones are emptied into the Nexus instead, and "supply" ones are machines that are kept filled, see {@link Supply}.
 */
public final class Link {
    public enum State { OK, FAR, GONE, STOPPED }
    public final GlobalPos at; public final Direction side; public String name; public boolean farm, supply, back = true; public final java.util.List<Supply.Rule> rules = new java.util.ArrayList<>(); int turn;
    /** where its dock is, or null */ public BlockPos dock; /** the player gave it a name */ public boolean named; /** the block it was when last seen */ public String what = ""; public int slots; public State state = State.FAR; public int full;
    Map<Key, Long> has = new HashMap<>(); private Map<Key, Long> now = new HashMap<>(); private int slot; private long items, room; public long next;
    public Link(GlobalPos at, Direction side, String name) { this.at = at; this.side = side; this.name = name; }

    ServerLevel level(MinecraftServer s) { ServerLevel l = s.getLevel(at.dimension()); return l != null && l.isLoaded(at.pos()) ? l : null; }
    IItemHandler items(MinecraftServer s) { ServerLevel l = level(s); if (l == null) return null; IItemHandler h = l.getCapability(Capabilities.ItemHandler.BLOCK, at.pos(), side); return h != null ? h : Supply.big(l.getBlockEntity(at.pos())); }
    IFluidHandler liquids(MinecraftServer s) { ServerLevel l = level(s); return l == null ? null : liquids(l, at.pos(), side); }
    /** a tank for liquids, or one for gases */ static IFluidHandler liquids(net.minecraft.world.level.Level l, BlockPos p, Direction d) { IFluidHandler h = l.getCapability(Capabilities.FluidHandler.BLOCK, p, d); return h != null || !Nexus.GASES ? h : com.daworld.nexus.compat.Chemicals.tank(l, p, d); }

    /** looks at up to this many slots and says how many it was */
    public int look(Hub hub, MinecraftServer s, int budget) {
        ServerLevel w = level(s); if (w != null) learn(hub, w); int used0 = supply ? Supply.run(hub, this, s) : store(hub, s, budget); if (w != null) lamp(w); return used0;
    }
    /** sees what it sits on, and when that was swapped for something else */
    void learn(Hub hub, ServerLevel l) {
        var b = l.getBlockState(at.pos()); if (b.isAir()) return; String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(b.getBlock()).toString(); if (id.equals(what)) return; boolean first = what.isEmpty(); what = id; if (!named) name = Tools.label(hub, b.getBlock(), this); boolean m = Supply.machine(l, at.pos()); if (m && !supply && (first || !farm)) supply(hub, l.getServer()); else if (!m && supply && !first && rules.isEmpty()) supply = false; hub.changed();
    }
    /** what it does, as a word for the menu */ public String word() { return supply ? "supply" : farm ? "farm" : "store"; }
    private void lamp(ServerLevel l) { if (dock == null || !l.isLoaded(dock)) return; var b = l.getBlockState(dock); int m = state != State.OK ? 0 : supply ? 3 : farm ? 2 : 1; if (b.is(Nexus.DOCK.get()) && b.getValue(Dock.MODE) != m) l.setBlock(dock, b.setValue(Dock.MODE, m), 2); }
    private int store(Hub hub, MinecraftServer s, int budget) {
        if (level(s) == null) { state = State.FAR; next = s.getTickCount() + 40; slot = 0; now.clear(); return 1; } IItemHandler h = items(s); IFluidHandler f = liquids(s);
        if (h == null && f == null) { state = State.GONE; next = s.getTickCount() + 100; done(hub, new HashMap<>()); slot = 0; return 2; }
        boolean take = farm && hub.running(); state = farm && !take ? State.STOPPED : State.OK; int used = 0, slots = h == null ? 0 : h.getSlots(), tanks = f == null ? 0 : f.getTanks(); Key first = null;
        for (; slot < slots && used < budget; slot++, used++) {
            ItemStack st = h.getStackInSlot(slot); int lim = h.getSlotLimit(slot); if (st.isEmpty()) { room += lim; continue; } Key k = Key.of(st); int n = st.getCount();
            if (take) { int can = (int) Math.min(n, hub.wants(k, n)); if (can > 0) { ItemStack out = h.extractItem(slot, can, false); if (!out.isEmpty()) { hub.put(Key.of(out), out.getCount()); n -= out.getCount(); if (first == null) first = k; } } }
            if (n > 0) { now.merge(k, (long) n, Long::sum); items += n; } room += Math.max(n, Math.min(lim, k.stackSize()));
        }
        if (first != null) hub.fly(this, first, true);
        if (slot < slots) return used;
        for (int t = 0; t < tanks; t++) {
            FluidStack q = f.getFluidInTank(t); used++; if (q.isEmpty()) continue; Key k = Key.of(q); long n = q.getAmount();
            if (take) { int can = (int) Math.min(n, hub.wants(k, n)); if (can > 0) { FluidStack out = f.drain(q.copyWithAmount(can), IFluidHandler.FluidAction.EXECUTE); if (!out.isEmpty()) { hub.put(Key.of(out), out.getAmount()); n -= out.getAmount(); } } }
            if (n > 0) now.merge(k, n, Long::sum); if (slots == 0) { items += n; room += f.getTankCapacity(t); }
        }
        this.slots = slots; full = room <= 0 ? 0 : (int) Math.min(100, 100 * items / room); Map<Key, Long> m = now; now = new HashMap<>(); slot = 0; items = room = 0; done(hub, m); next = s.getTickCount() + (farm ? 10 : 20); return used + 1;
    }
    /** Storage, Farm, Supply and round again */
    public void mode(Hub hub, MinecraftServer s) { if (farm) { farm = false; supply(hub, s); } else if (supply) { supply = false; next = 0; full = 0; } else farm = true; }
    /** what lies in a machine is not the Nexus's to give away, so it isn't counted */
    public void supply(Hub hub, MinecraftServer s) { supply = true; farm = false; back = Supply.gives(level(s), this); next = 0; full = slot = 0; items = room = 0; now.clear(); forget(hub); }
    private void done(Hub hub, Map<Key, Long> m) { hub.linkedChanged(has, m); has = m; }
    void forget(Hub hub) { done(hub, new HashMap<>()); }

    /** takes out up to n and says how many came */
    long take(Hub hub, MinecraftServer s, Key k, long n) {
        long got = 0; if (level(s) == null) return 0;
        if (k.isItem()) { IItemHandler h = items(s); if (h != null) for (int i = 0; i < h.getSlots() && got < n; i++) { ItemStack st = h.getStackInSlot(i); if (st.isEmpty() || st.getItem() != k.item || !Key.of(st).equals(k)) continue; while (got < n) { ItemStack o = h.extractItem(i, (int) Math.min(n - got, 1 << 30), false); if (o.isEmpty()) break; if (!Key.of(o).equals(k)) { hub.put(Key.of(o), o.getCount()); break; } got += o.getCount(); } } }
        else { IFluidHandler f = liquids(s); if (f != null) got = f.drain(k.fluid((int) Math.min(n, Integer.MAX_VALUE)), IFluidHandler.FluidAction.EXECUTE).getAmount(); }
        if (got > 0) { long g = got; Map<Key, Long> m = new HashMap<>(has); m.computeIfPresent(k, (q, v) -> v > g ? v - g : null); done(hub, m); } return got;
    }
    CompoundTag save(net.minecraft.core.HolderLookup.Provider r) { CompoundTag t = new CompoundTag(); t.putString("dim", at.dimension().location().toString()); t.putLong("pos", at.pos().asLong()); if (side != null) t.putInt("side", side.get3DDataValue()); t.putString("name", name); t.putBoolean("farm", farm); if (dock != null) t.putLong("dock", dock.asLong()); t.putBoolean("named", named); t.putString("what", what); if (supply) { t.putBoolean("supply", true); } if (!rules.isEmpty() || !back) { t.putBoolean("keepsOut", !back); net.minecraft.nbt.ListTag l = new net.minecraft.nbt.ListTag(); for (Supply.Rule q : rules) { CompoundTag c = q.key.save(r); c.putLong("supplyN", q.n); c.putBoolean("supplyAll", q.all); l.add(c); } t.put("rules", l); } return t; }
    static Link load(CompoundTag t, net.minecraft.core.HolderLookup.Provider r) { Link l = new Link(place(t), t.contains("side") ? Direction.from3DDataValue(t.getInt("side")) : null, t.getString("name")); l.farm = t.getBoolean("farm"); if (t.contains("dock")) l.dock = BlockPos.of(t.getLong("dock")); l.named = t.getBoolean("named"); l.what = t.getString("what"); l.supply = t.getBoolean("supply"); l.back = !t.getBoolean("keepsOut"); for (net.minecraft.nbt.Tag x : t.getList("rules", 10)) { CompoundTag c = (CompoundTag) x; Key k = Key.load(r, c); if (k != null) { Supply.Rule q = new Supply.Rule(k, c.getLong("supplyN"), false); q.all = c.getBoolean("supplyAll"); l.rules.add(q); } } return l; }
    static GlobalPos place(CompoundTag t) { ResourceKey<net.minecraft.world.level.Level> d = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("dim"))); return GlobalPos.of(d, BlockPos.of(t.getLong("pos"))); }
}
