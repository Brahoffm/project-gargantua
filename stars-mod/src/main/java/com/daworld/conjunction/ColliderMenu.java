package com.daworld.conjunction;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class ColliderMenu extends AbstractContainerMenu {
    public final ColliderBE be; private final Container c;
    public ColliderMenu(int w, Inventory inv, RegistryFriendlyByteBuf b) { this(w, inv, inv.player.level().getBlockEntity(b.readBlockPos()) instanceof ColliderBE q ? q : null, new SimpleContainer(3)); }
    public ColliderMenu(int w, Inventory inv, ColliderBE be) { this(w, inv, be, be.c); }
    private ColliderMenu(int w, Inventory inv, ColliderBE be, Container c) {
        super(Conjunction.COLLIDER_MENU.get(), w); this.be = be; this.c = c;
        for (int i = 0; i < 2; i++) addSlot(new Slot(c, i, i == 0 ? 26 : 134, 37) { @Override public boolean mayPlace(ItemStack s) { return ColliderBE.fits(s); } });
        addSlot(new Slot(c, 2, 80, 60) { @Override public boolean mayPlace(ItemStack s) { return false; } });
        for (int r = 0; r < 3; r++) for (int k = 0; k < 9; k++) addSlot(new Slot(inv, 9 + r * 9 + k, 8 + k * 18, 92 + r * 18)); for (int k = 0; k < 9; k++) addSlot(new Slot(inv, k, 8 + k * 18, 150));
    }
    @Override public boolean stillValid(Player p) { return be != null && !be.isRemoved() && p.canInteractWithBlock(be.getBlockPos(), 4); }
    @Override public ItemStack quickMoveStack(Player p, int i) {
        Slot s = slots.get(i); ItemStack st = s.getItem(); if (st.isEmpty()) return ItemStack.EMPTY; ItemStack was = st.copy();
        if (i < 3 ? !moveItemStackTo(st, 3, 39, true) : !(st.getItem() instanceof Catalyst ? moveItemStackTo(st, 1, 2, false) || moveItemStackTo(st, 0, 1, false) : moveItemStackTo(st, 0, 2, false))) return ItemStack.EMPTY;
        if (st.isEmpty()) s.setByPlayer(ItemStack.EMPTY); else s.setChanged(); return was;
    }
}
