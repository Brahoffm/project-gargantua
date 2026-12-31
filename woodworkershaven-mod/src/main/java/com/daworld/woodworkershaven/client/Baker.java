package com.daworld.woodworkershaven.client;

import com.daworld.woodworkershaven.Finish;
import com.daworld.woodworkershaven.Piece;
import com.daworld.woodworkershaven.PieceBE;
import com.daworld.woodworkershaven.WoodworkersHaven;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.QuadTransformers;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Turns the boxes of a piece into what the game draws, in the woods and colours it is made of. */
public final class Baker {
    record Quads(List<BakedQuad> solid, List<BakedQuad> clear, List<BakedQuad> both) { }
    private record Key(Piece piece, int cell, PieceBE.Look look, int drop, boolean open, boolean lit, Direction back) { }
    private record Mat(TextureAtlasSprite sprite, int rgb, boolean glow, boolean clear) { }
    private static final Map<Key, Quads> MADE = new ConcurrentHashMap<>(); private static final Map<String, Mat> MATS = new ConcurrentHashMap<>();
    private static final int[] METAL = {0xE2B65C, 0xD2D8E0, 0x35333A, 0xE8AE9C, 0xF6F3F0};
    private Baker() { }
    static void forget() { MADE.clear(); MATS.clear(); }

    static TextureAtlasSprite sprite(ResourceLocation id) { return Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(id); }
    private static TextureAtlasSprite ours(String n) { return sprite(WoodworkersHaven.rl("block/" + n)); }
    private static Mat mat(Piece p, int m, List<String> looks) {
        if (m >= 100) return MATS.computeIfAbsent("sheer " + looks.get(m - 100), k -> new Mat(ours("glass"), rgb(looks.get(m - 100)), false, true));
        if (m >= 0) return MATS.computeIfAbsent(looks.get(m), Baker::mat);
        String[] f = Piece.FIXED[-1 - m]; return MATS.computeIfAbsent("fixed " + m, k -> new Mat(ours(f[0]), Integer.parseInt(f[1], 16), !f[2].equals("0"), f[0].equals("glass")));
    }
    static int rgb(String f) { return Finish.kind(f).equals("metal") ? METAL[Math.max(0, Finish.METALS.indexOf(Finish.color(f)))] : Integer.parseInt(Piece.COLORS.getOrDefault(Finish.color(f), "ffffff"), 16); }
    private static Mat mat(String f) {
        String c = Finish.color(f); return Finish.wood(f) ? new Mat(Minecraft.getInstance().getBlockRenderer().getBlockModel(Finish.planks(f).defaultBlockState()).getParticleIcon(ModelData.EMPTY), 0xFFFFFF, false, false)
            : switch (Finish.kind(f)) { case "top" -> new Mat(ours(c.equals("blackmarble") ? "black_marble" : c.equals("pinkmarble") ? "pink_marble" : c.equals("stone") ? "stone" : "marble"), 0xFFFFFF, false, false); case "paint" -> new Mat(ours("paint"), rgb(f), false, false); case "cloth" -> new Mat(ours("cloth"), rgb(f), false, false); case "metal" -> new Mat(ours("metal"), rgb(f), false, false); default -> new Mat(ours("plain"), rgb(f), false, false); };
    }
    static TextureAtlasSprite face(String f) { return MATS.computeIfAbsent(f, Baker::mat).sprite; }
    static int tint(String f) { return MATS.computeIfAbsent(f, Baker::mat).rgb; }
    static TextureAtlasSprite icon(Piece p, List<String> looks) { return looks.isEmpty() ? ours("paint") : mat(p, 0, looks).sprite; }

    static Quads of(Piece p, int cell, PieceBE.Look look, int drop, boolean open, boolean lit, Direction back) {
        if (MADE.size() > 6000) MADE.clear(); Key k = new Key(p, cell, look, drop, open, lit, back); Quads q = MADE.get(k); if (q == null) MADE.put(k, q = make(p, cell, look, open, lit, back, 1, 0, -drop / 1600d, 0)); return q;
    }
    /** all of it as one thing, made small enough for the hand; the front looks where the front of a furnace does */
    static Quads item(Piece p, List<String> looks, boolean flat) {
        if (flat) return make(p, 0, new PieceBE.Look(looks, true, List.of()), false, true, Direction.NORTH, 1, 0, 0, 0);
        double[] lo = {99, 99, 99}, hi = {-99, -99, -99}; for (int c = 0; c < p.count(); c++) for (int[] b : p.cells[c]) if (b[10] != 2) for (int i = 0; i < 3; i++) { double o = i == 0 ? p.cx(c) : i == 1 ? p.cy(c) : p.cz(c); lo[i] = Math.min(lo[i], o + b[i] / 1600d); hi[i] = Math.max(hi[i], o + b[i + 3] / 1600d); }
        double s = Math.min(1.35, 1.05 / Math.max(hi[1] - lo[1], .82 * Math.max(hi[0] - lo[0], hi[2] - lo[2]) + .12 * Math.min(hi[0] - lo[0], hi[2] - lo[2]))); List<BakedQuad> a = new ArrayList<>(), b = new ArrayList<>(); PieceBE.Look l = new PieceBE.Look(looks, true, List.of());
        for (int c = 0; c < p.count(); c++) { Quads q = make(p, c, l, false, true, Direction.SOUTH, s, -(p.cx(c) + .5 - (lo[0] + hi[0]) / 2), p.cy(c) + .5 - (lo[1] + hi[1]) / 2, -(p.cz(c) + .5 - (lo[2] + hi[2]) / 2)); a.addAll(q.solid); b.addAll(q.clear); }
        List<BakedQuad> both = new ArrayList<>(a); both.addAll(b); return new Quads(a, b, both);
    }

    private static Quads make(Piece p, int cell, PieceBE.Look look, boolean open, boolean lit, Direction back, double scale, double ox, double oy, double oz) {
        List<BakedQuad> solid = new ArrayList<>(), clear = new ArrayList<>(); QuadBakingVertexConsumer v = new QuadBakingVertexConsumer(); Mat ghost = new Mat(ours("ghost"), 0xFFFFFF, true, true);
        for (int[] b : p.cells[cell]) {
            int tag = b[10], need = b[7]; boolean there = look.done() || need >= 0 && need < look.got().size() && look.got().get(need) >= p.needs().get(need).count();
            if (tag == 1 && open || tag == 2 && (!open || !there) || tag == 3 && (!lit || !look.done())) continue;
            Mat m = there ? mat(p, b[6], look.looks()) : ghost; if (m.glow && there && !lit && p.light) m = new Mat(m.sprite, dim(m.rgb), false, m.clear);
            List<BakedQuad> to = m.clear ? clear : solid; boolean edges = b[9] == 1 && !m.clear && !m.glow;
            for (int i = 0; i < 3; i++) for (int s = 0; s < 2; s++) { if ((b[11] >> i * 2 + s & 1) == 0) continue;
                int j = i == 0 ? 1 : 0, k = i == 2 ? 1 : 2; double[] lo = {b[0] / 100d, b[1] / 100d, b[2] / 100d}, hi = {b[3] / 100d, b[4] / 100d, b[5] / 100d}; lo[i] = hi[i] = s == 0 ? lo[i] : hi[i];
                double w = hi[j] - lo[j], h = hi[k] - lo[k], e = .34;
                if (!edges || w < 1.6 || h < 1.6 || w * h < 5) { face(to, v, m, m.rgb, lo, hi, i, s, b, back, scale, ox, oy, oz); continue; }
                // a darker line along the real edges, as in the drawings
                double a0 = side(b, j) ? e : 0, a1 = side(b, j + 3) ? e : 0, c0 = side(b, k) ? e : 0, c1 = side(b, k + 3) ? e : 0; int dark = shade(m.rgb, .8f);
                face(to, v, m, m.rgb, with(lo, j, lo[j] + a0, k, lo[k] + c0), with(hi, j, hi[j] - a1, k, hi[k] - c1), i, s, b, back, scale, ox, oy, oz);
                if (a0 > 0) face(to, v, m, dark, lo, with(hi, j, lo[j] + a0, k, hi[k]), i, s, b, back, scale, ox, oy, oz); if (a1 > 0) face(to, v, m, dark, with(lo, j, hi[j] - a1, k, lo[k]), hi, i, s, b, back, scale, ox, oy, oz);
                if (c0 > 0) face(to, v, m, dark, with(lo, j, lo[j] + a0, k, lo[k]), with(hi, j, hi[j] - a1, k, lo[k] + c0), i, s, b, back, scale, ox, oy, oz); if (c1 > 0) face(to, v, m, dark, with(lo, j, lo[j] + a0, k, hi[k] - c1), with(hi, j, hi[j] - a1, k, hi[k]), i, s, b, back, scale, ox, oy, oz); }
        }
        List<BakedQuad> both = new ArrayList<>(solid); both.addAll(clear); return new Quads(List.copyOf(solid), List.copyOf(clear), both);
    }
    private static boolean side(int[] b, int i) { return (b[12] >> i & 1) == 1; }
    private static double[] with(double[] a, int j, double x, int k, double y) { double[] r = a.clone(); r[j] = x; r[k] = y; return r; }
    private static int shade(int c, float f) { return (int) ((c >> 16 & 255) * f) << 16 | (int) ((c >> 8 & 255) * f) << 8 | (int) ((c & 255) * f); }
    private static int dim(int c) { return shade(c, .72f); }

    private static void face(List<BakedQuad> to, QuadBakingVertexConsumer v, Mat m, int rgb, double[] lo, double[] hi, int axis, int side, int[] b, Direction back, double scale, double ox, double oy, double oz) {
        double[] a = turn(lo, back), c = turn(hi, back); double[] mn = {Math.min(a[0], c[0]), Math.min(a[1], c[1]), Math.min(a[2], c[2])}, mx = {Math.max(a[0], c[0]), Math.max(a[1], c[1]), Math.max(a[2], c[2])};
        Direction d = Direction.fromAxisAndDirection(axis == 1 ? Direction.Axis.Y : (axis == 0) == (back.getAxis() == Direction.Axis.Z) ? Direction.Axis.X : Direction.Axis.Z, (side == 1) == plus(axis, back) ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE);
        // soft shadows are worked out for what is inside the block; on an open door that sticks out they would turn into odd colours
        boolean out = false; for (int i = 0; i < 3; i++) { double o = 16 * (i == 0 ? ox : i == 1 ? oy : oz); out |= mn[i] + o < -.01 || mx[i] + o > 16.01; }
        // the grain of the wood runs along the box
        int g = b[8], u = g != axis ? g : axis == 0 ? 2 : 0, w = 3 - axis - u; boolean up = g != 1 || axis == 1; if (g != axis && g == 1) { u = 1; w = axis == 0 ? 2 : 0; }
        double u0 = Math.floor((lo[u] + hi[u]) / 32) * 16, w0 = Math.floor((lo[w] + hi[w]) / 32) * 16; FaceInfo f = FaceInfo.fromFacing(d);
        v.setDirection(d); v.setSprite(m.sprite); v.setShade(!m.glow); v.setHasAmbientOcclusion(!m.glow && !out); v.setTintIndex(-1);
        for (int n = 0; n < 4; n++) {
            FaceInfo.VertexInfo q = f.getVertexInfo(n); double[] at = {q.xFace == FaceInfo.Constants.MIN_X ? mn[0] : mx[0], q.yFace == FaceInfo.Constants.MIN_Y ? mn[1] : mx[1], q.zFace == FaceInfo.Constants.MIN_Z ? mn[2] : mx[2]}, p = unturn(at, back);
            double x = Math.clamp(p[u] - u0, 0, 16), y = Math.clamp(p[w] - w0, 0, 16); if (w == 1 && up) y = 16 - y;
            v.addVertex((float) ((at[0] / 16 - .5 + ox) * scale + .5), (float) ((at[1] / 16 - .5 + oy) * scale + .5), (float) ((at[2] / 16 - .5 + oz) * scale + .5));
            v.setColor(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, 255); v.setUv(m.sprite.getU((float) (x / 16)), m.sprite.getV((float) (y / 16))); v.setUv2(0, 0); v.setNormal(d.getStepX(), d.getStepY(), d.getStepZ());
        }
        BakedQuad r = v.bakeQuad(); if (m.glow) QuadTransformers.settingMaxEmissivity().processInPlace(r); to.add(r);
    }
    private static boolean plus(int axis, Direction back) { return axis == 1 || switch (back) { case SOUTH -> false; case EAST -> axis == 0; case WEST -> axis == 2; default -> true; }; }
    private static double[] turn(double[] p, Direction back) { return switch (back) { case SOUTH -> new double[]{16 - p[0], p[1], 16 - p[2]}; case EAST -> new double[]{16 - p[2], p[1], p[0]}; case WEST -> new double[]{p[2], p[1], 16 - p[0]}; default -> p; }; }
    private static double[] unturn(double[] p, Direction back) { return switch (back) { case SOUTH -> new double[]{16 - p[0], p[1], 16 - p[2]}; case EAST -> new double[]{p[2], p[1], 16 - p[0]}; case WEST -> new double[]{16 - p[2], p[1], p[0]}; default -> p; }; }
}
