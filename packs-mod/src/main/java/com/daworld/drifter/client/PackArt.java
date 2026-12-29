package com.daworld.drifter.client;

import com.daworld.drifter.Drifter;
import com.daworld.drifter.PackBE;
import com.daworld.drifter.PackBlock;
import com.daworld.drifter.PackItem;
import com.daworld.drifter.Tier;
import com.daworld.drifter.compat.Curios;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** The bags: ours are drawn as meshes (made by ironstar-mod/design/packs.js), as an item and on a back. The last one is a hole in the shape of a bag, with the night in it. */
public final class PackArt {
    private static final int LIT = 1;
    /** a quad: four corners in pixels, how it faces, its place in the picture; at is the middle, for the running rainbow */
    private record Quad(float[] p, float nx, float ny, float nz, float u0, float v0, float u1, float v1, boolean lit) { }
    private static final Map<Tier, List<Quad>> MESH = new EnumMap<>(Tier.class);
    static void forget() { MESH.clear(); }
    private static List<Quad> mesh(Tier t) { return MESH.computeIfAbsent(t, PackArt::load); }
    private static List<Quad> load(Tier t) {
        try (var in = Minecraft.getInstance().getResourceManager().openAsReader(Drifter.rl("gear/" + t.id + ".json"))) {
            var all = JsonParser.parseReader(in).getAsJsonObject(); var size = all.getAsJsonArray("texture"); float w = size.get(0).getAsInt(), h = size.get(1).getAsInt(); List<Quad> out = new ArrayList<>();
            for (var row : all.getAsJsonArray("quads")) { var a = row.getAsJsonArray(); float[] p = new float[12]; for (int k = 0; k < 12; k++) p[k] = a.get(k).getAsInt() / 256f; out.add(new Quad(p, a.get(12).getAsInt() / 127f, a.get(13).getAsInt() / 127f, a.get(14).getAsInt() / 127f, a.get(15).getAsInt() / w, a.get(16).getAsInt() / h, a.get(17).getAsInt() / w, a.get(18).getAsInt() / h, (a.get(19).getAsInt() & LIT) != 0)); }
            return out;
        } catch (IOException e) { throw new UncheckedIOException("Drifter Packs: a model is missing: " + t.id, e); }
    }

    // ---------- the night
    static ShaderInstance night;
    private static final class Night extends RenderType {
        static final ShaderStateShard SHADER = new ShaderStateShard(() -> { if (night != null) night.safeGetUniform("Clock").set(clock()); return night; });
        static final RenderType SKY = create("drifterpacks_night", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, false, CompositeState.builder().setShaderState(SHADER).setCullState(NO_CULL).createCompositeState(false));
        static final RenderType RIM = create("drifterpacks_rim", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, false, CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setCullState(CULL).createCompositeState(false));
        private Night() { super("", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 0, false, false, () -> { }, () -> { }); }
    }
    /** seconds that start over every hour */
    static float clock() { return Util.getMillis() % 3_600_000L / 1000f; }
    static int rainbow(float a, float dark) { int c = 0; for (int i = 0; i < 3; i++) c = c << 8 | (int) (255 * (dark + (1 - dark) * Mth.clamp(Math.abs(Mth.positiveModulo(a * 6 + new int[]{0, 4, 2}[i], 6) - 3) - 1, 0, 1))); return 0xFF000000 | c; }

    private static ResourceLocation skin(Tier t, String more) { return Drifter.rl("textures/gear/" + t.id + more + ".png"); }
    private static final ResourceLocation HOLE = Drifter.rl("textures/gear/hole.png");
    /** draws a bag round the pose's middle, its window toward +z, in pixels of 1/16 */
    static void draw(Tier t, PoseStack p, MultiBufferSource b, int light, int over, boolean foil) {
        List<Quad> m = mesh(t); PoseStack.Pose e = p.last();
        if (t != Tier.BLACK_HOLE) {
            VertexConsumer v = ItemRenderer.getFoilBufferDirect(b, RenderType.entityCutoutNoCull(skin(t, "")), true, foil); for (Quad q : m) put(v, e, q, -1, light, over);
            v = b.getBuffer(RenderType.eyes(skin(t, "_glow"))); for (Quad q : m) if (q.lit) put(v, e, q, -1, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY); return;
        }
        float time = clock(); VertexConsumer v = b.getBuffer(Night.RIM);                    // a thin light round it: the same shape, a little larger, seen from the inside
        for (Quad q : m) if (!q.lit) for (int k = 3; k >= 0; k--) v.addVertex(e, q.p[k * 3] * 1.022f / 16, (q.p[k * 3 + 1] * 1.02f) / 16, q.p[k * 3 + 2] * 1.03f / 16).setColor(0xFF8E96CC);
        v = b.getBuffer(Night.SKY);
        for (Quad q : m) if (!q.lit) for (int k = 0; k < 4; k++) v.addVertex(e, q.p[k * 3] / 16, q.p[k * 3 + 1] / 16, q.p[k * 3 + 2] / 16).setColor(Math.max(0, q.nz), 0, 0, 1).setUv(q.p[k * 3], q.p[k * 3 + 1] + .3f).setOverlay(over).setLight(light).setNormal(e, q.nx, q.ny, q.nz);
        v = b.getBuffer(RenderType.eyes(skin(t, "_glow"))); for (Quad q : m) if (q.lit) put(v, e, q, rainbow((float) Math.atan2(q.p[1], q.p[0]) / Mth.TWO_PI + time * .12f, .3f), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        int f = (int) (time * 11) & 31; float s = 5.6f / 16, z = 4.25f / 16, y = -.3f / 16, u = f % 8 / 8f, w = f / 8 / 4f; v = b.getBuffer(RenderType.entityTranslucentEmissive(HOLE));
        for (int k = 0; k < 4; k++) { boolean r = k == 1 || k == 2, up = k > 1; v.addVertex(e, r ? s : -s, y + (up ? s : -s), z).setColor(-1).setUv(u + (r ? 1 / 8f : 0), w + (up ? 0 : 1 / 4f)).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(e, 0, 0, 1); }
    }
    private static void put(VertexConsumer v, PoseStack.Pose e, Quad q, int c, int light, int over) {
        for (int k = 0; k < 4; k++) v.addVertex(e, q.p[k * 3] / 16, q.p[k * 3 + 1] / 16, q.p[k * 3 + 2] / 16).setColor(c).setUv(k < 2 ? q.u0 : q.u1, k == 0 || k == 3 ? q.v0 : q.v1).setOverlay(over).setLight(light).setNormal(e, q.nx, q.ny, q.nz);
    }

    /** as an item */
    static final class AsItem extends BlockEntityWithoutLevelRenderer {
        static final AsItem IT = new AsItem();
        private AsItem() { super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels()); }
        @Override public void renderByItem(ItemStack s, ItemDisplayContext c, PoseStack p, MultiBufferSource b, int light, int over) {
            if (!(s.getItem() instanceof PackItem i)) return; float k = i.tier == Tier.BLACK_HOLE || i.tier == Tier.BELTIUM ? .84f : .93f; p.pushPose(); p.translate(.5f, .5f, .5f); p.scale(k, k, k); p.translate(0, -.03f, 0); draw(i.tier, p, b, light, over, s.hasFoil()); p.popPose();
        }
    }

    /** standing on the ground, its window to whoever put it down */
    static final class Placed implements BlockEntityRenderer<PackBE> {
        @Override public void render(PackBE b, float pt, PoseStack p, MultiBufferSource s, int light, int over) {
            if (!(b.pack().getItem() instanceof PackItem i)) return; float low = 0; for (Quad q : mesh(i.tier)) for (int k = 1; k < 12; k += 3) low = Math.min(low, q.p[k]); float k = i.tier == Tier.BLACK_HOLE || i.tier == Tier.BELTIUM ? .84f : 1;
            p.pushPose(); p.translate(.5f, 0, .5f); p.mulPose(Axis.YP.rotationDegrees(-b.getBlockState().getValue(PackBlock.FACING).toYRot())); p.scale(k, k, k); p.translate(0, .01f - low / 16, 0); draw(i.tier, p, s, light, over, b.pack().hasFoil()); p.popPose();
        }
        @Override public AABB getRenderBoundingBox(PackBE b) { return new AABB(b.getBlockPos()).inflate(.5); }
    }

    static ItemStack worn(LivingEntity e) { if (Drifter.curios()) { ItemStack s = Curios.shown(e); if (!s.isEmpty()) return s; } ItemStack s = e.getItemBySlot(EquipmentSlot.CHEST); return s.getItem() instanceof PackItem ? s : ItemStack.EMPTY; }
    /** on a back; the mech suit is thicker, so it hangs further out there */
    static final class OnBack<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
        OnBack(RenderLayerParent<T, M> on) { super(on); }
        @Override public void render(PoseStack p, MultiBufferSource b, int light, T e, float swing, float amount, float pt, float age, float yaw, float pitch) {
            if (e.isInvisible() || !(getParentModel() instanceof HumanoidModel<?> m)) return; ItemStack s = worn(e); if (!(s.getItem() instanceof PackItem i)) return;
            ItemStack on = e.getItemBySlot(EquipmentSlot.CHEST); var id = BuiltInRegistries.ITEM.getKey(on.getItem()); boolean suit = id.getNamespace().equals("ironstar") && id.getPath().startsWith("goliath"), plate = !on.isEmpty() && !(on.getItem() instanceof PackItem);
            float k = suit ? .95f : .86f; p.pushPose(); m.body.translateAndRotate(p); p.mulPose(Axis.XP.rotationDegrees(180)); p.translate(0, ((suit ? 19.5f : 17.6f) - 24) / 16, (suit ? -11.5f : plate ? -6.5f : -5.6f) / 16); p.mulPose(Axis.YP.rotationDegrees(180));
            p.mulPose(Axis.XP.rotationDegrees(Mth.sin(swing * 1.3f) * 2.5f * Math.min(1, amount))); p.scale(k, k, k); draw(i.tier, p, b, light, OverlayTexture.NO_OVERLAY, s.hasFoil()); p.popPose();
        }
    }
    private PackArt() { }
}
