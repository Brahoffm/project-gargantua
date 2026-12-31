package com.daworld.nexus.client;

import com.daworld.nexus.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The core of a tower with its rings, and the drones that are at home. */
final class ControllerRenderer implements BlockEntityRenderer<ControllerBE> {
    ControllerRenderer(BlockEntityRendererProvider.Context c) { }
    @Override public int getViewDistance() { return 160; }
    @Override public boolean shouldRenderOffScreen(ControllerBE b) { return true; }
    @Override public boolean shouldRender(ControllerBE b, Vec3 eye) { return b.getBlockPos().getCenter().closerThan(eye, 160); }
    @Override public AABB getRenderBoundingBox(ControllerBE b) { if (b.level == 0) return new AABB(b.getBlockPos()); int r = Tier.values()[b.level - 1].r + 2; BlockPos c = b.centre(); return new AABB(c).inflate(r, 0, r).expandTowards(0, Towers.of(b.level, b.style).high() + 3, 0); }
    /** only for measuring */ static boolean off;
    @Override public void render(ControllerBE b, float pt, PoseStack p, MultiBufferSource buf, int light, int over) { if (off) return;
        if (b.level == 0 || b.raising) return; var t = Towers.of(b.level, b.style); BlockPos c = b.centre(), o = b.getBlockPos(); float time = b.getLevel().getGameTime() % 72000 + pt;
        p.pushPose(); p.translate(c.getX() - o.getX() + .5, c.getY() - o.getY(), c.getZ() - o.getZ() + .5); p.mulPose(Axis.YP.rotationDegrees(-b.facing().toYRot())); tower(p, buf, t, b.level, b.light, b.looks, b.on, time, b.runs, light(b, t), Drones.away(b)); gates(p, buf, b, time);
        if (b.runs) { p.translate(t.cx(), t.cy(), t.cz()); Glow.spot(p, buf, Glow.SOFT, t.cr() * (b.level == 3 ? 3.2f : 3), 0, b.level == 1 ? 0xFFA040 : b.level == 2 ? 0x90A8FF : 0xD08CFF, .32f + .05f * (float) Math.sin(time * .06)); } p.popPose();
    }
    private static int light(ControllerBE b, Towers.Tower t) { return LevelRenderer.getLightColor(b.getLevel(), b.centre().above((int) t.cy() + 2)); }
    /** the small portals of the scouts, on the two corners away from the desk */
    private static void gates(PoseStack p, MultiBufferSource buf, ControllerBE b, float time) {
        int r = Tier.values()[b.level - 1].r; for (int i = 0; i < 2; i++) if ((b.gates & 1 << i) > 0) {
            p.pushPose(); p.translate(r, .5, i == 0 ? r : -r); p.mulPose(Axis.YP.rotationDegrees(i == 0 ? 45 : 135)); int l = LevelRenderer.getLightColor(b.getLevel(), b.centre().offset(Towers.turn(r, 1, i == 0 ? r : -r, b.facing()))); String n = i == 0 ? "gate_nether" : "gate_end";
            var v = buf.getBuffer(RenderType.cutout()); Mesh.of(n).draw(p, v, l, -1, -1, Look.LIGHT[b.light], 1); if (b.runs) Mesh.of(n + "_film").draw(p, v, LightTexture.FULL_BRIGHT, -1, -1, -1, 1); p.popPose();
        }
    }
    /** also for the little pictures in the menu */
    static void tower(PoseStack p, MultiBufferSource buf, Towers.Tower t, int level, int light, Look[] looks, boolean[] on, float time, boolean runs, int sky, boolean[] away) {
        var v = buf.getBuffer(RenderType.cutout()); int lamp = Look.LIGHT[light]; float spin = runs ? time : 0, dim = runs ? 1 : .55f; p.pushPose(); p.translate(t.cx(), t.cy() + (runs ? Math.sin(time * .04) * .08 : 0), t.cz()); p.scale(t.cr(), t.cr(), t.cr());
        p.pushPose(); p.mulPose(Axis.YP.rotation(spin * .012f)); Mesh.of("core_" + level + "_ball").draw(p, v, LightTexture.FULL_BRIGHT, -1, -1, lamp, dim); p.popPose();
        p.pushPose(); if (level == 3) p.mulPose(Axis.ZP.rotation(.16f)); p.mulPose(Axis.XP.rotation(level == 3 ? .42f : .35f)); p.mulPose(Axis.YP.rotation(spin * (level == 3 ? .05f : .03f))); Mesh.of("core_" + level + "_ring").draw(p, v, LightTexture.FULL_BRIGHT, -1, -1, lamp, 1); p.popPose();
        if (level == 2) { p.pushPose(); p.mulPose(Axis.XP.rotation(-.5f)); p.mulPose(Axis.ZP.rotation(.4f)); p.mulPose(Axis.YP.rotation(-spin * .04f)); Mesh.of("core_2_ring2").draw(p, v, LightTexture.FULL_BRIGHT, -1, -1, lamp, 1); p.popPose(); } p.popPose();
        int i = 0; for (Towers.Spot s : t.spots()) { int n = i++; if (away != null && n < away.length && away[n]) continue; p.pushPose(); p.translate(s.x(), s.y(), s.z()); p.mulPose(Axis.YP.rotation(s.turn())); p.scale(s.size() * 16, s.size() * 16, s.size() * 16); Mesh.drone(p, v, looks[s.job()], s.job(), Math.max(sky, LightTexture.pack(9, 0))); p.popPose(); }
    }
}
