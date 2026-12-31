package com.daworld.hungrymimics;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/** Six parts or potions, a boost, and three bottles. */
public final class BrewerMenu extends MimicMenu<BrewerBE> {
    public static final int BREW = 0, SPIT = 1, PET = 2;
    private static final int[][] AT = {{18, 46}, {38, 46}, {58, 46}, {18, 66}, {38, 66}, {58, 66}, {18, 100}, {179, 46}, {199, 46}, {219, 46}};
    public BrewerMenu(int id, Inventory inv, RegistryFriendlyByteBuf b) { super(HungryMimics.BREWER_MENU.get(), id, inv, inv.player.level().getBlockEntity(b.readBlockPos()) instanceof BrewerBE m ? m : null, new SimpleContainer(BrewerBE.SLOTS), new SimpleContainerData(4), AT); }
    BrewerMenu(int id, Inventory inv, BrewerBE b) { super(HungryMimics.BREWER_MENU.get(), id, inv, b, b.box, b.data, AT); }
    public int done() { return data.get(0); }
    public int heat() { return data.get(2); }
    public int burn() { return data.get(3); }
    public boolean roar() { return burn() == Brews.ROAR; }
    @Override public boolean busy() { return data.get(1) > 0; }
    public boolean grunting() { return busy() && done() >= BrewerBE.GRUNT && done() < BrewerBE.REACH; }
    @Override boolean takes(int i, ItemStack s) { return i < BrewerBE.PARTS ? Brews.takes(s) : i == BrewerBE.BOOST ? Brews.boost(s) : BrewerBE.empty(s); }
    @Override int most(int i) { return i == BrewerBE.BOOST ? 64 : 1; }
    @Override void press(int button, Player p) { mimic.press(button, p); }
}
