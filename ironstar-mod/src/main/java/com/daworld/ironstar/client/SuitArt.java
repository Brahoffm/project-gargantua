package com.daworld.ironstar.client;

import com.daworld.ironstar.*;
import com.daworld.ironstar.item.Goliath;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.extensions.common.*;
import net.neoforged.neoforge.common.NeoForge;

import java.io.*;
import java.util.*;
import java.util.function.Predicate;

/** The Goliath Suit as design/goliath.js drew it: turned blocks as quads, in Minecraft pixels, feet at y 0, front to +z. Two layers: the pixels, and the light that shines by itself. On a body it is a tenth larger than its wearer. */
final class SuitArt {
    private static final int BODY = 0, HEAD = 1, ARM_L = 2, ARM_R = 3, LEG_L = 4, LEG_R = 5, HALO = 7, FRAMES = 32, LIT = 1, RAIN = 2, HOLE = 4; private static final float BIG = 1.1f;
    private static final class Quad { final float[] p = new float[12], hue = new float[4]; float nx, ny, nz, u0, v0, u1, v1; int bone, slot, flags; }
    private static final class Mesh { final List<Quad> quads = new ArrayList<>(); float x0 = 99, y0 = 99, z0 = 99, x1 = -99, y1 = -99, z1 = -99;
        void add(Quad q) { quads.add(q); for (int k = 0; k < 12; k += 3) { x0 = Math.min(x0, q.p[k]); x1 = Math.max(x1, q.p[k]); y0 = Math.min(y0, q.p[k + 1]); y1 = Math.max(y1, q.p[k + 1]); z0 = Math.min(z0, q.p[k + 2]); z1 = Math.max(z1, q.p[k + 2]); } }
        float size() { return Math.max(x1 - x0, Math.max(y1 - y0, (z1 - z0) * .6f)); }
        Mesh only(Predicate<Quad> w) { Mesh m = new Mesh(); quads.stream().filter(w).forEach(m::add); return m; } }
    private static final Map<Goliath.Tier, Map<String, Mesh>> ALL = new EnumMap<>(Goliath.Tier.class); private static final Map<String, Mesh> CUT = new HashMap<>(); private static final Mesh NONE = new Mesh();
    private static final Map<Goliath.Tier, ResourceLocation[]> SKINS = new EnumMap<>(Goliath.Tier.class); private static final int[] HUES = new int[256];
    static {
        for (Goliath.Tier t : Goliath.Tier.values()) SKINS.put(t, new ResourceLocation[]{IronStar.rl("gear/" + t.id + ".png"), IronStar.rl("gear/" + t.id + "_glow.png")});
        for (int k = 0; k < 256; k++) { float a = k / 256f; int c = 0; for (int i = 0; i < 3; i++) { float v = Mth.clamp(Math.abs(Mth.positiveModulo(a * 6 + new int[]{0, 4, 2}[i], 6) - 3) - 1, 0, 1); c = c << 8 | (int) (255 * (.28f + .72f * v)); } HUES[k] = 0xFF000000 | c; }
    }
    private static Map<String, Mesh> load(Goliath.Tier t) {
        Map<String, Mesh> out = new HashMap<>();
        try (var in = Minecraft.getInstance().getResourceManager().openAsReader(IronStar.rl("gear/" + t.id + ".json"))) {
            var all = com.google.gson.JsonParser.parseReader(in).getAsJsonObject(); var size = all.getAsJsonArray("texture"); float w = size.get(0).getAsInt(), h = size.get(1).getAsInt();
            for (var part : all.getAsJsonObject("parts").entrySet()) {
                String name = part.getKey(); Mesh m = new Mesh();
                for (var row : part.getValue().getAsJsonArray()) {
                    var a = row.getAsJsonArray(); Quad q = new Quad(); for (int k = 0; k < 12; k++) q.p[k] = a.get(k).getAsInt() / 256f; q.nx = a.get(12).getAsInt() / 127f; q.ny = a.get(13).getAsInt() / 127f; q.nz = a.get(14).getAsInt() / 127f;
                    q.u0 = a.get(15).getAsInt() / w; q.v0 = a.get(16).getAsInt() / h; q.u1 = a.get(17).getAsInt() / w; q.v1 = a.get(18).getAsInt() / h; q.bone = a.get(19).getAsByte(); q.slot = a.get(20).getAsByte(); q.flags = a.get(21).getAsByte(); m.add(q);
                    for (int k = 0; k < 4; k++) q.hue[k] = (float) (Math.atan2(q.p[k * 3 + 1] - 20, q.p[k * 3]) / (Math.PI * 2)) + .19f;
                }
                out.put(name, m);
            }
        } catch (IOException e) { throw new UncheckedIOException("IronStar: a model is missing: " + t.id, e); }
        return out;
    }
    private static Mesh mesh(Goliath.Tier t, String name) { return ALL.computeIfAbsent(t, SuitArt::load).getOrDefault(name, NONE); }
    /** the part of the armor that belongs to one piece: 1 helmet to 4 boots */
    private static Mesh piece(Goliath.Tier t, int slot, boolean item) { return CUT.computeIfAbsent(t.id + slot + item, k -> mesh(t, "armor").only(q -> q.slot == slot && (!item || q.bone != HALO))); }

    /** draws the quads of one bone (or all: -1); (x, y, z) of the model comes to lie at the pose's middle */
    private static void draw(Mesh m, int bone, boolean lit, PoseStack p, VertexConsumer v, int light, int overlay, float x, float y, float z) {
        PoseStack.Pose e = p.last(); float t = net.minecraft.Util.getMillis() % 3_600_000L / 1000f; int f = (int) (t * 4) % FRAMES; float run = t * .05f;
        for (Quad q : m.quads) {
            if (bone >= 0 && q.bone != bone || lit && (q.flags & LIT) == 0) continue;
            float u0 = q.u0, v0 = q.v0, u1 = q.u1, v1 = q.v1; if ((q.flags & HOLE) != 0) { float du = Math.abs(u1 - u0) * (f % 8), dv = (v1 - v0) * (f / 8); u0 += du; u1 += du; v0 += dv; v1 += dv; }
            boolean rain = lit && (q.flags & RAIN) != 0;
            // the game draws light from one side only; the black hole behind the suit gets it on the other side too
            for (int n = 0; n < (lit && q.bone == HALO ? 8 : 4); n++) { int k = n < 4 ? n : 7 - n; v.addVertex(e, (q.p[k * 3] - x) / 16, (q.p[k * 3 + 1] - y) / 16, (q.p[k * 3 + 2] - z) / 16).setColor(rain ? HUES[(int) ((q.hue[k] + run) * 256) & 255] : 0xFFFFFFFF)
                    .setUv(k < 2 ? u0 : u1, k == 0 || k == 3 ? v0 : v1).setOverlay(overlay).setLight(lit ? LightTexture.FULL_BRIGHT : light).setNormal(e, q.nx, q.ny, q.nz); }
        }
    }
    /** both layers of one mesh; "how" sets the pose, and is asked once for each */
    private record Brush(MultiBufferSource b, Goliath.Tier t, boolean foil, int light, int over) {
        void paint(Mesh m, int bone, PoseStack p, float x, float y, float z) {
            if (m.quads.isEmpty()) return; draw(m, bone, false, p, ItemRenderer.getFoilBufferDirect(b, RenderType.entityCutoutNoCull(SKINS.get(t)[0]), true, foil), light, over, x, y, z);
            draw(m, bone, true, p, b.getBuffer(RenderType.eyes(SKINS.get(t)[1])), light, OverlayTexture.NO_OVERLAY, x, y, z);
        }
        /** the game's models hang upside down and face -z; ours stand and face +z */
        void part(Mesh m, int bone, ModelPart on, PoseStack p, java.util.function.Consumer<PoseStack> also) {
            if (!on.visible) return; float[] at = switch (bone) { case -1 -> new float[]{0, 0}; case ARM_L -> new float[]{5, 22}; case ARM_R -> new float[]{-5, 22}; case LEG_L -> new float[]{1.9f, 12}; case LEG_R -> new float[]{-1.9f, 12}; default -> new float[]{0, 24}; };
            p.pushPose(); on.translateAndRotate(p); p.mulPose(Axis.XP.rotationDegrees(180)); if (also != null) also.accept(p); paint(m, bone, p, at[0], at[1], 0); p.popPose();
        }
    }
    private static float spin(boolean busy) { return net.minecraft.Util.getMillis() % 36_000L * (busy ? 1.1f : .06f); }
    /** the drill on the right arm; it races while its wearer digs */
    private static void drill(Brush b, ModelPart arm, PoseStack p, boolean busy) {
        b.part(mesh(b.t, "drill"), ARM_R, arm, p, null); float x = -1.6f / 16; b.part(mesh(b.t, "bit"), ARM_R, arm, p, q -> { q.translate(x, 0, 0); q.mulPose(Axis.YP.rotationDegrees(spin(busy) % 360)); q.translate(-x, 0, 0); });
    }
    /** nobody tells us whether someone else flies, but whoever hangs in the air without dropping does */
    private static boolean flies(LivingEntity e) { return e instanceof Player p && Goliath.uses(p, Goliath.Switch.FLIGHT) && (p.isLocalPlayer() ? p.getAbilities().flying : !p.onGround() && !p.isInWater() && !p.isPassenger() && Math.abs(p.getY() - p.yo) < .4 && p.fallDistance < 1); }

    private static final class Layer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
        Layer(RenderLayerParent<T, M> on) { super(on); }
        @Override public void render(PoseStack p, MultiBufferSource b, int light, T e, float swing, float amount, float pt, float age, float yaw, float pitch) {
            if (e.isInvisible() || !(getParentModel() instanceof HumanoidModel<?> m)) return; int over = LivingEntityRenderer.getOverlayCoords(e, 0); boolean any = false; for (var y : Reg8.TYPES) any |= e.getItemBySlot(y.getSlot()).getItem() instanceof Goliath; if (!any) return;
            p.pushPose(); p.translate(0, 1.5f, 0); p.scale(BIG, BIG, BIG); p.translate(0, -1.5f, 0);
            for (int k = 0; k < 4; k++) {
                ItemStack s = e.getItemBySlot(Reg8.TYPES[k].getSlot()); if (!(s.getItem() instanceof Goliath g)) continue; Brush w = new Brush(b, g.tier, s.hasFoil(), light, over); Mesh all = piece(g.tier, k + 1, false);
                w.part(all, HEAD, m.head, p, null); w.part(all, BODY, m.body, p, null); w.part(all, HALO, m.body, p, null); w.part(all, ARM_L, m.leftArm, p, null); w.part(all, ARM_R, m.rightArm, p, null); w.part(all, LEG_L, m.leftLeg, p, null); w.part(all, LEG_R, m.rightLeg, p, null);
                if (k == 0 && e instanceof Player q && Goliath.lamp(q)) w.part(mesh(g.tier, "lamp"), HEAD, m.head, p, null);
                if (k != 1) continue;
                // what circles round this tier: moons, asteroids, crystals or the disk of the black hole
                w.part(mesh(g.tier, "ring"), -1, m.body, p, q -> { q.translate(0, -5 / 16f + .02f * Mth.sin(age * .05f), -1 / 16f); q.mulPose(Axis.ZP.rotationDegrees(-12)); q.mulPose(Axis.XP.rotationDegrees(14)); q.mulPose(Axis.YP.rotationDegrees(age * .9f % 360)); });
                if (g.tier.compareTo(Goliath.Tier.BELT) >= 0) w.part(mesh(g.tier, "jets"), BODY, m.body, p, null);
                if (e instanceof Player q && Goliath.drills(q)) drill(w, m.rightArm, p, q.swinging);
                if (flies(e)) w.part(mesh(g.tier, "flame"), BODY, m.body, p, q -> { float y = (15.3f - 24) / 16, f = 1 + .35f * Mth.sin(age * 2.3f) + .15f * Mth.sin(age * 5.1f); q.translate(0, y, 0); q.scale(1, f, 1); q.translate(0, -y, 0); });
            }
            p.popPose();
        }
    }
    /** as an item: filling its slot in a window */
    private static final class Item3D extends BlockEntityWithoutLevelRenderer {
        static final Item3D IT = new Item3D();
        private Item3D() { super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels()); }
        @Override public void renderByItem(ItemStack s, ItemDisplayContext c, PoseStack p, MultiBufferSource b, int light, int over) {
            if (!(s.getItem() instanceof Goliath g)) return; Mesh m = piece(g.tier, g.getType().ordinal() + 1, true); if (m.quads.isEmpty()) return;
            float size = 15.6f / m.size() * (c.firstPerson() || c == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || c == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND ? .8f : 1); p.pushPose(); p.translate(.5f, .5f, .5f); p.scale(size, size, size);
            new Brush(b, g.tier, s.hasFoil(), light, over).paint(m, -1, p, (m.x0 + m.x1) / 2, (m.y0 + m.y1) / 2, (m.z0 + m.z1) / 2); p.popPose();
        }
    }
    /** the wearer's own arm, with the drill on it */
    private static void arm(RenderArmEvent e) {
        AbstractClientPlayer q = e.getPlayer(); ItemStack s = Goliath.core(q); if (!(s.getItem() instanceof Goliath g) || !(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(q) instanceof PlayerRenderer r)) return;
        PlayerModel<AbstractClientPlayer> m = r.getModel(); m.attackTime = 0; m.crouching = false; m.swimAmount = 0; m.setupAnim(q, 0, 0, 0, 0, 0); boolean right = e.getArm() == HumanoidArm.RIGHT; ModelPart on = right ? m.rightArm : m.leftArm; on.xRot = 0; on.visible = true; on.xScale = on.zScale = .74f;                    // slimmer than from outside, or it hides half the view
        Brush w = new Brush(e.getMultiBufferSource(), g.tier, s.hasFoil(), e.getPackedLight(), OverlayTexture.NO_OVERLAY); w.part(piece(g.tier, 2, false), right ? ARM_R : ARM_L, on, e.getPoseStack(), null); if (right && Goliath.drills(q)) drill(w, on, e.getPoseStack(), Minecraft.getInstance().gameMode != null && Minecraft.getInstance().gameMode.isDestroying()); on.xScale = on.zScale = 1; e.setCanceled(true);
    }
    private static boolean wears(LivingEntity e, EquipmentSlot s) { return e.getItemBySlot(s).getItem() instanceof Goliath; }
    static void init(IEventBus bus) {
        bus.addListener((RegisterClientReloadListenersEvent e) -> e.registerReloadListener((ResourceManagerReloadListener) m -> { ALL.clear(); CUT.clear(); }));
        bus.addListener((EntityRenderersEvent.AddLayers e) -> {
            for (var s : e.getSkins()) if (e.getSkin(s) instanceof LivingEntityRenderer<?, ?> r) dress(r);
            for (EntityType<?> t : e.getEntityTypes()) if (e.getRenderer(t) instanceof LivingEntityRenderer<?, ?> r && r.getModel() instanceof HumanoidModel<?>) dress(r);
        });
        bus.addListener((RegisterClientExtensionsEvent e) -> e.registerItem(new IClientItemExtensions() { @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() { return Item3D.IT; } }, Reg8.SUIT.values().stream().flatMap(List::stream).map(i -> (Item) i.get()).toArray(Item[]::new)));
        NeoForge.EVENT_BUS.addListener(SuitArt::arm);
        // the second layer of the wearer's skin would stick out through the plates
        NeoForge.EVENT_BUS.addListener((RenderPlayerEvent.Pre e) -> {
            Player p = e.getEntity(); PlayerModel<?> m = e.getRenderer().getModel(); if (wears(p, EquipmentSlot.HEAD)) m.hat.visible = false;
            if (wears(p, EquipmentSlot.CHEST)) m.jacket.visible = m.leftSleeve.visible = m.rightSleeve.visible = false; if (wears(p, EquipmentSlot.LEGS) || wears(p, EquipmentSlot.FEET)) m.leftPants.visible = m.rightPants.visible = false;
        });
    }
    private static <T extends LivingEntity, M extends EntityModel<T>> void dress(LivingEntityRenderer<T, M> r) { r.addLayer(new Layer<>(r)); }
    private SuitArt() { }
}
