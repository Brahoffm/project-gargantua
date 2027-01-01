package com.daworld.nexus.client;

import com.daworld.nexus.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;

import java.util.*;

/** What moves in an Assembly Hall: the things on the pads, the crew, and the machines along its wall. */
final class HallRenderer implements BlockEntityRenderer<HallBE> {
    private static final int GLOW = LightTexture.FULL_BRIGHT;
    HallRenderer(BlockEntityRendererProvider.Context c) { }
    @Override public int getViewDistance() { return 112; }
    @Override public boolean shouldRenderOffScreen(HallBE b) { return true; }
    @Override public boolean shouldRender(HallBE b, Vec3 eye) { return b.getBlockPos().getCenter().closerThan(eye, 112); }
    @Override public AABB getRenderBoundingBox(HallBE b) { int l = Math.max(b.level, b.outline == HallBE.POD ? b.level : b.outline); if (l == 0) return new AABB(b.getBlockPos()); int w = Halls.of(l).wide() + 5; return new AABB(b.centre(l)).inflate(w, 0, w).expandTowards(0, Halls.of(l).high() + 4, 0).minmax(new AABB(b.getBlockPos())); }
    private static void to(PoseStack p, HallBE b, int level) { BlockPos c = b.centre(level), o = b.getBlockPos(); p.translate(c.getX() - o.getX() + .5, c.getY() - o.getY(), c.getZ() - o.getZ() + .5); p.mulPose(Axis.YP.rotationDegrees(-b.facing().toYRot())); }
    private static int light(HallBE b, Vec3 at) { Vec3 w = Crew.world(b, at); return LevelRenderer.getLightColor(b.getLevel(), BlockPos.containing(w)); }

    @Override public void render(HallBE b, float pt, PoseStack p, MultiBufferSource buf, int light, int over) {
        if (b.outline > 0) outline(b, p, buf); if (b.level == 0 || b.raising) return; Minecraft mc = Minecraft.getInstance(); float time = b.getLevel().getGameTime() % 72000 + pt; var plan = Halls.of(b.level); Crew.Team t = Crew.of(b); Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        p.pushPose(); to(p, b, b.level); ItemRenderer ir = mc.getItemRenderer(); boolean near = b.getBlockPos().getCenter().closerThan(eye, 64);
        if (near) for (int i = 0; i < b.machines.size() && i < plan.bays().size(); i++) { Halls.Bay y = plan.bays().get(i); ItemStack s = b.machines.get(i); int l = light(b, new Vec3(y.x(), y.y() + 1, y.z() + 1)); p.pushPose(); p.translate(y.x(), y.y() + y.size() / 2 + .06, y.z() + .1); p.scale(y.size(), y.size(), y.size());
            p.pushPose(); p.mulPose(Axis.XP.rotationDegrees(90)); p.translate(0, .45, 0); ItemStack board = new ItemStack(Nexus.CHIP.get()); ir.render(board, ItemDisplayContext.NONE, false, p, buf, l, OverlayTexture.NO_OVERLAY, ir.getModel(board, b.getLevel(), null, 0)); p.popPose();
            boolean solid = ir.getModel(s, b.getLevel(), null, 0).isGui3d(); p.translate(0, .02, solid ? .2 : .1); /* items look to the back when they hang in a frame */ p.mulPose(Axis.YP.rotationDegrees(180)); float k = solid ? .92f : .5f; p.scale(k, k, k); ir.renderStatic(s, ItemDisplayContext.FIXED, l, OverlayTexture.NO_OVERLAY, p, buf, b.getLevel(), i); p.popPose(); }
        for (int i = 0; i < t.spots.length; i++) pad(b, t.spots[i], plan.pads().get(i), p, buf, time, pt, eye);
        if (b.pod > 0) spire(b, t, p, buf, time, pt, eye);
        for (Crew.One o : t.ones) drone(b, o, p, buf, time, pt, eye); p.popPose();
    }
    private static void pad(HallBE b, Crew.Spot s, Vec3 pad, PoseStack p, MultiBufferSource buf, float time, float pt, Vec3 eye) {
        int l = light(b, pad.add(0, 1, 0)); if (!s.out.isEmpty()) thing(b, s.out, pad, p, buf, l, 1, time, false); HallBE.View v = s.view; if (v == null) return; Vec3 w = Crew.world(b, pad); double far = w.distanceTo(eye); if (far > 72) return; long now = b.getLevel().getGameTime(); float done = v.done(now - (v.at() > now ? v.at() - now : 0) + (b.runs ? pt : 0), b.runs);
        if (s.out.isEmpty() || done > .1f) thing(b, v.item(), pad, p, buf, l, done, time, far > 40); if (b.runs) { p.pushPose(); p.translate(pad.x, pad.y + .5, pad.z); Glow.spot(p, buf, Glow.SOFT, 1.7f, 0, 0x3C96E0, .16f * (1 - done)); p.popPose(); }
    }
    // ---------- the Rune Pod
    /** where a ritual is done: they go round the spire, the first ones lowest */
    static Vec3 rite(HallBE b, int i, float time) { var q = Halls.pod(b.level); int n = Math.min(4, b.rites.size()); float a = time * .012f * (i < 4 ? 1 : -1) + (i % 4) * 6.2832f / n + (i < 4 ? 0 : .8f); double r = i < 4 ? 1.75 : 1.5; return new Vec3(q.getX() + Math.sin(a) * r, (i < 4 ? 1.75 : 3.2) + Math.sin(time * .05 + i * 1.7) * .08, q.getZ() + Math.cos(a) * r); }
    private static void spire(HallBE b, Crew.Team t, PoseStack p, MultiBufferSource buf, float time, float pt, Vec3 eye) {
        var c = Halls.pod(b.level); int l = light(b, new Vec3(c.getX(), 3, c.getZ() + 1.6)); double far = Crew.world(b, new Vec3(c.getX(), 2, c.getZ())).distanceTo(eye); var v = buf.getBuffer(RenderType.cutout()); boolean busy = b.rites.stream().anyMatch(Objects::nonNull); float bob = (float) Math.sin(time * .045) * .06f, quick = busy ? 2.4f : 1;
        p.pushPose(); p.translate(c.getX(), .82 + bob, c.getZ()); Mesh.of("pod_spire").draw(p, v, l, -1, -1, -1, 1);
        for (int k = 0; k < b.pod; k++) { p.pushPose(); p.translate(0, new double[]{1.16, 2.2, 3.06}[k] + Math.sin(time * .04 + k * 2) * .05, 0); p.mulPose(Axis.YP.rotationDegrees(time * (k % 2 == 0 ? .8f : -1.1f) * quick)); Mesh.of("pod_ring_" + k).draw(p, v, l, -1, -1, -1, 1); p.popPose(); }
        p.translate(0, 3.85 + Math.sin(time * .07) * .05, 0); p.pushPose(); p.mulPose(Axis.YP.rotationDegrees(time * 1.4f)); Mesh.of("pod_star").draw(p, v, l, -1, -1, -1, 1); p.popPose(); Glow.spot(p, buf, Glow.SOFT, busy ? 1.05f : .7f, 0, 0xB088FF, busy ? .65f + .15f * (float) Math.sin(time * .2) : .4f); if (busy) Glow.spot(p, buf, Glow.STAR, .9f, time * .01f, 0xE8DCFF, .5f); p.popPose();
        p.pushPose(); p.translate(c.getX(), .66, c.getZ()); Glow.spot(p, buf, Glow.SOFT, 1.5f, 0, 0x7A50D0, busy ? .3f : .16f); p.popPose(); if (far > 72) return; long now = b.getLevel().getGameTime();
        for (int i = 0; i < b.rites.size(); i++) { HallBE.View w = b.rites.get(i); if (w == null || w.item().isEmpty()) continue; Vec3 at = rite(b, i, time); float done = w.done(now - (w.at() > now ? w.at() - now : 0) + (b.runs ? pt : 0), b.runs);
            // it comes out of the light, piece by piece
            Shape q = Shape.of(w.item()); float k = (q.solid ? .62f : .78f) * (b.rites.size() > 4 ? .8f : 1); p.pushPose(); p.translate(at.x, at.y, at.z); Glow.spot(p, buf, Glow.SOFT, .62f, 0, 0xB088FF, .5f * (1 - done) + .14f); if (b.runs && far < 40) for (int s = 0; s < 5; s++) { float a = time * .09f + s * 1.2566f, r = .55f * (1 - done * .5f); p.pushPose(); p.translate(Math.cos(a) * r, Math.sin(a * 1.3 + i) * .28, Math.sin(a) * r); Glow.spot(p, buf, Glow.SOFT, .06f, 0, COLORS[(s + i) % 6], 1); p.popPose(); }
            p.mulPose(Axis.YP.rotationDegrees(time * 1.6f + i * 40)); p.scale(k, k, k); p.translate(-.5, -.5, -.5); if (done < 1) q.draw(p, buf, Math.max(.12f, done), Math.max(l, LightTexture.pack(10, 0)), time, far > 40); else whole(b, w.item(), q, p, buf, l); p.popPose(); }
    }
    private static final int[] COLORS = Arrays.stream(Rune.values()).mapToInt(r -> r.color).toArray();
    private static void thing(HallBE b, ItemStack s, Vec3 pad, PoseStack p, MultiBufferSource buf, int light, float done, float time, boolean far) {
        Shape q = Shape.of(s); p.pushPose(); Crew.lay(p, q, pad); if (done < 1) q.draw(p, buf, done, light, time, far); else whole(b, s, q, p, buf, light); p.popPose();
    }
    /** the real thing, drawn by the game itself, just where its pieces were */
    private static void whole(HallBE b, ItemStack s, Shape q, PoseStack p, MultiBufferSource buf, int light) { var ir = Minecraft.getInstance().getItemRenderer(); var m = ir.getModel(s, b.getLevel(), null, 0); if (m.isCustomRenderer() || s.is(Nexus.CHIP.get())) q.draw(p, buf, 1, light, 0, false); else { p.pushPose(); p.translate(.5, .5, .5); ir.render(s, ItemDisplayContext.NONE, false, p, buf, light, OverlayTexture.NO_OVERLAY, m); p.popPose(); } }

    private static void drone(HallBE b, Crew.One o, PoseStack p, MultiBufferSource buf, float time, float pt, Vec3 eye) {
        Vec3 at = o.at(pt), w = Crew.world(b, at); double far = w.distanceTo(eye); if (far > 90) return; int l = Math.max(light(b, at), LightTexture.pack(8, 0)); float bob = o.home ? 0 : (float) Math.sin(time * .16 + o.nest.x * 3) * .035f, lean = o.lean(pt); var v = buf.getBuffer(RenderType.cutout());
        p.pushPose(); p.translate(at.x, at.y + bob, at.z); if (lean > .01f && o.speed.horizontalDistance() > .01) { float a = (float) Math.atan2(o.speed.x, o.speed.z); p.mulPose(Axis.YP.rotation(a)); p.mulPose(Axis.XP.rotation(lean)); p.mulPose(Axis.YP.rotation(-a)); } p.mulPose(Axis.YP.rotationDegrees(o.yaw(pt))); p.scale(.8f, .8f, .8f);
        Mesh.of("crew_" + Crew.NAMES[o.job]).draw(p, v, l, o.hat == null ? Crew.PAINT[o.job] : 0x8A64D0, -1, -1, 1); if (o.hat != null) Mesh.of(o.hat).draw(p, v, l, -1, -1, -1, 1); if (far < 48) for (int i = 0; i < 4; i++) { p.pushPose(); p.translate(i < 2 ? -.625 : .625, .33, i % 2 == 0 ? -.375 : .375); if (!o.home) p.mulPose(Axis.YP.rotation(time * (i % 2 == 0 ? 1.1f : -1.1f))); Mesh.of("crew_blade").draw(p, v, l, -1, -1, -1, 1); p.popPose(); }
        if (o.crate) { p.pushPose(); p.translate(0, -.2, 0); Mesh.of("crew_crate").draw(p, v, l, -1, -1, -1, 1); p.popPose(); }
        if (o.part) { p.pushPose(); p.translate(0, -.42, 0); p.scale(.42f, .42f, .42f); p.translate(0, .1, 0); Mesh.of("crew_crate").draw(p, v, l, -1, -1, -1, 1); p.popPose(); }
        if (!o.item.isEmpty()) { Shape q = Shape.of(o.item); float k = Crew.size(q) * .8f; p.pushPose(); p.mulPose(Axis.YP.rotationDegrees(-o.yaw(pt))); p.translate(0, -.12 - q.hi[1] * k, 0); p.scale(k, k, k); p.translate(-.5, 0, -.5); whole(b, o.item, q, p, buf, l); p.popPose(); }
        if (o.works && far < 48) { long seed = (long) time / 2 * 31 + o.clock / 2; if (o.job == Crew.WELDER) sparks(p, buf, seed); else flame(p, buf, time); } p.popPose();
    }
    private static float rnd(long seed, int i) { long h = seed * 0x9E3779B97F4A7C15L + i * 0xC2B2AE3D27D4EB4FL; h ^= h >>> 31; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 29; return (h & 0xFFFF) / 65535f; }
    private static void sparks(PoseStack p, MultiBufferSource buf, long seed) {
        p.pushPose(); p.translate(0, -.86, .36); Glow.spot(p, buf, Glow.SOFT, .34f, 0, 0xBFE4FF, .75f + .25f * rnd(seed, 1)); Glow.spot(p, buf, Glow.STAR, .3f + .16f * rnd(seed, 2), rnd(seed, 3) * 6, 0xFFFFFF, .8f);
        for (int i = 0; i < 9; i++) { float a = rnd(seed, 10 + i) * 6.283f, r = .1f + .42f * rnd(seed, 30 + i); p.pushPose(); p.translate(Math.cos(a) * r, (rnd(seed, 50 + i) - .55f) * .5f, Math.sin(a) * r); Glow.spot(p, buf, Glow.SOFT, .035f + .035f * rnd(seed, 70 + i), 0, i % 3 == 0 ? 0xFFE08A : i % 3 == 1 ? 0xA8DCFF : 0xFFFFFF, 1); p.popPose(); } p.popPose();
    }
    private static void flame(PoseStack p, MultiBufferSource buf, float time) { for (int i = 0; i < 6; i++) { float w = (float) Math.sin(time * 1.7 + i * 2.1) * .015f; p.pushPose(); p.translate(w, -.5 - i * .085, w); Glow.spot(p, buf, Glow.SOFT, .1f + .022f * i, 0, i < 2 ? 0x7CB8FF : i < 4 ? 0xFFC05C : 0xFF8A3C, .85f - i * .06f); p.popPose(); } p.pushPose(); p.translate(0, -1.02, 0); Glow.spot(p, buf, Glow.SOFT, .32f, 0, 0xFF8030, .45f); p.popPose(); }

    /** the room the next size needs, and in red what is in its way */
    private static void outline(HallBE b, PoseStack p, MultiBufferSource buf) {
        boolean pod = b.outline == HallBE.POD; var plan = Halls.of(pod ? b.level : b.outline); var t = Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS).getSprite(Nexus.rl("block/paint")); float u = t.getU(.4f), v = t.getV(.2f), w = plan.wide() / 2f; var c = buf.getBuffer(Shape.beam());
        p.pushPose(); to(p, b, pod ? b.level : b.outline); if (pod || b.pod > 0) { var q = Halls.pod(pod ? b.level : b.outline); Shape.frame(p, c, q.getX() - 2.5f, .02f, q.getZ() - 2.5f, q.getX() + 2.5f, Halls.POD_HIGH, q.getZ() + 2.5f, .035f, 0xFFA070F0, u, v); }
        if (!pod) Shape.frame(p, c, -w, .02f, .5f - plan.deep(), w, plan.high(), .5f, .035f, 0xFF3CA0E0, u, v); if (!pod) for (Vec3 q : plan.pads()) Shape.frame(p, c, (float) q.x - 1.5f, (float) q.y - .2f, (float) q.z - 1.5f, (float) q.x + 1.5f, (float) q.y, (float) q.z + 1.5f, .02f, 0xFF205C80, u, v); p.popPose();
        for (BlockPos q : b.inWay) { p.pushPose(); BlockPos o = b.getBlockPos(); p.translate(q.getX() - o.getX(), q.getY() - o.getY(), q.getZ() - o.getZ()); Shape.frame(p, c, -.01f, -.01f, -.01f, 1.01f, 1.01f, 1.01f, .025f, 0xFFE0402C, u, v); p.popPose(); }
    }
}
