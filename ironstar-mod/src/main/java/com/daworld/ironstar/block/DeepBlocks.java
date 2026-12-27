package com.daworld.ironstar.block;

import com.daworld.ironstar.Reg7;
import com.daworld.ironstar.Reg9;
import com.daworld.ironstar.item.Goliath;
import com.daworld.ironstar.world.Deep;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/** The blocks of the Deep Fault and of the way down there. */
public final class DeepBlocks {
    /** closes the well after the breach. A Descent Capsule goes on top of it */
    public static class Hatch extends Block {
        public Hatch(Properties p) { super(p); }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player pl, BlockHitResult hit) { if (!l.isClientSide) pl.displayClientMessage(Component.translatable("ironstar.deep.hatch").withColor(0x6EFFA8), true); return InteractionResult.sidedSuccess(l.isClientSide); }
        @Override public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) { if (r.nextInt(4) == 0) l.addParticle(ParticleTypes.GLOW, p.getX() + r.nextDouble(), p.getY() + 1.05, p.getZ() + r.nextDouble(), 0, .06, 0); }
    }

    private static final VoxelShape HULL = Block.box(1, 0, 1, 15, 24, 15);
    /** two blocks tall to look at; takes whoever stands by it down the well, for a bucket of Fault Fuel */
    public static class Capsule extends Block implements EntityBlock {
        public Capsule(Properties p) { super(p); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return HULL; }
        @Override protected boolean canSurvive(BlockState s, LevelReader l, BlockPos p) { return l.getBlockState(p.below()).is(Reg9.HATCH.get()); }
        @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new CapsuleBE(p, s); }
        @Override protected ItemInteractionResult useItemOn(ItemStack i, BlockState s, Level l, BlockPos p, Player pl, InteractionHand h, BlockHitResult hit) {
            if (FluidUtil.getFluidHandler(i).isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (pl instanceof ServerPlayer sp && l.getBlockEntity(p) instanceof CapsuleBE b) { FluidUtil.interactWithFluidHandler(pl, h, b.tank); b.tell(sp); } return ItemInteractionResult.sidedSuccess(l.isClientSide);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player pl, BlockHitResult hit) { if (pl instanceof ServerPlayer sp && l.getBlockEntity(p) instanceof CapsuleBE b) Deep.descend(sp, b); return InteractionResult.sidedSuccess(l.isClientSide); }
    }
    public static class CapsuleBE extends BlockEntity {
        public static final int TRIP = 1000, ROOM = 4000;
        public final FluidTank tank = new FluidTank(ROOM, f -> f.is(Reg7.FAULT_FUEL.still().get())) { @Override protected void onContentsChanged() { setChanged(); } };
        public CapsuleBE(BlockPos p, BlockState s) { super(Reg9.CAPSULE_BE.get(), p, s); }
        void tell(ServerPlayer p) { p.displayClientMessage(Component.translatable("ironstar.deep.fuel", tank.getFluidAmount() / TRIP).withColor(0xF2A33A), true); }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.put("tank", tank.writeToNBT(r, new CompoundTag())); }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); tank.readFromNBT(r, t.getCompound("tank")); }
    }
    /** the capsule down below: air for whoever stands near, and the way up */
    public static class Dock extends BeltBlocks.AirMaker {
        public Dock(Properties p) { super(p, 7, 0); }
        @Override public int calm() { return 24; }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return HULL; }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player pl, BlockHitResult hit) { if (pl instanceof ServerPlayer sp && Deep.here(l)) Deep.home(sp); return InteractionResult.sidedSuccess(l.isClientSide); }
        @Override public void stepOn(Level l, BlockPos p, BlockState s, Entity e) { }
    }

    /** looks like plain rock until somebody's headlamp shines on it */
    public static class Umbrite extends Block {
        public static final BooleanProperty SEEN = BooleanProperty.create("seen"); private static final int STAY = 60;
        private static final double WIDE = Math.cos(Math.toRadians(48));
        public Umbrite(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(SEEN, false)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(SEEN); }
        /** the light falls here: this ore shows itself, and the vein it belongs to */
        public static void shine(ServerLevel l, BlockPos at) { for (BlockPos q : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) show(l, q.immutable(), 0); }
        private static void show(ServerLevel l, BlockPos p, int far) {
            BlockState s = l.getBlockState(p); if (!(s.getBlock() instanceof Umbrite b) || s.getValue(SEEN)) return; l.setBlock(p, s.setValue(SEEN, true), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE); l.scheduleTick(p, b, STAY + l.random.nextInt(20));
            if (far < 8) for (Direction d : Direction.values()) if (l.isLoaded(p.relative(d))) show(l, p.relative(d), far + 1);
        }
        private static boolean lit(ServerLevel l, BlockPos p) { Vec3 c = Vec3.atCenterOf(p); for (Player q : l.players()) { Vec3 to = c.subtract(q.getEyePosition()); double d = to.length(); if (d < 40 && Goliath.lamp(q) && (d < 2 || to.scale(1 / d).dot(q.getLookAngle()) > WIDE)) return true; } return false; }
        @Override protected void tick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) { if (!s.getValue(SEEN)) return; if (lit(l, p)) l.scheduleTick(p, this, STAY); else l.setBlock(p, s.setValue(SEEN, false), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE); }
        /** one that was left shining by a chunk that unloaded */
        @Override protected boolean isRandomlyTicking(BlockState s) { return s.getValue(SEEN); }
        @Override protected void randomTick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) { tick(s, l, p, r); }
    }

    /** raw Faultlight, as it lies in the lake: too bright and too heavy for any bucket or pump. It carries whoever falls in, and burns whoever has no suit */
    public static class Light extends Block {
        public Light(Properties p) { super(p); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.empty(); }
        @Override protected boolean skipRendering(BlockState s, BlockState o, Direction d) { return o.is(this) || super.skipRendering(s, o, d); }
        @Override protected float getShadeBrightness(BlockState s, BlockGetter l, BlockPos p) { return 1; }
        @Override protected boolean isPathfindable(BlockState s, PathComputationType t) { return false; }
        @Override public PathType getBlockPathType(BlockState s, BlockGetter l, BlockPos p, Mob m) { return PathType.LAVA; }
        @Override protected void entityInside(BlockState s, Level l, BlockPos p, Entity e) {
            if (e.isNoGravity() || e instanceof Player q && (q.getAbilities().flying || q.isSpectator())) return; e.resetFallDistance(); Vec3 v = e.getDeltaMovement(); double to = e.isShiftKeyDown() ? -.14 : .16;
            e.setDeltaMovement(v.x * .92, v.y + (to - v.y) * .35, v.z * .92); if (l instanceof ServerLevel && e.tickCount % 20 == 0 && e instanceof Player q && !Goliath.on(q)) q.hurt(l.damageSources().inFire(), 3);
        }
        @Override public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) { if (r.nextInt(24) == 0 && l.getBlockState(p.above()).isAir()) l.addParticle(ParticleTypes.GLOW, p.getX() + r.nextDouble(), p.getY() + 1.1, p.getZ() + r.nextDouble(), 0, .1, 0); }
    }
    private DeepBlocks() { }
}
