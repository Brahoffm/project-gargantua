package com.daworld.startouched.test;

import com.daworld.startouched.ship.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public final class Ships {
    /** puts a whole ship into a world that already stands. The middle has to be the eighth block of its chunk */
    public static void place(LevelAccessor l, BlockPos mid, Rotation turn, boolean belt) { BoundingBox b = ShipPlan.box(mid, turn); for (int x = b.minX() >> 4; x <= b.maxX() >> 4; x++) for (int z = b.minZ() >> 4; z <= b.maxZ() >> 4; z++) { l.getChunk(x, z); ShipPiece.build(l, mid, turn, belt, new ChunkPos(x, z), null); } }
}
