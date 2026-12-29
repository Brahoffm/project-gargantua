package com.daworld.conjunction;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** The floor of a galaxy: 24 of them round the heart. Pipes reach the heart through any of them. */
public final class TileBlock extends Block {
    public TileBlock(Properties p) { super(p); }
    /** the heart whose floor this place belongs to */
    static HeartBE heart(Level l, BlockPos p) { for (BlockPos q : BlockPos.betweenClosed(p.offset(-2, 0, -2), p.offset(2, 0, 2))) if (l.isLoaded(q) && l.getBlockState(q).is(Conjunction.HEART.get()) && l.getBlockEntity(q) instanceof HeartBE h) return h; return null; }
    @Override protected void onPlace(BlockState s, Level l, BlockPos p, BlockState was, boolean moved) { if (!l.isClientSide) { HeartBE h = heart(l, p); if (h != null) h.look(); } }
    @Override protected void onRemove(BlockState s, Level l, BlockPos p, BlockState now, boolean moved) { super.onRemove(s, l, p, now, moved); if (!l.isClientSide && !now.is(this)) { HeartBE h = heart(l, p); if (h != null) h.look(); } }
}
