package com.daworld.nexus;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

/** One kind of thing: an item or a liquid with all its data. Never changes, so it can be looked up fast. */
public final class Key {
    public final Item item; public final Fluid fluid; public final DataComponentPatch data; private final int hash;
    /** a stack of one, never to be changed */ private ItemStack one; private String name; /** AE2's own word for the same thing */ public Object ae;
    private Key(Item i, Fluid f, DataComponentPatch d) { item = i; fluid = f; data = d; hash = (System.identityHashCode(i == null ? f : i) * 31) ^ d.hashCode(); }
    /** plain things share one key: recipes name the same planks hundreds of times */ private static final java.util.Map<Item, Key> PLAIN = new java.util.concurrent.ConcurrentHashMap<>();
    public static Key of(ItemStack s) { return s.isComponentsPatchEmpty() ? of(s.getItem()) : new Key(s.getItem(), null, s.getComponentsPatch()); }
    public static Key of(Item i) { return PLAIN.computeIfAbsent(i, x -> new Key(x, null, DataComponentPatch.EMPTY)); }
    public static Key of(FluidStack f) { return new Key(null, f.getFluid(), f.getComponentsPatch()); }
    public static Key of(Fluid f) { return new Key(null, f, DataComponentPatch.EMPTY); }

    public boolean isItem() { return item != null; }
    @SuppressWarnings("deprecation") public ItemStack stack(int n) { return n <= 0 ? ItemStack.EMPTY : new ItemStack(item.builtInRegistryHolder(), n, data); }
    @SuppressWarnings("deprecation") public FluidStack fluid(int n) { return n <= 0 ? FluidStack.EMPTY : new FluidStack(fluid.builtInRegistryHolder(), n, data); }
    public ItemStack one() { if (one == null) one = stack(1); return one; }
    public int stackSize() { return isItem() ? one().getMaxStackSize() : 1000; }
    /** worn, enchanted or named things that don't stack have room of their own, so that they never use up the kinds */
    public boolean gear() { return isItem() && !data.isEmpty() && stackSize() == 1; }
    public ResourceLocation id() { return isItem() ? BuiltInRegistries.ITEM.getKey(item) : BuiltInRegistries.FLUID.getKey(fluid); }
    /** the mod it is from */ public String from() { ResourceLocation g = Gas.id(this); return (g == null ? id() : g).getNamespace(); }
    /** what to draw for it: a liquid is its bucket, and a gas a flask of it */
    private ItemStack look; public ItemStack look() { if (look == null) look = isItem() ? one() : fluid.getBucket() == Items.AIR ? Gas.flask(fluid(1)) : new ItemStack(fluid.getBucket()); return look; }
    /** the name in small letters, with the name of its mod behind an @, for the search */
    public String name() { if (name == null) name = ((isItem() ? one().getHoverName() : fluid(1).getHoverName()).getString() + " @" + from()).toLowerCase(java.util.Locale.ROOT); return name; }
    @Override public int hashCode() { return hash; }
    @Override public boolean equals(Object o) { return o == this || o instanceof Key k && k.hash == hash && k.item == item && k.fluid == fluid && k.data.equals(data); }
    @Override public String toString() { return id() + (data.isEmpty() ? "" : "+" + data.size()); }

    public CompoundTag save(HolderLookup.Provider r) {
        CompoundTag t = new CompoundTag(); t.putString(isItem() ? "i" : "f", id().toString()); if (!data.isEmpty()) t.put("d", DataComponentPatch.CODEC.encodeStart(r.createSerializationContext(NbtOps.INSTANCE), data).getOrThrow()); return t;
    }
    /** null when what it was is not in the game any more */
    public static Key load(HolderLookup.Provider r, CompoundTag t) {
        ResourceLocation id = ResourceLocation.tryParse(t.getString(t.contains("i") ? "i" : "f")); if (id == null) return null; DataComponentPatch d = DataComponentPatch.EMPTY;
        if (t.contains("d", Tag.TAG_COMPOUND)) { var q = DataComponentPatch.CODEC.parse(r.createSerializationContext(NbtOps.INSTANCE), t.get("d")).result(); if (q.isEmpty()) return null; d = q.get(); }
        if (t.contains("i")) { Item i = BuiltInRegistries.ITEM.getOptional(id).orElse(Items.AIR); return i == Items.AIR ? null : d.isEmpty() ? of(i) : new Key(i, null, d); }
        Fluid f = BuiltInRegistries.FLUID.getOptional(id).orElse(Fluids.EMPTY); return f == Fluids.EMPTY ? null : new Key(null, f, d);
    }
}
