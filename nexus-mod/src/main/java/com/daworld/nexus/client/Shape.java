package com.daworld.nexus.client;

import com.daworld.nexus.Nexus;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

import java.util.*;

/** An item cut into little pieces, so that it can be put together bit by bit. Each piece keeps its own bit of the item's picture. */
final class Shape {
    /** a small flat bit: four corners, its picture, its colour, and when it is put in, from 0 to 1 */
    private record Bit(float[] v, float[] uv, float nx, float ny, float nz, int color, float when) { }
    private final List<Bit> bits = new ArrayList<>(); /** a block, not a flat picture */ final boolean solid; final float[] lo = {9, 9, 9}, hi = {-9, -9, -9};
    private static final Map<ItemStack, Shape> ALL = new LinkedHashMap<>(16, .75f, true) { @Override protected boolean removeEldestEntry(Map.Entry<ItemStack, Shape> e) { return size() > 96; } }; private static final int MOST = 2600; private static final RenderType BEAM = RenderType.eyes(TextureAtlas.LOCATION_BLOCKS);
    static void forget() { ALL.clear(); }
    static Shape of(ItemStack s) { for (var e : ALL.entrySet()) if (ItemStack.isSameItemSameComponents(e.getKey(), s)) return ALL.get(e.getKey()); Shape q = new Shape(s); ALL.put(s.copyWithCount(1), q); return q; }

    private Shape(ItemStack s) {
        Minecraft mc = Minecraft.getInstance(); BakedModel m = mc.getItemRenderer().getModel(s, mc.level, null, 0); List<BakedQuad> all = quads(m, s); boolean block = m.isGui3d();
        solid = block && !all.isEmpty(); if (all.isEmpty()) { flat(m.getParticleIcon(net.neoforged.neoforge.client.model.data.ModelData.EMPTY)); return; }
        double area = 0; for (BakedQuad q : all) { float[] v = corners(q); area += len(v, 0, 1) * len(v, 1, 2) * 256 + 1; } double cell = 1 / 16. * Math.max(1, Math.sqrt(area / MOST));
        for (BakedQuad q : all) { int c = q.isTinted() ? mc.getItemColors().getColor(s, q.getTintIndex()) : -1; cut(corners(q), uvs(q), c, q.getSprite(), cell); }
        var on = com.daworld.nexus.Chips.machine(s); if (on != null) { // the machine stands on its chip, small
            ItemStack o = new ItemStack(on); BakedModel k = mc.getItemRenderer().getModel(o, mc.level, null, 0); boolean flat = !k.isGui3d(); for (BakedQuad q : quads(k, o)) { float[] v = corners(q); for (int i = 0; i < 4; i++) { float x = v[i * 3], y = v[i * 3 + 1], z = v[i * 3 + 2]; v[i * 3] = .25f + x * .5f; v[i * 3 + 1] = .125f + (flat ? 1 - z : y) * (flat ? .1f : .5f); v[i * 3 + 2] = .25f + (flat ? 1 - y : z) * .5f; } cut(v, uvs(q), q.isTinted() ? mc.getItemColors().getColor(o, q.getTintIndex()) : -1, q.getSprite(), cell); }
        } times();
    }
    private static List<BakedQuad> quads(BakedModel m, ItemStack s) {
        List<BakedQuad> all = new ArrayList<>(); if (m.isCustomRenderer()) return all; var none = net.neoforged.neoforge.client.model.data.ModelData.EMPTY; for (BakedModel p : m.getRenderPasses(s, true)) { for (Direction d : Direction.values()) all.addAll(p.getQuads(null, d, RandomSource.create(42), none, null)); all.addAll(p.getQuads(null, null, RandomSource.create(42), none, null)); } return all;
    }
    /** things that draw themselves have no faces to cut up: their picture has to do */
    private void flat(TextureAtlasSprite t) { for (int side = 0; side < 2; side++) { float z = side == 0 ? .53f : .47f, a = side == 0 ? 0 : 1, b = 1 - a; cut(new float[]{a, 1, z, a, 0, z, b, 0, z, b, 1, z}, new float[]{t.getU(a), t.getV(0), t.getU(a), t.getV(1), t.getU(b), t.getV(1), t.getU(b), t.getV(0)}, -1, t, 1 / 16.); } times(); }
    private static float[] corners(BakedQuad q) { int[] d = q.getVertices(); int w = d.length / 4; float[] v = new float[12]; for (int i = 0; i < 4; i++) for (int k = 0; k < 3; k++) v[i * 3 + k] = Float.intBitsToFloat(d[i * w + k]); return v; }
    private static float[] uvs(BakedQuad q) { int[] d = q.getVertices(); int w = d.length / 4; float[] v = new float[8]; for (int i = 0; i < 4; i++) { v[i * 2] = Float.intBitsToFloat(d[i * w + 4]); v[i * 2 + 1] = Float.intBitsToFloat(d[i * w + 5]); } return v; }
    private static float len(float[] v, int a, int b) { float x = v[a * 3] - v[b * 3], y = v[a * 3 + 1] - v[b * 3 + 1], z = v[a * 3 + 2] - v[b * 3 + 2]; return (float) Math.sqrt(x * x + y * y + z * z); }
    private static float mix(float[] v, int w, int k, float a, float b) { return (v[k] * (1 - b) + v[w + k] * b) * (1 - a) + (v[3 * w + k] * (1 - b) + v[2 * w + k] * b) * a; }
    private void cut(float[] v, float[] uv, int color, TextureAtlasSprite t, double cell) {
        int nb = Math.clamp(Math.round(len(v, 0, 1) / cell), 1, 64), na = Math.clamp(Math.round(len(v, 1, 2) / cell), 1, 64); var e1 = new org.joml.Vector3f(v[3] - v[0], v[4] - v[1], v[5] - v[2]); var n = e1.cross(new org.joml.Vector3f(v[9] - v[0], v[10] - v[1], v[11] - v[2])); if (n.lengthSquared() < 1e-12) return; n.normalize();
        for (int a = 0; a < na; a++) for (int b = 0; b < nb; b++) {
            float a0 = a / (float) na, a1 = (a + 1f) / na, b0 = b / (float) nb, b1 = (b + 1f) / nb; if (empty(t, mix(uv, 2, 0, (a0 + a1) / 2, (b0 + b1) / 2), mix(uv, 2, 1, (a0 + a1) / 2, (b0 + b1) / 2))) continue;
            float[] p = new float[12], q = new float[8]; for (int i = 0; i < 4; i++) { float x = i < 2 ? a0 : a1, y = i == 0 || i == 3 ? b0 : b1; for (int k = 0; k < 3; k++) p[i * 3 + k] = mix(v, 3, k, x, y); for (int k = 0; k < 2; k++) q[i * 2 + k] = mix(uv, 2, k, x, y); } bits.add(new Bit(p, q, n.x, n.y, n.z, color, 0));
            for (int i = 0; i < 4; i++) for (int k = 0; k < 3; k++) { lo[k] = Math.min(lo[k], p[i * 3 + k]); hi[k] = Math.max(hi[k], p[i * 3 + k]); }
        }
    }
    private static boolean empty(TextureAtlasSprite t, float u, float v) { try { var c = t.contents(); int x = Math.clamp((int) ((u - t.getU0()) / (t.getU1() - t.getU0()) * c.width()), 0, c.width() - 1), y = Math.clamp((int) ((v - t.getV0()) / (t.getV1() - t.getV0()) * c.height()), 0, c.height() - 1); return c.getOriginalImage() == null || (c.getOriginalImage().getPixelRGBA(x, y) >>> 24) < 20; } catch (RuntimeException e) { return false; } }
    /** a machine goes up from the floor, a tool from its handle on, in lumps of a few bits */
    private void times() {
        for (int i = 0; i < bits.size(); i++) { Bit b = bits.get(i); float x = 0, y = 0, z = 0; for (int k = 0; k < 4; k++) { x += b.v[k * 3] / 4 - b.nx * .002f; y += b.v[k * 3 + 1] / 4 - b.ny * .002f; z += b.v[k * 3 + 2] / 4 - b.nz * .002f; }
            float g = solid ? 5 : 7; int h = Float.floatToIntBits((float) Math.floor(x * g) * 7.31f + (float) Math.floor(y * g) * 3.17f + (float) Math.floor(z * g) * 5.77f + .37f); h ^= h >>> 15; h *= 0x2C1B3C6D; h ^= h >>> 12; h *= 0x297A2D39; h ^= h >>> 15; float r = (h & 1023) / 1023f, at = solid ? (y - lo[1]) / Math.max(.01f, hi[1] - lo[1]) : ((x - lo[0]) / Math.max(.01f, hi[0] - lo[0]) + (y - lo[1]) / Math.max(.01f, hi[1] - lo[1])) / 2; bits.set(i, new Bit(b.v, b.uv, b.nx, b.ny, b.nz, b.color, Math.clamp(at * .82f + r * .18f, 0, 1))); }
    }
    int size() { return bits.size(); }
    /** the place the crew is working at right now */
    float[] seam(float done, float turn) { float cx = (lo[0] + hi[0]) / 2, cz = (lo[2] + hi[2]) / 2; if (solid) return new float[]{cx + (hi[0] - lo[0]) * .5f * (float) Math.sin(turn), lo[1] + (hi[1] - lo[1]) * done, cz + (hi[2] - lo[2]) * .5f * (float) Math.cos(turn)}; float side = (float) Math.sin(turn) * .3f; return new float[]{lo[0] + (hi[0] - lo[0]) * Math.clamp(done + side * (1 - Math.abs(2 * done - 1)), 0, 1), lo[1] + (hi[1] - lo[1]) * Math.clamp(done - side * (1 - Math.abs(2 * done - 1)), 0, 1), cz}; }

    /** done from 0 to 1: what is in has its real look, what came in last still glows, the rest is a plan of light */
    void draw(PoseStack p, MultiBufferSource buf, float done, int light, float time, boolean far) {
        var e = p.last(); VertexConsumer b = buf.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS)); var paint = Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS).getSprite(Nexus.rl("block/paint")); float u = paint.getU(.4f), v = paint.getV(.2f), front = done * 1.08f;
        for (Bit q : bits) {
            float age = front - q.when; if (age < 0) continue; float hot = Math.clamp(1 - age / .075f, 0, 1), s = Mesh.shade(q.nx, q.ny, q.nz); boolean lamp = hot > .45f; int l = hot > .12f ? LightTexture.FULL_BRIGHT : light, c;
            if (lamp) { float w = (hot - .45f) / .55f; c = 0xFF000000 | 255 << 16 | (int) (150 + 85 * w) << 8 | (int) (50 + 130 * w); } else { float k = hot / .45f; int o = q.color; c = 0xFF000000 | (int) (Math.min(255, (o >> 16 & 255) * s * (1 - k) + 255 * k)) << 16 | (int) ((o >> 8 & 255) * s * (1 - k) + 150 * k) << 8 | (int) ((o & 255) * s * (1 - k) + 60 * k); }
            for (int i = 0; i < 4; i++) b.addVertex(e, q.v[i * 3], q.v[i * 3 + 1], q.v[i * 3 + 2]).setColor(c).setUv(lamp ? u : q.uv[i * 2], lamp ? v : q.uv[i * 2 + 1]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(l).setNormal(e, q.nx, q.ny, q.nz);
        }
        if (done >= 1) return; b = buf.getBuffer(BEAM); float pulse = .85f + .15f * (float) Math.sin(time * .15f), k = (solid ? .16f : .62f) * pulse; int c = 0xFF000000 | (int) (52 * k) << 16 | (int) (150 * k) << 8 | (int) (225 * k);
        if (!far) for (Bit q : bits) { if (q.when <= front) continue; float x = 0, y = 0, z = 0; for (int i = 0; i < 4; i++) { x += q.v[i * 3] / 4; y += q.v[i * 3 + 1] / 4; z += q.v[i * 3 + 2] / 4; } for (int i = 0; i < 4; i++) b.addVertex(e, x + (q.v[i * 3] - x) * .8f, y + (q.v[i * 3 + 1] - y) * .8f, z + (q.v[i * 3 + 2] - z) * .8f).setColor(c).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(e, q.nx, q.ny, q.nz); }
        if (solid || far) { int f = 0xFF000000 | (int) (60 * pulse) << 16 | (int) (170 * pulse) << 8 | (int) (240 * pulse); frame(p, b, lo[0], lo[1], lo[2], hi[0], hi[1], hi[2], .012f, f, u, v); }
    }
    /** the twelve edges of a box, as thin beams of light */
    static void frame(PoseStack p, VertexConsumer b, float x0, float y0, float z0, float x1, float y1, float z1, float w, int c, float u, float v) {
        for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) { float x = i == 0 ? x0 : x1, y = j == 0 ? y0 : y1, z = j == 0 ? z0 : z1, yy = i == 0 ? y0 : y1; bar(p, b, x0 - w, yy - w, z - w, x1 + w, yy + w, z + w, c, u, v); bar(p, b, x - w, y0 - w, z - w, x + w, y1 + w, z + w, c, u, v); bar(p, b, x - w, y - w, z0 - w, x + w, y + w, z1 + w, c, u, v); }
    }
    private static void bar(PoseStack p, VertexConsumer b, float x0, float y0, float z0, float x1, float y1, float z1, int c, float u, float v) {
        var e = p.last(); float[][] f = {{x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0}, {x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1}, {x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1}, {x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0}, {x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0}, {x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1}};
        for (float[] q : f) for (int i = 0; i < 4; i++) b.addVertex(e, q[i * 3], q[i * 3 + 1], q[i * 3 + 2]).setColor(c).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(e, 0, 1, 0);
    }
    static RenderType beam() { return BEAM; }
}
