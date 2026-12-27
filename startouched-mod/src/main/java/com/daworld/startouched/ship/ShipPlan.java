package com.daworld.startouched.ship;

import com.daworld.startouched.Reg;
import com.daworld.startouched.forge.ForgeBlock;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.io.*;
import java.util.*;


/** Every block of the ship, from ship.bin (drawn by ship_plan.py), measured from the middle of its forge chamber. The way in looks south. */
public final class ShipPlan {
    /** the forge, where visitors arrive and where the keeper hovers; a test holds them against the drawing */
    public static final BlockPos FORGE = new BlockPos(0, -6, 0), ARRIVE = new BlockPos(0, -7, 9), KEEPER = new BlockPos(4, -7, 8);
    public record Cell(BlockPos at, BlockState state) { }
    private static int[][] raw; private static BlockState[] palette; private static CarvedBlock[] carved; private static int[] box; private static final Map<String, Map<Long, List<Cell>>> READY = new HashMap<>();
    /** the names in the file, and what stands in for one whose mod isn't there */
    private static BlockState block(String names) { for (String n : names.split("\\|")) { var b = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(n)); if (b.isPresent()) return b.get().defaultBlockState(); } return Blocks.END_STONE.defaultBlockState(); }
    /** ship.json. Each block: x, y, z, which of the palette, its carved shape (255: whole), and where it stands (0 both, 1 only in the Belt, 2 only in the End) */
    private static final class File { String[] palette; int[] box; int[][] blocks; }
    private static void load() {
        if (raw != null) return;
        try (var in = new InputStreamReader(Objects.requireNonNull(ShipPlan.class.getResourceAsStream("/ship.json")), java.nio.charset.StandardCharsets.UTF_8)) { File f = new com.google.gson.Gson().fromJson(in, File.class); palette = new BlockState[f.palette.length]; carved = new CarvedBlock[palette.length]; for (int k = 0; k < palette.length; k++) { String n = f.palette[k]; palette[k] = block(n); var c = Reg.CARVED.get(n.substring(n.indexOf(':') + 1)); if (c != null) carved[k] = c.get(); } box = f.box; raw = f.blocks; }
        catch (IOException x) { throw new UncheckedIOException(x); }
    }
    private static BlockState state(int k, int shape, Rotation r) { return shape == 255 || carved[k] == null ? palette[k] : carved[k].defaultBlockState().setValue(CarvedBlock.SHAPE, CarvedBlock.turn(shape, r)); }
    public static synchronized BoundingBox box(BlockPos mid, Rotation r) { load(); return BoundingBox.fromCorners(mid.offset(new BlockPos(box[0], box[1], box[2]).rotate(r)), mid.offset(new BlockPos(box[3], box[4], box[5]).rotate(r))); }
    /** the ship's blocks by chunk, counted from the chunk its middle is in. The middle is always the eighth block of its chunk. where: b in the Belt, e in the End */
    public static synchronized List<Cell> cells(Rotation r, char where, int dx, int dz) {
        load(); return READY.computeIfAbsent(r + "" + where, k -> {
            Map<Long, List<Cell>> m = new HashMap<>(); int skip = where == 'b' ? 2 : 1;
            for (int[] b : raw) { if (b[5] == skip) continue; BlockPos p = new BlockPos(b[0], b[1], b[2]).rotate(r); m.computeIfAbsent(ChunkPos.asLong(p.getX() + 8 >> 4, p.getZ() + 8 >> 4), q -> new ArrayList<>()).add(new Cell(p, state(b[3], b[4], r))); }
            m.computeIfAbsent(ChunkPos.asLong(0, 0), q -> new ArrayList<>()).add(new Cell(FORGE, Reg.FORGE.get().defaultBlockState().setValue(ForgeBlock.BOUND, true).setValue(ForgeBlock.FACING, r.rotate(Direction.SOUTH)))); return m;
        }).getOrDefault(ChunkPos.asLong(dx, dz), List.of());
    }
    /** where a spot of the plan is, seen from the forge of a ship that stands */
    public static BlockPos from(BlockPos forge, Direction facing, BlockPos spot) { return forge.offset(spot.subtract(FORGE).rotate(turn(facing))); }
    public static Rotation turn(Direction facing) { for (Rotation r : Rotation.values()) if (r.rotate(Direction.SOUTH) == facing) return r; return Rotation.NONE; }
}
