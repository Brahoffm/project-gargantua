package com.daworld.hungrymimics.client;

import com.daworld.hungrymimics.HungryMimics;
import com.daworld.hungrymimics.PotBE;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

final class PotRenderer implements BlockEntityRenderer<PotBE> {
    /** one block for each length of the sculpt, and how deep its feet are */
    private static final float[] FRONT = {0, 1.2f, 2.4f};
    private static final float SIZE = .32f, FEET = 1.25f; private static final double FAR = 6 * 6;

    @Override public void render(PotBE b, float part, PoseStack pose, MultiBufferSource out, int light, int overlay) {
        Pose p = Pose.of(b, b.getLevel().getGameTime() % 100000 + part, part, FRONT); boolean far = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(Vec3.atCenterOf(b.getBlockPos())) > FAR;
        pose.pushPose(); pose.translate(.5, 0, .5); pose.mulPose(Axis.YP.rotationDegrees(-b.facing().toYRot())); draw(b.kind(), p, far, pose, out, light, overlay, 1);
        if (!far) { shapes(p, pose, out, light, overlay, 1); bites(p, b.bite, b.getLevel(), pose, out, light, overlay); }
        pose.popPose();
    }
    /** where the lid turns, how deep the feet are, the way the tongue hangs and reaches out, and whether it is forked */
    record Body(float y, float z, float feet, float[][] rest, float[][] out, boolean fork) { }
    private static final float[][] REST = {{0, .42f, 0}, {-.08f, .72f, .85f}, {-.13f, .52f, 1.33f}, {-.2f, -.25f, 1.56f}, {-.27f, -.92f, 1.6f}, {-.3f, -1.07f, 2}}, OUT = {{0, .42f, 0}, {0, .74f, .7f}, {0, .8f, 1.15f}, {0, .82f, 1.5f}, {0, .86f, 1.85f}, {0, 1.02f, 2.2f}};
    private static final float[][] LOW = {{0, -.15f, .1f}, {0, .2f, .7f}, {0, .26f, 1.15f}, {0, .3f, 1.5f}, {0, .36f, 1.85f}, {0, .5f, 2.2f}};
    static final Body POT = new Body(.5f, -1.08f, FEET, REST, OUT, false), BREWER = new Body(.05f, -1.14f, FEET, new float[][]{{0, -.15f, .1f}, {-.05f, .16f, .85f}, {-.1f, .12f, 1.36f}, {-.15f, -.26f, 1.6f}, {-.2f, -.56f, 1.62f}, {-.22f, -.68f, 1.74f}}, LOW, false), BOOK = new Body(-.08f, -1.12f, FEET, new float[][]{{0, -.3f, 0}, {.06f, .02f, .6f}, {.12f, .02f, 1.22f}, {.2f, -.36f, 1.52f}, {.27f, -.72f, 1.55f}, {.3f, -.92f, 1.78f}}, LOW, true);
    static void draw(String kind, Pose p, boolean far, PoseStack pose, MultiBufferSource out, int light, int overlay, int up) { draw(kind, POT, p, far, pose, out, light, overlay, up); }
    /** feet at the origin, mouth to the south; up is -1 where the picture is drawn upside down */
    static void draw(String kind, Body b, Pose p, boolean far, PoseStack pose, MultiBufferSource out, int light, int overlay, int up) {
        if (p.pale > .05f) overlay = OverlayTexture.pack(p.pale, false); String name = far ? kind + "_far" : kind; PotMesh m = PotMesh.of(name); pose.pushPose(); pose.scale(SIZE, SIZE, SIZE); pose.translate(p.mx, p.lift, p.mz); pose.mulPose(Axis.YP.rotation(p.yaw)); pose.mulPose(Axis.ZP.rotation(p.roll)); float side = (1 + .05f * p.puff) / Mth.sqrt(p.squash); pose.scale(side, p.squash, side); pose.translate(0, b.feet, 0); int ember = 0xFF000000 | (int) (255 * Mth.clamp(p.heat, 0, 1)) * 0x10101;
        Matrix4f still = new Matrix4f(pose.last().pose()), lid = new Matrix4f(still).translate(0, b.y, b.z).rotateX(-p.open).translate(0, -b.y, -b.z); float grow = Mth.clamp(p.open * 2.4f, .12f, 1); Matrix4f fangs = new Matrix4f(still).translate(0, b.y, 0).scale(1, grow, 1).translate(0, -b.y, 0); float front = grow * Mth.clamp(1 - p.tongue * 3, 0, 1);
        for (int pass = 0; pass < 2; pass++) {
            boolean glow = pass == 1; VertexConsumer v = out.getBuffer(glow ? RenderType.eyes(HungryMimics.rl("textures/pot/" + name + "_glow.png")) : RenderType.entityCutoutNoCull(HungryMimics.rl("textures/pot/" + name + ".png"))); int l = glow || p.glow > .3f ? LightTexture.FULL_BRIGHT : light, tint = glow ? ember : p.tint;
            m.draw(PotMesh.BODY, glow, still, v, l, overlay, up, tint); m.draw(PotMesh.LID, glow, lid, v, l, overlay, up, tint); m.draw(PotMesh.UPPER, glow, lid, v, l, overlay, up, tint); if (p.open > .06f) m.draw(PotMesh.LOWER, glow, fangs, v, l, overlay, up, tint);
            if (p.open > .1f) m.draw(PotMesh.THROAT, glow, still, v, l, overlay, up, p.brew != -1 ? p.brew : tint); if (front > .05f) m.draw(PotMesh.FRONT, glow, new Matrix4f(still).translate(0, b.y, 0).scale(1, front, 1).translate(0, -b.y, 0), v, l, overlay, up, tint);
        }
        if (p.tongue > .12f) for (int f = b.fork ? -1 : 0; f <= (b.fork ? 1 : 0); f += 2) tongue(p, f, b, far ? 6 : 12, far ? 6 : 14, still, out.getBuffer(RenderType.entityCutoutNoCull(HungryMimics.rl("textures/pot/" + kind + "_tongue.png"))), light, overlay, up); pose.popPose();
    }

    private static float curve(float[][] way, int axis, float u) {
        int n = way.length; float x = u * (n - 1); int i = Math.min((int) x, n - 2); float f = x - i; float[] q = new float[4]; for (int k = 0; k < 4; k++) { int j = i + k - 1; q[k] = j < 0 ? 2 * way[0][axis] - way[1][axis] : j >= n ? 2 * way[n - 1][axis] - way[n - 2][axis] : way[j][axis]; }
        return .5f * (2 * q[1] + (q[2] - q[0]) * f + (2 * q[0] - 5 * q[1] + 4 * q[2] - q[3]) * f * f + (3 * q[1] - q[0] - 3 * q[2] + q[3]) * f * f * f);
    }
    private static float[][] way(Pose p, Body b) {
        if (p.lick != null) return new float[][]{{0, .42f, 0}, {-.02f, .74f, .85f}, {p.lick[0] * .55f, .36f + .55f * p.lick[1] + .12f, .45f + .55f * p.lick[2]}, p.lick};
        float[][] w = new float[b.rest.length][3]; for (int i = 0; i < w.length; i++) for (int a = 0; a < 3; a++) w[i][a] = Mth.lerp(p.reach, b.rest[i][a], b.out[i][a]); return w;
    }
    /** a fat ribbon with a groove along the middle */
    private static void tongue(Pose p, int fork, Body b, int rings, int around, Matrix4f m, VertexConsumer v, int light, int overlay, int up) {
        int end = 5; float[][] way = way(p, b); float[][][] at = new float[rings + end + 1][around + 1][];
        for (int r = 0; r <= rings + end; r++) {
            float over = Math.max(0, r - rings) / (float) end, u = Math.min(1, r / (float) rings) * p.tongue, e = .01f; float[] c = new float[3], d = new float[3]; for (int a = 0; a < 3; a++) { c[a] = curve(way, a, u); d[a] = curve(way, a, Math.min(1, u + e)) - curve(way, a, Math.max(0, u - e)); } c[0] += p.sway * Math.pow(Math.max(0, u - .35f), 1.5) + fork * .75f * Math.max(0, u - .74f);
            float l = Mth.sqrt(d[1] * d[1] + d[2] * d[2]) + 1e-6f, fy = d[1] / l, fz = d[2] / l, thick = .16f * Mth.sqrt(Math.max(0, 1 - over * over)), wide = thick * (fork == 0 ? 2.1f : 1.9f - 1.1f * Mth.clamp((u - .7f) * 5, 0, 1)), go = over * .22f;
            for (int k = 0; k <= around; k++) { float a = k * Mth.TWO_PI / around, x = Mth.sin(a) * wide, h = Mth.cos(a) * thick; if (h > 0) h -= .07f * (float) Math.exp(-x * x / .006f) * (1 - over); at[r][k] = new float[]{c[0] + x, c[1] + fy * go + fz * h, c[2] + fz * go - fy * h}; }
        }
        for (int r = 0; r < rings + end; r++) for (int k = 0; k < around; k++) { point(m, v, at[r][k], k / (float) around, r / (float) (rings + end), light, overlay, up); point(m, v, at[r + 1][k], k / (float) around, (r + 1f) / (rings + end), light, overlay, up); point(m, v, at[r + 1][k + 1], (k + 1f) / around, (r + 1f) / (rings + end), light, overlay, up); point(m, v, at[r][k + 1], (k + 1f) / around, r / (float) (rings + end), light, overlay, up); }
    }
    private static void point(Matrix4f m, VertexConsumer v, float[] a, float s, float t, int light, int overlay, int up) { float x = a[0], y = a[1], z = a[2]; v.addVertex(m.m00() * x + m.m10() * y + m.m20() * z + m.m30(), m.m01() * x + m.m11() * y + m.m21() * z + m.m31(), m.m02() * x + m.m12() * y + m.m22() * z + m.m32(), -1, s, t, overlay, light, 0, up, 0); }

    /** the food on its way in, and everything that flies about; in the still frame, not in that of the moving pot */
    static void bites(Pose p, ItemStack bite, Level level, PoseStack pose, MultiBufferSource out, int light, int overlay) {
        if (!bite.isEmpty()) for (float[] f : p.bites) { pose.pushPose(); pose.translate(f[0] * SIZE, (f[1] + FEET) * SIZE, f[2] * SIZE); pose.mulPose(Axis.ZP.rotation(f[4])); pose.mulPose(Axis.YP.rotation(Mth.PI)); float s = .3f * f[3]; pose.scale(s, s, s); Minecraft.getInstance().getItemRenderer().renderStatic(bite, ItemDisplayContext.FIXED, light, overlay, pose, out, level, 0); pose.popPose(); }
    }
    static void shapes(Pose p, PoseStack pose, MultiBufferSource out, int light, int overlay, int up) {
        if (p.shapes.isEmpty() && p.glass.isEmpty()) return; pose.pushPose(); pose.scale(SIZE, SIZE, SIZE); pose.translate(0, FEET, 0); Matrix4f m = pose.last().pose(); VertexConsumer v = out.getBuffer(RenderType.entityCutoutNoCull(WHITE)); for (Pose.Shape s : p.shapes) shape(s, m, v, light, overlay, up, 0xFF000000); if (!p.glass.isEmpty()) { VertexConsumer g = out.getBuffer(RenderType.entityTranslucent(WHITE)); for (Pose.Shape s : p.glass) shape(s, m, g, light, overlay, up, 0); } pose.popPose();
    }
    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    /** a tube with round ends, few-sided on purpose */
    private static void shape(Pose.Shape s, Matrix4f m, VertexConsumer v, int light, int overlay, int up, int solid) {
        float dx = s.bx() - s.ax(), dy = s.by() - s.ay(), dz = s.bz() - s.az(), l = Mth.sqrt(dx * dx + dy * dy + dz * dz); boolean ball = l < 1e-4f; if (ball) { dx = 0; dy = 1; dz = 0; } else { dx /= l; dy /= l; dz /= l; }
        float ux = Math.abs(dy) < .9f ? -dz : 0, uy = Math.abs(dy) < .9f ? 0 : dz, uz = Math.abs(dy) < .9f ? dx : -dy, n = Mth.sqrt(ux * ux + uy * uy + uz * uz); ux /= n; uy /= n; uz /= n; float wx = dy * uz - dz * uy, wy = dz * ux - dx * uz, wz = dx * uy - dy * ux;
        int h2 = ball && s.ar() > .19f ? 4 : 2, rings = ball ? 2 * h2 + 1 : 6, around = h2 == 4 ? 12 : s.flat() ? 4 : 6; float[][] at = new float[rings * (around + 1)][]; 
        for (int r = 0; r < rings; r++) { boolean end = !ball && r > 2; float a = ball ? (r - h2) * Mth.HALF_PI / h2 : (end ? r - 3 : r - 2) * Mth.HALF_PI / 2, rad = end ? s.br() : s.ar(), c = Mth.cos(a) * rad, h = s.flat() ? 0 : Mth.sin(a) * rad, ox = end ? s.bx() : s.ax(), oy = end ? s.by() : s.ay(), oz = end ? s.bz() : s.az();
            for (int k = 0; k <= around; k++) { float q = k * Mth.TWO_PI / around, cu = Mth.cos(q), cw = Mth.sin(q), nx = (ux * cu + wx * cw) * Mth.cos(a) + dx * Mth.sin(a), ny = (uy * cu + wy * cw) * Mth.cos(a) + dy * Mth.sin(a), nz = (uz * cu + wz * cw) * Mth.cos(a) + dz * Mth.sin(a); at[r * (around + 1) + k] = new float[]{ox + (ux * cu + wx * cw) * c + dx * h, oy + (uy * cu + wy * cw) * c + dy * h, oz + (uz * cu + wz * cw) * c + dz * h, s.glow() ? ball ? h2 == 4 ? .8f + .2f * ny : 1 : .88f + .12f * Mth.clamp(ny - .6f * nx, -1, 1) : .62f + .38f * Mth.clamp(-.4f * nx + .75f * ny + .5f * nz, -.6f, 1)}; } }
        int lit = s.glow() ? LightTexture.FULL_BRIGHT : light; for (int r = 0; r < rings - 1; r++) for (int k = 0; k < around; k++) { int i = r * (around + 1) + k; for (int c : new int[]{i, i + around + 1, i + around + 2, i + 1}) { float[] q = at[c]; float f = q[3]; int col = solid | s.color() & 0xFF000000 | (int) ((s.color() >> 16 & 255) * f) << 16 | (int) ((s.color() >> 8 & 255) * f) << 8 | (int) ((s.color() & 255) * f); v.addVertex(m.m00() * q[0] + m.m10() * q[1] + m.m20() * q[2] + m.m30(), m.m01() * q[0] + m.m11() * q[1] + m.m21() * q[2] + m.m31(), m.m02() * q[0] + m.m12() * q[1] + m.m22() * q[2] + m.m32(), col, .5f, .5f, overlay, lit, 0, up, 0); } }
    }
    @Override public AABB getRenderBoundingBox(PotBE b) { return new AABB(b.getBlockPos()).inflate(1); }
    @Override public int getViewDistance() { return 64; }
}
