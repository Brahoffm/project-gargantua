package com.daworld.hungrymimics;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** The living spellbook. */
public final class BookBlock extends MimicBlock {
    public BookBlock(Properties p) { super(p, box(1, 0, 1, 15, 10, 15)); }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return simpleCodec(BookBlock::new); }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new BookBE(p, s); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) { return l.isClientSide ? createTickerHelper(t, HungryMimics.BOOK_BE.get(), BookBE::clientTick) : null; }
    @Override void open(Level l, BlockPos at, Player p) { if (l.getBlockEntity(at) instanceof BookBE b) p.openMenu(new SimpleMenuProvider((id, inv, who) -> new BookMenu(id, inv, b), getName()), at); }
    @Override protected void onRemove(BlockState s, Level l, BlockPos at, BlockState now, boolean moved) { if (!s.is(now.getBlock()) && l.getBlockEntity(at) instanceof BookBE b) { Containers.dropContents(l, at, b.box); b.loose().forEach(i -> Block.popResource(l, at, i)); } super.onRemove(s, l, at, now, moved); }
}
