package com.daworld.ironstar.client;

import com.daworld.ironstar.IronStar;
import com.daworld.ironstar.ship.Part;
import com.daworld.ironstar.ship.Ship;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;

import java.io.IOException;
import java.util.*;

/** The ship as shipmesh.py drew it: one mesh for the hull and one for each part, five voxels to a block. Colors come from the dyes, and what glows in it follows its power. */
final class ShipArt extends EntityRenderer<Ship> {
    private static final ResourceLocation TILES = IronStar.rl("textures/entity/ship.png"), MESH = IronStar.rl("gear/ship.json");
    private static final int HULL = 1, DEEP = 2, GOLD = 3, RUNE = 4, GLASS = 5, STAR = 6, WARM = 7, SAIL = 8, STONE = 9, VOID = 10, DISC = 11, SEAM = 12, PALE = 13, SEAT = 14;
    private static final float[] SHADE = {1, .8f, .6f};
    /** per side: four corners of three numbers, the normal, four times u and v; and what it is made of */
    private record Mesh(float[] at, byte[] what, int n, int glass) { }
    private static Map<String, Mesh> all; /** whoever sits in it looks through its glass */ private static boolean clear;
    static void load(ResourceManager m) {
        Map<String, Mesh> out = new HashMap<>(); try (var in = m.openAsReader(MESH)) { JsonObject o = JsonParser.parseReader(in).getAsJsonObject(); for (String k : o.keySet()) { var a = o.getAsJsonArray(k); int n = a.size() / 8; float[] at = new float[n * 23]; byte[] what = new byte[n]; int[] q = new int[8]; int i = 0, glass = 0;
            for (int pass = 0; pass < 2; pass++) for (int r = 0; r < n; r++) { for (int j = 0; j < 8; j++) q[j] = a.get(r * 8 + j).getAsInt(); if ((q[6] == GLASS) != (pass == 1)) continue; side(at, i * 23, q); what[i++] = (byte) (q[6] * 4 + q[7]); if (pass == 1) glass++; } out.put(k, new Mesh(at, what, n, glass)); } } catch (IOException | RuntimeException e) { com.mojang.logging.LogUtils.getLogger().error("the ship can't be drawn", e); } all = out;
    }
    private static void side(float[] at, int i, int[] q) {
        int ax = q[0] >> 1, far = (q[0] & 1) == 1 ? 1 : -1; int[][] c = {{q[2], q[4]}, {q[3], q[4]}, {q[3], q[5]}, {q[2], q[5]}}; float tu = q[6] % 4 * .25f, tv = q[6] / 4 * .25f; int ua = Math.floorDiv(q[2], 16) * 16, ub = Math.floorDiv(q[4], 16) * 16;
        for (int k = 0; k < 4; k++) { float x = ax == 0 ? q[1] : c[k][0], y = ax == 1 ? q[1] : ax == 0 ? c[k][0] : c[k][1], z = ax == 2 ? q[1] : c[k][1]; at[i + k * 3] = -(z - 55.5f) / 5; at[i + k * 3 + 1] = (y - 29) / 5; at[i + k * 3 + 2] = (x - 68) / 5; at[i + 15 + k * 2] = tu + Mth.clamp((c[k][0] - ua) / 64f, .0005f, .2495f); at[i + 16 + k * 2] = tv + Mth.clamp((c[k][1] - ub) / 64f, .0005f, .2495f); }
        at[i + 12] = ax == 2 ? -far : 0; at[i + 13] = ax == 1 ? far : 0; at[i + 14] = ax == 0 ? far : 0;
    }
    /** how this ship looks right now */
    record Look(int prow, int heart, int around, boolean drive, int sockets, int[] tint, float power, float spin, float time, boolean dark) { }
    private static int dye(int c, int other, float much) { if (c < 0) return other; int d = DyeColor.byId(c).getTextureDiffuseColor(); return rgb((int) ((d >> 16 & 255) * much), (int) ((d >> 8 & 255) * much), (int) ((d & 255) * much)); }
    private static int rgb(int r, int g, int b) { return 0xFF000000 | Math.min(255, r) << 16 | Math.min(255, g) << 8 | Math.min(255, b); }
    private static int mul(int c, float f) { return rgb((int) ((c >> 16 & 255) * f), (int) ((c >> 8 & 255) * f), (int) ((c & 255) * f)); }
    private static boolean inside(Ship s) { var mc = net.minecraft.client.Minecraft.getInstance(); return mc.player != null && mc.player.getVehicle() == s && mc.options.getCameraType().isFirstPerson(); }
    static Look look(Ship s, float pt) {
        int hull = dye(s.dye(0), 0xFF625F96, .62f), gold = dye(s.dye(1), 0xFFDCB066, .88f), glow = dye(s.dye(2), 0xFF8CE6EE, 1); int[] t = new int[16]; Arrays.fill(t, -1); t[HULL] = hull; t[DEEP] = mul(hull, .6f); t[SEAM] = mul(hull, .78f); t[GOLD] = gold; t[RUNE] = glow; t[GLASS] = 0x78000000 | 0xB4E6F0; t[STAR] = 0xFFFFF0C4; t[WARM] = 0xFFFFD48C; t[SAIL] = s.dye(2) < 0 ? 0xFFA0B4F4 : glow; t[STONE] = 0xFF7E7890; t[VOID] = 0xFF0A0812; t[DISC] = 0xFFFFB664; t[PALE] = 0xFFE6E2F0; t[SEAT] = mul(hull, .45f);
        float time = s.tickCount + pt, p = s.power() / (float) s.room(); if (s.is(Ship.FLICKER)) p *= Mth.sin(time * 1.7f) + Mth.sin(time * .63f) > 0 ? 1 : .1f; if (s.is(Ship.DARK)) p = 0; if (s.is(Ship.LEAPS)) p = 1; return new Look(s.part(0), s.part(1), s.part(2), s.drive(), s.sockets(), t, p, Mth.lerp(pt, s.spinO, s.spin), time, s.is(Ship.DARK) || s.power() <= 0);
    }
    ShipArt(EntityRendererProvider.Context c) { super(c); shadowRadius = 0; }
    @Override public ResourceLocation getTextureLocation(Ship s) { return TILES; }
    @Override public boolean shouldRender(Ship s, net.minecraft.client.renderer.culling.Frustum f, double x, double y, double z) { return s.shouldRender(x, y, z) && f.isVisible(s.getBoundingBoxForCulling()); }
    @Override public void render(Ship s, float yaw, float pt, PoseStack p, MultiBufferSource b, int light) {
        p.pushPose(); p.translate(0, Ship.TILTS, 0); p.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(pt, s.yRotO, s.getYRot()))); p.mulPose(Axis.XP.rotationDegrees(Mth.lerp(pt, s.xRotO, s.getXRot()))); p.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(pt, s.rollO, s.roll))); p.translate(0, Mth.sin((s.tickCount + pt) * .05f) * .06f - Ship.TILTS, 0); Look k = look(s, pt); clear = inside(s); draw(p, b, light, k); clear = false;
        if (s.hasCustomName()) name(s.getCustomName(), p, b, light, k); p.popPose(); super.render(s, yaw, pt, p, b, light);
    }
    /** on both sides, behind the windows */
    private void name(Component n, PoseStack p, MultiBufferSource b, int light, Look k) { Font f = getFont(); float w = f.width(n), size = Math.min(.05f, 3.4f / Math.max(1, w)); for (int side = -1; side < 2; side += 2) { p.pushPose(); p.translate(side * 2.66, 1.75, -1.2); p.mulPose(Axis.YP.rotationDegrees(side * 90)); p.mulPose(Axis.XP.rotationDegrees(12)); p.scale(size, -size, size); f.drawInBatch(n, -w / 2, -4, k.tint[GOLD], false, p.last().pose(), b, Font.DisplayMode.POLYGON_OFFSET, 0, k.dark ? light : LightTexture.FULL_BRIGHT); p.popPose(); } }
    @Override protected boolean shouldShowName(Ship s) { return false; }

    private static float fwd(float voxel) { return (voxel - 68) / 5; } private static float up(float voxel) { return (voxel - 29) / 5; }
    /** the whole ship in the middle of x and z, its belly at y 0, its bow to +z */
    static void draw(PoseStack p, MultiBufferSource b, int light, Look k) {
        if (all == null) return; part(p, b, light, k, "hull"); part(p, b, light, k, "prow_" + k.prow);
        p.pushPose(); p.translate(0, up(46.5f), fwd(17.5f)); if (k.heart == 0) { p.mulPose(Axis.YP.rotationDegrees(k.time * .8f)); float s = 1 + .03f * Mth.sin(k.time * .1f); p.scale(s, s, s); } else if (k.heart == 1) p.mulPose(Axis.ZP.rotationDegrees(k.spin * 1.6f)); else { p.mulPose(Axis.XP.rotationDegrees(20)); p.mulPose(Axis.ZP.rotationDegrees(14)); p.mulPose(Axis.YP.rotationDegrees(k.spin * 3)); } p.translate(0, -up(46.5f), -fwd(17.5f)); part(p, b, light, k, "heart_" + k.heart); p.popPose();
        if (k.around == 0) { ring(p, b, light, k, "ring_0", 48.5f, 11, k.spin); ring(p, b, light, k, "ring_1", 64.5f, -16, -k.spin * 1.4f); } else if (k.around == 1) part(p, b, light, k, "sails"); else ring(p, b, light, k, "stones", 52, 0, k.spin * .35f);
        if (k.drive) { part(p, b, light, k, "drive"); for (int s = 1; s <= k.sockets; s++) part(p, b, light, k, "socket_" + s); }
    }
    private static void ring(PoseStack p, MultiBufferSource b, int light, Look k, String n, float at, float tilt, float spin) { p.pushPose(); p.translate(0, up(44.5f), fwd(at)); p.mulPose(Axis.XP.rotationDegrees(tilt)); p.mulPose(Axis.ZP.rotationDegrees(spin)); p.translate(0, -up(44.5f), -fwd(at)); part(p, b, light, k, n); p.popPose(); }
    private static void part(PoseStack p, MultiBufferSource b, int light, Look k, String n) {
        Mesh m = all.get(n); if (m == null) return; int solid = m.n - m.glass; PoseStack.Pose e = p.last(); VertexConsumer v = b.getBuffer(RenderType.entityCutoutNoCull(TILES)); sides(e, v, m, 0, solid, light, k); if (m.glass > 0 && !clear) sides(e, b.getBuffer(RenderType.entityTranslucent(TILES)), m, solid, m.n, light, k);
    }
    private static void sides(PoseStack.Pose e, VertexConsumer v, Mesh m, int from, int to, int light, Look k) {
        int[] hue = new int[64], lit = new int[64]; for (int w = 1; w < 16; w++) for (int s = 0; s < 3; s++) { boolean glow = w == RUNE || w == STAR || w == WARM || w == DISC || w == SAIL && k.power > 0; float f = w == RUNE ? .22f + .78f * Math.min(1, k.power * 2.5f) * (.85f + .15f * Mth.sin(k.time * .08f)) : (w == STAR || w == WARM || w == DISC) && k.dark ? .3f : SHADE[s]; hue[w * 4 + s] = mul(k.tint[w], f) & 0xFFFFFF | k.tint[w] & 0xFF000000; lit[w * 4 + s] = glow && !(k.dark && w != RUNE) ? LightTexture.FULL_BRIGHT : light; }
        float[] a = m.at; for (int q = from; q < to; q++) { int i = q * 23, w = m.what[q], c = hue[w], l = lit[w]; boolean bright = l == LightTexture.FULL_BRIGHT && w >> 2 != SAIL; float nx = bright ? 0 : a[i + 12], ny = bright ? 1 : a[i + 13], nz = bright ? 0 : a[i + 14]; for (int j = 0; j < 4; j++) { var x = v.addVertex(e, a[i + j * 3], a[i + j * 3 + 1], a[i + j * 3 + 2]).setColor(c).setUv(a[i + 15 + j * 2], a[i + 16 + j * 2]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(l); if (bright) x.setNormal(0, 1, 0); else x.setNormal(e, nx, ny, nz); } }
    }
}
