package com.daworld.nexus;

import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

import java.util.List;

/** The desk in front of an Assembly Hall. Taken away, the hall goes with it; its size and its machines wait in the Nexus until a desk stands again. */
public final class HallBlock extends HorizontalDirectionalBlock implements EntityBlock {
    private static final VoxelShape SHAPE = Shapes.or(box(1, 0, 1, 15, 13, 15), box(0, 12, 0, 16, 15, 16));
    public HallBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)); }
    @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return simpleCodec(HallBlock::new); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }
    @Override protected BlockState rotate(BlockState s, Rotation r) { return s; }
    @Override protected BlockState mirror(BlockState s, Mirror m) { return s; }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new HallBE(p, s); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) { return l.isClientSide || t != Nexus.HALL_BE.get() ? null : (a, b, c, d) -> ((HallBE) d).tick(); }
    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult hit) {
        if (l instanceof ServerLevel w) { Hub h = Hall.at(l, p); if (h == null && l.getBlockEntity(p) instanceof HallBE b) { Hub q = Dock.nearest(who, l, p); Component no = refuse(q, who, l, p, s.getValue(FACING)); if (no != null) who.displayClientMessage(no.copy().withStyle(ChatFormatting.GOLD), false); else { settle(w, p, s, b, q); h = q; } } if (h != null) HallMenu.open(who, h); } return InteractionResult.sidedSuccess(l.isClientSide);
    }
    /** null when the desk of this Nexus' hall may stand there */
    static Component refuse(Hub h, Player who, Level l, BlockPos p, Direction f) { if (h == null) return Nexus.tr("dock.none"); if (h.hall.home != null) return Nexus.tr("hall.stands", h.hall.home.pos().toShortString()); Component no = Hall.reach(h, l, p); return no != null || h.hall.level == 0 || !(l instanceof ServerLevel w) ? no : Hall.room(w, h, p, f, h.hall.level); }
    @Override public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity who, ItemStack st) { if (l instanceof ServerLevel w && who instanceof Player q && l.getBlockEntity(p) instanceof HallBE b) { Hub h = Dock.nearest(q, l, p); if (refuse(h, q, l, p, s.getValue(FACING)) == null) settle(w, p, s, b, h); } }
    static void settle(ServerLevel w, BlockPos p, BlockState s, HallBE b, Hub h) { h.hall.home = GlobalPos.of(w.dimension(), p.immutable()); h.hall.facing = s.getValue(FACING); h.hall.claim(); h.hall.changed(); b.hub = h.id; if (h.hall.level > 0) b.raise(); else b.outline(1); b.update(); }
    @Override protected void onRemove(BlockState s, Level l, BlockPos p, BlockState now, boolean moved) {
        if (!s.is(now.getBlock()) && l instanceof ServerLevel w) { Hub h = Hall.at(l, p); if (h != null && h.hall.home != null && h.hall.home.pos().equals(p)) { HallBE.lower(w, h); h.hall.home = null; h.hall.claim(); h.hall.changed(); } } super.onRemove(s, l, p, now, moved);
    }

    public static final class AsItem extends BlockItem {
        public AsItem(Block b, Properties p) { super(b, p); }
        @Override public InteractionResult place(BlockPlaceContext c) {
            if (c.getLevel() instanceof ServerLevel l && c.getPlayer() != null) { Player p = c.getPlayer(); Component no = refuse(Dock.nearest(p, l, c.getClickedPos()), p, l, c.getClickedPos(), c.getHorizontalDirection().getOpposite()); if (no != null) { p.displayClientMessage(no.copy().withStyle(ChatFormatting.GOLD), false); p.inventoryMenu.sendAllDataToRemote(); return InteractionResult.FAIL; } } return super.place(c);
        }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) { l.add(Nexus.tr("hall.tip").withStyle(ChatFormatting.GRAY)); l.add(Nexus.tr("hall.tip2").withStyle(ChatFormatting.DARK_GRAY)); }
    }
}
