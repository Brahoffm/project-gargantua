package com.daworld.ironstar.block;

import com.daworld.ironstar.Reg11;
import com.daworld.ironstar.item.Goliath;
import com.daworld.ironstar.machine.GateBE;
import com.daworld.ironstar.machine.SmallBE;
import com.daworld.ironstar.world.Airtight;
import com.daworld.ironstar.world.Belt;
import com.daworld.ironstar.world.Friends;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.Tags;

import java.util.*;

/** Doors for places without air. The Bulkhead Door slides up and lets a little air out. The Star Doors open four blades, and a film keeps the air in while you walk through. Two of them can be linked into an airlock: never both open. */
public final class Doors {
    public static final IntegerProperty COL = IntegerProperty.create("col", 0, 2), ROW = IntegerProperty.create("row", 0, 2); public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final int SHUT = 0, SAFE = 1, AJAR = 2, WAIT = 3;
    private static void say(Player p, String key, int color, Object... a) { p.displayClientMessage(Component.translatable("ironstar.door." + key, a).withColor(color), true); }

    public static class SlideDoor extends Block implements EntityBlock {
        public final int wide, high; public final boolean film;
        public SlideDoor(Properties p, int wide, int high, boolean film) { super(p); this.wide = wide; this.high = high; this.film = film; registerDefaultState(defaultBlockState().setValue(HeatBlock.FACING, Direction.NORTH).setValue(COL, 0).setValue(ROW, 0).setValue(OPEN, false)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(HeatBlock.FACING, COL, ROW, OPEN); }
        /** the way the columns run */
        public static Direction across(BlockState s) { return s.getValue(HeatBlock.FACING).getCounterClockWise(); }
        public static BlockPos base(BlockPos p, BlockState s) { return p.relative(across(s), -s.getValue(COL)).below(s.getValue(ROW)); }
        public DoorBE main(Level l, BlockPos p, BlockState s) { return l.getBlockEntity(base(p, s)) instanceof DoorBE b ? b : null; }
        public List<BlockPos> cells(BlockPos base, BlockState s) { List<BlockPos> o = new ArrayList<>(wide * high); for (int c = 0; c < wide; c++) for (int r = 0; r < high; r++) o.add(base.relative(across(s), c).above(r)); return o; }

        /** fits itself into the hole that was clicked: of all the ways it could stand here, the one with the most wall around it */
        @Override public BlockState getStateForPlacement(BlockPlaceContext x) {
            BlockState s = defaultBlockState().setValue(HeatBlock.FACING, x.getHorizontalDirection().getOpposite()); Level l = x.getLevel(); BlockState best = null; int most = -1; Direction a = across(s);
            for (int r = 0; r < high; r++) for (int c = 0; c < wide; c++) {
                BlockState t = s.setValue(COL, c).setValue(ROW, r); BlockPos b = base(x.getClickedPos(), t); boolean free = true; for (BlockPos q : cells(b, t)) free &= !l.isOutsideBuildHeight(q) && l.getBlockState(q).canBeReplaced(x) && l.getWorldBorder().isWithinBounds(q); if (!free) continue;
                int wall = 0; for (int k = 0; k < high; k++) { if (firm(l, b.relative(a, -1).above(k))) wall++; if (firm(l, b.relative(a, wide).above(k))) wall++; } for (int k = 0; k < wide; k++) { if (firm(l, b.relative(a, k).below())) wall++; if (firm(l, b.relative(a, k).above(high))) wall++; }
                if (wall > most) { most = wall; best = t; }
            }
            return best;
        }
        private static boolean firm(Level l, BlockPos p) { return !l.getBlockState(p).canBeReplaced(); }
        @Override public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity who, ItemStack i) {
            if (l.isClientSide) return; BlockPos b = base(p, s); for (int c = 0; c < wide; c++) for (int r = 0; r < high; r++) { BlockPos q = b.relative(across(s), c).above(r); if (!q.equals(p)) l.setBlock(q, s.setValue(COL, c).setValue(ROW, r), UPDATE_ALL); }
            if (l.getBlockEntity(b) instanceof DoorBE d && who instanceof Player pl) d.owner = pl.getUUID();
        }
        @Override protected void onRemove(BlockState s, Level l, BlockPos p, BlockState now, boolean moved) {
            if (!s.is(now.getBlock()) && !l.isClientSide) { BlockPos b = base(p, s); if (l.getBlockEntity(b) instanceof DoorBE d) d.part(); for (int c = 0; c < wide; c++) for (int r = 0; r < high; r++) { BlockPos q = b.relative(across(s), c).above(r); BlockState o = l.getBlockState(q); if (!q.equals(p) && o.is(this) && o.getValue(COL) == c && o.getValue(ROW) == r && o.getValue(HeatBlock.FACING) == s.getValue(HeatBlock.FACING)) l.setBlock(q, Blocks.AIR.defaultBlockState(), UPDATE_ALL | UPDATE_SUPPRESS_DROPS); } }
            super.onRemove(s, l, p, now, moved);
        }
        // ---- what it stops. Nothing hostile gets through an open one either
        private static VoxelShape plate(BlockState s, double t) { return s.getValue(HeatBlock.FACING).getAxis() == Direction.Axis.Z ? Block.box(0, 0, 8 - t, 16, 16, 8 + t) : Block.box(8 - t, 0, 0, 8 + t, 16, 16); }
        private static final Map<BlockState, VoxelShape> RIMS = new IdentityHashMap<>();
        private VoxelShape rim(BlockState s) {
            synchronized (RIMS) { return RIMS.computeIfAbsent(s, k -> { boolean z = k.getValue(HeatBlock.FACING).getAxis() == Direction.Axis.Z; Direction a = across(k); boolean up = a.getAxisDirection() == Direction.AxisDirection.POSITIVE; int c = k.getValue(COL), r = k.getValue(ROW); boolean low = up ? c == 0 : c == wide - 1, far = up ? c == wide - 1 : c == 0; VoxelShape o = Shapes.empty();
                if (low) o = Shapes.or(o, z ? Block.box(0, 0, 2, 2, 16, 14) : Block.box(2, 0, 0, 14, 16, 2)); if (far) o = Shapes.or(o, z ? Block.box(14, 0, 2, 16, 16, 14) : Block.box(2, 0, 14, 14, 16, 16)); if (r == high - 1) o = Shapes.or(o, z ? Block.box(0, 14, 2, 16, 16, 14) : Block.box(2, 14, 0, 14, 16, 16)); if (r == 0 && film) o = Shapes.or(o, z ? Block.box(0, 0, 2, 16, 2, 14) : Block.box(2, 0, 0, 14, 2, 16));
                return o.isEmpty() ? plate(k, 1) : o; }); }
        }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(OPEN) ? rim(s) : plate(s, film ? 6 : 3); }
        @Override protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(OPEN) ? film && c instanceof EntityCollisionContext e && e.getEntity() instanceof Enemy ? plate(s, 1) : Shapes.empty() : plate(s, film ? 6 : 3); }
        @Override protected boolean isPathfindable(BlockState s, PathComputationType t) { return false; }
        @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }
        @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }
        @Override protected float getShadeBrightness(BlockState s, BlockGetter l, BlockPos p) { return 1; }

        @Override protected ItemInteractionResult useItemOn(ItemStack i, BlockState s, Level l, BlockPos p, Player pl, InteractionHand h, BlockHitResult hit) {
            if (!i.is(Tags.Items.TOOLS_WRENCH)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; if (!l.isClientSide && main(l, p, s) instanceof DoorBE d) d.link(pl); return ItemInteractionResult.sidedSuccess(l.isClientSide);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player pl, BlockHitResult hit) { if (!l.isClientSide && main(l, p, s) instanceof DoorBE d) d.press(pl); return InteractionResult.sidedSuccess(l.isClientSide); }
        @Override protected boolean hasAnalogOutputSignal(BlockState s) { return true; }
        @Override protected int getAnalogOutputSignal(BlockState s, Level l, BlockPos p) { return s.getValue(OPEN) ? 15 : 0; }
        @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return s.getValue(COL) == 0 && s.getValue(ROW) == 0 ? new DoorBE(p, s) : null; }
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) { return s.getValue(COL) == 0 && s.getValue(ROW) == 0 ? (lv, p, st, be) -> { if (be instanceof DoorBE b) b.tick(); } : null; }
    }

    /** the whole door; it sits in its lowest corner */
    public static class DoorBE extends SmallBE implements Belt.Air {
        /** who it opens for: everybody, the team of whoever set it, or only redstone */
        public static final int ALL = 0, TEAM = 1, SIGNAL = 2; public static final int REACH = 32, CHAMBER = 512, STAYS = 60, GRACE = 100, HISS = 20; private static final String FIRST = "ironstar_airlock";
        public UUID owner; private int mode; private BlockPos mate; private int wish, openFor, shutFor = 99, lamp; private boolean signal; private Airtight.Room chamber; private boolean fed; private int looked; private final Set<UUID> came = new HashSet<>();
        /** the blades, for whoever draws them: 0 shut, 1 open */
        public float now, last;
        public DoorBE(BlockPos p, BlockState s) { super(Reg11.DOOR_BE.get(), p, s); }
        public SlideDoor door() { return (SlideDoor) getBlockState().getBlock(); }
        public boolean open() { return getBlockState().getValue(OPEN); }
        public int lamp() { return lamp; } public int mode() { return mode; }
        public BlockPos mate() { return mate; }
        public Vec3 middle() { Direction a = SlideDoor.across(getBlockState()); SlideDoor d = door(); return Vec3.atCenterOf(worldPosition).add(a.getStepX() * (d.wide - 1) / 2., (d.high - 1) / 2., a.getStepZ() * (d.wide - 1) / 2.); }
        public AABB box() { BlockPos f = worldPosition.relative(SlideDoor.across(getBlockState()), door().wide - 1).above(door().high - 1); return AABB.encapsulatingFullBlocks(worldPosition, f); }
        /** a Star Door always does. A Bulkhead Door does, if it isn't held open */
        public boolean holdsAir() { return door().film || !open() || openFor < GRACE; }
        private DoorBE other() { return mate != null && level.isLoaded(mate) && level.getBlockEntity(mate) instanceof DoorBE o && worldPosition.equals(o.mate) ? o : null; }

        // ---- two of them
        public void link(Player p) {
            if (!Friends.of(owner, p)) { say(p, "not_yours", 0xFF7460); return; }
            if (mate != null) { part(); say(p, "parted", 0xF2A33A); level.playSound(null, worldPosition, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, .6f, 1.5f); return; }
            CompoundTag t = p.getPersistentData(); DoorBE o = t.contains(FIRST) && level.isLoaded(BlockPos.of(t.getLong(FIRST))) && level.getBlockEntity(BlockPos.of(t.getLong(FIRST))) instanceof DoorBE b && b != this && b.mate == null ? b : null;
            if (o == null || !o.worldPosition.closerThan(worldPosition, REACH)) { t.putLong(FIRST, worldPosition.asLong()); say(p, "first", 0x9CC8FF); level.playSound(null, worldPosition, SoundEvents.COPPER_BULB_TURN_ON, SoundSource.BLOCKS, .7f, 1); return; }
            t.remove(FIRST); mate = o.worldPosition; o.mate = worldPosition; looked = o.looked = 0; sync(); o.sync(); say(p, "linked", 0x6EFFA8); level.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, .6f, 1.6f); if (p instanceof ServerPlayer sp) GateBE.award(sp, "airlock");
        }
        public void part() { DoorBE o = mate != null && level.getBlockEntity(mate) instanceof DoorBE b ? b : null; if (o != null && worldPosition.equals(o.mate)) { o.mate = null; o.chamber = null; o.sync(); } mate = null; chamber = null; sync(); }

        // ---- opening
        public boolean may(Player p) { return mode == ALL || mode == TEAM && Friends.of(owner, p); }
        public void press(Player p) {
            if (p.isSecondaryUseActive()) { if (!Friends.of(owner, p)) { say(p, "not_yours", 0xFF7460); return; } mode = (mode + 1) % 3; sync(); say(p, "mode." + mode, 0x9CC8FF); level.playSound(null, worldPosition, SoundEvents.COPPER_BULB_TURN_ON, SoundSource.BLOCKS, .6f, .8f + mode * .2f); return; }
            if (mode == SIGNAL) { say(p, "signal", 0xF2A33A); return; } if (!may(p)) { say(p, "locked", 0xFF7460); level.playSound(null, worldPosition, SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, .7f, 1.2f); return; }
            wish = open() && !door().film ? 0 : STAYS; for (DoorBE t : twins()) t.wish = wish; DoorBE o = other(); if (o != null) { came.remove(p.getUUID()); o.came.add(p.getUUID()); if (o.open()) say(p, "other", 0xF2A33A); }
        }
        /** two Bulkhead Doors side by side move as one */
        private List<DoorBE> twins() { if (door().wide > 1) return List.of(); List<DoorBE> out = new ArrayList<>(1); for (int k = -1; k < 2; k += 2) if (level.getBlockEntity(worldPosition.relative(SlideDoor.across(getBlockState()), k)) instanceof DoorBE b && b.door() == door() && b.facing() == facing()) out.add(b); return out; }
        private boolean called(DoorBE o) {
            boolean any = false; Vec3 m = middle(); double far = 2.2 + door().wide * .5;
            for (Player p : level.players()) {
                if (p.isSpectator() || !p.isAlive() || Math.abs(p.getY() + .9 - m.y) > door().high * .5 + 1.5) continue; double d = Math.hypot(p.getX() - m.x, p.getZ() - m.z); boolean in = o != null && inside(o, p); if (o != null && !in && d < far + 1) { came.add(p.getUUID()); o.came.remove(p.getUUID()); }
                if (!may(p) || mode == SIGNAL) continue;
                if (in) { boolean here = came.contains(p.getUUID()), there = o.came.contains(p.getUUID()); any |= here != there ? there : d <= p.position().distanceTo(o.middle()); } else any |= door().film && d < far;
            }
            return any;
        }
        private boolean inside(DoorBE o, Player p) {
            long at = p.blockPosition().asLong(); if (chamber != null && chamber.in().contains(at)) return true; Vec3 a = middle(), b = o.middle(), q = p.position().add(0, .9, 0), f = Vec3.atLowerCornerOf(facing().getNormal()), g = Vec3.atLowerCornerOf(o.facing().getNormal());
            return box().intersects(p.getBoundingBox()) ? false : q.subtract(a).dot(f) * b.subtract(a).dot(f) > 0 && q.subtract(b).dot(g) * a.subtract(b).dot(g) > 0 && q.distanceTo(a) < 8 && q.distanceTo(b) < 8;
        }
        private void slide(boolean to) { for (BlockPos q : door().cells(worldPosition, getBlockState())) { BlockState s = level.getBlockState(q); if (s.is(getBlockState().getBlock())) level.setBlock(q, s.setValue(OPEN, to), Block.UPDATE_ALL); } openFor = shutFor = 0; level.playSound(null, BlockPos.containing(middle()), to ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, .5f, door().film ? 1.5f : 1.1f); if (door().film) level.playSound(null, BlockPos.containing(middle()), SoundEvents.BREEZE_SLIDE, SoundSource.BLOCKS, .5f, to ? 1.6f : 1.2f); }
        @Override public void tick() {
            if (level.isClientSide) { last = now; now = Math.clamp(now + (open() ? .1f : -.1f), 0, 1); return; }
            long t = level.getGameTime() + worldPosition.asLong() % 7; if (open()) openFor++; else shutFor++; if (t % 2 == 0) { boolean s = false; for (BlockPos q : door().cells(worldPosition, getBlockState())) s |= level.hasNeighborSignal(q); signal = s; }
            DoorBE o = other(); if (mate != null && o == null && level.isLoaded(mate)) part(); boolean want = signal || wish > 0 || called(o); for (DoorBE w : twins()) want |= w.signal; if (wish > 0 && (open() || o == null || t % 4 == 0)) wish--;
            if (open()) { if (!want && openFor > 10 && level.getEntitiesOfClass(LivingEntity.class, box(), e -> !e.isSpectator()).isEmpty()) { slide(false); if (o != null) { level.playSound(null, BlockPos.containing(middle()), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .35f, 1.7f); } } }
            else if (want) { boolean ok = o == null || !o.open() && o.shutFor >= HISS && !(o.signal && signal && o.worldPosition.asLong() < worldPosition.asLong()); if (ok) slide(true); }
            if (o != null) lock(o, t); int was = lamp; if (t % 5 == 0) lamp = open() ? AJAR : o != null && o.open() ? WAIT : holds() ? SAFE : SHUT; if (lamp != was) sync();
        }
        private boolean holds() { Vec3 m = middle(); Vec3 f = Vec3.atLowerCornerOf(facing().getNormal()); return Belt.airAt(level, m.add(f)) || Belt.airAt(level, m.subtract(f)); }
        /** the room between the two: the door with the lower corner looks after it */
        private void lock(DoorBE o, long t) {
            if (worldPosition.asLong() > o.worldPosition.asLong() || open() || o.open()) return;
            if (looked-- <= 0) { looked = 40; chamber = null; Direction f = facing(); for (Direction d : new Direction[]{f, f.getOpposite()}) { if (o.middle().subtract(middle()).dot(Vec3.atLowerCornerOf(d.getNormal())) <= 0) continue; BlockPos s = worldPosition.relative(d); if (Airtight.seals(level, s, level.getBlockState(s))) continue; Airtight.Room r = Airtight.look(level, s, CHAMBER, false); if (r != null && r.sills().contains(o.worldPosition.asLong())) chamber = r; } o.chamber = chamber; fed = false; if (chamber != null) { fed = fed(this) || fed(o); } }
            if (chamber == null || !fed) return;
            for (Player p : level.players()) if (chamber.in().contains(BlockPos.containing(p.getX(), p.getEyeY(), p.getZ()).asLong())) { int in = Goliath.breatheIn(Goliath.core(p), 400); if (in > 0 && t % 4 == 0 && level instanceof ServerLevel sl) { sl.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + .2, p.getZ(), 4, .5, .1, .5, .01); if (t % 12 == 0) level.playSound(null, p.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .25f, 1.9f); } }
        }
        /** whether there is air on the far side of this door, the one away from the chamber */
        private boolean fed(DoorBE d) { Vec3 m = d.middle(), f = Vec3.atLowerCornerOf(d.facing().getNormal()); for (int k = -1; k < 2; k += 2) { Vec3 q = m.add(f.scale(k)); if (!chamber.in().contains(BlockPos.containing(q).asLong()) && Belt.airAt(level, q, this)) return true; } return false; }
        @Override public boolean covers(double x, double y, double z) { DoorBE o; return fed && chamber != null && (o = other()) != null && worldPosition.asLong() < o.worldPosition.asLong() && chamber.holds(BlockPos.containing(x, y, z).asLong()); }
        @Override public boolean calms(BlockPos p) { return covers(p.getX() + .5, p.getY() + .5, p.getZ() + .5); }
        @Override public void onLoad() { super.onLoad(); Belt.air(level, this); }
        @Override public void setRemoved() { super.setRemoved(); Belt.noAir(level, this); }
        @Override public void clearRemoved() { super.clearRemoved(); Belt.air(level, this); }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); if (owner != null) t.putUUID("owner", owner); t.putInt("mode", mode); if (mate != null) t.putLong("mate", mate.asLong()); t.putInt("lamp", lamp); }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); owner = t.hasUUID("owner") ? t.getUUID("owner") : null; mode = Math.clamp(t.getInt("mode"), 0, 2); mate = t.contains("mate") ? BlockPos.of(t.getLong("mate")) : null; lamp = t.getInt("lamp"); if (level == null) now = last = getBlockState().getValue(OPEN) ? 1 : 0; }
    }
    private Doors() { }
}
