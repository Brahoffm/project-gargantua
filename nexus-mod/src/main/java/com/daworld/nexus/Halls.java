package com.daworld.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.Vec3;

import java.io.*;
import java.util.*;

/** Where everything stands in an Assembly Hall of each size, and what each size can do. Made by tools/nexus/hall.py. */
public final class Halls {
    public record Bay(float x, float y, float z, float size) { }
    /** wide and deep in blocks; the front row in the middle is 0 0 0, and the hall goes back from there */
    public record Plan(List<Towers.Cell> cells, int high, int wide, int deep, List<Vec3> pads, List<Vec3> nests, List<Bay> bays) { }
    private static final Plan[] ALL = new Plan[3];
    /** how many of a thing one pad makes at a time */ private static final int[] BATCH = {64, 1024, 32768};
    /** FE each tick for every pad at work */ private static final int[] USE = {60, 800, 6000};
    private static final String[] PARTS = {
            "ironstar:rigsteel_plate 128, ironstar:pressteel_plate 64, ironstar:pressure_circuit 12, ironstar:auto_bench 1, starnexus:dock 4",
            "ironstar:nightsteel_plate 192, ironstar:dusk_processor 16, ironstar:heat_exchanger 4, ironstar:auto_bench 2",
            "starwrought:void_alloy 96, ironstar:core_processor 16, starwrought:matter_singularity 1, starwrought:tidal_singularity 1, starwrought:light_singularity 1, starwrought:living_singularity 1, starwrought:soul_singularity 1"};
    static {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Objects.requireNonNull(Halls.class.getResourceAsStream("/data/starnexus/halls.bin"))))) {
            for (int i = 0; i < 3; i++) {
                int n = in.readUnsignedShort(), high = in.readUnsignedByte(), w = in.readUnsignedByte(), d = in.readUnsignedByte(); List<Towers.Cell> c = new ArrayList<>(n);
                for (int k = 0; k < n; k++) { int x = in.readByte(), y = in.readByte(), z = in.readByte(), f = in.readByte(); c.add(new Towers.Cell(x, y, z, f & 7, (f & 8) > 0)); }
                List<Vec3> pads = spots(in), nests = spots(in); List<Bay> bays = new ArrayList<>(); for (int k = in.readUnsignedByte(); k > 0; k--) bays.add(new Bay(in.readFloat(), in.readFloat(), in.readFloat(), in.readFloat()));
                ALL[i] = new Plan(List.copyOf(c), high, w, d, pads, nests, List.copyOf(bays));
            }
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }
    private static List<Vec3> spots(DataInputStream in) throws IOException { List<Vec3> l = new ArrayList<>(); for (int k = in.readUnsignedByte(); k > 0; k--) l.add(new Vec3(in.readFloat(), in.readFloat(), in.readFloat())); return List.copyOf(l); }
    // ---------- the Rune Pod: as big as one pad, at the right side of the hall
    private static final int[] RUNES = {2, 4, 6}, RITES = {1, 3, 8}, POD_BATCH = {16, 256, 8192}; private static final long[] CHARGE = {10_000, 40_000, 160_000}; public static final int POD_HIGH = 6;
    private static final String[] POD = {"ironstar:rigsteel_plate 64, minecraft:amethyst_block 16, minecraft:gold_block 4, starnexus:blank_rune 2", "ironstar:nightsteel_plate 96, minecraft:lapis_block 32, minecraft:gold_block 16, starnexus:blank_rune 4", "starwrought:void_alloy 48, minecraft:echo_shard 16, minecraft:nether_star 4, starnexus:blank_rune 8"};
    private static final List<List<Towers.Cell>> PODS = new ArrayList<>(), BOTH = new ArrayList<>();
    static { List<Towers.Cell> c = new ArrayList<>(); for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) c.add(new Towers.Cell(x, 0, z, Math.abs(x) < 2 && Math.abs(z) < 2 ? 2 : 1, false)); for (int y = 1; y < 5; y++) c.add(new Towers.Cell(0, y, 0, 4, y == 2 || y == 4)); LONE = List.copyOf(c); for (int l = 1; l <= 3; l++) { Vec3i at = pod(l); List<Towers.Cell> p = c.stream().map(q -> new Towers.Cell(q.x() + at.getX(), q.y(), q.z() + at.getZ(), q.high(), q.glow())).toList(), b = new ArrayList<>(of(l).cells()); b.addAll(p); PODS.add(p); BOTH.add(List.copyOf(b)); } }
    /** its own blocks around its own middle */ public static final List<Towers.Cell> LONE;
    /** where its middle is, seen from the middle of the front row */ public static Vec3i pod(int level) { return new Vec3i(of(level).wide / 2 + 3, 0, -3); }
    public static List<Towers.Cell> podCells(int level) { return PODS.get(level - 1); } public static List<Towers.Cell> cells(int level, int pod) { return pod == 0 ? of(level).cells() : BOTH.get(level - 1); }
    public static int runes(int pod) { return RUNES[pod - 1]; } public static int rites(int pod) { return RITES[pod - 1]; } public static int podBatch(int pod) { return POD_BATCH[pod - 1]; } public static long charge(int pod) { return CHARGE[pod - 1]; } public static String podParts(int pod) { return POD[pod - 1]; }
    public static Plan of(int level) { return ALL[level - 1]; }
    public static int batch(int level) { return BATCH[level - 1]; }
    public static int use(int level) { return USE[level - 1]; }
    public static String parts(int level) { return PARTS[level - 1]; }
    /** the middle of the front row. The desk stands before it, at the left corner, so a bigger hall grows to the right and to the back */
    public static BlockPos centre(BlockPos home, Direction f, int level) { Vec3i t = Towers.turn(of(level).wide / 2 - 1, 0, -1, f); return home.offset(t); }
}
