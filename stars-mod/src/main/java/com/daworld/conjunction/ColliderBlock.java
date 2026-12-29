package com.daworld.conjunction;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class ColliderBlock extends Block implements EntityBlock {
    private static final VoxelShape SHAPE = Shapes.or(box(0, 0, 0, 16, 5, 16), box(3, 5, 3, 13, 11, 13), box(0, 5, 0, 3, 16, 3), box(13, 5, 0, 16, 16, 3), box(0, 5, 13, 3, 16, 16), box(13, 5, 13, 16, 16, 16));
    public ColliderBlock(Properties p) { super(p); }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new ColliderBE(p, s); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) { return t == Conjunction.COLLIDER_BE.get() ? (lv, p, st, be) -> ((ColliderBE) be).tick() : null; }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
    @Override protected boolean triggerEvent(BlockState s, Level l, BlockPos p, int id, int a) { BlockEntity b = l.getBlockEntity(p); return b != null && b.triggerEvent(id, a); }
    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player pl, BlockHitResult hit) { if (pl instanceof ServerPlayer sp && l.getBlockEntity(p) instanceof ColliderBE b) sp.openMenu(new SimpleMenuProvider((w, inv, q) -> new ColliderMenu(w, inv, b), getName()), p); return InteractionResult.sidedSuccess(l.isClientSide); }
    @Override protected void onRemove(BlockState s, Level l, BlockPos p, BlockState now, boolean moved) { if (!now.is(this) && l.getBlockEntity(p) instanceof ColliderBE b) Containers.dropContents(l, p, b.c); super.onRemove(s, l, p, now, moved); }
}
