package com.daworld.ironstar.client;

import com.daworld.ironstar.IronStar;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/** Boxes in pixels, 16 to a block, whose texture runs on from box to box as it does on blocks. */
final class Boxes {
    static final int BRIGHT = LightTexture.FULL_BRIGHT;
    static TextureAtlasSprite sprite(String block) { return Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(IronStar.rl("block/" + block)); }
    private final PoseStack.Pose at; private final int light; VertexConsumer to; float du, dv;
    Boxes(PoseStack.Pose at, VertexConsumer to, int light) { this.at = at; this.to = to; this.light = light; }
    int light() { return light; }
    /** the picture on these boxes is moved by this much, so that it slides with them */
    Boxes slid(float u, float v) { du = u; dv = v; return this; }
    void box(TextureAtlasSprite s, float x0, float y0, float z0, float x1, float y1, float z1) { box(s, x0, y0, z0, x1, y1, z1, -1, light); }
    void box(TextureAtlasSprite s, float x0, float y0, float z0, float x1, float y1, float z1, int c, int l) {
        if (x1 - x0 < .01f || y1 - y0 < .01f || z1 - z0 < .01f) return;
        face(s, 2, z1, x0, x1, y0, y1, true, c, l); face(s, 2, z0, x0, x1, y0, y1, false, c, l); face(s, 0, x1, z0, z1, y0, y1, true, c, l); face(s, 0, x0, z0, z1, y0, y1, false, c, l); face(s, 1, y1, x0, x1, z0, z1, true, c, l); face(s, 1, y0, x0, x1, z0, z1, false, c, l);
    }
    /** one side, cut where the picture begins again */
    private void face(TextureAtlasSprite s, int axis, float d, float a0, float a1, float b0, float b1, boolean far, int c, int l) {
        for (float a = a0; a < a1 - .001f; ) { float u = frac(a + du), an = Math.min(a1, a + 16 - u); for (float b = b0; b < b1 - .001f; ) { float v = frac(b + dv), bn = Math.min(b1, b + 16 - v); quad(s, axis, d, a, an, b, bn, u, v, far, c, l); b = bn; } a = an; }
    }
    private static float frac(float f) { float r = f % 16; if (r < 0) r += 16; return r > 15.999f ? 0 : r; }
    private void quad(TextureAtlasSprite s, int axis, float d, float a0, float a1, float b0, float b1, float u, float v, boolean far, int c, int l) {
        float u0 = s.getU(u / 16), u1 = s.getU((u + a1 - a0) / 16), v0 = s.getV(1 - v / 16), v1 = s.getV(1 - (v + b1 - b0) / 16); boolean flip = far == (axis == 2); int n = far ? 1 : -1;
        if (flip) { put(axis, d, a0, b0, u0, v0, n, c, l); put(axis, d, a1, b0, u1, v0, n, c, l); put(axis, d, a1, b1, u1, v1, n, c, l); put(axis, d, a0, b1, u0, v1, n, c, l); } else { put(axis, d, a0, b0, u0, v0, n, c, l); put(axis, d, a0, b1, u0, v1, n, c, l); put(axis, d, a1, b1, u1, v1, n, c, l); put(axis, d, a1, b0, u1, v0, n, c, l); }
    }
    private void put(int axis, float d, float a, float b, float u, float v, int n, int c, int l) {
        float x = axis == 0 ? d : a, y = axis == 1 ? d : b, z = axis == 2 ? d : axis == 0 ? a : b;
        to.addVertex(at, x / 16, y / 16, z / 16).setColor(c).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(l).setNormal(at, axis == 0 ? n : 0, axis == 1 ? n : 0, axis == 2 ? n : 0);
    }
}
