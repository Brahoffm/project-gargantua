package com.daworld.ironstar.client;

import com.daworld.ironstar.block.Doors.*;
import com.daworld.ironstar.block.HeatBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/** The doors: a frame in the hole and on the wall around it, four blades like a pinwheel that slide into it, and the film between them. A Bulkhead Door is one plate that goes up. */
final class DoorArt implements BlockEntityRenderer<DoorBE> {
    private static final int[] LAMPS = {0xFF5A7C94, 0xFF6EFF8C, 0xFFFFBA5A, 0xFFFF6A50};
    @Override public int getViewDistance() { return 128; }
    @Override public boolean shouldRenderOffScreen(DoorBE b) { return true; }
    @Override public AABB getRenderBoundingBox(DoorBE b) { return b.box().inflate(.5); }
    @Override public void render(DoorBE b, float pt, PoseStack p, MultiBufferSource buf, int light, int overlay) {
        Direction f = b.getBlockState().getValue(HeatBlock.FACING); SlideDoor d = b.door(); float o = Mth.lerp(pt, b.last, b.now); o = o * o * (3 - 2 * o); int lamp = LAMPS[b.lamp()];
        // from here on the door stands in the x-direction from 0, and its front looks to +z
        p.pushPose(); p.translate(.5, 0, .5); p.mulPose(Axis.YP.rotationDegrees(-f.toYRot())); p.translate(-.5, 0, 0);
        Boxes q = new Boxes(p.last(), buf.getBuffer(Sheets.cutoutBlockSheet()), light); if (d.film) star(q, d.wide * 16, o, lamp, buf, p); else bulkhead(q, d.high * 16, o, lamp); p.popPose();
    }
    private static void star(Boxes q, float w, float o, int lamp, MultiBufferSource buf, PoseStack p) {
        TextureAtlasSprite frame = Boxes.sprite("star_door_frame"), edge = Boxes.sprite("star_door_edge"), blade = Boxes.sprite("star_door_blade"), rib = Boxes.sprite("star_door_rib"), light = Boxes.sprite("star_door_lamp"); float r = w / 2 - 2, m = w / 2;
        // in the hole
        q.box(frame, 0, 0, -6, 2, w, 6); q.box(frame, w - 2, 0, -6, w, w, 6); q.box(frame, 2, 0, -6, w - 2, 2, 6); q.box(frame, 2, w - 2, -6, w - 2, w, 6);
        // on the wall, both sides; nothing below, where the floor is
        for (int s = -1; s < 2; s += 2) {
            float a = s > 0 ? 8 : -10, c = s > 0 ? 10 : -8, in = s > 0 ? 6 : -8, out = s > 0 ? 8 : -6, g0 = s > 0 ? 8 : -10.5f, g1 = s > 0 ? 10.5f : -8;
            q.box(frame, 0, 0, in, 2, w, out); q.box(frame, w - 2, 0, in, w, w, out); q.box(frame, 2, 0, in, w - 2, 1, out); q.box(frame, 2, w - 2, in, w - 2, w, out);
            q.box(frame, -3, 0, a, 1, w - 1, c); q.box(frame, w - 1, 0, a, w + 3, w - 1, c); q.box(frame, -3, w - 1, a, w + 3, w + 3, c);
            q.box(edge, 1, 0, g0, 2, w - 2, g1); q.box(edge, w - 2, 0, g0, w - 1, w - 2, g1); q.box(edge, 1, w - 2, g0, w - 1, w - 1, g1); q.box(edge, -3.5f, 0, g0, -2.5f, w + 3.5f, g1); q.box(edge, w + 2.5f, 0, g0, w + 3.5f, w + 3.5f, g1); q.box(edge, -2.5f, w + 2.5f, g0, w + 2.5f, w + 3.5f, g1);
            for (float k = 3; k + 2 <= w - 2; k += 6) { q.box(light, -1.5f, k, g0, .5f, k + 2, g1, lamp, Boxes.BRIGHT); q.box(light, w - .5f, k, g0, w + 1.5f, k + 2, g1, lamp, Boxes.BRIGHT); q.box(light, k, w - .5f, g0, k + 2, w + 1.5f, g1, lamp, Boxes.BRIGHT); }
        }
        // the blades: each is a corner of a pinwheel
        float h = o * (r + .2f); if (h < r) for (int k = 0; k < 4; k++) {
            p.pushPose(); p.translate(m / 16, m / 16, 0); p.mulPose(Axis.ZP.rotationDegrees(90 * k)); Boxes b = new Boxes(p.last(), buf.getBuffer(Sheets.cutoutBlockSheet()), q.light()); b.slid(-h, k * 5 + 3);
            b.box(blade, h, -h, -1.5f, r, r, 1.5f); b.box(rib, h, -h, -1.9f, Math.min(r, h + 1.2f), r, 1.9f); if (h + 6 < r) b.box(rib, h + 5, -h + 3, -1.9f, h + 6, r - 2, 1.9f); if (o < .02f) { b.box(edge, 0, 0, -2.3f, 3, 3, 2.3f); b.box(light, 0, 0, -2.6f, 1.6f, 1.6f, 2.6f, lamp, Boxes.BRIGHT); } p.popPose();
        }
        // the film shows where the blades have left
        if (h > .5f) { float t = (System.currentTimeMillis() % 100_000) / 1000f; Boxes b = new Boxes(p.last(), buf.getBuffer(Sheets.translucentCullBlockSheet()), Boxes.BRIGHT); b.slid(3 * Mth.sin(t * .5f), t * 3 % 16); int a = (int) (120 + 30 * Mth.sin(t * 2)); b.box(Boxes.sprite("star_door_film"), m - Math.min(h, r), m - Math.min(h, r), -.3f, m + Math.min(h, r), m + Math.min(h, r), .3f, a << 24 | 0xFFFFFF, Boxes.BRIGHT); }
    }
    private static void bulkhead(Boxes q, float high, float o, int lamp) {
        TextureAtlasSprite frame = Boxes.sprite("star_door_frame"), panel = Boxes.sprite("bulkhead_panel"), rib = Boxes.sprite("star_door_rib"), light = Boxes.sprite("star_door_lamp"); float up = o * (high - 2);
        q.box(frame, 0, 0, -4, 1.5f, high, 4); q.box(frame, 14.5f, 0, -4, 16, high, 4); q.box(frame, 1.5f, high - 2, -4, 14.5f, high, 4);
        q.slid(0, -up); q.box(panel, 1.5f, up, -2, 14.5f, high - 2, 2); q.slid(0, 0); q.box(rib, 1.5f, up, -2.5f, 14.5f, Math.min(high - 2, up + 1.5f), 2.5f);
        for (int s = -1; s < 2; s += 2) q.box(light, 6, high - 1.6f, s > 0 ? 4 : -4.5f, 10, high - .4f, s > 0 ? 4.5f : -4, lamp, Boxes.BRIGHT);
    }
}
