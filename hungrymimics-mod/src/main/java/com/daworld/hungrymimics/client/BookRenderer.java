package com.daworld.hungrymimics.client;

import com.daworld.hungrymimics.BookBE;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The Spellbook: the model, its forked tongue, and the runes of what it has eaten. */
final class BookRenderer implements BlockEntityRenderer<BookBE> {
    private static final float[] FRONT = {0, .9f, 2.6f}; private static final int RUNE = 0x5AE1FF;
    @Override public void render(BookBE b, float part, PoseStack pose, MultiBufferSource out, int light, int overlay) {
        boolean far = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(Vec3.atCenterOf(b.getBlockPos())) > 36; Pose p = pose(b, b.getLevel().getGameTime() % 100000 + part, part, FRONT);
        pose.pushPose(); pose.translate(.5, 0, .5); pose.mulPose(Axis.YP.rotationDegrees(-b.facing().toYRot())); PotRenderer.draw("spellbook", PotRenderer.BOOK, p, far, pose, out, light, overlay, 1); if (!far) { PotRenderer.shapes(p, pose, out, light, overlay, 1); PotRenderer.bites(p, b.bite, b.getLevel(), pose, out, light, overlay); } pose.popPose();
    }
    @Override public AABB getRenderBoundingBox(BookBE b) { return new AABB(b.getBlockPos()).inflate(1); }
    private static float soft(float x) { x = Mth.clamp(x, 0, 1); return x * x * (3 - 2 * x); }
    private static void rune(Pose p, float x, float y, float z, float s, int i) { if (s < .02f) return; float a = i * 1.3f, dx = Mth.cos(a) * s, dy = Mth.sin(a) * s; p.shapes.add(new Pose.Shape(x - dx, y - dy, z, .028f, x + dx, y + dy, z, .028f, RUNE, true)); if (i % 2 == 0) p.shapes.add(new Pose.Shape(x, y, z, .026f, x - dy * 1.1f, y + dx * 1.1f, z, .026f, RUNE, true)); }

    /** hand: where the food comes from */
    static Pose pose(BookBE b, float time, float part, float[] hand) {
        Pose p = new Pose(); float w = soft(Mth.lerp(part, b.awakeBefore, b.awake)), s = Mth.sin(time * .09f + (b.getBlockPos().asLong() * 31 & 63) / 10f); p.open = Mth.lerp(w, .02f, .55f) + .025f * s; p.tongue = w < .35f ? 0 : (w - .35f) / .65f; p.sway = .12f * s; p.squash = 1 + .012f * s; p.heat = .35f + .65f * Math.max(w, 0) * (.8f + .2f * s);
        // a rune floats up for every page
        for (int i = 0; i < b.pages.size() * 2; i++) { float u = (time * .008f + i * .37f) % 1; rune(p, Mth.sin(i * 2.4f) * .95f, .1f + 1.1f * u, 1.45f + .2f * Mth.cos(i * 1.7f), .075f * w * Mth.sin(Mth.PI * u), i); }
        if (b.act == 0) return p; float t = (b.actAge + part) / BookBE.ticks(b.act);
        if (b.act == BookBE.CHEW || b.act >= BookBE.FUSE) {
            p.tongue = 0; if (t < .22f) { p.open = Mth.lerp(soft(t / .12f), .55f, 1); float u = soft(t / .2f); if (u < .98f) p.bites.add(new float[]{Mth.lerp(u, hand[0], 0), Mth.lerp(u, hand[1], .1f) + .8f * u * (1 - u), Mth.lerp(u, hand[2], .5f), 1 - .4f * u, t * 9}); }
            else { float c = Math.abs(Mth.sin((t - .22f) * 21)); p.open = t < .27f ? Mth.lerp((t - .22f) * 20, 1, .04f) : t > .9f ? Mth.lerp((t - .9f) * 10, .04f, .55f) : .04f + .26f * c; p.squash = 1 - .08f * (1 - c); p.roll = .06f * Mth.sin((t - .22f) * 21); p.puff = .5f; for (int i = 0; i < 14; i++) { float u = (t * 2.2f + i * .271f) % 1, a = i * 2.4f; rune(p, Mth.sin(a) * (1.1f + .5f * u), -.1f + 1.2f * u - .8f * u * u, 1.35f + .3f * u, .1f * (1 - u), i); } }
        } else if (b.act == BookBE.SPIT) {
            float g = soft(t / .2f) * soft((1 - t) / .3f); p.open = .55f + .45f * g; p.reach = .8f * g; p.lift = .1f * g; p.squash = 1 - .1f * soft(t / .12f) * soft((.3f - t) / .15f); for (int i = 0; i < 18; i++) { float u = (t - .15f - i * .015f) / .55f; if (u > 0 && u < 1) rune(p, Mth.lerp(u, 0, hand[0] * .7f) + Mth.sin(i * 2.4f + u * 5) * .5f * u, .2f + 1.1f * u + .25f * Mth.cos(i * 1.7f), Mth.lerp(u, .6f, 2.1f), .13f * Mth.sin(Mth.PI * u), i); }
        } else { float h = Math.abs(Mth.sin(t * 9.42f)); p.open = .55f + .2f * h; p.lift = .14f * h; p.roll = .06f * Mth.sin(t * 9.42f); p.sway = .4f * Mth.sin(t * 9.42f); }
        return p;
    }
}
