package com.daworld.nexus;

import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

import java.util.List;

/** The desk in front of a tower. Taken away, the tower goes with it, and everything in it waits until the desk stands again. */
public final class ControllerBlock extends HorizontalDirectionalBlock implements EntityBlock {
    private static final VoxelShape SHAPE = Shapes.or(box(1, 0, 1, 15, 14, 15), box(0, 13, 0, 16, 16, 16));
    public ControllerBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)); }
    @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return simpleCodec(ControllerBlock::new); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }
    @Override protected BlockState rotate(BlockState s, Rotation r) { return s; }
    @Override protected BlockState mirror(BlockState s, Mirror m) { return s; }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new ControllerBE(p, s); }
    @SuppressWarnings("unchecked") @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) { return l.isClientSide || t != Nexus.CONTROLLER_BE.get() ? null : (a, b, c, d) -> ((ControllerBE) d).tick(); }
    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult hit) { if (!l.isClientSide) { Hub h = Hubs.at(l, p); if (h != null) NexusMenu.open(who, h); } return InteractionResult.sidedSuccess(l.isClientSide); }
    @Override public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity who, ItemStack st) {
        if (!(l instanceof ServerLevel w) || !(l.getBlockEntity(p) instanceof ControllerBE b)) return; Hub h = AsItem.of(st); if (h == null || h.home != null) h = Hubs.create(who == null ? net.minecraft.Util.NIL_UUID : who.getUUID(), who == null ? "" : who.getName().getString()); settle(w, p, s, b, h);
    }
    static void settle(ServerLevel w, BlockPos p, BlockState s, ControllerBE b, Hub h) { h.home = GlobalPos.of(w.dimension(), p.immutable()); h.facing = s.getValue(FACING); h.changed(); Hubs.claim(h); b.is(h); if (h.level > 0) b.raise(); }
    @Override protected void onRemove(BlockState s, Level l, BlockPos p, BlockState now, boolean moved) {
        if (!s.is(now.getBlock()) && l instanceof ServerLevel w) { Hub h = Hubs.at(l, p); if (h != null && h.home != null && h.home.pos().equals(p)) { ControllerBE.lower(w, h, null); h.home = null; h.changed(); Hubs.claim(h); if (h.level == 0 && h.paid.isEmpty() && h.vault.isEmpty()) Hubs.remove(h); } } super.onRemove(s, l, p, now, moved);
    }
    @Override protected List<ItemStack> getDrops(BlockState s, LootParams.Builder b) { ItemStack st = new ItemStack(this); if (b.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof ControllerBE e) { Hub h = Hubs.get(e.hub); if (h != null) st = AsItem.packed(h); } return List.of(st); }

    public static final class AsItem extends BlockItem {
        public AsItem(Block b, Properties p) { super(b, p); }
        static ItemStack packed(Hub h) { ItemStack s = new ItemStack(Nexus.CONTROLLER_ITEM.get()); CompoundTag t = new CompoundTag(); t.putUUID("nexus", h.id); t.putInt("level", h.level); t.putString("owner", h.ownerName); t.putString("kinds", Integer.toString(h.vault.kinds() + h.vault.gear)); s.set(DataComponents.CUSTOM_DATA, CustomData.of(t)); return s; }
        static Hub of(ItemStack s) { CompoundTag t = s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag(); return t.hasUUID("nexus") ? Hubs.get(t.getUUID("nexus")) : null; }
        @Override public InteractionResult place(BlockPlaceContext c) {
            if (c.getLevel() instanceof ServerLevel l && c.getPlayer() != null && of(c.getItemInHand()) instanceof Hub h) {
                Component no = !h.may(c.getPlayer()) ? Nexus.tr("not_yours", h.ownerName) : h.home != null ? Nexus.tr("stands", h.home.pos().toShortString()) : h.level == 0 ? null : ControllerBE.room(l, h, c.getClickedPos(), c.getHorizontalDirection().getOpposite(), h.level, h.style);
                if (no != null) { c.getPlayer().displayClientMessage(no.copy().withStyle(ChatFormatting.GOLD), false); c.getPlayer().inventoryMenu.sendAllDataToRemote(); return InteractionResult.FAIL; }
            } return super.place(c);
        }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) { CompoundTag t = s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag(); if (t.hasUUID("nexus")) { int n = t.getInt("level"); if (n > 0) l.add(Nexus.tr("name." + n).withStyle(ChatFormatting.GOLD)); l.add(Nexus.tr("packed", t.getString("kinds"), t.getString("owner")).withStyle(ChatFormatting.GRAY)); } else l.add(Nexus.tr("controller.tip").withStyle(ChatFormatting.GRAY)); }
    }
}
