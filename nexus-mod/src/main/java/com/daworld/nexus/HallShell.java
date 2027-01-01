package com.daworld.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A block of an Assembly Hall. Like the tower's, it can't be broken, only taken down with its desk. */
public final class HallShell extends ShellBlock {
    public HallShell(Properties p) { super(p); }
    @Override public ItemStack getCloneItemStack(LevelReader l, BlockPos p, BlockState s) { return new ItemStack(Nexus.HALL.get()); }
    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult hit) { if (l.isClientSide) return InteractionResult.SUCCESS; Hub h = Hall.at(l, p); if (h == null) return InteractionResult.PASS; HallMenu.open(who, h); return InteractionResult.CONSUME; }
    @Override protected void attack(BlockState s, Level l, BlockPos p, Player who) { if (!l.isClientSide && Hall.at(l, p) == null) l.removeBlock(p, false); }
}
