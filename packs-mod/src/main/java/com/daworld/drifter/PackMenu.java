package com.daworld.drifter;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.items.wrapper.PlayerMainInvWrapper;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Optional;
import java.util.UUID;

/**
 * The window of a pack. Every slot of the pack is in it from the start; the client only moves the ones to be seen into view, so scrolling and searching never wait for the server.
 * First the pack's slots, then five for plug-ins, one for the singularity, and the player's own.
 */
public final class PackMenu extends AbstractContainerMenu {
    /** where the grid, the rack and the socket are in the window, in pixels */
    public static final int GX = 118, GY = 31, CX = 57, CY = 68;
    public final Tier tier; public final UUID id; public final Store store; public final int room, width, height;
    /** the last state from the server (client) */
    public CompoundTag state = new CompoundTag();
    private BlockPos at;                                                                 // where the pack stands, if it was put down
    private final ServerPlayer sp; private CompoundTag sent; private int ticks;          // sp is null on the client

    /** client */
    public PackMenu(int w, Inventory inv, RegistryFriendlyByteBuf b) { this(w, inv, null, b.readEnum(Tier.class), b.readUUID(), null); }
    public PackMenu(int w, Inventory inv, Store s, Tier t, UUID id, ServerPlayer sp) {
        super(Drifter.MENU.get(), w); tier = t; this.id = id; this.sp = sp; store = s == null ? new Store(t) : s; room = store.getContainerSize(); width = GX + t.cols * 18 + 20; height = t.rows > 4 ? 244 : 190;
        for (int i = 0; i < room; i++) addSlot(new In(i, GX + 1 + i % t.cols * 18, GY + 1 + i / t.cols * 18, i < t.cols * t.rows));
        for (int i = 0; i < 5; i++) addSlot(new Rack(i)); addSlot(new Socket());
        int ix = GX + (t.cols * 18 - 162) / 2, iy = height - 85;
        for (int r = 0; r < 4; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, r == 3 ? c : 9 + r * 9 + c, ix + c * 18 + 1, iy + r * 18 + 1 + (r == 3 ? 4 : 0)) { @Override public boolean mayPickup(Player p) { return !self(getItem()); } });
    }
    PackMenu at(BlockPos p) { at = p; return this; }
    private boolean self(ItemStack s) { return s.getItem() instanceof PackItem && id.equals(s.get(Drifter.ID.get())); }
    public int own() { return room + 6; }

    // ---------- slots
    /** a slot of the pack; it holds more than one stack from the sixth tier on, but no more than one is ever handed out at once */
    public final class In extends Slot {
        private final boolean seen;
        In(int i, int x, int y, boolean seen) { super(store, i, x, y); this.seen = seen; }
        @Override public boolean isActive() { return sp != null || seen; }
        @Override public boolean mayPlace(ItemStack s) { return getContainerSlot() < capacity() && Store.fits(s); }
        @Override public int getMaxStackSize() { return 64 * tier.stacks; }
        @Override public int getMaxStackSize(ItemStack s) { return store.most(s); }
        @Override public Optional<ItemStack> tryRemove(int n, int most, Player p) { int all = getItem().getCount(), one = getItem().getMaxStackSize(); return super.tryRemove(n < all && n > one / 2 && all > one ? (one + 1) / 2 : Math.min(n, one), most, p); }
    }
    private final class Rack extends Slot {
        final int at;
        Rack(int i) { super(new SimpleContainer(0), i, width + 4, 37 + i * 22); at = i; }
        @Override public boolean isActive() { return at < tier.sockets; }
        @Override public ItemStack getItem() { return store.plugs[at]; }
        @Override public void set(ItemStack s) { store.plugs[at] = s; setChanged(); }
        @Override public void setByPlayer(ItemStack s, ItemStack was) { set(s); }
        @Override public ItemStack remove(int n) { ItemStack s = store.plugs[at].split(n); setChanged(); return s; }
        @Override public void setChanged() { store.setDirty(); }
        @Override public int getMaxStackSize() { return 1; }
        @Override public int getMaxStackSize(ItemStack s) { return 1; }
        @Override public boolean mayPlace(ItemStack s) { if (at >= tier.sockets || !(s.getItem() instanceof PlugItem p)) return false; for (int i = 0; i < 5; i++) if (i != at && store.plugs[i].getItem() instanceof PlugItem q && q.kind == p.kind) return false; return true; }
    }
    private final class Socket extends Slot {
        Socket() { super(new SimpleContainer(0), 0, CX + 29, CY + 29); }
        @Override public boolean isActive() { return tier.pull(); }
        @Override public ItemStack getItem() { return store.core(); }
        @Override public void set(ItemStack s) { store.core(s); }
        @Override public void setByPlayer(ItemStack s, ItemStack was) { set(s); }
        @Override public ItemStack remove(int n) { ItemStack s = store.core(); store.core(ItemStack.EMPTY); return s; }
        @Override public void setChanged() { store.setDirty(); }
        @Override public int getMaxStackSize() { return 1; }
        @Override public int getMaxStackSize(ItemStack s) { return 1; }
        @Override public boolean mayPlace(ItemStack s) { return store.takes(s); }
    }
    private int capacity() { return store.capacity(); }

    /** client: shows these slots of the pack from this row on. A slot can't be moved, so new ones take their places. */
    public void show(int row, int[] which) {
        for (int i = 0; i < room; i++) if (slots.get(i).isActive()) put(i, -999, -999, false);
        for (int k = row * tier.cols, n = 0; k < which.length && n < tier.cols * tier.rows; k++, n++) put(which[k], GX + 1 + n % tier.cols * 18, GY + 1 + n / tier.cols * 18, true);
    }
    private void put(int i, int x, int y, boolean seen) { In s = new In(i, x, y, seen); s.index = i; slots.set(i, s); }

    @Override public boolean stillValid(Player p) { return sp == null || !pack().isEmpty() && (at == null || p.canInteractWithBlock(at, 4)); }
    private PackBE placed() { return at != null && sp.level().isLoaded(at) && sp.level().getBlockEntity(at) instanceof PackBE b && id.equals(b.pack().get(Drifter.ID.get())) ? b : null; }
    private ItemStack pack() { if (at == null) return Powers.find(sp, id); PackBE b = placed(); return b == null ? ItemStack.EMPTY : b.pack(); }
    /** the block has to save what its pack says about itself */
    private void touched() { PackBE b = placed(); if (b != null) b.setChanged(); }

    @Override public ItemStack quickMoveStack(Player p, int i) {
        Slot s = slots.get(i); ItemStack st = s.getItem(); if (st.isEmpty() || !s.mayPickup(p)) return ItemStack.EMPTY;
        if (i < own()) {
            ItemStack one = st.copyWithCount(Math.min(st.getCount(), st.getMaxStackSize())); int n = one.getCount(); moveItemStackTo(one, own(), own() + 36, true); if (one.getCount() < n) { s.remove(n - one.getCount()); s.setChanged(); } return ItemStack.EMPTY;
        }
        if (st.getItem() instanceof PlugItem) for (int k = 0; k < tier.sockets; k++) if (store.plugs[k].isEmpty() && slots.get(room + k).mayPlace(st)) { slots.get(room + k).set(st.split(1)); s.setChanged(); return ItemStack.EMPTY; }
        if (store.core().isEmpty() && store.takes(st)) { store.core(st.split(1)); s.setChanged(); return ItemStack.EMPTY; }
        s.setByPlayer(store.insert(st)); return ItemStack.EMPTY;
    }

    @Override public void clicked(int i, int b, ClickType t, Player p) {
        Inventory inv = p.getInventory(); boolean key = b >= 0 && b < 9 || b == 40; if (t == ClickType.SWAP && key && self(inv.getItem(b))) return;
        if (i >= 0 && i < room) {
            // more than a stack never goes to the pointer or the hotbar in one piece
            ItemStack s = slots.get(i).getItem(); if (s.getCount() > s.getMaxStackSize()) {
                if (t == ClickType.PICKUP && !getCarried().isEmpty() && !ItemStack.isSameItemSameComponents(s, getCarried())) return;
                if (t == ClickType.SWAP) { if (key && inv.getItem(b).isEmpty()) inv.setItem(b, slots.get(i).remove(s.getMaxStackSize())); return; }
            }
        }
        if (i >= room && i < room + 5 && t == ClickType.PICKUP && b == 1 && !getCarried().isEmpty() && slots.get(i).getItem().getItem() instanceof PlugItem q && q.kind == PlugItem.Kind.TRASH && !(getCarried().getItem() instanceof PlugItem)) {
            PlugItem.toggle(slots.get(i).getItem(), getCarried()); store.setDirty(); return;
        }
        super.clicked(i, b, t, p);
    }
    @Override public boolean canTakeItemForPickAll(ItemStack s, Slot at) { return at.index < room || at.index >= own(); }

    @Override public void removed(Player p) {
        super.removed(p); if (sp == null) return; ItemStack s = pack(); if (!s.isEmpty()) { note(s, store); touched(); }
    }
    static void note(ItemStack s, Store st) { s.set(Drifter.NOTE.get(), new Drifter.Note(st.used(), st.capacity(), BuiltInRegistries.ITEM.getKey(st.core().getItem()))); }

    // ---------- the server's side
    @Override public void broadcastChanges() { if (sp != null && ++ticks % 4 == 0) sync(null); super.broadcastChanges(); }

    /** tells the window all that isn't an item, if it changed or there is something to say */
    public void sync(String say) {
        if (sp == null) return; CompoundTag t = new CompoundTag(); ListTag l = new ListTag();
        for (int i = 0; i < store.tankCount(); i++) { CompoundTag q = new CompoundTag(); var f = store.tank(i); q.putString("f", f.isEmpty() ? "" : BuiltInRegistries.FLUID.getKey(f.getFluid()).toString()); q.putInt("n", f.getAmount()); q.putInt("of", store.tankSize(i)); q.putBoolean("e", store.endless(i)); l.add(q); }
        t.put("tanks", l); t.putInt("xp", store.xp); t.putInt("power", PackItem.power(pack())); t.putBoolean("pull", store.pull); t.putBoolean("link", store.link != null);
        if (say == null && t.equals(sent)) return; sent = t.copy(); if (say != null && !say.isEmpty()) t.putString("say", say); if (sp.connection.hasChannel(Net.Show.TYPE)) PacketDistributor.sendToPlayer(sp, new Net.Show(containerId, t));
    }

    public void act(String what, int arg) {
        if (sp == null) return; String say = "";
        switch (what) {
            case "sort" -> { store.sort(); sound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1.3f); }
            case "pull" -> { if (!tier.pull()) return; store.pull = !store.pull; store.setDirty(); }
            case "beam" -> { if (!tier.beam()) return; say = Powers.beam(sp, pack(), store); }
            case "save", "take" -> { int lv = store.plug(PlugItem.Kind.XP); if (lv == 0) return; boolean in = what.equals("save"); int n = in ? Powers.save(sp, store, lv, arg != 0) : Powers.take(sp, store, arg != 0); if (n > 0) sound(SoundEvents.EXPERIENCE_ORB_PICKUP, in ? .7f : 1); else say = in && sp.experienceLevel + sp.experienceProgress > 0 ? "xp_full" : "xp_none"; }
            case "tank" -> {
                if (arg < 0 || arg >= store.tankCount() || getCarried().isEmpty()) return; var h = store.handler(arg); var to = new PlayerMainInvWrapper(sp.getInventory());
                var r = FluidUtil.tryFillContainerAndStow(getCarried(), h, to, Integer.MAX_VALUE, sp, true); if (!r.isSuccess()) r = FluidUtil.tryEmptyContainerAndStow(getCarried(), h, to, Integer.MAX_VALUE, sp, true);
                if (r.isSuccess()) setCarried(r.getResult()); else say = "tank_no";
            }
            default -> { return; }
        }
        touched(); sync(say); broadcastChanges();
    }
    private void sound(net.minecraft.sounds.SoundEvent e, float pitch) { sp.level().playSound(null, sp.blockPosition(), e, SoundSource.PLAYERS, .5f, pitch); }
    public static Component said(String s) { return Component.translatable("drifterpacks.say." + s); }
}
