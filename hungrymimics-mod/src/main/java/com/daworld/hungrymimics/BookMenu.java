package com.daworld.hungrymimics;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Something to eat, something to enchant, and lapis. The pages belong to the book itself. */
public final class BookMenu extends MimicMenu<BookBE> {
    /** PAGE + n: spit page n; FUSE + 5 * a + b: make one page of a and b */
    public static final int CHEW = 0, PET = 2, BITE = 3, PAGE = 10, FUSE = 100;
    private static final int[][] AT = {{18, 35}, {18, 63}, {18, 91}};
    public BookMenu(int id, Inventory inv, RegistryFriendlyByteBuf b) { super(HungryMimics.BOOK_MENU.get(), id, inv, inv.player.level().getBlockEntity(b.readBlockPos()) instanceof BookBE m ? m : null, new SimpleContainer(BookBE.SLOTS), new SimpleContainerData(0), AT); }
    BookMenu(int id, Inventory inv, BookBE b) { super(HungryMimics.BOOK_MENU.get(), id, inv, b, b.box, new SimpleContainerData(0), AT); }
    @Override boolean takes(int i, ItemStack s) { return i == BookBE.EAT ? BookBE.food(s) : i == BookBE.GEAR ? BookBE.gear(s) : s.is(Items.LAPIS_LAZULI); }
    @Override int most(int i) { return i == BookBE.LAPIS ? 64 : 1; }
    @Override void press(int button, Player p) { if (button == CHEW) mimic.chew(); else if (button == PET) mimic.pet(); else if (button == BITE) mimic.bite(); else if (button >= FUSE) mimic.fuse((button - FUSE) / BookBE.PAGES, (button - FUSE) % BookBE.PAGES, p); else if (button >= PAGE) mimic.spit(button - PAGE, p); }
}
