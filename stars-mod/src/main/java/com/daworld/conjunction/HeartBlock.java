package com.daworld.conjunction;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidUtil;

import java.util.List;

public final class HeartBlock extends Block implements EntityBlock {
    private static final VoxelShape SHAPE = Shapes.or(box(0, 0, 0, 16, 16, 16), box(3, 16, 3, 13, 22, 13));
    public HeartBlock(Properties p) { super(p); }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new HeartBE(p, s); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) { return t == Conjunction.HEART_BE.get() ? (lv, p, st, be) -> ((HeartBE) be).tick() : null; }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
    @Override protected boolean triggerEvent(BlockState s, Level l, BlockPos p, int id, int a) { BlockEntity b = l.getBlockEntity(p); return b != null && b.triggerEvent(id, a); }
    private static void say(Player p, String key, Object... a) { p.displayClientMessage(Component.translatable("conjunction.say." + key, a).withStyle(ChatFormatting.LIGHT_PURPLE), true); }

    @Override protected ItemInteractionResult useItemOn(ItemStack st, BlockState s, Level l, BlockPos p, Player pl, InteractionHand h, BlockHitResult hit) {
        if (st.isEmpty() || !(l.getBlockEntity(p) instanceof HeartBE b)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        int o = st.is(Conjunction.ORBIT_2) ? 2 : st.is(Conjunction.ORBIT_3) ? 3 : 0; boolean tile = st.is(Conjunction.TILE_ITEM), star = Star.of(st) != null, bucket = st.is(Items.BUCKET); if (o == 0 && !star && !bucket && !(tile && b.missing > 0)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (l.isClientSide) return ItemInteractionResult.SUCCESS;
        if (o > 0) {
            if (b.orbits >= o) say(pl, "orbit.has"); else if (b.orbits < o - 1) say(pl, "orbit.first"); else { b.orbits = o; b.stars.setChanged(); st.consume(1, pl); l.playSound(null, p, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1, o == 2 ? 1.1f : 1.4f); say(pl, "orbit." + o); }
        } else if (star) {
            for (int i = 0; i < HeartBE.STARS; i++) if (b.open(i) && b.stars.getItem(i).isEmpty()) { b.stars.setItem(i, st.copyWithCount(1)); st.consume(1, pl); l.playSound(null, p, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1, 1.2f); if (pl instanceof ServerPlayer sp) Deeds.look(sp, b); return ItemInteractionResult.CONSUME; } say(pl, "full");
        } else if (bucket) { if (!FluidUtil.interactWithFluidHandler(pl, h, b.liquids)) say(pl, "dry"); }
        else { int put = 0; for (int n = 0; n < 24 && !st.isEmpty(); n++) { BlockPos q = HeartBE.tile(p, n); if (l.getBlockState(q).is(Conjunction.TILE.get()) || !l.getBlockState(q).canBeReplaced() || !pl.mayUseItemAt(q, hit.getDirection(), st) || !l.mayInteract(pl, q)) continue; l.setBlockAndUpdate(q, Conjunction.TILE.get().defaultBlockState()); st.consume(1, pl); put++; } if (put > 0) l.playSound(null, p, SoundEvents.DEEPSLATE_TILES_PLACE, SoundSource.BLOCKS, 1, 1); b.look(); if (b.missing > 0) say(pl, "tiles", b.missing); else say(pl, b.blocked > 0 ? "blocked" : "formed"); }
        return ItemInteractionResult.CONSUME;
    }
    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player pl, BlockHitResult hit) {
        if (pl instanceof ServerPlayer sp && l.getBlockEntity(p) instanceof HeartBE b) { b.look(); sp.openMenu(new SimpleMenuProvider((w, inv, q) -> new HeartMenu(w, inv, b), getName()), p); Deeds.look(sp, b); } return InteractionResult.sidedSuccess(l.isClientSide);
    }
    /** everything in it stays in it */
    @Override protected List<ItemStack> getDrops(BlockState s, LootParams.Builder b) { ItemStack i = new ItemStack(this); if (b.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof HeartBE h && h.used()) h.saveToItem(i, b.getLevel().registryAccess()); return List.of(i); }
    @Override protected void onPlace(BlockState s, Level l, BlockPos p, BlockState was, boolean moved) { super.onPlace(s, l, p, was, moved); tell(l, p); }
    @Override protected void onRemove(BlockState s, Level l, BlockPos p, BlockState now, boolean moved) { super.onRemove(s, l, p, now, moved); if (!now.is(this)) tell(l, p); }
    /** pipes at the tiles have to look again */
    private static void tell(Level l, BlockPos p) { if (!l.isClientSide) for (int n = 0; n < 24; n++) l.invalidateCapabilities(HeartBE.tile(p, n)); }

    static final class AsItem extends BlockItem {
        AsItem(Block b, Properties p) { super(b, p); }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> t, TooltipFlag f) {
            super.appendHoverText(s, c, t, f); var d = s.get(DataComponents.BLOCK_ENTITY_DATA); if (d == null) { t.add(Component.translatable("conjunction.tip.heart").withStyle(ChatFormatting.GRAY)); return; }
            var q = d.copyTag(); t.add(Component.translatable("conjunction.tip.holds", q.getList("stars", 10).size(), q.getInt("orbits")).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }
}
