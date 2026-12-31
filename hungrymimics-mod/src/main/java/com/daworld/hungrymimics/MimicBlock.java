package com.daworld.hungrymimics;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** What the Blaze Brewer and the Spellbook have in common: they look at you, and a click opens their menu. */
public abstract class MimicBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private final VoxelShape shape;
    protected MimicBlock(Properties p, VoxelShape shape) { super(p); this.shape = shape; registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH)); }
    abstract void open(Level l, BlockPos at, Player p);
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }
    @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
    @Override protected BlockState mirror(BlockState s, Mirror m) { return s.rotate(m.getRotation(s.getValue(FACING))); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return shape; }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override protected boolean isPathfindable(BlockState s, PathComputationType t) { return false; }
    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos at, Player p, BlockHitResult hit) { if (!l.isClientSide) open(l, at, p); return InteractionResult.sidedSuccess(l.isClientSide); }
    @Override protected boolean triggerEvent(BlockState s, Level l, BlockPos at, int id, int n) { BlockEntity b = l.getBlockEntity(at); return b != null && b.triggerEvent(id, n); }
}
