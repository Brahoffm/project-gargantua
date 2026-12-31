package com.daworld.woodworkershaven;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;

/** One piece of furniture, finished or still being put together. A big piece is several of these blocks; each knows which one it is. */
public class PieceBlock extends BaseEntityBlock {
    /** the way its back looks, like the head of a bed */
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN, LIT = BlockStateProperties.LIT;
    private static Piece building;
    public final Piece piece; private IntegerProperty cell;

    public PieceBlock(Piece piece, Properties p) {
        super(prepare(piece, p)); this.piece = piece; BlockState s = stateDefinition.any().setValue(FACING, Direction.NORTH);
        if (piece.doors) s = s.setValue(OPEN, false); if (piece.light) s = s.setValue(LIT, false); if (cell != null) s = s.setValue(cell, 0); registerDefaultState(s);
    }
    private static Properties prepare(Piece piece, Properties p) { building = piece; if (piece.sits()) p.dynamicShape(); return p.lightLevel(s -> s.hasProperty(LIT) && s.getValue(LIT) ? 14 : 0); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING); if (building.doors) b.add(OPEN); if (building.light) b.add(LIT); if (building.count() > 1) b.add(cell = IntegerProperty.create("cell", 0, building.count() - 1));
    }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return simpleCodec(p -> new PieceBlock(piece, p)); }

    public int cell(BlockState s) { return cell == null ? 0 : s.getValue(cell); }
    public BlockPos first(BlockState s, BlockPos at) { return piece.first(at, cell(s), s.getValue(FACING)); }
    public BlockState state(Direction back, int c, boolean lit) { BlockState s = defaultBlockState().setValue(FACING, back); if (cell != null) s = s.setValue(cell, c); return piece.light ? s.setValue(LIT, lit) : s; }
    public void each(Level l, BlockState s, BlockPos at, BiConsumer<BlockPos, BlockState> r) {
        BlockPos f = first(s, at); Direction back = s.getValue(FACING);
        for (int i = 0; i < piece.count(); i++) { BlockPos p = piece.at(f, i, back); BlockState q = l.getBlockState(p); if (q.is(this) && cell(q) == i && q.getValue(FACING) == back) r.accept(p, q); }
    }
    static PieceBE main(Level l, BlockPos at) { return l.getBlockEntity(at) instanceof PieceBE b ? b.first() : null; }

    @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
    @Override protected BlockState mirror(BlockState s, Mirror m) { return s.rotate(m.getRotation(s.getValue(FACING))); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos at, CollisionContext c) { VoxelShape v = piece.shape(cell(s), s.getValue(FACING)); int d = drop(l, at); return d == 0 ? v : v.move(0, -d / 1600d, 0); }
    /** how far it sits down on what is below, in hundredths of a pixel */
    public int drop(BlockGetter l, BlockPos at) {
        if (!piece.sits()) return 0; BlockPos b = at.below(); BlockState s = l.getBlockState(b); if (s.isAir()) return 0; double top = 0; if (s.getBlock() instanceof PieceBlock q) top = q.piece.top(q.cell(s)) / 1600d - q.drop(l, b) / 1600d;
        else for (AABB a : s.getCollisionShape(l, b).toAabbs()) if (a.minX < .5 && a.maxX > .5 && a.minZ < .5 && a.maxZ > .5) top = Math.max(top, a.maxY); return top < .35 || top >= 1 ? 0 : (int) Math.round((1 - top) * 1600);
    }
    @Override protected VoxelShape getOcclusionShape(BlockState s, BlockGetter l, BlockPos at) { return net.minecraft.world.phys.shapes.Shapes.empty(); }
    @Override protected float getShadeBrightness(BlockState s, BlockGetter l, BlockPos at) { return 1; }
    @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos at) { return true; }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos at, BlockState s) { return new PieceBE(at, s); }
    @Override public ItemStack getCloneItemStack(BlockState s, HitResult hit, LevelReader l, BlockPos at, Player p) { return l.getBlockEntity(at) instanceof PieceBE b ? b.asItem() : new ItemStack(this); }

    // ---------- taking it away
    @Override public BlockState playerWillDestroy(Level l, BlockPos at, BlockState s, Player p) { PieceBE b = main(l, at); if (b != null && p.isCreative()) b.free = true; return super.playerWillDestroy(l, at, s, p); }
    @Override protected void onRemove(BlockState s, Level l, BlockPos at, BlockState now, boolean moved) {
        if (now.is(this)) { super.onRemove(s, l, at, now, moved); return; }
        PieceBE b = l.getBlockEntity(at) instanceof PieceBE e ? e.first() : null;
        if (!l.isClientSide && !l.restoringBlockSnapshots && b != null && !b.gone) {
            b.gone = true; Vec3 m = Vec3.atCenterOf(at);
            if (!b.free) for (ItemStack i : b.drops()) Containers.dropItemStack(l, m.x, m.y, m.z, i);
            if (!b.load().isEmpty()) Containers.dropItemStack(l, m.x, m.y, m.z, b.load()); if (b.done() && b.inside() != null) Containers.dropContents(l, at, b.inside());
            each(l, s, at, (q, w) -> { if (!q.equals(at)) l.setBlock(q, w.getFluidState().createLegacyBlock(), 35); });
        }
        super.onRemove(s, l, at, now, moved);
    }

    /** gives something back without filling the empty hand, so that the next click works as well */
    private static void give(Player p, ItemStack s) {
        var v = p.getInventory(); for (int pass = 0; pass < 2; pass++) for (int i = 0; i < 36 && !s.isEmpty(); i++) { if (i == v.selected) continue; ItemStack q = v.getItem(i);
            if (pass == 1 && q.isEmpty()) v.setItem(i, s.split(s.getMaxStackSize())); else if (pass == 0 && !q.isEmpty() && ItemStack.isSameItemSameComponents(q, s)) { int n = Math.min(s.getCount(), q.getMaxStackSize() - q.getCount()); if (n > 0) { q.grow(n); s.shrink(n); } } }
        if (!s.isEmpty()) v.placeItemBackInInventory(s);
    }

    // ---------- putting it together and changing it
    private static void sound(Level l, BlockPos at, SoundEvent s, float pitch) { l.playSound(null, at, s, SoundSource.BLOCKS, .8f, pitch); }
    private static void say(Player p, String key, Object... a) { p.displayClientMessage(Component.translatable("woodworkershaven." + key, a), true); }
    @Override protected ItemInteractionResult useItemOn(ItemStack s, BlockState st, Level l, BlockPos at, Player p, InteractionHand h, BlockHitResult hit) {
        PieceBE b = main(l, at); if (b == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; boolean mallet = s.is(WoodworkersHaven.MALLET.get());
        if (!b.done()) {
            if (!mallet && b.fits(s) < 0) { if (s.getItem() instanceof PartItem && !l.isClientSide) say(p, "no_part", s.getHoverName()); return s.getItem() instanceof PartItem ? ItemInteractionResult.CONSUME : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; }
            if (!p.mayBuild()) return ItemInteractionResult.FAIL; if (l.isClientSide) return ItemInteractionResult.SUCCESS;
            if (mallet) hammer(b, st, l, at, p, s, h); else { int n = b.add(s); s.consume(n, p); sound(l, at, SoundEvents.SCAFFOLDING_PLACE, 1.1f); }
            return ItemInteractionResult.CONSUME;
        }
        String[] to = new String[1]; int slot = p.mayBuild() ? slot(b, p, s, to) : -1;
        if (slot >= 0) {
            if (l.isClientSide) return ItemInteractionResult.SUCCESS; if (b.looks().get(slot).equals(to[0])) return ItemInteractionResult.CONSUME;
            b.restyle(slot, to[0]); s.consume(1, p); sound(l, at, Finish.kind(to[0]).equals("cloth") ? SoundEvents.WOOL_PLACE : Finish.wood(to[0]) ? SoundEvents.WOOD_PLACE : Finish.kind(to[0]).equals("metal") ? SoundEvents.CHAIN_PLACE : SoundEvents.SLIME_BLOCK_PLACE, 1.2f); return ItemInteractionResult.CONSUME;
        }
        if (piece.sink) {
            ItemStack r = s.is(Items.BUCKET) ? new ItemStack(Items.WATER_BUCKET) : s.is(Items.GLASS_BOTTLE) ? PotionContents.createItemStack(Items.POTION, Potions.WATER) : null;
            if (r != null) { if (!l.isClientSide) { p.setItemInHand(h, ItemUtils.createFilledResult(s, p, r)); sound(l, at, SoundEvents.BUCKET_FILL, 1); } return ItemInteractionResult.sidedSuccess(l.isClientSide); }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    /** a blow with the mallet fits the next part out of the pockets; once all are in, three more make it one piece */
    private void hammer(PieceBE b, BlockState st, Level l, BlockPos at, Player p, ItemStack mallet, InteractionHand h) {
        if (p.isCreative() && !b.complete()) { b.finish(); done(b, st, l, at); return; }
        if (!b.complete()) {
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) { ItemStack s = p.getInventory().getItem(i); if (s.isEmpty() || b.fits(s) < 0) continue; int need = b.fits(s); s.shrink(b.add(s));
                for (int k = i; k < p.getInventory().getContainerSize() && b.got(need) < piece.needs().get(need).count(); k++) { ItemStack q = p.getInventory().getItem(k); if (!q.isEmpty() && b.fits(q) == need) q.shrink(b.add(q)); }
                p.getInventory().setChanged(); sound(l, at, SoundEvents.WOOD_PLACE, .8f + l.random.nextFloat() * .3f); return; }
            sound(l, at, SoundEvents.WOOD_HIT, .7f); say(p, "missing"); return;
        }
        sound(l, at, SoundEvents.WOOD_PLACE, .7f + b.taps * .2f); if (l instanceof ServerLevel w) w.sendParticles(ParticleTypes.CRIT, at.getX() + .5, at.getY() + .8, at.getZ() + .5, 8, .3, .2, .3, .1);
        if (++b.taps < 3) { b.setChanged(); return; } mallet.hurtAndBreak(1, p, LivingEntity.getSlotForHand(h)); b.finish(); done(b, st, l, at);
    }
    private void done(PieceBE b, BlockState st, Level l, BlockPos at) {
        if (piece.light) each(l, st, at, (q, w) -> l.setBlock(q, w.setValue(LIT, true), 3)); sound(l, at, SoundEvents.VILLAGER_WORK_FLETCHER, 1); sound(l, at, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f);
        if (l instanceof ServerLevel w) each(l, st, at, (q, x) -> w.sendParticles(ParticleTypes.HAPPY_VILLAGER, q.getX() + .5, q.getY() + .6, q.getZ() + .5, 6, .4, .4, .4, 0));
    }
    /** the slot one looks at, if what is in the hand can change it; otherwise the first it can change */
    private static int slot(PieceBE b, Player p, ItemStack s, String[] to) {
        Piece q = b.piece; int any = -1; for (int i = 0; i < q.slots().size() && any < 0; i++) if ((to[0] = Finish.swap(s, q.slots().get(i).kind())) != null) any = i; if (any < 0) return -1;
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getViewVector(1).scale(p.blockInteractionRange() + 1)); double near = Double.MAX_VALUE; int found = any; Direction back = b.getBlockState().getValue(FACING);
        boolean open = b.getBlockState().hasProperty(OPEN) && b.getBlockState().getValue(OPEN);
        for (int c = 0; c < q.count(); c++) { BlockPos at = q.at(b.getBlockPos(), c, back); Vec3 o = Vec3.atLowerCornerOf(at), e2 = eye.subtract(o), n2 = end.subtract(o);
            for (int[] x : q.cells[c]) { if (x[6] < 0 || x[10] == (open ? 1 : 2)) continue; double[] t = Piece.turn(x, back); Optional<Vec3> h = new AABB(t[0], t[1], t[2], t[3], t[4], t[5]).clip(e2, n2); if (h.isEmpty()) continue; double d = h.get().distanceToSqr(e2);
                if (d < near) { near = d; int slot = x[6] % 100; if (Finish.swap(s, q.slots().get(slot).kind()) != null) found = slot; } } }
        to[0] = Finish.swap(s, q.slots().get(found).kind()); return found;
    }

    // ---------- using it
    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos at, Player p, BlockHitResult hit) {
        PieceBE b = main(l, at); if (b == null) return InteractionResult.PASS; boolean sneak = p.isSecondaryUseActive() && p.getMainHandItem().isEmpty(), can = b.done() ? piece.light || piece.doors || piece.rows > 0 || piece.seat >= 0 || piece.bed >= 0 : true;
        if (!can) return InteractionResult.PASS; if (l.isClientSide || !(p instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        if (!b.done()) { if (sneak && p.mayBuild()) { for (ItemStack i : b.undo()) if (!p.isCreative()) give(p, i); sound(l, at, SoundEvents.SCAFFOLDING_BREAK, 1); } else say(p, "how"); return InteractionResult.CONSUME; }
        if (sneak && piece.light || piece.light && piece.rows == 0 && piece.seat < 0) { boolean on = !s.getValue(LIT); each(l, s, at, (q, w) -> l.setBlock(q, w.setValue(LIT, on), 3)); l.playSound(null, at, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, .3f, on ? .7f : .6f); return InteractionResult.CONSUME; }
        if (sneak && piece.doors) { b.held = !s.getValue(OPEN); b.setChanged(); b.doors(b.held); return InteractionResult.CONSUME; }
        if (piece.bed >= 0) { sleep(s, l, at, sp, hit); return InteractionResult.CONSUME; }
        if (piece.seat >= 0) { SeatEntity.sit(sp, b, s, at); return InteractionResult.CONSUME; }
        if (piece.rows > 0) sp.openMenu(new SimpleMenuProvider((id, inv, who) -> new StoreMenu(id, inv, b.inside(), piece.rows, b.getBlockPos()), getName()), w -> { w.writeBlockPos(b.getBlockPos()); w.writeVarInt(piece.rows); });
        return InteractionResult.CONSUME;
    }

    // ---------- beds
    private void sleep(BlockState s, Level l, BlockPos at, ServerPlayer p, BlockHitResult hit) {
        Direction back = s.getValue(FACING); BlockPos f = first(s, at); int c = cell(s), y = piece.h() > 1 && piece.w() == 1 && hit.getLocation().y - f.getY() > 1.1 ? 1 : 0; BlockPos head = piece.at(f, piece.cell(piece.cx(c), y, 0), back);
        if (sleeper(l, head)) { p.displayClientMessage(Component.translatable("block.minecraft.bed.occupied"), true); return; }
        p.startSleepInBed(head).ifLeft(w -> { if (w.getMessage() != null) p.displayClientMessage(w.getMessage(), true); });
    }
    private static boolean sleeper(Level l, BlockPos at) { return !l.getEntitiesOfClass(LivingEntity.class, new AABB(at).inflate(1), e -> e.isSleeping() && e.getSleepingPos().filter(at::equals).isPresent()).isEmpty(); }
    @Override public boolean isBed(BlockState s, BlockGetter l, BlockPos at, LivingEntity e) { return piece.bed >= 0; }
    @Override public void setBedOccupied(BlockState s, Level l, BlockPos at, LivingEntity e, boolean full) { }
    @Override public Optional<ServerPlayer.RespawnPosAngle> getRespawnPosition(BlockState s, EntityType<?> t, LevelReader l, BlockPos at, float look) {
        if (piece.bed < 0 || !(l instanceof Level w) || !BedBlock.canSetSpawn(w)) return Optional.empty(); BlockPos low = at.below(piece.cy(cell(s)));
        for (int i = 0; i < piece.w(); i++) for (int k : new int[]{i, -i}) { var v = BedBlock.findStandUpPosition(t, l, low.relative(s.getValue(FACING).getClockWise(), k), s.getValue(FACING), look); if (v.isPresent()) return v.map(q -> ServerPlayer.RespawnPosAngle.of(q, at)); }
        return Optional.empty();
    }
    static List<Direction> around(Direction front) { return List.of(front, front.getClockWise(), front.getCounterClockWise(), front.getOpposite()); }
}
