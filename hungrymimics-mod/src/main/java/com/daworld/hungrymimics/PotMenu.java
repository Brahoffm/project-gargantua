package com.daworld.hungrymimics;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Nine bites, a base, a dish and the finished meal. */
public final class PotMenu extends AbstractContainerMenu {
    public static final int COOK = 0, SPIT = 1, PET = 2;
    /** null only when the pot was gone before the menu opened */
    public final PotBE pot; private final Container in; private final ContainerData data;
    /** the book covers the upper slots while it is open; only used by the screen */
    public boolean covered;

    public PotMenu(int id, Inventory inv, RegistryFriendlyByteBuf b) { this(id, inv, inv.player.level().getBlockEntity(b.readBlockPos()) instanceof PotBE p ? p : null, new SimpleContainer(PotBE.SLOTS), new SimpleContainerData(3)); }
    PotMenu(int id, Inventory inv, PotBE pot) { this(id, inv, pot, pot.box, pot.data); }
    private PotMenu(int id, Inventory inv, PotBE pot, Container in, ContainerData data) {
        super(HungryMimics.MENU.get(), id); this.pot = pot; this.in = in; this.data = data;
        for (int i = 0; i < PotBE.MOST; i++) addSlot(new Part(i, 18 + i % 3 * 20, 46 + i / 3 * 20));
        addSlot(new Part(PotBE.BASE, 177, 46)); addSlot(new Part(PotBE.DISH, 209, 46)); addSlot(new Part(PotBE.MEAL, 194, 82));
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, 9 + r * 9 + c, 48 + c * 18, 155 + r * 18)); for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 48 + c * 18, 212));
        addDataSlots(data);
    }
    private final class Part extends Slot {
        Part(int i, int x, int y) { super(in, i, x, y); }
        @Override public boolean mayPlace(ItemStack s) { int i = getContainerSlot(); return !busy() && (i < PotBE.MOST ? Kitchen.eats(s) : i == PotBE.BASE ? !Kitchen.base(s).equals("dry") : i == PotBE.DISH && !Kitchen.dish(s).isEmpty()); }
        @Override public boolean mayPickup(Player p) { return !busy() || getContainerSlot() == PotBE.MEAL; }
        @Override public int getMaxStackSize() { return getContainerSlot() < PotBE.MOST ? 1 : super.getMaxStackSize(); }
        @Override public boolean isActive() { return !covered; }
    }
    public int done() { return data.get(0); }
    public int total() { return data.get(1); }
    public boolean hot() { return data.get(2) != 0; }
    public boolean busy() { return total() > 0; }

    /** one bite at a time goes into the pot, so that it can enjoy each */
    @Override public ItemStack quickMoveStack(Player p, int i) {
        Slot from = slots.get(i); ItemStack s = from.getItem(); if (s.isEmpty() || !from.mayPickup(p)) return ItemStack.EMPTY; ItemStack was = s.copy(); int own = PotBE.SLOTS;
        if (i < own) { if (!moveItemStackTo(s, own, slots.size(), true)) return ItemStack.EMPTY; from.onQuickCraft(s, was); }
        else if (slots.get(PotBE.BASE).mayPlace(s) || slots.get(PotBE.DISH).mayPlace(s)) { int t = slots.get(PotBE.BASE).mayPlace(s) ? PotBE.BASE : PotBE.DISH; if (!moveItemStackTo(s, t, t + 1, false)) return ItemStack.EMPTY; }
        else { for (int t = 0; t < PotBE.MOST; t++) if (!slots.get(t).hasItem() && slots.get(t).mayPlace(s)) { slots.get(t).setByPlayer(s.split(1)); from.setChanged(); return ItemStack.EMPTY; } return ItemStack.EMPTY; }
        if (s.isEmpty()) from.setByPlayer(ItemStack.EMPTY); else from.setChanged(); return s.getCount() == was.getCount() ? ItemStack.EMPTY : was;
    }
    @Override public boolean stillValid(Player p) { return pot != null && !pot.isRemoved() && p.canInteractWithBlock(pot.getBlockPos(), 4); }

    /** one of the buttons */
    public record Press(int id, int button) implements CustomPacketPayload {
        public static final Type<Press> TYPE = new Type<>(HungryMimics.rl("press"));
        static final StreamCodec<ByteBuf, Press> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Press::id, ByteBufCodecs.VAR_INT, Press::button, Press::new);
        @Override public Type<Press> type() { return TYPE; }
        static void handle(Press m, IPayloadContext c) { if (c.player().containerMenu instanceof PotMenu menu && menu.containerId == m.id && menu.stillValid(c.player())) menu.press(m.button, c.player()); else if (c.player().containerMenu instanceof MimicMenu<?> menu && menu.containerId == m.id && menu.stillValid(c.player())) menu.press(m.button, c.player()); }
    }
    public void press(int button, Player p) { switch (button) { case COOK -> pot.cook(); case SPIT -> pot.spit(p); case PET -> pot.show(PotBE.Act.HAPPY, 0); default -> { } } }
}
