package com.daworld.conjunction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The heart of a galaxy: up to 32 stars on three orbits, how far each has grown, and all that they have shed.
 * A star grows from 0 to 1, flares, gives its share and grows again. The client counts along by itself and is set right now and then.
 */
public final class HeartBE extends BlockEntity {
    public static final int STARS = 32, TANK = 64_000, STEP = 10; private static final int[] FIRST = {0, 4, 14, 32};
    /** no star flares more often than this, in seconds (before what makes it faster) */
    public static final double SHORTEST = 300;
    public int orbits = 1; public boolean formed; public int missing = 24, blocked;
    public final double[] grown = new double[STARS]; /** hours each star has worked at its place, up to what a supernova can give */ public final double[] shone = new double[STARS]; private final double[][] rest = new double[STARS][2]; private final Star[] was = new Star[STARS];
    /** client: when each star last flared, in game time */ public final long[] flared = new long[STARS];
    private final Map<Item, Long> store = new LinkedHashMap<>(); private List<Item> order = List.of(); private int age; private boolean loading;
    public final SimpleContainer stars = new SimpleContainer(STARS) {
        @Override public int getMaxStackSize() { return 1; }
        @Override public boolean canPlaceItem(int i, ItemStack s) { return open(i) && Star.of(s) != null; }
        @Override public void setChanged() { super.setChanged(); if (!loading) swapped(); }
    };
    public final FluidTank water = tank(Fluids.WATER), lava = tank(Fluids.LAVA);

    public HeartBE(BlockPos p, BlockState s) { super(Conjunction.HEART_BE.get(), p, s); }
    private FluidTank tank(Fluid f) { return new FluidTank(TANK, q -> q.is(f)) { @Override protected void onContentsChanged() { setChanged(); } }; }

    // ---------- the stars
    public boolean open(int i) { return i >= 0 && i < FIRST[orbits]; }
    public static int orbit(int i) { return i < 4 ? 0 : i < 14 ? 1 : 2; }
    public Star star(int i) { return Star.of(stars.getItem(i)); }
    /** the star before it on the same orbit; an Echo copies that one */
    public Star beside(int i) { int o = orbit(i), n = FIRST[o + 1] - FIRST[o]; return star(FIRST[o] + Math.floorMod(i - FIRST[o] - 1, n)); }
    private void swapped() {
        for (int i = 0; i < STARS; i++) { Star n = star(i), o = was[i]; if (n == null ? o != null : !n.same(o)) { grown[i] = shone[i] = 0; rest[i][0] = rest[i][1] = 0; } else if (n != null && n.pick() != o.pick()) rest[i][0] = 0; was[i] = n; }
        send();
    }
    public static boolean night(Level l) { long t = l.getDayTime() % 24000; return t >= 13000 && t < 23000; }
    /** how much faster a Wanderer makes the others: only the strongest counts */
    public double wander() { int r = 0; for (int i = 0; i < STARS; i++) { Star s = star(i); if (s != null && s.is("wanderer")) r = Math.max(r, s.rank()); } return 1 + r * Config.WANDERER.get(); }

    /** what one star gives: for each thing its item and how many in an hour, before what makes it faster */
    public record Gift(Kinds.Drop drop, double hourly) { }
    public List<Gift> gifts(int i) {
        Star s = star(i); if (s == null) return List.of(); if (s.is("echo")) { Star o = beside(i); return o == null || o.is("echo") || o.is("wishing") || o.is("wanderer") || o.is("eclipse") ? List.of() : gifts(o.rank(Math.min(o.rank(), s.rank())), .5); }
        return s.is("wishing") || s.is("wanderer") ? List.of() : gifts(s, 1);
    }
    private static List<Gift> gifts(Star s, double part) { var d = s.a().drop(s.pick()); Gift g = new Gift(d, d.hourly() * s.times() * part); return s.binary() ? List.of(g, new Gift(s.b().drop(0), s.b().drop(0).hourly() * s.times() * part)) : List.of(g); }
    /** seconds from one flare to the next at plain speed: long enough for a Dwarf to give a whole item */
    public static double period(Star s) {
        double r = s.a().drops().isEmpty() ? 0 : s.a().drop(s.pick()).hourly(); if (s.binary()) r = Math.min(r, s.b().drop(0).hourly());
        return s.is("wishing") ? 1200 : r <= 0 ? SHORTEST : Math.max(SHORTEST, 3600 / r);
    }
    private double period(int i) { Star s = star(i); if (s.is("echo")) { Star o = beside(i); return o == null || o.a().drops().isEmpty() ? SHORTEST : period(o); } return period(s); }
    /** how fast it grows: 1 is plain, 0 means it waits */
    public double speed(int i, double wander) {
        Star s = star(i); if (s == null || level == null || !formed || !open(i)) return 0; if (s.is("wishing")) return 1; if (s.is("eclipse") && !night(level)) return 0;
        return s.is("wanderer") ? 0 : (i < 4 ? Config.INNER.get() : 1) * wander;
    }

    void tick() {
        if (level == null) return; if (level.isClientSide) { grow(1); return; }
        age++; if (age % 40 == 1) look(); if (age % STEP == 0) { grow(STEP); setChanged(); } if (age % 600 == 0) send();
    }
    /** lets ticks pass for the stars */
    public void grow(int ticks) {
        if (!formed || !Config.ready()) return; double w = wander();
        for (int i = 0; i < STARS; i++) {
            double v = speed(i, w); if (v <= 0) continue; if (grown[i] < 1) shone[i] = Math.min(1000, shone[i] + ticks / 72000.); grown[i] += ticks / 20. / period(i) * v;
            if (grown[i] < 1) continue; if (level.isClientSide) { if (stars.getItem(i).isEmpty()) continue; grown[i] -= Math.floor(grown[i]); flared[i] = level.getGameTime(); continue; }
            int n = (int) grown[i]; if (give(i, n)) grown[i] -= n; else grown[i] = 1;
        }
    }
    /** the harvest of n flares; false if there is no room for any of it, and the star waits */
    private boolean give(int i, int n) {
        Star s = star(i); if (s.is("wishing")) { for (int k = 0; k < n * s.rank(); k++) wish(level.random); return true; }
        List<Gift> g = gifts(i); if (g.isEmpty()) return true; boolean any = false; double p = period(i) * n / 3600;
        for (int k = 0; k < g.size(); k++) if (space(g.get(k).drop) > 0) { any = true; double q = g.get(k).hourly * p + rest[i][k]; long whole = (long) (q + 1e-6); rest[i][k] = Math.max(0, q - whole); add(g.get(k).drop, whole, false); }
        return any;
    }
    private void wish(RandomSource r) { var d = Kinds.of("wishing").drops(); add(d.get(r.nextInt(d.size())), 1, true); }

    // ---------- what they shed
    private long space(Kinds.Drop d) { return d.water() ? TANK - water.getFluidAmount() : d.lava() ? TANK - lava.getFluidAmount() : Config.ROOM.get() - count(d.item()); }
    private void add(Kinds.Drop d, long n, boolean all) {
        if (n <= 0) return; if (d.liquid()) { (d.water() ? water : lava).fill(new FluidStack(d.water() ? Fluids.WATER : Fluids.LAVA, (int) Math.min(TANK, n * 1000)), IFluidHandler.FluidAction.EXECUTE); return; }
        put(d.item(), all ? n : Math.min(n, space(d)));
    }
    private void put(Item i, long n) { if (n <= 0) return; if (store.merge(i, n, Long::sum) == n) order = List.copyOf(store.keySet()); setChanged(); }
    public long count(Item i) { return store.getOrDefault(i, 0L); }
    public Map<Item, Long> store() { return store; }
    /** takes up to this many out */
    public int take(Item i, int n, boolean only) { int k = (int) Math.min(n, count(i)); if (k <= 0) return 0; if (!only) { if (store.merge(i, (long) -k, Long::sum) <= 0) { store.remove(i); order = List.copyOf(store.keySet()); } setChanged(); } return k; }

    public final IItemHandler items = new IItemHandler() {
        @Override public int getSlots() { return order.size(); }
        @Override public ItemStack getStackInSlot(int s) { if (s < 0 || s >= order.size()) return ItemStack.EMPTY; Item i = order.get(s); return new ItemStack(i, (int) Math.min(Integer.MAX_VALUE, count(i))); }
        @Override public ItemStack insertItem(int s, ItemStack st, boolean sim) { return st; }
        @Override public ItemStack extractItem(int s, int n, boolean sim) { if (s < 0 || s >= order.size() || n <= 0) return ItemStack.EMPTY; Item i = order.get(s); int k = take(i, Math.min(n, i.getDefaultMaxStackSize()), sim); return k == 0 ? ItemStack.EMPTY : new ItemStack(i, k); }
        @Override public int getSlotLimit(int s) { return Integer.MAX_VALUE; }
        @Override public boolean isItemValid(int s, ItemStack st) { return false; }
    };
    public final IFluidHandler liquids = new IFluidHandler() {
        private FluidTank at(int t) { return t == 0 ? water : lava; }
        @Override public int getTanks() { return 2; }
        @Override public FluidStack getFluidInTank(int t) { return at(t).getFluid(); }
        @Override public int getTankCapacity(int t) { return TANK; }
        @Override public boolean isFluidValid(int t, FluidStack f) { return false; }
        @Override public int fill(FluidStack f, FluidAction a) { return 0; }
        @Override public FluidStack drain(FluidStack f, FluidAction a) { return f.is(Fluids.WATER) ? water.drain(f, a) : f.is(Fluids.LAVA) ? lava.drain(f, a) : FluidStack.EMPTY; }
        @Override public FluidStack drain(int n, FluidAction a) { return (water.isEmpty() ? lava : water).drain(n, a); }
    };

    /** how many hours of its work a star would give now: only as many as it has shone here, so that making stars to blow them up is never worth it */
    public double haul(int i) { Star s = star(i); return s == null || !s.nova() ? 0 : Math.min(Config.novaNow(), shone[i]); }
    /** blows up a Quasar: hours of its work at once, and the star is gone */
    public boolean nova(int i) {
        Star s = star(i); double h = haul(i); if (!formed || h < Math.min(1, Config.novaNow()) || h <= 0) return false;
        for (Gift g : gifts(s, 1)) add(g.drop, Math.round(g.hourly * h), true); stars.setItem(i, ItemStack.EMPTY);
        if (level instanceof ServerLevel l) { double x = worldPosition.getX() + .5, y = worldPosition.getY() + 2.6, z = worldPosition.getZ() + .5; l.sendParticles(ParticleTypes.FLASH, x, y, z, 3, .3, .3, .3, 0); l.sendParticles(ParticleTypes.END_ROD, x, y, z, 160, .2, .2, .2, .35); l.sendParticles(ParticleTypes.FIREWORK, x, y, z, 90, .2, .2, .2, .25); l.playSound(null, worldPosition, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1.2f, .7f); l.playSound(null, worldPosition, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST_FAR, SoundSource.BLOCKS, 1.5f, .8f); l.blockEvent(worldPosition, getBlockState().getBlock(), 1, 0); }
        return true;
    }
    /** client: when the last supernova was */ public long burst = -1000;
    @Override public boolean triggerEvent(int id, int a) { if (id != 1) return super.triggerEvent(id, a); if (level != null && level.isClientSide) burst = level.getGameTime(); return true; }

    // ---------- the 5 x 5 x 5
    public static BlockPos tile(BlockPos p, int n) { if (n >= 12) n++; return p.offset(n % 5 - 2, 0, n / 5 - 2); }
    /** counts what is missing of the floor and what stands in the way */
    void look() {
        if (level == null || level.isClientSide) return; int m = 0, b = 0; for (int n = 0; n < 24; n++) if (!level.getBlockState(tile(worldPosition, n)).is(Conjunction.TILE.get())) m++;
        for (BlockPos q : BlockPos.betweenClosed(worldPosition.offset(-2, 1, -2), worldPosition.offset(2, 4, 2))) { BlockState s = level.getBlockState(q); if (!s.isAir() && !s.getCollisionShape(level, q).isEmpty()) b++; }
        // galaxies don't share a floor
        for (BlockPos q : BlockPos.betweenClosed(worldPosition.offset(-4, 0, -4), worldPosition.offset(4, 0, 4))) if (!q.equals(worldPosition) && level.isLoaded(q) && level.getBlockState(q).is(Conjunction.HEART.get())) b++;
        boolean f = m + b == 0; if (m != missing || b != blocked || f != formed) { missing = m; blocked = b; formed = f; send(); }
    }

    // ---------- saving and sending
    private void send() { setChanged(); if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS); }
    private void look(CompoundTag t, HolderLookup.Provider r) {
        t.putInt("orbits", orbits); ListTag s = new ListTag(); for (int i = 0; i < STARS; i++) if (!stars.getItem(i).isEmpty()) { CompoundTag q = (CompoundTag) stars.getItem(i).save(r); q.putInt("at", i); q.putDouble("grown", grown[i]); q.putDouble("shone", shone[i]); q.putDouble("rest0", rest[i][0]); q.putDouble("rest1", rest[i][1]); s.add(q); } t.put("stars", s);
    }
    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.saveAdditional(t, r); look(t, r); CompoundTag q = new CompoundTag(); store.forEach((i, n) -> q.putLong(BuiltInRegistries.ITEM.getKey(i).toString(), n)); t.put("store", q); t.put("water", water.writeToNBT(r, new CompoundTag())); t.put("lava", lava.writeToNBT(r, new CompoundTag())); t.putBoolean("formed", formed);
    }
    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.loadAdditional(t, r); orbits = Math.clamp(t.getInt("orbits"), 1, 3); loading = true; stars.clearContent(); boolean[] has = new boolean[STARS];
        for (Tag x : t.getList("stars", Tag.TAG_COMPOUND)) { CompoundTag q = (CompoundTag) x; int i = q.getInt("at"); if (i < 0 || i >= STARS) continue; stars.setItem(i, ItemStack.parseOptional(r, q)); grown[i] = q.getDouble("grown"); shone[i] = q.getDouble("shone"); rest[i][0] = q.getDouble("rest0"); rest[i][1] = q.getDouble("rest1"); has[i] = true; }
        for (int i = 0; i < STARS; i++) { was[i] = star(i); if (!has[i]) grown[i] = shone[i] = rest[i][0] = rest[i][1] = 0; } loading = false; formed = t.getBoolean("formed"); if (t.contains("missing")) { missing = t.getInt("missing"); blocked = t.getInt("blocked"); }
        if (t.contains("store")) { store.clear(); CompoundTag q = t.getCompound("store"); for (String k : q.getAllKeys()) { Item i = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(k)).orElse(Items.AIR); if (i != Items.AIR && q.getLong(k) > 0) store.put(i, q.getLong(k)); } order = List.copyOf(store.keySet()); water.readFromNBT(r, t.getCompound("water")); lava.readFromNBT(r, t.getCompound("lava")); }
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { CompoundTag t = new CompoundTag(); look(t, r); t.putBoolean("formed", formed); t.putInt("missing", missing); t.putInt("blocked", blocked); return t; }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    /** it has been used: something would be lost if it were only a new one */
    boolean used() { return orbits > 1 || !stars.isEmpty() || !store.isEmpty() || !water.isEmpty() || !lava.isEmpty(); }
}
