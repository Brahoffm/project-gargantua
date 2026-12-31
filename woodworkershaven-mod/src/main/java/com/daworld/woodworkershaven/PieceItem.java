package com.daworld.woodworkershaven;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;

import java.util.LinkedHashSet;
import java.util.List;

/** A finished piece. It keeps its woods, colours and metals. */
public final class PieceItem extends BlockItem {
    public final Piece piece;
    public PieceItem(PieceBlock b, Properties p) { super(b, p); piece = b.piece; }
    public static List<String> looks(ItemStack s, Piece p) { List<String> l = s.get(WoodworkersHaven.FINISH.get()); return l != null && l.size() == p.slots().size() ? l : p.looks(); }

    @Override public InteractionResult place(BlockPlaceContext c) {
        if (!Placing.put(c, (PieceBlock) getBlock(), looks(c.getItemInHand(), piece), true)) return InteractionResult.FAIL;
        c.getItemInHand().consume(1, c.getPlayer()); return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
    }
    @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) {
        var names = new LinkedHashSet<String>(); if (!piece.slots().isEmpty()) looks(s, piece).forEach(q -> names.add(Finish.name(q).getString())); if (!names.isEmpty()) l.add(Component.literal(String.join(", ", names)).withColor(0xE9A3BC));
        if (piece.count() > 1) l.add(Component.translatable("woodworkershaven.size", piece.w(), piece.d(), piece.h()).withColor(0xB9A6AE));
    }
}
