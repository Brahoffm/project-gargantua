package com.daworld.hungrymimics;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** The living pot. A click opens its menu, and everything happens in there. */
public final class PotBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape SHAPE = box(1.5, 0, 1.5, 14.5, 13, 14.5);
    public final String kind;
    public PotBlock(Properties p, String kind) { super(p); this.kind = kind; registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH)); }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return simpleCodec(p -> new PotBlock(p, kind)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }
    @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
    @Override protected BlockState mirror(BlockState s, Mirror m) { return s.rotate(m.getRotation(s.getValue(FACING))); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override protected boolean isPathfindable(BlockState s, PathComputationType t) { return false; }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new PotBE(p, s); }
    @Override public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) { return createTickerHelper(t, HungryMimics.POT_BE.get(), l.isClientSide ? PotBE::clientTick : PotBE::serverTick); }

    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos at, Player p, BlockHitResult hit) {
        if (!l.isClientSide && l.getBlockEntity(at) instanceof PotBE pot) p.openMenu(new SimpleMenuProvider((id, inv, who) -> new PotMenu(id, inv, pot), getName()), at);
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    @Override protected boolean triggerEvent(BlockState s, Level l, BlockPos at, int id, int n) { BlockEntity b = l.getBlockEntity(at); return b != null && b.triggerEvent(id, n); }
    @Override protected void onRemove(BlockState s, Level l, BlockPos at, BlockState now, boolean moved) {
        if (!s.is(now.getBlock()) && l.getBlockEntity(at) instanceof PotBE pot) pot.takeAll().forEach(i -> popResource(l, at, i));
        super.onRemove(s, l, at, now, moved);
    }
    @Override protected boolean hasAnalogOutputSignal(BlockState s) { return true; }
    @Override protected int getAnalogOutputSignal(BlockState s, Level l, BlockPos at) { return l.getBlockEntity(at) instanceof PotBE pot ? pot.food().size() : 0; }
}
