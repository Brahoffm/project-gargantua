package com.daworld.hungrymimics;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class Plants {
    /** Grows on farmland like carrots. A click on a ripe one picks it, and the plant stays. */
    public static final class Crop extends CropBlock {
        private final String name; private final int back;
        Crop(Properties p, String name, int back) { super(p); this.name = name; this.back = back; }
        @Override protected ItemLike getBaseSeedId() { return HungryMimics.item(name); }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos at, Player p, BlockHitResult hit) {
            if (!isMaxAge(s)) return InteractionResult.PASS;
            if (!l.isClientSide) { pick(l, at, name, (back == 0 ? 1 : 2) + l.random.nextInt(2)); l.setBlock(at, getStateForAge(back), 2); }
            return InteractionResult.sidedSuccess(l.isClientSide);
        }
    }
    private static void pick(Level l, BlockPos at, String name, int n) { popResource(l, at, new ItemStack(HungryMimics.item(name), n)); l.playSound(null, at, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1, .8f + l.random.nextFloat() * .4f); }
    private static void popResource(Level l, BlockPos at, ItemStack s) { Block.popResource(l, at, s); }

    /** A little fruit tree, two blocks high. It keeps bearing fruit. */
    public static final class Tree extends Block implements BonemealableBlock {
        public static final IntegerProperty AGE = BlockStateProperties.AGE_3; public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
        private static final VoxelShape SMALL = box(3, 0, 3, 13, 15, 13), TRUNK = box(6, 0, 6, 10, 16, 10), CROWN = box(.5, 0, .5, 15.5, 16, 15.5);
        private final String name;
        Tree(Properties p, String name) { super(p); this.name = name; registerDefaultState(defaultBlockState().setValue(AGE, 0).setValue(HALF, DoubleBlockHalf.LOWER)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(AGE, HALF); }
        private static boolean low(BlockState s) { return s.getValue(HALF) == DoubleBlockHalf.LOWER; }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return !low(s) ? CROWN : s.getValue(AGE) < 2 ? SMALL : TRUNK; }
        @Override protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return low(s) && s.getValue(AGE) == 0 ? net.minecraft.world.phys.shapes.Shapes.empty() : getShape(s, l, p, c); }
        @Override protected boolean canSurvive(BlockState s, LevelReader l, BlockPos p) { BlockState under = l.getBlockState(p.below()); return low(s) ? Kitchen.soil(under) : under.is(this) && low(under); }
        @Override protected BlockState updateShape(BlockState s, Direction d, BlockState next, LevelAccessor l, BlockPos p, BlockPos np) {
            if (d == Direction.DOWN && !canSurvive(s, l, p)) return Blocks.AIR.defaultBlockState();
            if (d == Direction.UP && low(s) && s.getValue(AGE) >= 2 && !next.is(this)) return s.setValue(AGE, 1);   // its crown was cut: it grows again
            return s;
        }
        @Override protected boolean isRandomlyTicking(BlockState s) { return low(s) && s.getValue(AGE) < 3; }
        @Override protected void randomTick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) { if (l.getRawBrightness(p.above(), 0) >= 9 && r.nextInt(5) == 0) grow(s, l, p); }
        private boolean room(LevelReader l, BlockPos p) { BlockState up = l.getBlockState(p.above()); return up.isAir() || up.is(this); }
        private void grow(BlockState s, Level l, BlockPos p) {
            int a = Math.min(3, s.getValue(AGE) + 1); if (a >= 2 && (!room(l, p) || l.isOutsideBuildHeight(p.above()))) return;
            if (a >= 2) l.setBlock(p.above(), defaultBlockState().setValue(AGE, a).setValue(HALF, DoubleBlockHalf.UPPER), 2 | 16); l.setBlock(p, s.setValue(AGE, a), 2);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos at, Player p, BlockHitResult hit) {
            if (s.getValue(AGE) < 3) return InteractionResult.PASS; BlockPos root = low(s) ? at : at.below();
            if (!l.isClientSide) { pick(l, at, name, 2 + l.random.nextInt(3)); for (BlockPos q : new BlockPos[]{root, root.above()}) if (l.getBlockState(q).is(this)) l.setBlock(q, l.getBlockState(q).setValue(AGE, 2), 2); }
            return InteractionResult.sidedSuccess(l.isClientSide);
        }
        @Override public boolean isValidBonemealTarget(LevelReader l, BlockPos p, BlockState s) { return s.getValue(AGE) < 3 && (s.getValue(AGE) == 0 || !low(s) || room(l, p)); }
        @Override public boolean isBonemealSuccess(Level l, RandomSource r, BlockPos p, BlockState s) { return r.nextFloat() < .5f; }
        @Override public void performBonemeal(ServerLevel l, RandomSource r, BlockPos p, BlockState s) { BlockPos root = low(s) ? p : p.below(); if (l.getBlockState(root).is(this)) grow(l.getBlockState(root), l, root); }
    }
    private Plants() { }
}
