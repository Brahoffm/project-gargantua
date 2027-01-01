package com.daworld.ironstar.world;

import com.daworld.ironstar.IronStar;
import com.daworld.ironstar.Reg10;
import com.daworld.ironstar.block.HeatBlock;
import com.daworld.ironstar.block.RuinBlocks.Door;
import com.daworld.ironstar.machine.GateBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** The ruins of the Hollow. Doors lead from one to the next, in a spiral that starts at the arena. */
public final class Hollow {
    public static final ResourceKey<StructureSet> SET = ResourceKey.create(Registries.STRUCTURE_SET, IronStar.rl("hollow_ruins"));
    private static final String LAST = "ironstar_hollow_door"; private static final Vec3 ARRIVE = new Vec3(.5, 65, -34.5);

    /** the n-th cell of a square spiral around 0, 0 */
    public static ChunkPos cell(int n) {
        if (n == 0) return new ChunkPos(0, 0); int r = (int) Math.ceil((Math.sqrt(n + 1) - 1) / 2), side = 2 * r, k = n - (2 * r - 1) * (2 * r - 1), s = k / side, i = k % side;
        return switch (s) { case 0 -> new ChunkPos(r, -r + 1 + i); case 1 -> new ChunkPos(r - 1 - i, r); case 2 -> new ChunkPos(-r, r - 1 - i); default -> new ChunkPos(-r + 1 + i, -r); };
    }
    private static int number(int x, int z) { int r = Math.max(Math.abs(x), Math.abs(z)); for (int n = Math.max(0, (2 * r - 1) * (2 * r - 1)); n < (2 * r + 1) * (2 * r + 1); n++) { ChunkPos c = cell(n); if (c.x == x && c.z == z) return n; } return 0; }
    /** the door people come out of in the ruin of this cell, or null */
    private static BlockPos door(ServerLevel l, RandomSpreadStructurePlacement p, ChunkPos cell) {
        ChunkPos c = p.getPotentialStructureChunk(l.getChunkSource().getGeneratorState().getLevelSeed(), cell.x * p.spacing(), cell.z * p.spacing()); BlockPos best = null;
        for (var s : l.getChunk(c.x, c.z, ChunkStatus.STRUCTURE_STARTS).getAllStarts().entrySet()) if (s.getKey() instanceof Ruin && s.getValue().isValid()) for (StructurePiece q : s.getValue().getPieces()) if (q instanceof Ruin.Piece t) for (var b : t.template().filterBlocks(t.templatePosition(), t.placeSettings(), Reg10.DOOR.get())) if (!b.state().getValue(Door.ONWARD)) best = b.pos();
        return best;
    }
    /** the door of the next ruin after the one this place is in */
    public static BlockPos next(ServerLevel l, BlockPos from) {
        StructureSet set = l.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(SET); if (set == null || !(set.placement() instanceof RandomSpreadStructurePlacement r)) return null;
        ChunkPos c = new ChunkPos(from); boolean arena = Math.max(Math.abs(from.getX()), Math.abs(from.getZ())) <= Weight.ARENA; int n = arena ? 0 : number(Math.floorDiv(c.x, r.spacing()), Math.floorDiv(c.z, r.spacing()));
        for (int k = 1; k <= 40; k++) { BlockPos d = door(l, r, cell(n + k)); if (d != null) return d; } return null;
    }
    public static boolean onward(ServerPlayer p, BlockPos from) {
        ServerLevel l = p.serverLevel(); BlockPos d = l.dimension() == Weight.HOLLOW ? next(l, from) : null; if (d == null) return false;
        Belt.kept(p).putLong(LAST, d.asLong()); enter(p, l, d); p.displayClientMessage(Component.translatable("ironstar.hollow.hello").withColor(0xC9B8FF), false); GateBE.award(p, "hollow_ruin"); return true;
    }
    private static void enter(ServerPlayer p, ServerLevel l, BlockPos d) {
        l.getChunk(d); BlockState s = l.getBlockState(d); Direction f = s.is(Reg10.DOOR.get()) ? s.getValue(HeatBlock.FACING) : Direction.NORTH; Vec3 to = Vec3.atBottomCenterOf(d.relative(f)); p.resetFallDistance(); p.setDeltaMovement(Vec3.ZERO); p.teleportTo(l, to.x, to.y, to.z, f.toYRot(), 0); l.playSound(null, d, SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1, .6f);
    }
    public static void back(ServerPlayer p) { ServerLevel l = p.serverLevel(); if (l.dimension() != Weight.HOLLOW) return; Belt.kept(p).remove(LAST); p.resetFallDistance(); p.teleportTo(l, ARRIVE.x, ARRIVE.y, ARRIVE.z, 0, 0); l.playSound(null, p.blockPosition(), SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1, .6f); }
    private static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.level().dimension() != Weight.HOLLOW || p.isSpectator()) return; boolean arena = Math.max(Math.abs(p.getX()), Math.abs(p.getZ())) <= Weight.ARENA;
        // whoever falls off a ruin comes back to its door, not to the arena
        if (!arena && p.getY() < 44 && Belt.kept(p).contains(LAST)) { enter(p, p.serverLevel(), BlockPos.of(Belt.kept(p).getLong(LAST))); p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, true, false)); p.displayClientMessage(Component.translatable("ironstar.hollow.caught").withColor(0xC9B8FF), true); }
        if (arena && p.tickCount % 60 == 0) gate(p.serverLevel());
    }
    /** the first door stands where people arrive; the arena comes from a list of blocks that doesn't know it */
    public static BlockPos gate(ServerLevel l) {
        BlockPos c = BlockPos.containing(ARRIVE); for (BlockPos q : BlockPos.betweenClosed(c.offset(-7, -1, -4), c.offset(7, 2, 4))) if (l.getBlockState(q).is(Reg10.DOOR.get())) return q.immutable();
        for (int x : new int[]{4, -4, 3, -3, 5, -5, 2, -2}) for (int z = -2; z <= 2; z++) { BlockPos q = c.offset(x, 0, z); if (l.getBlockState(q.below()).isFaceSturdy(l, q.below(), Direction.UP) && l.getBlockState(q).isAir() && l.getBlockState(q.above()).isAir()) { l.setBlock(q, Reg10.DOOR.get().defaultBlockState().setValue(HeatBlock.FACING, x > 0 ? Direction.WEST : Direction.EAST), 3); return q; } } return null;
    }
    public static void init() { NeoForge.EVENT_BUS.addListener(Hollow::tick); }
    private Hollow() { }
}
