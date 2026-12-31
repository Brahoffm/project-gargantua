package com.daworld.hungrymimics;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** The menu of a mimic: its own slots first, then the bag. */
public abstract class MimicMenu<B extends MimicBE> extends AbstractContainerMenu {
    /** null only when the block was gone before the menu opened */
    public final @Nullable B mimic; protected final Container in; public final ContainerData data; public final int own;
    /** the page of the book covers the upper slots while it is open; only used by the screen */
    public boolean covered;
    MimicMenu(MenuType<?> t, int id, Inventory inv, @Nullable B mimic, Container in, ContainerData data, int[][] at) {
        super(t, id); this.mimic = mimic; this.in = in; this.data = data; own = at.length; for (int i = 0; i < own; i++) addSlot(new Part(i, at[i][0], at[i][1]));
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, 9 + r * 9 + c, 48 + c * 18, 155 + r * 18)); for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 48 + c * 18, 212)); addDataSlots(data);
    }
    abstract boolean takes(int slot, ItemStack s);
    int most(int slot) { return 64; }
    boolean busy() { return false; }
    /** a button was pressed; runs on the server */
    abstract void press(int button, Player p);
    private final class Part extends Slot {
        Part(int i, int x, int y) { super(in, i, x, y); }
        @Override public boolean mayPlace(ItemStack s) { return !busy() && takes(getContainerSlot(), s); }
        @Override public boolean mayPickup(Player p) { return !busy(); }
        @Override public int getMaxStackSize() { return most(getContainerSlot()); }
        @Override public boolean isActive() { return !covered; }
    }
    /** with shift one piece goes into each free slot that wants it, or a whole stack where a stack fits */
    @Override public ItemStack quickMoveStack(Player p, int i) {
        Slot from = slots.get(i); ItemStack s = from.getItem(); if (s.isEmpty() || !from.mayPickup(p)) return ItemStack.EMPTY; ItemStack was = s.copy();
        if (i < own) { if (!moveItemStackTo(s, own, slots.size(), true)) return ItemStack.EMPTY; from.onQuickCraft(s, was); if (s.isEmpty()) from.setByPlayer(ItemStack.EMPTY); else from.setChanged(); return s.getCount() == was.getCount() ? ItemStack.EMPTY : was; }
        for (int t = 0; t < own; t++) { Slot to = slots.get(t); if (!to.mayPlace(s)) continue; if (most(t) > 1) { if (moveItemStackTo(s, t, t + 1, false)) break; } else if (!to.hasItem()) { to.setByPlayer(s.split(1)); break; } }
        if (s.isEmpty()) from.setByPlayer(ItemStack.EMPTY); else from.setChanged(); return ItemStack.EMPTY;
    }
    @Override public boolean stillValid(Player p) { return mimic != null && !mimic.isRemoved() && p.canInteractWithBlock(mimic.getBlockPos(), 4); }
}
