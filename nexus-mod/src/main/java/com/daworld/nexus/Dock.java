package com.daworld.nexus;

import net.minecraft.ChatFormatting;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

import java.util.*;

/** A small plate for any side of any block that holds things. It finds the player's Nexus and what it sits on by itself; taking it off lets go again. */
public final class Dock extends Block {
    /** the way to the block it sits on */ public static final DirectionProperty FACING = BlockStateProperties.FACING;
    /** what its lamp shows: 0 waiting, 1 storage, 2 farm, 3 supply */ public static final IntegerProperty MODE = IntegerProperty.create("mode", 0, 3);
    private static final VoxelShape[] SHAPE = {box(3, 0, 3, 13, 4, 13), box(3, 12, 3, 13, 16, 13), box(3, 3, 0, 13, 13, 4), box(3, 3, 12, 13, 13, 16), box(0, 3, 3, 4, 13, 13), box(12, 3, 3, 16, 13, 13)};
    public Dock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.DOWN).setValue(MODE, 0)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, MODE); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE[s.getValue(FACING).get3DDataValue()]; }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getClickedFace().getOpposite()); }
    @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
    @Override protected BlockState mirror(BlockState s, Mirror m) { return s.setValue(FACING, m.mirror(s.getValue(FACING))); }

    /** the Nexus whose dock this is, or null */
    public static Hub hub(Level l, BlockPos p) { for (Hub h : Hubs.all()) if (link(h, l, p) != null) return h; return null; }
    static Link link(Hub h, Level l, BlockPos p) { for (Link x : h.links) if (p.equals(x.dock) && x.at.dimension() == l.dimension()) return x; return null; }
    /** the nearest Nexus this player may use, here before other worlds */
    static Hub nearest(Player p, Level l, BlockPos at) { return Hubs.all().stream().filter(h -> h.home != null && h.level > 0 && h.may(p)).min(Comparator.comparingDouble((Hub h) -> h.home.dimension() == l.dimension() ? h.home.pos().distSqr(at) : 1e18)).orElse(null); }
    /** null when it sits now, else why it can't */
    public static Component attach(Player p, ServerLevel l, BlockPos at, BlockPos to, Direction side, String name) {
        Hub h = nearest(p, l, at); if (h == null) return Nexus.tr("dock.none"); Component no = Tools.refuse(h, l, to, side); if (no != null) return no;
        Link x = Tools.add(h, l, to, side); x.dock = at.immutable(); if (name != null) { x.name = name; x.named = true; } Tools.say(p, Nexus.tr("dock.made", x.name, Nexus.tr("gui." + x.word())), true); return null;
    }
    @Override protected void onRemove(BlockState s, Level l, BlockPos p, BlockState now, boolean moved) {
        if (!now.is(this) && !l.isClientSide) for (Hub h : Hubs.all()) { Link x = link(h, l, p); if (x != null) { h.links.remove(x); x.forget(h); h.changed(); } } super.onRemove(s, l, p, now, moved);
    }
    /** says what it knows; one that belongs to nobody any more looks for a Nexus again */
    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult hit) {
        if (!(l instanceof ServerLevel sl)) return InteractionResult.SUCCESS; Hub h = hub(l, p); if (h == null) { Component no = attach(who, sl, p, p.relative(s.getValue(FACING)), s.getValue(FACING).getOpposite(), null); if (no != null) who.displayClientMessage(no.copy().withStyle(ChatFormatting.GOLD), true); return InteractionResult.CONSUME; }
        Link x = link(h, l, p); Tools.say(who, Nexus.tr(x.state == Link.State.GONE ? "dock.gone" : "dock.is", x.name, Nexus.tr("gui." + x.word()), h.ownerName), x.state != Link.State.GONE); return InteractionResult.CONSUME;
    }

    public static final class AsItem extends BlockItem {
        public AsItem(Block b, Properties p) { super(b, p); }
        /** before the chest or the furnace opens, so that nobody has to sneak */
        @Override public InteractionResult onItemUseFirst(ItemStack s, UseOnContext c) { BlockState b = c.getLevel().getBlockState(c.getClickedPos()); return b.is(Nexus.SHELL.get()) || b.is(Nexus.CONTROLLER.get()) || c.getPlayer() == null ? InteractionResult.PASS : useOn(c); }
        @Override public InteractionResult place(BlockPlaceContext c) {
            if (c.getPlayer() == null) return InteractionResult.FAIL; if (!(c.getLevel() instanceof ServerLevel l)) return InteractionResult.SUCCESS; Direction f = c.getClickedFace(); BlockPos at = c.getClickedPos(), to = at.relative(f.getOpposite()); Player p = c.getPlayer(); Hub h = nearest(p, l, at); Component no = h == null ? Nexus.tr("dock.none") : Tools.refuse(h, l, to, f); Component name = c.getItemInHand().get(DataComponents.CUSTOM_NAME);
            InteractionResult r = InteractionResult.FAIL; if (no == null) { r = super.place(c); if (r.consumesAction()) attach(p, l, at, to, f, name == null ? null : name.getString(24)); } else Tools.say(p, no.copy(), false); if (!r.consumesAction()) { p.inventoryMenu.sendAllDataToRemote(); return InteractionResult.CONSUME; } return r;
        }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) { l.add(Nexus.tr("dock.tip").withStyle(ChatFormatting.GRAY)); l.add(Nexus.tr("dock.tip2").withStyle(ChatFormatting.DARK_GRAY)); }
    }
}
