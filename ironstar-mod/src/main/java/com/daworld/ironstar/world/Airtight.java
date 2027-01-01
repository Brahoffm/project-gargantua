package com.daworld.ironstar.world;

import com.daworld.ironstar.block.Doors;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;

/** Closed rooms: what keeps air in, and how far it reaches. */
public final class Airtight {
    /** the blocks of a closed room, the doorways that belong to it, and whether a little air is getting out through one */
    public record Room(LongOpenHashSet in, LongOpenHashSet sills, boolean drips) {
        public boolean holds(long p) { return in.contains(p) || sills.contains(p); }
    }
    public static boolean seals(Level l, BlockPos p, BlockState s) {
        if (s.isAir()) return false; if (s.getBlock() instanceof DoorBlock) return !s.getValue(DoorBlock.OPEN); if (s.getBlock() instanceof TrapDoorBlock) return !s.getValue(TrapDoorBlock.OPEN);
        if (s.getBlock() instanceof Doors.SlideDoor d) { Doors.DoorBE b = d.main(l, p, s); return b == null || b.holdsAir(); }
        return s.is(Tags.Blocks.GLASS_PANES) || Block.isShapeFullBlock(s.getCollisionShape(l, p));
    }
    /** every block that can be reached from here, or null when it is open somewhere or bigger than that. With "around" the start itself is a machine and not part of the room */
    public static Room look(Level l, BlockPos from, int most, boolean around) {
        LongOpenHashSet in = new LongOpenHashSet(), sills = new LongOpenHashSet(); LongArrayFIFOQueue next = new LongArrayFIFOQueue(); next.enqueue(from.asLong()); if (!around) in.add(from.asLong()); BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos(); boolean drips = false;
        while (!next.isEmpty()) {
            long at = next.dequeueLong();
            for (Direction d : Direction.values()) {
                q.set(at).move(d); long k = q.asLong(); if (in.contains(k) || around && q.equals(from)) continue; if (l.isOutsideBuildHeight(q) || !l.isLoaded(q)) return null; BlockState s = l.getBlockState(q);
                if (seals(l, q, s)) { if (s.getBlock() instanceof Doors.SlideDoor w) { sills.add(k); drips |= !w.film && s.getValue(Doors.OPEN); } continue; }
                in.add(k); if (in.size() > most) return null; next.enqueue(k);
            }
        }
        return in.isEmpty() ? null : new Room(in, sills, drips);
    }
    private Airtight() { }
}
