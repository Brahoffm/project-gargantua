package com.daworld.ironstar.block;

import com.daworld.ironstar.item.Headlamp;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.shapes.*;

/** where the beam of a suit's headlamp lands: light in the air or in still water, there only as long as a {@link Headlamp} points at it */
public class BeamBlock extends Block {
    public static final int STAY = 10;
    private final boolean wet;
    public BeamBlock(boolean wet, Properties p) { super(p); this.wet = wet; }
    public BlockState before() { return (wet ? Blocks.WATER : Blocks.AIR).defaultBlockState(); }
    @Override protected FluidState getFluidState(BlockState s) { return wet ? Fluids.WATER.getSource(false) : super.getFluidState(s); }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.empty(); }
    @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return !wet; }
    @Override protected void tick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) {
        if (Headlamp.points(l, p)) l.scheduleTick(p, this, STAY); else l.setBlock(p, before(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }
    /** a light left behind by a crash or a chunk that unloaded */
    @Override protected boolean isRandomlyTicking(BlockState s) { return true; }
    @Override protected void randomTick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) { tick(s, l, p, r); }
}
