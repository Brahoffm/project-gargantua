package com.daworld.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** A block of a tower: it can't be broken, only taken down with its Nexus. Pipes may end at any of them. */
public final class ShellBlock extends Block {
    public static final IntegerProperty HIGH = IntegerProperty.create("high", 0, 4); public static final BooleanProperty GLOW = BooleanProperty.create("glow"); private static final VoxelShape[] SHAPE = {Shapes.empty(), box(0, 0, 0, 16, 4, 16), box(0, 0, 0, 16, 8, 16), box(0, 0, 0, 16, 12, 16), Shapes.block()};
    public ShellBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(HIGH, 4).setValue(GLOW, false)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(HIGH, GLOW); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE[s.getValue(HIGH)]; }
    @Override protected VoxelShape getVisualShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.empty(); }
    @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }
    @Override protected float getShadeBrightness(BlockState s, BlockGetter l, BlockPos p) { return 1; }
    @Override protected int getLightBlock(BlockState s, BlockGetter l, BlockPos p) { return 0; }
    @Override public ItemStack getCloneItemStack(LevelReader l, BlockPos p, BlockState s) { return new ItemStack(Nexus.CONTROLLER_ITEM.get()); }
    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult hit) { if (l.isClientSide) return InteractionResult.SUCCESS; Hub h = Hubs.at(l, p); if (h == null) return InteractionResult.PASS; NexusMenu.open(who, h); return InteractionResult.CONSUME; }
    /** a block that belongs to no Nexus any more goes when it is hit */
    @Override protected void attack(BlockState s, Level l, BlockPos p, Player who) { if (!l.isClientSide && Hubs.at(l, p) == null) l.removeBlock(p, false); }
}
