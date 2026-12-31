package com.daworld.woodworkershaven;

import com.google.gson.Gson;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * A piece of furniture as it stands in pieces.json: boxes in hundredths of a pixel, cut up by the blocks it fills, with its front to the south.
 * A box is x0 y0 z0 x1 y1 z1, material, part, grain, edges, tag, faces, own sides. Material: 0 and up one of the slots, 100 and up the sheer cloth of a slot, below 0 one of the fixed ones.
 * Tag: 1 only while shut, 2 only while open, 3 only while lit.
 */
public final class Piece {
    /** what the builder chooses: wood, cloth, metal, top or enamel, and how it looks in the pictures */
    public record Slot(String kind, String look) { }
    /** what goes into it: the slot (or -1), which kind of part and how many */
    public record Need(int slot, String part, int count) { }

    private static final class File { String[][] fixed; String[] parts; Map<String, String> colors; Piece[] pieces, work, props; }
    private static final File FILE;
    public String id, name, room, mount; public int no, seat = -1, bed = -1, rows; public boolean light, sink, doors;
    private int[] size; private String[][] slots; private int[][] parts; public int[][][] cells; private int[][][] shapes;
    private transient List<Slot> slotList; private transient List<Need> needs; private transient VoxelShape[][] made; private transient int[] tops;

    static {
        try (var in = new InputStreamReader(java.util.Objects.requireNonNull(Piece.class.getResourceAsStream("/woodworkershaven/pieces.json")), StandardCharsets.UTF_8)) { FILE = new Gson().fromJson(in, File.class); }
        catch (IOException e) { throw new UncheckedIOException(e); }
        for (Piece[] all : List.of(FILE.pieces, FILE.work, FILE.props)) for (Piece p : all) {
            p.slotList = Arrays.stream(p.slots).map(s -> new Slot(s[0], s[1])).toList(); if (p.size == null) p.size = new int[]{1, 1, 1};
            p.needs = p.parts == null ? List.of() : Arrays.stream(p.parts).map(n -> new Need(n[0], FILE.parts[n[1]], n[2])).toList();
        }
    }
    public static final List<Piece> ALL = List.of(FILE.pieces), WORK = List.of(FILE.work), PROPS = List.of(FILE.props);
    public static final String[][] FIXED = FILE.fixed;
    /** the sixteen colours for paint, cloth and enamel, as rrggbb */
    public static final Map<String, String> COLORS = FILE.colors;

    public List<Slot> slots() { return slotList; }
    public List<Need> needs() { return needs; }
    public List<String> looks() { return slotList.stream().map(Slot::look).toList(); }
    public int w() { return size[0]; } public int h() { return size[1]; } public int d() { return size[2]; }
    public int count() { return size[0] * size[1] * size[2]; }
    public int cell(int x, int y, int z) { return x + z * size[0] + y * size[0] * size[2]; }
    public int cx(int c) { return c % size[0]; } public int cz(int c) { return c / size[0] % size[2]; } public int cy(int c) { return c / (size[0] * size[2]); }

    /** small things sit down on whatever is below them, so that a lamp doesn't float over a low table */
    public boolean sits() { return count() == 1 && seat < 0 && mount.equals("floor"); }

    /** how high the surface in the middle of a cell is, in hundredths of a pixel; 0 if there is none */
    public int top(int c) { if (tops == null) { int[] t = new int[count()]; for (int i = 0; i < t.length; i++) for (int[] b : cells[i]) if (b[10] < 2 && b[0] < 800 && b[3] > 800 && b[2] < 800 && b[5] > 800) t[i] = Math.max(t[i], b[4]); tops = t; } return tops[c]; }

    /** the slot that most of it is made of, apart from metal and tops; -1 if there is none */
    public int body() {
        double[] v = new double[slots.length]; for (int[][] c : cells) for (int[] b : c) if (b[6] >= 0 && b[6] < v.length) v[b[6]] += (b[3] - b[0] + 20d) * (b[4] - b[1] + 20d) * (b[5] - b[2] + 20d);
        int best = -1; for (int i = 0; i < v.length; i++) if (!slots[i][0].equals("metal") && !slots[i][0].equals("top") && (best < 0 || v[i] > v[best])) best = i; return best;
    }

    /** where a cell is if the first one (back, left, bottom) is at that place; back: the way its back looks */
    public BlockPos at(BlockPos first, int c, Direction back) { return first.relative(back.getClockWise(), cx(c)).relative(back.getOpposite(), cz(c)).above(cy(c)); }
    public BlockPos first(BlockPos at, int c, Direction back) { return at.relative(back.getClockWise(), -cx(c)).relative(back.getOpposite(), -cz(c)).below(cy(c)); }

    public VoxelShape shape(int c, Direction back) {
        if (made == null) made = new VoxelShape[count()][4]; int f = back.get2DDataValue(); VoxelShape s = made[c][f]; if (s != null) return s;
        s = Shapes.empty(); for (int[] b : shapes[c]) { double[] q = turn(b, back); s = Shapes.joinUnoptimized(s, Shapes.box(q[0], q[1], q[2], q[3], q[4], q[5]), BooleanOp.OR); }
        return made[c][f] = s.optimize();
    }
    /** a box in the block, turned the way the piece stands */
    public static double[] turn(int[] b, Direction back) {
        double x0 = b[0] / 1600d, y0 = b[1] / 1600d, z0 = b[2] / 1600d, x1 = b[3] / 1600d, y1 = b[4] / 1600d, z1 = b[5] / 1600d;
        return switch (back) { case SOUTH -> new double[]{1 - x1, y0, 1 - z1, 1 - x0, y1, 1 - z0}; case EAST -> new double[]{1 - z1, y0, x0, 1 - z0, y1, x1}; case WEST -> new double[]{z0, y0, 1 - x1, z1, y1, 1 - x0}; default -> new double[]{x0, y0, z0, x1, y1, z1}; };
    }
}
