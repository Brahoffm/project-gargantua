package com.daworld.nexus.client;

import com.daworld.nexus.Nexus;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Soft light that is added to what is behind it. */
final class Glow {
    static final RenderType SOFT = RenderType.eyes(Nexus.rl("textures/fx/glow.png")), STAR = RenderType.eyes(Nexus.rl("textures/fx/star.png"));
    /** always turned to the eye */
    static void spot(PoseStack p, MultiBufferSource b, RenderType t, float r, float turn, int color, float strength) {
        p.pushPose(); var m = p.last().pose(); float s = (float) Math.sqrt(m.m00() * m.m00() + m.m01() * m.m01() + m.m02() * m.m02()); var e = p.last(); var q = Minecraft.getInstance().gameRenderer.getMainCamera().rotation(); org.joml.Vector3f at = m.transformPosition(new org.joml.Vector3f()); var v = b.getBuffer(t); strength = Math.clamp(strength, 0, 1);
        int c = 0xFF000000 | (int) ((color >> 16 & 255) * strength) << 16 | (int) ((color >> 8 & 255) * strength) << 8 | (int) ((color & 255) * strength); float cos = (float) Math.cos(turn) * r * s, sin = (float) Math.sin(turn) * r * s;
        for (int i = 0; i < 4; i++) { float x = i == 0 || i == 3 ? -1 : 1, y = i < 2 ? -1 : 1; var w = new org.joml.Vector3f(x * cos - y * sin, x * sin + y * cos, 0).rotate(q).add(at); v.addVertex(w.x, w.y, w.z).setColor(c).setUv((x + 1) / 2, (y + 1) / 2).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0); } p.popPose();
    }
}
