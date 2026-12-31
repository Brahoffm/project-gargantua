package com.daworld.woodworkershaven;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;

/** The inside of a piece; the window is drawn in the piece's own wood and metal. */
public final class StoreMenu extends ChestMenu {
    public final BlockPos at; public final int rows;
    public StoreMenu(int id, Inventory i, Container c, int rows, BlockPos at) { super(WoodworkersHaven.STORE.get(), id, i, c, rows); this.at = at; this.rows = rows; }
    public static StoreMenu read(int id, Inventory i, RegistryFriendlyByteBuf b) { BlockPos at = b.readBlockPos(); int rows = b.readVarInt(); return new StoreMenu(id, i, new SimpleContainer(rows * 9), rows, at); }
}
