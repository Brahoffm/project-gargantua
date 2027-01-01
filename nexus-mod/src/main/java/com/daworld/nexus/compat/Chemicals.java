package com.daworld.nexus.compat;

import com.daworld.nexus.*;
import mekanism.api.Action;
import mekanism.api.MekanismAPI;
import mekanism.api.chemical.*;
import mekanism.common.capabilities.Capabilities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

import java.util.*;

/** Gases go in and out as Mekanism does it: its tubes on any part of a Nexus, its tanks under a dock, and tanks in the hand. Only loaded when that mod is there. */
public final class Chemicals {
    private Chemicals() { }
    public static void register(RegisterCapabilitiesEvent e, Block[] all) { e.registerBlock(Capabilities.CHEMICAL.block(), (l, p, s, b, d) -> { Hub h = Hubs.at(l, p); return h == null || h.level < 2 ? null : new Tower(h); }, all); }
    static ResourceLocation id(ChemicalStack s) { return s.getChemicalHolder().unwrapKey().orElseThrow().location(); }
    static FluidStack ours(ChemicalStack s) { return s.isEmpty() ? FluidStack.EMPTY : Gas.stack(id(s), (int) Math.min(Integer.MAX_VALUE, s.getAmount())); }
    /** nothing when the game doesn't know that gas any more */
    static ChemicalStack theirs(ResourceLocation id, long n) { var c = id == null || n <= 0 ? null : MekanismAPI.CHEMICAL_REGISTRY.getHolder(id).orElse(null); return c == null || c.value().isEmptyType() ? ChemicalStack.EMPTY : new ChemicalStack(c, n); }

    /** a whole Nexus: one empty tank that takes everything, and the gases in it when its owner lets things out */
    private record Tower(Hub h) implements IChemicalHandler {
        private List<Vault.Entry> list() { return !h.pipesOut || !h.running() ? List.of() : h.vault.fluids.stream().filter(e -> Gas.is(e.key)).toList(); }
        @Override public int getChemicalTanks() { return 1 + list().size(); }
        @Override public ChemicalStack getChemicalInTank(int i) { var l = list(); return i < 1 || i > l.size() ? ChemicalStack.EMPTY : theirs(Gas.id(l.get(i - 1).key), l.get(i - 1).n); }
        @Override public void setChemicalInTank(int i, ChemicalStack s) { throw new UnsupportedOperationException("a Nexus can only be filled and drained"); }
        @Override public long getChemicalTankCapacity(int i) { return Long.MAX_VALUE; }
        @Override public boolean isValid(int i, ChemicalStack s) { return true; }
        @Override public ChemicalStack insertChemical(int i, ChemicalStack s, Action a) { if (i != 0 || s.isEmpty()) return s; long n = h.offer(Gas.key(id(s)), s.getAmount(), a.simulate()); return n <= 0 ? s : n >= s.getAmount() ? ChemicalStack.EMPTY : s.copyWithAmount(s.getAmount() - n); }
        @Override public ChemicalStack extractChemical(int i, long n, Action a) { var l = list(); if (i < 1 || i > l.size() || n <= 0) return ChemicalStack.EMPTY; Key k = l.get(i - 1).key; ChemicalStack s = theirs(Gas.id(k), n); return s.isEmpty() ? s : s.copyWithAmount(h.vault.extract(k, n, a.simulate())); }
    }

    /** a tank for gases, spoken to like one for liquids. Some sides only let in and some only let out, so each is tried */
    private static class Tank implements IFluidHandler {
        final List<IChemicalHandler> sides; Tank(List<IChemicalHandler> l) { sides = l; }
        private IChemicalHandler first() { return sides.getFirst(); }
        @Override public int getTanks() { return first().getChemicalTanks(); }
        @Override public FluidStack getFluidInTank(int i) { return ours(first().getChemicalInTank(i)); }
        @Override public int getTankCapacity(int i) { return (int) Math.min(Integer.MAX_VALUE, first().getChemicalTankCapacity(i)); }
        @Override public boolean isFluidValid(int i, FluidStack f) { return Gas.is(f) && first().isValid(i, theirs(Gas.id(f), 1)); }
        @Override public int fill(FluidStack f, FluidAction a) { if (!Gas.is(f)) return 0; ChemicalStack left = theirs(Gas.id(f), f.getAmount()); if (left.isEmpty()) return 0; for (IChemicalHandler h : sides) { ChemicalStack q = h.insertChemical(left, Action.fromFluidAction(a)); if (q.getAmount() < left.getAmount()) return (int) (f.getAmount() - q.getAmount()); } return 0; }
        @Override public FluidStack drain(FluidStack f, FluidAction a) { if (!Gas.is(f)) return FluidStack.EMPTY; ChemicalStack want = theirs(Gas.id(f), f.getAmount()); if (!want.isEmpty()) for (IChemicalHandler h : sides) { ChemicalStack q = h.extractChemical(want, Action.fromFluidAction(a)); if (!q.isEmpty()) return ours(q); } return FluidStack.EMPTY; }
        @Override public FluidStack drain(int n, FluidAction a) { for (IChemicalHandler h : sides) { ChemicalStack q = h.extractChemical(n, Action.fromFluidAction(a)); if (!q.isEmpty()) return ours(q); } return FluidStack.EMPTY; }
    }
    public static IFluidHandler tank(Level l, BlockPos p, Direction d) {
        var cap = Capabilities.CHEMICAL.block(); List<IChemicalHandler> all = new ArrayList<>(); if (d != null) { var h = l.getCapability(cap, p, d); if (h != null) all.add(h); } else for (Direction q : Direction.values()) { var h = l.getCapability(cap, p, q); if (h != null) all.add(h); } return all.isEmpty() ? null : new Tank(all);
    }
    /** a tank in the hand; it changes the stack itself */
    public static IFluidHandlerItem held(ItemStack s) {
        var h = s.getCapability(Capabilities.CHEMICAL.item()); if (h == null) return null; class Held extends Tank implements IFluidHandlerItem { Held() { super(List.of(h)); } @Override public ItemStack getContainer() { return s; } } return new Held();
    }
    public static int tint(ResourceLocation id) { ChemicalStack s = theirs(id, 1); return s.isEmpty() ? 0xFFFFFFFF : 0xFF000000 | s.getChemicalTint(); }
    public static int colour(ResourceLocation id) { ChemicalStack s = theirs(id, 1); return s.isEmpty() ? 0xFFFFFFFF : 0xFF000000 | s.getChemicalColorRepresentation(); }
    public static ResourceLocation icon(ResourceLocation id) { ChemicalStack s = theirs(id, 1); return s.isEmpty() ? null : s.getChemical().getIcon(); }
    /** so much antimatter comes out of this much polonium, as the pack has set it */
    public static int polonium() { try { var f = Class.forName("mekanism.common.config.MekanismConfig").getField("general").get(null); Object v = f.getClass().getField("spsInputPerAntimatter").get(f); return ((Number) v.getClass().getMethod("get").invoke(v)).intValue(); } catch (ReflectiveOperationException | RuntimeException e) { return 1000; } }
}
