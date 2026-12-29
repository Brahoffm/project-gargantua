package com.daworld.drifter;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.minecraft.core.component.DataComponents;
import java.util.regex.Pattern;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** All that is inside one pack. Each pack has its own file in the world, so nothing is lost when an item is moved, renamed or upgraded, and a full pack is no heavier to send than an empty one. */
public final class Store extends SavedData implements Container {
    public static final int BUCKET = 1000;
    public Tier tier; private final List<ItemStack> items = new ArrayList<>();
    /** the rack and the socket */
    public final ItemStack[] plugs = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY}; private ItemStack core = ItemStack.EMPTY; private Core boost = Core.NONE;
    /** two tanks. With a Tidal Singularity the second is for lava, the first for anything else, and water needs none */
    private final FluidStack[] tanks = {FluidStack.EMPTY, FluidStack.EMPTY};
    public int xp; public boolean pull = true;
    public GlobalPos link; public Direction side = Direction.UP;
    /** what this world doesn't know any more (its mod was taken out) is kept as it was, and is back once the mod is */
    private final List<CompoundTag> unknown = new ArrayList<>();

    public Store(Tier t) { tier = t; grow(); }
    private void grow() { while (items.size() < tier.room()) items.add(ItemStack.EMPTY); }

    // ---------- where it is kept
    private static String name(UUID id) { return "drifterpack_" + id; }
    /** the inside of a pack; one that was never opened gets its own here */
    public static Store of(MinecraftServer srv, ItemStack pack) {
        Tier t = ((PackItem) pack.getItem()).tier; UUID id = pack.get(Drifter.ID.get()); if (id == null) pack.set(Drifter.ID.get(), id = UUID.randomUUID());
        Store s = srv.overworld().getDataStorage().computeIfAbsent(new Factory<>(() -> new Store(t), Store::load), name(id));
        if (t.compareTo(s.tier) > 0) { s.tier = t; s.grow(); s.setDirty(); } return s;
    }
    @Override public CompoundTag save(CompoundTag to, HolderLookup.Provider reg) {
        to.putString("tier", tier.id); ListTag l = new ListTag();
        for (int i = 0; i < items.size(); i++) if (!items.get(i).isEmpty()) { CompoundTag c = one(items.get(i), reg); c.putInt("at", i); l.add(c); }
        unknown.forEach(l::add); to.put("items", l);
        ListTag p = new ListTag(); for (int i = 0; i < plugs.length; i++) if (!plugs[i].isEmpty()) { CompoundTag c = one(plugs[i], reg); c.putInt("at", i); p.add(c); } to.put("plugs", p);
        if (!core.isEmpty()) to.put("core", one(core, reg)); for (int i = 0; i < 2; i++) if (!tanks[i].isEmpty()) to.put("tank" + i, tanks[i].save(reg));
        to.putInt("xp", xp); to.putBoolean("pull", pull); if (link != null) { GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, link).ifSuccess(t -> to.put("link", t)); to.putInt("side", side.get3DDataValue()); }
        return to;
    }
    /** the game writes no more than 99 of a thing, so how many there are is written beside it */
    private static CompoundTag one(ItemStack s, HolderLookup.Provider reg) { CompoundTag c = new CompoundTag(); c.putInt("n", s.getCount()); c.put("what", s.copyWithCount(1).save(reg)); return c; }
    private static ItemStack read(CompoundTag c, HolderLookup.Provider reg) { ItemStack s = ItemStack.parse(reg, c.getCompound("what")).orElse(ItemStack.EMPTY); if (!s.isEmpty()) s.setCount(Math.max(1, c.getInt("n"))); return s; }
    public static Store load(CompoundTag c, HolderLookup.Provider reg) {
        Tier t = Tier.LEATHER; for (Tier q : Tier.ALL) if (q.id.equals(c.getString("tier"))) t = q; Store s = new Store(t); List<ItemStack> moved = new ArrayList<>();
        for (Tag g : c.getList("items", Tag.TAG_COMPOUND)) { CompoundTag q = (CompoundTag) g; ItemStack i = read(q, reg); int at = q.getInt("at"); if (i.isEmpty()) s.unknown.add(q); else if (at >= 0 && at < s.items.size() && s.items.get(at).isEmpty()) s.items.set(at, i); else moved.add(i); }
        for (ItemStack i : moved) { int k = 0; while (k < s.items.size() && !s.items.get(k).isEmpty()) k++; if (k < s.items.size()) s.items.set(k, i); else s.items.add(i); }
        for (Tag g : c.getList("plugs", Tag.TAG_COMPOUND)) { CompoundTag q = (CompoundTag) g; int at = q.getInt("at"); if (at >= 0 && at < 5) s.plugs[at] = read(q, reg); }
        if (c.contains("core")) { s.core = read(c.getCompound("core"), reg); s.boost = Core.of(s.core); } for (int i = 0; i < 2; i++) if (c.contains("tank" + i)) s.tanks[i] = FluidStack.parseOptional(reg, c.getCompound("tank" + i));
        s.xp = c.getInt("xp"); s.pull = !c.contains("pull") || c.getBoolean("pull"); if (c.contains("link")) { GlobalPos.CODEC.parse(NbtOps.INSTANCE, c.get("link")).ifSuccess(l -> s.link = l); s.side = Direction.from3DDataValue(c.getInt("side")); }
        return s;
    }

    // ---------- plug-ins and the singularity
    /** level of the plug-in of a kind, 0 without one */
    public int plug(PlugItem.Kind k) { ItemStack s = plugged(k); return s.isEmpty() ? 0 : ((PlugItem) s.getItem()).level; }
    public ItemStack plugged(PlugItem.Kind k) { for (int i = 0; i < tier.sockets; i++) if (plugs[i].getItem() instanceof PlugItem p && p.kind == k) return plugs[i]; return ItemStack.EMPTY; }
    public ItemStack core() { return core; }
    public Core boost() { return boost; }
    /** false when a Tidal Singularity can't go in: both tanks hold something that would need the one tank for other liquids */
    public boolean takes(ItemStack c) { Core b = Core.of(c); return tier.pull() && b.any() && (!b.tidal() || boost.tidal() || !other(tanks[0]) || !other(tanks[1]) || FluidStack.isSameFluidSameComponents(tanks[0], tanks[1])); }
    private static boolean other(FluidStack f) { return !f.isEmpty() && !f.is(Fluids.WATER) && !f.is(Fluids.LAVA); }
    public void core(ItemStack c) {
        boolean was = boost.tidal(); core = c; boost = Core.of(c); setDirty();
        if (boost.tidal() && !was) {                                    // lava to the second tank, the other liquid to the first; there is water without end now
            FluidStack lava = FluidStack.EMPTY, any = FluidStack.EMPTY;
            for (FluidStack f : tanks) if (f.is(Fluids.LAVA)) lava = lava.isEmpty() ? f : f.copyWithAmount(f.getAmount() + lava.getAmount()); else if (other(f)) any = any.isEmpty() ? f : f.copyWithAmount(f.getAmount() + any.getAmount());
            tanks[0] = any; tanks[1] = lava;
        }
    }
    public int capacity() { return tier.slots() + boost.slots(); }
    /** the last slot in use may lie past the capacity, after a Matter Singularity was taken out; from there things can only be taken */
    public int reach() { int n = capacity(); for (int i = items.size() - 1; i >= n; i--) if (!items.get(i).isEmpty()) return i + 1; return n; }
    public int used() { int n = 0; for (ItemStack s : items) if (!s.isEmpty()) n++; return n; }

    // ---------- the tanks
    public int tankCount() { return boost.tidal() ? 3 : tier.tanks() || !tanks[0].isEmpty() || !tanks[1].isEmpty() ? 2 : 0; }
    public FluidStack tank(int i) { return !boost.tidal() ? tanks[i] : i == 0 ? new FluidStack(Fluids.WATER, Integer.MAX_VALUE) : tanks[2 - i]; }
    public int tankSize(int i) { int own = tier.tanks() || boost.tidal() ? PlugItem.buckets(plug(PlugItem.Kind.TANK)) : 0; return (boost.tidal() ? Math.max(own, boost.buckets()) : own) * BUCKET; }
    public boolean endless(int i) { return boost.tidal() && i == 0; }
    /** one tank the way buckets and the tanks of other mods see it */
    public IFluidHandler handler(int i) {
        return new IFluidHandler() {
            private int at() { return boost.tidal() ? 2 - i : i; }
            @Override public int getTanks() { return 1; }
            @Override public FluidStack getFluidInTank(int k) { return tank(i); }
            @Override public int getTankCapacity(int k) { return tankSize(i); }
            @Override public boolean isFluidValid(int k, FluidStack f) { return !boost.tidal() || (i == 0 ? f.is(Fluids.WATER) : i == 1 ? f.is(Fluids.LAVA) : other(f)); }
            @Override public int fill(FluidStack f, FluidAction a) {
                if (f.isEmpty() || !isFluidValid(0, f)) return 0; if (endless(i)) return f.getAmount(); FluidStack in = tanks[at()]; if (!in.isEmpty() && !FluidStack.isSameFluidSameComponents(in, f)) return 0;
                int n = Math.min(f.getAmount(), tankSize(i) - in.getAmount()); if (n <= 0) return 0; if (a.execute()) { tanks[at()] = f.copyWithAmount(in.getAmount() + n); setDirty(); } return n;
            }
            @Override public FluidStack drain(FluidStack f, FluidAction a) { return FluidStack.isSameFluidSameComponents(f, tank(i)) ? drain(f.getAmount(), a) : FluidStack.EMPTY; }
            @Override public FluidStack drain(int n, FluidAction a) {
                FluidStack in = tank(i); if (in.isEmpty() || n <= 0) return FluidStack.EMPTY; if (endless(i)) return in.copyWithAmount(n); n = Math.min(n, in.getAmount()); FluidStack out = in.copyWithAmount(n);
                if (a.execute()) { tanks[at()] = n == in.getAmount() ? FluidStack.EMPTY : in.copyWithAmount(in.getAmount() - n); setDirty(); } return out;
            }
        };
    }

    // ---------- the slots
    public static boolean fits(ItemStack s) { return !(s.getItem() instanceof PackItem) && !holdsPack(s); }
    private static final Pattern NAMED = Pattern.compile("drifterpacks:[a-z_]+_pack");
    /** a bag, a drawer or a storage cell with a pack in it stays out as well: that pack could be this one, and then both would be gone */
    private static boolean holdsPack(ItemStack s) {
        if (s.getComponentsPatch().isEmpty()) return false;
        var in = s.get(DataComponents.CONTAINER); if (in != null && in.nonEmptyStream().anyMatch(i -> !fits(i))) return true;
        var b = s.get(DataComponents.BUNDLE_CONTENTS); if (b != null) for (ItemStack i : b.items()) if (!fits(i)) return true;
        for (var c : s.getComponentsPatch().entrySet()) if (c.getValue().isPresent() && NAMED.matcher(String.valueOf(c.getValue().get())).find()) return true;
        var h = s.getCapability(Capabilities.ItemHandler.ITEM); if (h != null) for (int i = 0; i < h.getSlots(); i++) if (h.getStackInSlot(i).getItem() instanceof PackItem) return true;
        return false;
    }
    public int most(ItemStack s) { return s.getMaxStackSize() == 1 ? 1 : s.getMaxStackSize() * tier.stacks; }
    /** puts in what fits and gives back the rest; the stack that was given stays as it is */
    public ItemStack insert(ItemStack in) {
        if (in.isEmpty() || !fits(in)) return in; ItemStack s = in.copy(); int most = most(s), n = capacity();
        for (int i = 0; i < n && !s.isEmpty() && most > 1; i++) { ItemStack at = items.get(i); if (!at.isEmpty() && at.getCount() < most && ItemStack.isSameItemSameComponents(at, s)) { int k = Math.min(s.getCount(), most - at.getCount()); at.grow(k); s.shrink(k); } }
        for (int i = 0; i < n && !s.isEmpty(); i++) if (items.get(i).isEmpty()) items.set(i, s.split(most));
        if (s.getCount() != in.getCount()) setDirty(); return s;
    }
    /** the slots the way hoppers, pipes and networks see them: like a chest's, never more than one stack at once */
    public IItemHandler slots() {
        return new IItemHandler() {
            @Override public int getSlots() { return reach(); }
            @Override public ItemStack getStackInSlot(int i) { return getItem(i); }
            @Override public int getSlotLimit(int i) { return 64 * tier.stacks; }
            @Override public boolean isItemValid(int i, ItemStack s) { return i >= 0 && i < capacity() && fits(s); }
            @Override public ItemStack insertItem(int i, ItemStack s, boolean sim) {
                if (s.isEmpty() || !isItemValid(i, s)) return s; ItemStack in = getItem(i); if (!in.isEmpty() && !ItemStack.isSameItemSameComponents(in, s)) return s; int n = Math.min(s.getCount(), most(s) - in.getCount()); if (n <= 0) return s;
                if (!sim) { if (in.isEmpty()) items.set(i, s.copyWithCount(n)); else in.grow(n); setDirty(); } return s.copyWithCount(s.getCount() - n);
            }
            @Override public ItemStack extractItem(int i, int n, boolean sim) { ItemStack in = getItem(i); if (in.isEmpty() || n <= 0) return ItemStack.EMPTY; n = Math.min(n, Math.min(in.getCount(), in.getMaxStackSize())); return sim ? in.copyWithCount(n) : removeItem(i, n); }
        };
    }
    /** takes up to n of what is like this one */
    public int take(ItemStack like, int n) {
        int got = 0; for (int i = items.size() - 1; i >= 0 && got < n; i--) { ItemStack at = items.get(i); if (!at.isEmpty() && ItemStack.isSameItemSameComponents(at, like)) { int k = Math.min(n - got, at.getCount()); removeItem(i, k); got += k; } } return got;
    }
    public void sort() {
        List<ItemStack> all = new ArrayList<>(); for (int i = 0; i < items.size(); i++) { ItemStack s = items.get(i); items.set(i, ItemStack.EMPTY); if (s.isEmpty()) continue; int most = most(s); for (ItemStack q : all) if (q.getCount() < most && ItemStack.isSameItemSameComponents(q, s)) { int k = Math.min(s.getCount(), most - q.getCount()); q.grow(k); s.shrink(k); if (s.isEmpty()) break; } if (!s.isEmpty()) all.add(s); }
        all.sort(Comparator.<ItemStack>comparingInt(s -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getId(s.getItem())).thenComparing(s -> -s.getCount())); for (int i = 0; i < all.size(); i++) items.set(i, all.get(i)); setDirty();
    }
    @Override public int getContainerSize() { return items.size(); }
    @Override public boolean isEmpty() { return used() == 0; }
    @Override public ItemStack getItem(int i) { return i >= 0 && i < items.size() ? items.get(i) : ItemStack.EMPTY; }
    @Override public ItemStack removeItem(int i, int n) { ItemStack s = ContainerHelper.removeItem(items, i, n); if (!s.isEmpty()) setDirty(); return s; }
    @Override public ItemStack removeItemNoUpdate(int i) { return ContainerHelper.takeItem(items, i); }
    @Override public void setItem(int i, ItemStack s) { if (i >= 0 && i < items.size()) { items.set(i, s); setDirty(); } }
    @Override public void setChanged() { setDirty(); }
    @Override public boolean stillValid(Player p) { return true; }
    @Override public void clearContent() { items.replaceAll(s -> ItemStack.EMPTY); setDirty(); }
}
