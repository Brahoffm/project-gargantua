package com.daworld.drifter;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A pack that was put down. Which one it is, the block entity knows; the pack comes back as it was, however the block goes. */
public final class PackBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final MapCodec<PackBlock> CODEC = simpleCodec(PackBlock::new);
    private static final VoxelShape ALONG_X = Block.box(2, 0, 3.5, 14, 13, 12.5), ALONG_Z = Block.box(3.5, 0, 2, 12.5, 13, 14);
    public PackBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)); }

    @Override protected MapCodec<PackBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }
    @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
    @Override protected BlockState mirror(BlockState s, Mirror m) { return s.rotate(m.getRotation(s.getValue(FACING))); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos at, CollisionContext c) { return s.getValue(FACING).getAxis() == Direction.Axis.Z ? ALONG_X : ALONG_Z; }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override public BlockEntity newBlockEntity(BlockPos at, BlockState s) { return new PackBE(at, s); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) { return l.isClientSide ? null : createTickerHelper(t, Drifter.PLACED_BE.get(), PackBE::tick); }
    @Override public ItemStack getCloneItemStack(BlockState s, HitResult hit, LevelReader l, BlockPos at, Player p) { if (!(l.getBlockEntity(at) instanceof PackBE b)) return ItemStack.EMPTY; ItemStack i = b.pack().copy(); i.remove(Drifter.ID.get()); i.remove(Drifter.NOTE.get()); return i; }

    /** opens it; sneaking with an empty hand picks it up */
    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos at, Player p, BlockHitResult hit) {
        if (!(l.getBlockEntity(at) instanceof PackBE b) || b.pack().isEmpty()) return InteractionResult.PASS; if (!(p instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        if (!p.isSecondaryUseActive()) { PackItem.open(sp, b.pack(), at); b.setChanged(); return InteractionResult.CONSUME; }
        if (!p.getMainHandItem().isEmpty()) return InteractionResult.PASS; if (!p.mayInteract(l, at) || !p.mayBuild()) return InteractionResult.FAIL;
        ItemStack i = b.lift(); l.removeBlock(at, false); p.setItemInHand(InteractionHand.MAIN_HAND, i); l.playSound(null, at, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.BLOCKS, 1, 1); return InteractionResult.CONSUME;
    }
    /** however it goes the pack falls out, unless something moves the block or takes back that it was put there */
    @Override protected void onRemove(BlockState s, Level l, BlockPos at, BlockState now, boolean moved) {
        if (!l.isClientSide && !moved && !l.restoringBlockSnapshots && !now.is(this) && l.getBlockEntity(at) instanceof PackBE b && !b.pack().isEmpty()) popResource(l, at, b.lift());
        super.onRemove(s, l, at, now, moved);
    }
}
