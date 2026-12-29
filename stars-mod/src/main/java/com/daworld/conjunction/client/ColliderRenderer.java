package com.daworld.conjunction.client;

import com.daworld.conjunction.ColliderBE;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/** What lies in the altar hangs over it; when it runs, two comets wind round each other until they meet. */
final class ColliderRenderer implements BlockEntityRenderer<ColliderBE> {
    ColliderRenderer(BlockEntityRendererProvider.Context c) { }
    @Override public void render(ColliderBE e, float pt, PoseStack p, MultiBufferSource b, int light, int over) {
        if (e.getLevel() == null) return; float time = (e.getLevel().getGameTime() % 1_200_000 + pt) / 20f, since = e.getLevel().getGameTime() + pt - e.hit; var mc = Minecraft.getInstance(); var cam = mc.getEntityRenderDispatcher().cameraOrientation(); boolean run = e.next() != null; float q = run ? Math.min(1, (e.done + pt) / Math.max(1, e.takes)) : 0;
        for (int i = 0; i < 2; i++) {
            ItemStack s = e.c.getItem(i); if (s.isEmpty() && !(run && e.c.getItem(1 - i).getCount() > 1)) continue; if (s.isEmpty()) s = e.c.getItem(1 - i); double a = i * Math.PI + (run ? 3 * Math.PI * 2 * q * (1 + q) : time * .4), r = run ? .62 * (1 - q * q) + .02 : .42; float y = 1.3f + (run ? 0 : .04f * (float) Math.sin(time * 2 + i));
            if (run && q > .08f) {
                int c = StarArt.color(s); for (int k = 9; k >= 0; k--) { double ak = a - k * (.13 + .1 * q), rk = r + k * .012; p.pushPose(); p.translate(.5 + Math.cos(ak) * rk, y, .5 + Math.sin(ak) * rk); p.mulPose(cam); if (k == 0) StarArt.two(p, b, "rank1", c, 1, .5f); else StarArt.two(p, b, "dust", c, .5f - k * .045f, .3f - k * .02f); p.popPose(); }
            } else { p.pushPose(); p.translate(.5 + Math.cos(a) * r, y, .5 + Math.sin(a) * r); p.mulPose(Axis.YP.rotationDegrees(time * 40)); p.scale(.42f, .42f, .42f); mc.getItemRenderer().renderStatic(s, ItemDisplayContext.FIXED, 0xF000F0, OverlayTexture.NO_OVERLAY, p, b, e.getLevel(), i); p.popPose(); }
        }
        p.pushPose(); p.translate(.5, 1.3, .5); p.mulPose(cam);
        if (run) StarArt.two(p, b, "bang", 0xE8D8FF, q * q, .2f + .5f * q); if (since >= 0 && since < 16) { float w = since / 16; StarArt.two(p, b, "bang", 0xFFE8B0, 1 - w, .8f + 1.6f * w); StarArt.two(p, b, "shock", 0xC9A8FF, 1 - w, .4f + 2.2f * w); }
        ItemStack o = e.c.getItem(2); var s = com.daworld.conjunction.Star.of(o); if (s != null && !run) StarArt.star(p, b, s, 1, .8f, time); p.popPose();
    }
    @Override public AABB getRenderBoundingBox(ColliderBE e) { return new AABB(e.getBlockPos()).inflate(1); }
}
