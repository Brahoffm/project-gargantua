package com.daworld.woodworkershaven;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.function.Consumer;

/** The drawings of every piece. Opens in the air or sneaking; on a block it lays out the chosen piece as an outline to build in. */
public final class PatternBookItem extends Item {
    /** set by the client: opens the window */
    public static Consumer<InteractionHand> open = h -> { };
    public PatternBookItem(Properties p) { super(p); }
    public static PieceBlock chosen(ItemStack s) { String id = s.get(WoodworkersHaven.PATTERN.get()); return id == null ? null : WoodworkersHaven.block(id); }

    @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) { if (l.isClientSide) open.accept(h); return InteractionResultHolder.sidedSuccess(p.getItemInHand(h), l.isClientSide); }
    @Override public InteractionResult useOn(UseOnContext c) {
        PieceBlock b = chosen(c.getItemInHand()); Player p = c.getPlayer(); if (b == null || p == null || p.isSecondaryUseActive()) { if (c.getLevel().isClientSide) open.accept(c.getHand()); return InteractionResult.sidedSuccess(c.getLevel().isClientSide); }
        if (!Placing.put(new BlockPlaceContext(c), b, b.piece.looks(), false)) { p.displayClientMessage(Component.translatable("woodworkershaven.no_room", b.piece.w(), b.piece.d(), b.piece.h()), true); return InteractionResult.FAIL; }
        return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
    }
    @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) {
        PieceBlock b = chosen(s); if (b != null) l.add(Component.translatable("woodworkershaven.chosen", b.getName()).withColor(0xE9A3BC));
        l.add(Component.translatable("item.woodworkershaven.pattern_book.tip").withColor(0xB9A6AE));
    }
}
