package com.daworld.conjunction;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.wrapper.PlayerMainInvWrapper;
import net.neoforged.neoforge.network.PacketDistributor;

/** The window of a galaxy: its 32 places on three rings, all that the stars have shed, and the player's own slots. */
public final class HeartMenu extends AbstractContainerMenu {
    public static final int CX = 81, CY = 86; private static final int[][] RINGS = {{4, 21}, {10, 43}, {18, 67}};
    public final HeartBE be; private final ServerPlayer sp; private CompoundTag sent; private int ticks;
    /** the last state from the server (client) */ public CompoundTag state = new CompoundTag();

    /** where a place is in the window; the same numbers are in tools/star_art.py */
    public static int[] place(int i) { for (int[] r : RINGS) { if (i < r[0]) { double q = i * 2 * Math.PI / r[0] - Math.PI / 2; return new int[]{(int) Math.rint(CX + Math.cos(q) * r[1]) - 8, (int) Math.rint(CY + Math.sin(q) * r[1]) - 8}; } i -= r[0]; } throw new IllegalArgumentException(); }

    public HeartMenu(int w, Inventory inv, RegistryFriendlyByteBuf b) { this(w, inv, inv.player.level().getBlockEntity(b.readBlockPos()) instanceof HeartBE h ? h : null, new SimpleContainer(HeartBE.STARS) { @Override public int getMaxStackSize() { return 1; } }, null); }
    public HeartMenu(int w, Inventory inv, HeartBE be) { this(w, inv, be, be.stars, inv.player instanceof ServerPlayer p ? p : null); }
    private HeartMenu(int w, Inventory inv, HeartBE be, Container c, ServerPlayer sp) {
        super(Conjunction.HEART_MENU.get(), w); this.be = be; this.sp = sp;
        for (int i = 0; i < HeartBE.STARS; i++) { int n = i; int[] q = place(i); addSlot(new Slot(c, i, q[0], q[1]) {
            @Override public boolean isActive() { return be != null && be.open(n); }
            @Override public boolean mayPlace(ItemStack s) { return isActive() && Star.of(s) != null; }
            @Override public int getMaxStackSize() { return 1; }
        }); }
        for (int r = 0; r < 3; r++) for (int k = 0; k < 9; k++) addSlot(new Slot(inv, 9 + r * 9 + k, 8 + k * 18, 164 + r * 18)); for (int k = 0; k < 9; k++) addSlot(new Slot(inv, k, 8 + k * 18, 222));
    }
    @Override public boolean stillValid(Player p) { return be != null && !be.isRemoved() && p.canInteractWithBlock(be.getBlockPos(), 4); }
    @Override public ItemStack quickMoveStack(Player p, int i) {
        Slot s = slots.get(i); ItemStack st = s.getItem(); if (st.isEmpty()) return ItemStack.EMPTY; ItemStack was = st.copy();
        if (!(i < HeartBE.STARS ? moveItemStackTo(st, HeartBE.STARS, HeartBE.STARS + 36, true) : moveItemStackTo(st, 0, HeartBE.STARS, false))) return ItemStack.EMPTY;
        if (st.isEmpty()) s.setByPlayer(ItemStack.EMPTY); else s.setChanged(); return was;
    }

    @Override public void broadcastChanges() { if (sp != null && ticks++ % 5 == 0) { sync(); if (ticks % 20 == 1) Deeds.look(sp, be); } super.broadcastChanges(); }
    private void sync() {
        CompoundTag t = new CompoundTag(); ListTag l = new ListTag(); be.store().forEach((i, n) -> { CompoundTag q = new CompoundTag(); q.putInt("i", Item.getId(i)); q.putLong("n", n); l.add(q); }); t.put("store", l); t.putInt("water", be.water.getFluidAmount()); t.putInt("lava", be.lava.getFluidAmount());
        if (t.equals(sent)) return; sent = t; if (sp.connection.hasChannel(Net.Show.TYPE)) PacketDistributor.sendToPlayer(sp, new Net.Show(containerId, t));
    }
    /** what the player did in the window */
    public void act(String what, int a, int b) {
        if (sp == null) return;
        switch (what) {
            // a stack of one item: to the pointer, or with b == 1 to the inventory
            case "take" -> {
                Item i = Item.byId(a); int most = Math.min(i.getDefaultMaxStackSize(), be.take(i, i.getDefaultMaxStackSize(), true)); if (most <= 0) return;
                if (b == 1) { ItemStack s = new ItemStack(i, most); sp.getInventory().add(s); be.take(i, most - s.getCount(), false); }
                else { ItemStack c = getCarried(); if (c.isEmpty()) setCarried(new ItemStack(i, be.take(i, b == 2 ? (most + 1) / 2 : most, false))); else if (ItemStack.isSameItemSameComponents(c, new ItemStack(i)) && c.getCount() < c.getMaxStackSize()) c.grow(be.take(i, Math.min(most, c.getMaxStackSize() - c.getCount()), false)); }
            }
            case "pick" -> { if (a < 0 || a >= HeartBE.STARS) return; Star s = be.star(a); if (s == null || s.binary() || b < 0 || b >= s.a().drops().size() || s.is("wishing")) return; be.stars.setItem(a, Star.stack(s.pick(b))); }
            case "nova" -> { if (a >= 0 && a < HeartBE.STARS && be.nova(a)) Deeds.give(sp, "nova"); }
            case "liquid" -> { if (getCarried().isEmpty()) return; FluidTank t = a == 0 ? be.water : be.lava; var r = FluidUtil.tryFillContainerAndStow(getCarried(), t, new PlayerMainInvWrapper(sp.getInventory()), Integer.MAX_VALUE, sp, true); if (r.isSuccess()) setCarried(r.getResult()); }
            default -> { return; }
        }
        sync(); broadcastChanges();
    }
    /** how the list of items is sorted: most first */
    public java.util.List<ItemStack> shed() { java.util.List<ItemStack> o = new java.util.ArrayList<>(); for (var x : state.getList("store", 10)) { CompoundTag q = (CompoundTag) x; o.add(new ItemStack(Item.byId(q.getInt("i")), (int) Math.min(Integer.MAX_VALUE, q.getLong("n")))); } o.sort(java.util.Comparator.comparingInt((ItemStack s) -> -s.getCount()).thenComparing(s -> BuiltInRegistries.ITEM.getKey(s.getItem()))); return o; }
}
