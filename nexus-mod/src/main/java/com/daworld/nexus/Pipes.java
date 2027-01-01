package com.daworld.nexus;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

/** What pipes, docks and hoppers see of a Nexus: one slot that takes everything, and what lies in it only when its owner lets things out. */
record Pipes(Hub h) implements IItemHandler, IFluidHandler, IEnergyStorage {
    private boolean out() { return h.pipesOut && h.running(); }
    @Override public int getSlots() { return out() ? 1 + h.vault.items.size() : 1; }
    private Vault.Entry at(int i) { return i > 0 && out() && i <= h.vault.items.size() ? h.vault.items.get(i - 1) : null; }
    @Override public ItemStack getStackInSlot(int i) { Vault.Entry e = at(i); return e == null ? ItemStack.EMPTY : e.key.stack((int) Math.min(Integer.MAX_VALUE, e.n)); }
    @Override public ItemStack insertItem(int i, ItemStack s, boolean sim) { if (i != 0 || s.isEmpty()) return s; int n = (int) h.offer(Key.of(s), s.getCount(), sim); return n == 0 ? s : n >= s.getCount() ? ItemStack.EMPTY : s.copyWithCount(s.getCount() - n); }
    @Override public ItemStack extractItem(int i, int n, boolean sim) { Vault.Entry e = at(i); return e == null || n <= 0 ? ItemStack.EMPTY : e.key.stack((int) h.vault.extract(e.key, Math.min(n, e.key.stackSize()), sim)); }
    @Override public int getSlotLimit(int i) { return i == 0 ? Integer.MAX_VALUE : 64; }
    @Override public boolean isItemValid(int i, ItemStack s) { return i == 0; }

    @Override public int getTanks() { return 1 + (out() ? h.vault.fluids.size() : 0); }
    @Override public FluidStack getFluidInTank(int i) { if (i == 0 || !out() || i > h.vault.fluids.size()) return FluidStack.EMPTY; var e = h.vault.fluids.get(i - 1); return Gas.is(e.key) ? FluidStack.EMPTY : e.key.fluid((int) Math.min(Integer.MAX_VALUE, e.n)); }
    @Override public int getTankCapacity(int i) { return Integer.MAX_VALUE; }
    @Override public boolean isFluidValid(int i, FluidStack f) { return !Gas.is(f); }
    @Override public int fill(FluidStack f, FluidAction a) { return f.isEmpty() || Gas.is(f) ? 0 : (int) h.offer(Key.of(f), f.getAmount(), a.simulate()); }
    @Override public FluidStack drain(FluidStack f, FluidAction a) { if (!out() || f.isEmpty() || Gas.is(f)) return FluidStack.EMPTY; Key k = Key.of(f); return k.fluid((int) h.vault.extract(k, f.getAmount(), a.simulate())); }
    @Override public FluidStack drain(int n, FluidAction a) { Key k = !out() ? null : h.vault.fluids.stream().map(e -> e.key).filter(e -> !Gas.is(e)).findFirst().orElse(null); return k == null ? FluidStack.EMPTY : k.fluid((int) h.vault.extract(k, n, a.simulate())); }

    @Override public int receiveEnergy(int n, boolean sim) { return h.receive(n, sim); }
    @Override public int extractEnergy(int n, boolean sim) { return 0; }
    @Override public int getEnergyStored() { return h.energy; }
    @Override public int getMaxEnergyStored() { return h.maxEnergy(); }
    @Override public boolean canExtract() { return false; }
    @Override public boolean canReceive() { return true; }
}
