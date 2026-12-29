package com.daworld.conjunction.client;

import com.daworld.conjunction.Conjunction;
import com.daworld.conjunction.Kinds;
import com.daworld.conjunction.Star;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Draws stars: flat, moving pictures that always shine. A star of a metal is one grey picture in its colour with white light over it. */
final class StarArt {
    /** see-through and never shaded, in the world as in a window */
    private static final class Shine extends RenderType {
        static final RenderType IT = create("conjunction_star", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 1536, false, true, CompositeState.builder().setShaderState(new ShaderStateShard(net.minecraft.client.renderer.GameRenderer::getPositionTexColorShader)).setTextureState(BLOCK_SHEET_MIPPED).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
        private Shine() { super("", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { }); }
    }
    /** asked for anew every time, so that mods which only move the pictures in sight know this one is */
    static TextureAtlasSprite sprite(String path) { return Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS).getSprite(Conjunction.rl(path)); }
    static int fade(int rgb, float a) { return (int) (Math.clamp(a, 0f, 1f) * 255) << 24 | rgb & 0xFFFFFF; }

    /** a square of this size round the pose's middle, facing +z */
    static void quad(PoseStack p, MultiBufferSource b, String path, int argb, float size, float z) {
        TextureAtlasSprite s = sprite(path); VertexConsumer v = b.getBuffer(Shine.IT); PoseStack.Pose e = p.last(); float h = size / 2;
        for (int k = 0; k < 4; k++) { boolean r = k == 1 || k == 2, up = k > 1; v.addVertex(e, r ? h : -h, up ? h : -h, z).setUv(r ? s.getU1() : s.getU0(), up ? s.getV0() : s.getV1()).setColor(argb); }
    }
    /** a picture in two layers: the colour, and the white light over it */
    static void two(PoseStack p, MultiBufferSource b, String name, int rgb, float alpha, float size) { quad(p, b, "item/star/" + name, fade(rgb, alpha), size, 0); quad(p, b, "item/star/" + name + "_shine", fade(-1, alpha), size, .004f); }

    static void body(PoseStack p, MultiBufferSource b, Kinds.Kind k, int rank, float alpha, float size, float time) {
        if (k.type() == Kinds.Type.ORE) { two(p, b, "rank" + rank, k.color(), alpha, size * (rank == 1 ? 1.55f : rank == 2 ? 1.25f : 1)); return; }
        quad(p, b, "item/star/" + k.id(), fade(-1, alpha), size, 0);
        // these keep their looks: their rank is the number of moons
        for (int i = 1; i < rank; i++) { double q = time * .9 + i * 2 * Math.PI / (rank - 1); p.pushPose(); p.translate(Math.cos(q) * size * .43, Math.sin(q) * size * .43, .006); quad(p, b, "item/star/moon", fade(-1, alpha), size * .1f, 0); p.popPose(); }
    }
    static void star(PoseStack p, MultiBufferSource b, Star s, float alpha, float size, float time) {
        if (!s.binary()) { body(p, b, s.a(), s.rank(), alpha, size, time); return; }
        for (int i = 0; i < 2; i++) { double q = time * 1.1 + i * Math.PI; p.pushPose(); p.translate(Math.cos(q) * size * .2, Math.sin(q) * size * .2, i * .008); body(p, b, i == 0 ? s.a() : s.b(), s.rank(), alpha, size * .72f, time); p.popPose(); }
    }
    static int color(ItemStack s) { Star q = Star.of(s); if (q != null) return q.a().color(); if (s.getItem() instanceof com.daworld.conjunction.Catalyst c) return new int[]{0xFF8A3A, 0xCFE0FF, 0xFFD84A, 0x7FD8FF, 0xC07BFF, 0x7A4DFF}[c.tier - 1]; var k = Kinds.made(s); return k == null ? 0xFFFFFF : k.color(); }
    static float clock() { return net.minecraft.Util.getMillis() % 3_600_000L / 1000f; }

    /** as an item */
    static final class AsItem extends BlockEntityWithoutLevelRenderer {
        static final AsItem IT = new AsItem();
        private AsItem() { super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels()); }
        @Override public void renderByItem(ItemStack s, ItemDisplayContext c, PoseStack p, MultiBufferSource b, int light, int over) {
            Star q = Star.of(s); p.pushPose(); p.translate(.5f, .5f, .5f); if (q == null) two(p, b, "rank1", 0x8888A0, 1, 1.2f); else { boolean flat = c == ItemDisplayContext.GUI || c == ItemDisplayContext.FIXED; star(p, b, q, 1, flat ? 1.12f : 1.4f, clock()); if (!flat) { p.mulPose(Axis.YP.rotationDegrees(180)); star(p, b, q, 1, 1.4f, clock()); } } p.popPose();
        }
    }
    private StarArt() { }
}
