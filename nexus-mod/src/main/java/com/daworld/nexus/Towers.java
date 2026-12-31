package com.daworld.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;

import java.io.*;
import java.util.*;

/** Which blocks each of the twelve towers stands in, where its core is and where its drones are parked. Made by tools/nexus/export.py. */
public final class Towers {
    /** high: how many quarters of the block one stands on */
    public record Cell(int x, int y, int z, int high, boolean glow) { }
    public record Spot(int job, float x, float y, float z, float turn, float size) { }
    public record Tower(List<Cell> cells, int high, List<Spot> spots, float cx, float cy, float cz, float cr) { }
    private static final Tower[] ALL = new Tower[12];
    static {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Objects.requireNonNull(Towers.class.getResourceAsStream("/data/starnexus/towers.bin"))))) {
            for (int i = 0; i < 12; i++) {
                int n = in.readUnsignedShort(), high = in.readUnsignedByte(), s = in.readUnsignedByte(); float cx = in.readFloat(), cy = in.readFloat(), cz = in.readFloat(), cr = in.readFloat(); List<Cell> c = new ArrayList<>(n); List<Spot> q = new ArrayList<>(s);
                for (int k = 0; k < n; k++) { int x = in.readByte(), y = in.readByte(), z = in.readByte(), f = in.readByte(); c.add(new Cell(x, y, z, f & 7, (f & 8) > 0)); } for (int k = 0; k < s; k++) q.add(new Spot(in.readByte(), in.readFloat(), in.readFloat(), in.readFloat(), in.readFloat(), in.readFloat())); ALL[i] = new Tower(List.copyOf(c), high, List.copyOf(q), cx, cy, cz, cr);
            }
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }
    public static Tower of(int level, int style) { return ALL[(level - 1) * 4 + Math.floorMod(style, 4)]; }
    /** the tower was drawn facing south */
    public static Vec3i turn(int x, int y, int z, Direction f) { return switch (f) { case NORTH -> new Vec3i(-x, y, -z); case EAST -> new Vec3i(z, y, -x); case WEST -> new Vec3i(-z, y, x); default -> new Vec3i(x, y, z); }; }
    public static BlockPos turn(Cell c, Direction f, BlockPos centre) { return centre.offset(turn(c.x, c.y, c.z, f)); }
}
