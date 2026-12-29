package com.daworld.conjunction.client;

import com.daworld.conjunction.HeartBE;
import com.daworld.conjunction.Star;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The galaxy above the heart, all within five blocks each way. */
final class HeartRenderer implements BlockEntityRenderer<HeartBE> {
    /** the rings the stars run on: how far out, how steep, which way turned, how many stars, how fast */
    private record Ring(int orbit, double far, double tilt, double turn, int stars, double speed) { }
    private static final Ring[] RINGS = {new Ring(0, 1.02, 0, 0, 4, .16), new Ring(1, 1.62, .55, .6, 5, .11), new Ring(1, 1.62, -.55, .6, 5, .11), new Ring(2, 2.2, .15, 0, 6, .075), new Ring(2, 2.2, .95, 1.1, 6, .075), new Ring(2, 2.2, -.95, 1.1, 6, .075)};
    private static final double UP = 2.55;
    HeartRenderer(BlockEntityRendererProvider.Context c) { }

    private static Vec3 on(Ring r, double a) { double x = Math.cos(a) * r.far, z = Math.sin(a) * r.far, y = x * Math.sin(r.tilt); x *= Math.cos(r.tilt); return new Vec3(x * Math.cos(r.turn) - z * Math.sin(r.turn), y, x * Math.sin(r.turn) + z * Math.cos(r.turn)); }
    /** where the star of a place is, seen from the heart */
    static Vec3 at(int i, float time) { int n = i, k = 0; while (n >= RINGS[k].stars) n -= RINGS[k++].stars; Ring r = RINGS[k]; return on(r, (n + .35 * (k % 3)) / r.stars * 2 * Math.PI + time * r.speed + .5); }

    @Override public void render(HeartBE h, float pt, PoseStack p, MultiBufferSource b, int light, int over) {
        if (h.getLevel() == null) return; float time = (h.getLevel().getGameTime() % 1_200_000 + pt) / 20f; var cam = Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation();
        if (!h.formed) {
            float a = .35f + .25f * (float) Math.sin(time * 3); var v = b.getBuffer(RenderType.lines());
            for (int n = 0; n < 24; n++) { BlockPos q = HeartBE.tile(h.getBlockPos(), n); if (h.getLevel().getBlockState(q).is(com.daworld.conjunction.Conjunction.TILE.get())) continue; BlockPos d = q.subtract(h.getBlockPos()); LevelRenderer.renderLineBox(p, v, new AABB(d).deflate(.06), .92f, .72f, 1f, a); }
        } else {
            p.pushPose(); p.translate(.5, 1.004, .5); p.mulPose(Axis.XP.rotationDegrees(-90)); StarArt.quad(p, b, "block/rings", StarArt.fade(0xFFFFFF, .8f + .2f * (float) Math.sin(time)), 5, 0); p.popPose();
            for (Ring r : RINGS) if (r.orbit < h.orbits) for (int side = 0; side < 2; side++) { p.pushPose(); p.translate(.5, UP, .5); p.mulPose(Axis.YP.rotation((float) -r.turn)); p.mulPose(Axis.ZP.rotation((float) r.tilt)); p.mulPose(Axis.XP.rotationDegrees(side == 0 ? 90 : -90)); StarArt.quad(p, b, "block/orbit", StarArt.fade(0xFFFFFF, .7f), (float) (r.far * 2 * 256 / 251), 0); p.popPose(); }
        }
        float beat = 1 + .05f * (float) Math.sin(time * 2.2), boom = h.getLevel().getGameTime() + pt - h.burst;
        p.pushPose(); p.translate(.5, h.formed ? UP : 1.85, .5); p.mulPose(cam); float big = h.formed ? 1.55f * beat : .7f * beat; StarArt.quad(p, b, "item/star/heart", StarArt.fade(0xFFFFFF, h.formed ? 1 : .6f), big, 0);
        if (boom >= 0 && boom < 40) { float q = boom / 40; StarArt.quad(p, b, "item/star/nova", StarArt.fade(0xFFFFFF, 1 - q * q), 1 + 5 * (float) Math.sqrt(q), .1f); StarArt.two(p, b, "bang", 0xFFE8B0, 1 - q, 1 + 6 * q); }
        p.popPose(); if (!h.formed) return;
        for (int i = 0; i < HeartBE.STARS; i++) if (h.open(i)) { Star s = h.star(i); if (s != null) star(h, i, s, at(i, time), time, pt, p, b, cam); }
    }

    private static void star(HeartBE h, int i, Star s, Vec3 at, float time, float pt, PoseStack p, MultiBufferSource b, org.joml.Quaternionf cam) {
        float g = (float) Math.clamp(h.grown[i], 0, 1), since = h.getLevel().getGameTime() + pt - h.flared[i]; boolean still = s.is("wanderer") || s.is("echo") && h.gifts(i).isEmpty(); int c = s.a().color(); if (still) g = .7f;
        p.pushPose(); p.translate(.5 + at.x, UP + at.y, .5 + at.z); p.mulPose(cam); float turn = time + i * 1.7f;
        // dust, ember, young, full, and swelling before it flares
        if (g < .15f) StarArt.two(p, b, "dust", c, Math.min(1, .35f + g * 5), .55f + g); else if (g < .32f) StarArt.two(p, b, "ember", c, 1, .5f + (g - .15f)); else { float q = Math.min(1, (g - .32f) / .4f), swell = g > .9f && !still ? 1 + (g - .9f) * (1.2f + .8f * (float) Math.sin(time * 14)) : 1; StarArt.star(p, b, s, s.is("eclipse") && !HeartBE.night(h.getLevel()) ? .45f : 1, (.55f + .4f * q) * swell * (s.rank() >= 4 ? 1.12f : 1), turn); }
        if (since >= 0 && since < 14 && h.flared[i] > 0) { float q = since / 14; StarArt.two(p, b, "bang", c, 1 - q, .5f + .7f * q); StarArt.two(p, b, "shock", c, 1 - q, .3f + 1.1f * q); }
        p.popPose();
        // what it shed flies to the heart
        if (since >= 0 && since < 26 && h.flared[i] > 0 && !still) {
            var gifts = h.gifts(i); for (int k = 0; k < Math.max(1, gifts.size()); k++) { float q = Math.clamp((since - k * 4) / 22, 0, 1); if (q <= 0 || q >= 1) continue; float w = 1 - q * q; ItemStack it = gifts.isEmpty() ? new ItemStack(net.minecraft.world.item.Items.CHEST) : new ItemStack(gifts.get(k).drop().item());
                p.pushPose(); p.translate(.5 + at.x * w, UP + at.y * w + Math.sin(q * Math.PI) * .25, .5 + at.z * w); p.mulPose(Axis.YP.rotationDegrees(time * 200)); float z = .3f * (1 - q * .4f); p.scale(z, z, z); Minecraft.getInstance().getItemRenderer().renderStatic(it, ItemDisplayContext.FIXED, 0xF000F0, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, p, b, h.getLevel(), i); p.popPose(); }
        }
    }
    @Override public AABB getRenderBoundingBox(HeartBE h) { return new AABB(h.getBlockPos()).inflate(3, 0, 3).expandTowards(0, 5, 0); }
}
