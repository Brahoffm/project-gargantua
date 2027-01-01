package com.daworld.ironstar.block;

import com.daworld.ironstar.Reg10;
import com.daworld.ironstar.item.Goliath;
import com.daworld.ironstar.machine.Cell;
import com.daworld.ironstar.machine.GateBE;
import com.daworld.ironstar.machine.SmallBE;
import com.daworld.ironstar.world.Airtight;
import com.daworld.ironstar.world.Belt;
import com.daworld.ironstar.world.Deep;
import com.daworld.ironstar.world.Hollow;
import com.daworld.ironstar.world.Weight;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.Tags;

import java.util.*;

/** What bends weight and keeps pressure out, and the blocks that only stand in ruins. */
public final class RuinBlocks {
    private static void say(Player p, String k, int color, Object... a) { p.displayClientMessage(Component.translatable("ironstar." + k, a).withColor(color), true); }

    // ---- weight
    /** an old core that still holds its weight. One from a ruin reaches as far as that ruin; placed again, it makes a small room normal */
    public static class Core extends Block implements EntityBlock {
        private final boolean heart;
        public Core(Properties p, boolean heart) { super(p); this.heart = heart; }
        @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new CoreBE(p, s); }
        @Override public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) { for (int k = 0; k < 2; k++) l.addParticle(heart ? ParticleTypes.WITCH : ParticleTypes.END_ROD, p.getX() + r.nextDouble() * 1.6 - .3, p.getY() + r.nextDouble() * 1.6 - .3, p.getZ() + r.nextDouble() * 1.6 - .3, 0, .01, 0); }
    }
    public static class CoreBE extends BlockEntity implements Weight.Source {
        private float weight = 1; private int wide = 6, up = 6, down = 6;
        public CoreBE(BlockPos p, BlockState s) { super(Reg10.CORE_BE.get(), p, s); }
        public void set(float weight, int wide, int up, int down) { this.weight = weight; this.wide = wide; this.up = up; this.down = down; setChanged(); }
        @Override public boolean covers(double x, double y, double z) { double dy = y - worldPosition.getY(); return Math.abs(x - worldPosition.getX() - .5) <= wide + .5 && Math.abs(z - worldPosition.getZ() - .5) <= wide + .5 && dy >= -down && dy <= up + 1; }
        @Override public float weight() { return weight; }
        @Override public double size() { return (2.0 * wide + 1) * (2.0 * wide + 1) * (up + down + 1); }
        @Override public void onLoad() { super.onLoad(); Weight.add(level, this); }
        @Override public void setRemoved() { super.setRemoved(); Weight.remove(level, this); }
        @Override public void clearRemoved() { super.clearRemoved(); Weight.add(level, this); }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.putFloat("weight", weight); t.putInt("wide", wide); t.putInt("up", up); t.putInt("down", down); }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); if (t.contains("weight")) { weight = t.getFloat("weight"); wide = t.getInt("wide"); up = t.getInt("up"); down = t.getInt("down"); } }
    }
    /** sets the weight of everybody around it. A click changes the weight, a click with Sneak how far it reaches */
    public static class AnchorBE extends SmallBE implements Weight.Source {
        public static final float[] WEIGHTS = {1, 0, .34f, 1.5f, 2}; public static final int[] REACH = {4, 8, 12, 16};
        public final Cell cell = new Cell(200_000, 2000, 0, this::setChanged); private int weight, reach = 1; private boolean on; private final Set<LivingEntity> held = Collections.newSetFromMap(new WeakHashMap<>());
        public AnchorBE(BlockPos p, BlockState s) { super(Reg10.ANCHOR_BE.get(), p, s); }
        public int uses() { return 20 + REACH[reach] * 5; }
        public boolean on() { return on; }
        @Override public boolean covers(double x, double y, double z) { return on && worldPosition.distToCenterSqr(x, y, z) <= REACH[reach] * REACH[reach]; }
        @Override public float weight() { return WEIGHTS[weight]; }
        @Override public double size() { return Math.pow(REACH[reach], 3) * 4; }
        @Override public void tick() {
            if (level.isClientSide) return; on = !level.hasNeighborSignal(worldPosition) && cell.use(uses()); lit(on); if (level.getGameTime() % 10 != 0) return;
            for (Iterator<LivingEntity> i = held.iterator(); i.hasNext(); ) { LivingEntity e = i.next(); if (!e.isAlive() || e.level() != level || !covers(e.getX(), e.getY() + e.getBbHeight() / 2, e.getZ())) { Weight.set(e, 1); i.remove(); } }
            if (on) for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(worldPosition).inflate(REACH[reach]), e -> !(e instanceof Player) && covers(e.getX(), e.getY() + e.getBbHeight() / 2, e.getZ()))) { Weight.set(e, weight()); held.add(e); }
        }
        @Override public void gone() { held.forEach(e -> Weight.set(e, 1)); held.clear(); }
        @Override public boolean click(Player p, ItemStack it) {
            if (level.isClientSide) return true; if (p.isSecondaryUseActive()) reach = (reach + 1) % REACH.length; else weight = (weight + 1) % WEIGHTS.length; setChanged();
            level.playSound(null, worldPosition, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, .5f, .8f + weight * .15f); say(p, on ? "anchor.set" : "anchor.off", on ? 0x9CC8FF : 0xF2A33A, Component.translatable("ironstar.anchor.weight." + weight), REACH[reach], uses()); return true;
        }
        @Override public int signal() { return on ? weight + 1 : 0; }
        @Override public void onLoad() { super.onLoad(); Weight.add(level, this); }
        @Override public void setRemoved() { super.setRemoved(); Weight.remove(level, this); }
        @Override public void clearRemoved() { super.clearRemoved(); Weight.add(level, this); }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.putInt("energy", cell.getEnergyStored()); t.putInt("weight", weight); t.putInt("reach", reach); }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); cell.set(t.getInt("energy")); weight = Math.clamp(t.getInt("weight"), 0, WEIGHTS.length - 1); if (t.contains("reach")) reach = Math.clamp(t.getInt("reach"), 0, REACH.length - 1); }
    }

    // ---- pressure
    /** fills a closed room with air. Nothing presses on anybody in it */
    public static class PumpBE extends SmallBE implements Belt.Air {
        public static final int ROOM = 4096, USES = 60, HOLDS = 100;
        public final Cell cell = new Cell(200_000, 2000, 0, this::setChanged); private Airtight.Room room; private boolean on, closed; private int leaking;
        public PumpBE(BlockPos p, BlockState s) { super(Reg10.PUMP_BE.get(), p, s); }
        public int room() { return closed ? room.in().size() : 0; }
        public void scan() {
            Airtight.Room now = Airtight.look(level, worldPosition, ROOM, true); if (now != null) { room = now; closed = true; leaking = 0; return; }
            if (closed && leaking == 0) { leaking = HOLDS; for (Player p : level.players()) if (covers(p.getX(), p.getEyeY(), p.getZ())) { say(p, "pump.leak", 0xFF7460); level.playSound(null, p.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .8f, .6f); } }
        }
        @Override public void tick() {
            if (level.isClientSide) return; on = !level.hasNeighborSignal(worldPosition) && cell.use(closed && room.drips() ? USES * 3 : USES); lit(on && closed);
            if (leaking > 0 && --leaking == 0) { closed = false; room = null; } if (level.getGameTime() % 20 == 0) scan();
        }
        @Override public boolean covers(double x, double y, double z) { return on && closed && room.holds(BlockPos.containing(x, y, z).asLong()); }
        @Override public boolean calms(BlockPos p) { return on && closed && room.holds(p.asLong()); }
        @Override public boolean click(Player p, ItemStack it) { if (level.isClientSide) return true; scan(); if (!on) say(p, "pump.off", 0xF2A33A, USES); else if (!closed || leaking > 0) say(p, "pump.open", 0xFF7460, ROOM); else say(p, "pump.on", 0x7FD8FF, room.in().size()); return true; }
        @Override public int signal() { return on && closed && leaking == 0 ? 15 : 0; }
        @Override public void onLoad() { super.onLoad(); Belt.air(level, this); }
        @Override public void setRemoved() { super.setRemoved(); Belt.noAir(level, this); }
        @Override public void clearRemoved() { super.clearRemoved(); Belt.air(level, this); }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.putInt("energy", cell.getEnergyStored()); }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); cell.set(t.getInt("energy")); }
    }
    /** makes the suit that is worn bear more, once */
    public static class PressureCore extends Item {
        public PressureCore(Properties p) { super(p); }
        @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
            ItemStack s = p.getItemInHand(h), c = Goliath.core(p); boolean suit = c.getItem() instanceof Goliath; if (!suit || Weight.bears(p) == Integer.MAX_VALUE || c.getOrDefault(Reg10.BRACED.get(), false)) { if (!l.isClientSide) say(p, !suit ? "press.no_suit" : "press.enough", 0xF2A33A); return InteractionResultHolder.fail(s); }
            if (!l.isClientSide) { c.set(Reg10.BRACED.get(), true); s.consume(1, p); l.playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.PLAYERS, 1, .7f); say(p, "press.fitted", 0x6EFFA8, Weight.CORE); if (p instanceof ServerPlayer sp) GateBE.award(sp, "braced"); } return InteractionResultHolder.sidedSuccess(s, l.isClientSide);
        }
    }

    // ---- the Deep Fault
    /** struck, it calls what sleeps under the lake */
    public static class Clapper extends Block {
        private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 16, 13); private static final Map<Level, Map<BlockPos, Long>> RANG = new WeakHashMap<>(); public static final int AGAIN = 12_000;
        public Clapper(Properties p) { super(p); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player pl, BlockHitResult hit) {
            if (!(pl instanceof ServerPlayer sp) || !(l instanceof ServerLevel sl)) return InteractionResult.SUCCESS; var all = RANG.computeIfAbsent(l, k -> new HashMap<>()); Long last = all.get(p); long now = l.getGameTime();
            sl.playSound(null, p, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 6, .35f); sl.playSound(null, p, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 4, .5f); sl.sendParticles(ParticleTypes.SONIC_BOOM, p.getX() + .5, p.getY(), p.getZ() + .5, 1, 0, 0, 0, 0);
            if (last != null && now - last < 40 && now >= last) return InteractionResult.CONSUME; if (last != null && now - last < AGAIN && now >= last) { say(pl, "bell.quiet", 0x93A0AA); return InteractionResult.CONSUME; }
            if (Deep.rung(sl, p, sp)) { all.put(p.immutable(), now); GateBE.award(sp, "bell"); } else say(pl, "bell.nothing", 0x93A0AA); return InteractionResult.CONSUME;
        }
    }
    /** a step that drops when the rock shifts */
    public static class Loose extends Block { public Loose(Properties p) { super(p); } }
    /** up to three loose steps near here fall. Says how many */
    public static int loosen(ServerLevel l, BlockPos c) {
        List<BlockPos> all = new ArrayList<>(); for (BlockPos q : BlockPos.betweenClosed(c.offset(-10, -14, -10), c.offset(10, 8, 10))) if (l.isLoaded(q) && l.getBlockState(q).getBlock() instanceof Loose && l.getBlockState(q.below()).canBeReplaced()) all.add(q.immutable());
        int n = Math.min(3, all.size()); for (int k = 0; k < n; k++) { BlockPos q = all.remove(l.random.nextInt(all.size())); FallingBlockEntity.fall(l, q, l.getBlockState(q)).disableDrop(); l.playSound(null, q, SoundEvents.DEEPSLATE_BREAK, SoundSource.BLOCKS, 1, .6f); } return n;
    }

    // ---- the Hollow
    /** four of these, read from the heaviest room to the one that hangs upside down, open what is sealed */
    public static class Shelf extends Block {
        public static final IntegerProperty MARK = IntegerProperty.create("mark", 1, 4); public static final BooleanProperty LIT = HeatBlock.LIT;
        public Shelf(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(MARK, 1).setValue(LIT, false)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(MARK, LIT); }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player pl, BlockHitResult hit) {
            if (!(pl instanceof ServerPlayer sp)) return InteractionResult.SUCCESS; int m = s.getValue(MARK); pl.sendSystemMessage(Component.translatable("ironstar.archive.shelf." + m).withColor(0xC9B8FF)); if (s.getValue(LIT)) return InteractionResult.CONSUME;
            List<BlockPos> shelves = new ArrayList<>(), seals = new ArrayList<>(); for (BlockPos q : BlockPos.betweenClosed(p.offset(-48, -14, -48), p.offset(48, 14, 48))) { if (!l.isLoaded(q)) continue; BlockState o = l.getBlockState(q); if (o.is(this)) shelves.add(q.immutable()); else if (o.is(Reg10.SEAL.get())) seals.add(q.immutable()); }
            boolean right = shelves.stream().allMatch(q -> { BlockState o = l.getBlockState(q); return o.getValue(MARK) >= m || o.getValue(LIT); });
            if (!right) { for (BlockPos q : shelves) l.setBlock(q, l.getBlockState(q).setValue(LIT, false), 3); l.playSound(null, p, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1, .5f); say(pl, "archive.wrong", 0xFF7460); return InteractionResult.CONSUME; }
            l.setBlock(p, s.setValue(LIT, true), 3); l.playSound(null, p, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.5f, .6f + m * .2f); if (m < 4) { say(pl, "archive.right", 0xC9B8FF); return InteractionResult.CONSUME; }
            for (BlockPos q : seals) l.destroyBlock(q, false); l.playSound(null, p, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, .5f, 1.4f); say(pl, "archive.open", 0xC9B8FF); GateBE.award(sp, "archive"); return InteractionResult.CONSUME;
        }
    }
    /** from ruin to ruin, or back to the arena */
    public static class Door extends Block {
        public static final BooleanProperty ONWARD = BooleanProperty.create("onward"); private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 16, 15);
        public Door(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(HeatBlock.FACING, Direction.NORTH).setValue(ONWARD, true)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(HeatBlock.FACING, ONWARD); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(HeatBlock.FACING, c.getHorizontalDirection().getOpposite()); }
        @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(HeatBlock.FACING, r.rotate(s.getValue(HeatBlock.FACING))); }
        @Override protected BlockState mirror(BlockState s, Mirror m) { return s.rotate(m.getRotation(s.getValue(HeatBlock.FACING))); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player pl, BlockHitResult hit) { if (pl instanceof ServerPlayer sp) { if (s.getValue(ONWARD)) { if (!Hollow.onward(sp, p)) say(pl, "hollow.nowhere", 0x93A0AA); } else Hollow.back(sp); } return InteractionResult.sidedSuccess(l.isClientSide); }
        @Override public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) { for (int k = 0; k < 3; k++) l.addParticle(s.getValue(ONWARD) ? ParticleTypes.PORTAL : ParticleTypes.REVERSE_PORTAL, p.getX() + r.nextDouble(), p.getY() + .4 + r.nextDouble(), p.getZ() + r.nextDouble(), (r.nextDouble() - .5) * .5, r.nextDouble() * .3, (r.nextDouble() - .5) * .5); }
    }
    private RuinBlocks() { }
}
