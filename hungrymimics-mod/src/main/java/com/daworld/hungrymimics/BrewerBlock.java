package com.daworld.hungrymimics;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** The living brewing stand. */
public final class BrewerBlock extends MimicBlock {
    public BrewerBlock(Properties p) { super(p, box(1.5, 0, 1.5, 14.5, 12, 14.5)); }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return simpleCodec(BrewerBlock::new); }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new BrewerBE(p, s); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) { return createTickerHelper(t, HungryMimics.BREWER_BE.get(), l.isClientSide ? BrewerBE::clientTick : BrewerBE::serverTick); }
    @Override void open(Level l, BlockPos at, Player p) { if (l.getBlockEntity(at) instanceof BrewerBE b) p.openMenu(new SimpleMenuProvider((id, inv, who) -> new BrewerMenu(id, inv, b), getName()), at); }
    @Override protected void onRemove(BlockState s, Level l, BlockPos at, BlockState now, boolean moved) { if (!s.is(now.getBlock()) && l.getBlockEntity(at) instanceof BrewerBE b) Containers.dropContents(l, at, b.box); super.onRemove(s, l, at, now, moved); }
}
