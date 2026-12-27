package com.daworld.stellarmobs.client;

import com.daworld.stellarmobs.StellarMobs;
import com.daworld.stellarmobs.Reg;
import com.daworld.stellarmobs.mob.*;
import com.google.gson.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Quaternionf;

import java.io.*;
import java.util.*;

/** The creatures as design/belt_mobs.js and design/deep_mobs.js draw them: parts with joints, made of faces, plus a picture of what shines. The movement is made here. */
final class MobArt {
    private static final int GLOWS = 1, CLEAR = 2;
    /** a face: 4 corners, its direction, 4 numbers for the place in the picture */
    private record Face(float[] p, float[] n, float[] uv, int flags) { }
    private static final class Bone { final float[] at = new float[3], rest = new float[3], turn = new float[3], move = new float[3]; float grow = 1; final List<Face> faces = new ArrayList<>(); final List<Bone> kids = new ArrayList<>(); }

    static final class Shape<T extends Mob> extends EntityModel<T> {
        private final Map<String, Bone> bones = new HashMap<>(); private final List<Bone> roots = new ArrayList<>(); private final float scale; private final Moves<T> moves; private float shine = 1;
        Shape(EntityRendererProvider.Context c, String id, Moves<T> moves) {
            this.moves = moves; JsonObject o; try (Reader r = c.getResourceManager().openAsReader(StellarMobs.rl("creature/" + id + ".json"))) { o = JsonParser.parseReader(r).getAsJsonObject(); } catch (IOException e) { throw new UncheckedIOException("Stellar Mobs: a creature's model is missing: " + id, e); }
            float w = o.get("w").getAsFloat(), h = o.get("h").getAsFloat(); scale = o.get("scale").getAsFloat(); Map<String, float[]> where = new HashMap<>();
            for (JsonElement x : o.getAsJsonArray("bones")) {
                JsonObject b = x.getAsJsonObject(); Bone m = new Bone(); float[] p = three(b.getAsJsonArray("p")), r = three(b.getAsJsonArray("r")); String n = b.get("n").getAsString(), up = b.has("up") && !b.get("up").isJsonNull() ? b.get("up").getAsString() : null; where.put(n, p); float[] q = up == null ? new float[3] : where.get(up);
                for (int k = 0; k < 3; k++) { m.at[k] = p[k] - q[k]; m.rest[k] = r[k]; } bones.put(n, m); if (up == null) roots.add(m); else bones.get(up).kids.add(m);
                for (JsonElement y : b.getAsJsonArray("q")) { JsonArray a = y.getAsJsonArray(); float[] f = new float[20]; for (int k = 0; k < 20; k++) f[k] = a.get(k).getAsFloat(); m.faces.add(new Face(Arrays.copyOf(f, 12), Arrays.copyOfRange(f, 12, 15), new float[]{f[15] / w, f[16] / h, f[17] / w, f[18] / h}, (int) f[19])); }
            }
        }
        private static float[] three(JsonArray a) { return new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()}; }
        private Bone bone(String n) { Bone b = bones.get(n); if (b == null) throw new IllegalArgumentException("no part " + n); return b; }
        /** degrees on top of how the part hangs at rest */
        void turn(String n, double x, double y, double z) { float[] t = bone(n).turn; t[0] = (float) x; t[1] = (float) y; t[2] = (float) z; }
        void move(String n, double x, double y, double z) { float[] t = bone(n).move; t[0] = (float) x; t[1] = (float) y; t[2] = (float) z; }
        void grow(String n, float by) { bone(n).grow = by; }
        /** left and right: the same, mirrored */
        void pair(String n, double x, double y, double z) { turn(n + "L", x, y, z); turn(n + "R", x, -y, -z); }
        /** the head looks where the creature looks */
        void look(String n, float yaw, float pitch, float most) { turn(n, pitch, -Mth.clamp(yaw, -most, most), 0); }

        @Override public void setupAnim(T e, float swing, float amount, float age, float yaw, float pitch) { shine = 1; moves.set(this, e, swing, Math.min(1, amount), age, Mth.wrapDegrees(yaw), pitch); }
        @Override public void renderToBuffer(PoseStack p, VertexConsumer v, int light, int overlay, int color) { all(p, v, light, overlay, color, 0); }
        /** pass 0: what is solid, 1: what shines, 2: what can be seen through */
        void all(PoseStack p, VertexConsumer v, int light, int overlay, int color, int pass) {
            // the game hangs its models upside down and back to front; ours stand and face +z
            p.pushPose(); p.translate(0, 1.501f, 0); p.scale(1 / 16f, -1 / 16f, -1 / 16f); p.scale(scale, scale, scale); for (Bone b : roots) draw(b, p, v, light, overlay, color, pass); p.popPose();
        }
        private void draw(Bone b, PoseStack p, VertexConsumer v, int light, int overlay, int color, int pass) {
            p.pushPose(); p.translate(b.at[0] + b.move[0], b.at[1] + b.move[1], b.at[2] + b.move[2]);
            p.mulPose(new Quaternionf().rotationZYX((b.rest[2] + b.turn[2]) * Mth.DEG_TO_RAD, (b.rest[1] + b.turn[1]) * Mth.DEG_TO_RAD, (b.rest[0] + b.turn[0]) * Mth.DEG_TO_RAD)); if (b.grow != 1) p.scale(b.grow, b.grow, b.grow);
            PoseStack.Pose e = p.last();
            for (Face f : b.faces) {
                boolean clear = (f.flags & CLEAR) != 0; if (pass == 1 ? (f.flags & GLOWS) == 0 : clear != (pass == 2)) continue;
                for (int k = 0; k < 4; k++) { v.addVertex(e, f.p[k * 3], f.p[k * 3 + 1], f.p[k * 3 + 2]).setColor(color).setUv(f.uv[k == 1 || k == 2 ? 2 : 0], f.uv[k > 1 ? 3 : 1]).setOverlay(overlay).setLight(light).setNormal(e, f.n[0], f.n[1], f.n[2]); }
            }
            for (Bone k : b.kids) draw(k, p, v, light, overlay, color, pass); p.popPose();
        }
    }
    interface Moves<T extends Mob> { void set(Shape<T> m, T e, float swing, float amount, float age, float yaw, float pitch); }

    private static final class Art<T extends Mob> extends MobRenderer<T, Shape<T>> {
        private final ResourceLocation skin;
        Art(EntityRendererProvider.Context c, String id, float shadow, Moves<T> moves) {
            super(c, new Shape<>(c, id, moves), shadow); skin = StellarMobs.rl("creature/" + id + ".png"); RenderType glow = RenderType.entityTranslucentEmissive(StellarMobs.rl("creature/" + id + "_glow.png"), false), clear = RenderType.entityTranslucent(skin);
            addLayer(new RenderLayer<>(this) {
                @Override public void render(PoseStack p, MultiBufferSource b, int light, T e, float swing, float amount, float pt, float age, float yaw, float pitch) {
                    if (e.isInvisible()) return; Shape<T> m = getParentModel(); m.all(p, b.getBuffer(glow), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color((int) (255 * m.shine), 255, 255, 255), 1);
                    if (e instanceof Breather) m.all(p, b.getBuffer(clear), light, LivingEntityRenderer.getOverlayCoords(e, 0), -1, 2);
                }
            });
        }
        @Override public ResourceLocation getTextureLocation(T e) { return skin; }
    }
    private static double wave(double t) { return Math.sin(t); }

    // ---- how each of them moves
    private static void whale(Shape<Whale> m, Whale e, float swing, float amount, float age, float yaw, float pitch) {
        double t = age * .07 + swing * .12, a = 5 + 7 * amount; m.turn("body", pitch, 0, 0); m.move("body", 0, wave(age * .04) * .5, 0); m.turn("head", wave(t + .6) * 1.5, 0, 0); m.turn("tail", wave(t) * a, 0, 0); m.turn("end", wave(t - .9) * a * 1.2, 0, 0); m.pair("fluke", wave(t - 1.6) * a, 0, 0); m.pair("fin", 0, 0, wave(age * .05) * 9);
    }
    private static void breather(Shape<Breather> m, Breather e, float swing, float amount, float age, float yaw, float pitch) {
        m.shine = .15f + .85f * e.air() / Breather.HOLDS; m.move("body", 0, wave(age * .06) * .8, 0); m.turn("body", wave(age * .045) * 2, 0, wave(age * .037) * 2);
        for (int k = 0; k < 8; k++) m.turn("arm" + k, wave(age * .06 + k * .8) * 6, 0, wave(age * .05 + k * 1.3) * 6); m.turn("innerL", wave(age * .07) * 5, 0, 0); m.turn("innerR", wave(age * .07 + 2) * 5, 0, 0);
    }
    private static void moth(Shape<Moth> m, Moth e, float swing, float amount, float age, float yaw, float pitch) {
        double t = age * 1.1 + e.getId(); m.move("body", 0, wave(age * .2 + e.getId()) * 1.2, 0); m.turn("body", -8, 0, 0); m.pair("front", 0, 0, wave(t) * 42 + 8); m.pair("back", 0, 0, wave(t - .7) * 34 + 6); m.look("head", yaw, pitch, 40);
    }
    private static void stalker(Shape<Stalker> m, Stalker e, float swing, float amount, float age, float yaw, float pitch) {
        // frozen, it stays exactly as it was
        if (e.frozen()) { if (Float.isNaN(e.held)) { e.held = age; e.heldSwing = swing; e.heldAmount = amount; } age = e.held; swing = e.heldSwing; amount = e.heldAmount; yaw = pitch = 0; } else e.held = Float.NaN;
        double t = swing * .5, a = 38 * amount, hit = Math.sin(m.attackTime * Math.PI) * 80;
        m.turn("legL", wave(t) * a, 0, 0); m.turn("legR", -wave(t) * a, 0, 0); m.turn("shinL", Math.max(0, wave(t + 1.6)) * a, 0, 0); m.turn("shinR", Math.max(0, -wave(t + 1.6)) * a, 0, 0); m.turn("torso", amount * 8 + wave(age * .05), 0, wave(age * .04) * 1.5);
        m.turn("armL", -wave(t) * a * .8 - hit + (e.isAggressive() ? -34 : 0), 0, wave(age * .06) * 2); m.turn("armR", wave(t) * a * .8 - hit + (e.isAggressive() ? -52 : 0), 0, -wave(age * .06) * 2); m.turn("foreL", wave(age * .07) * 3 - amount * 14, 0, 0); m.turn("foreR", -wave(age * .07) * 3 - amount * 14, 0, 0);
        double tick = e.frozen() ? 0 : Math.max(0, wave(age * .09) - .93) * 260; m.turn("head", pitch * .8 - 8, -Mth.clamp(yaw, -70, 70), tick);
    }
    private static void mite(Shape<Mite> m, Mite e, float swing, float amount, float age, float yaw, float pitch) {
        double t = swing * 1.6; for (int k = 0; k < 3; k++) { double q = wave(t + k * 2.1) * 28 * amount; m.turn("leg" + k + "L", 0, q, Math.max(0, wave(t + k * 2.1 + 1.6)) * 16 * amount); m.turn("leg" + k + "R", 0, q, -Math.max(0, wave(t + k * 2.1 + 4.7)) * 16 * amount); }
        m.look("head", yaw, pitch, 35); m.turn("rear", 0, wave(age * .1) * 3 + wave(t * .5) * 5 * amount, 0); m.turn("end", 0, wave(age * .1 - .7) * 4 + wave(t * .5 - .7) * 7 * amount, 0); m.turn("tail", wave(age * .13) * 7 + m.attackTime * 40, 0, wave(age * .09) * 8); m.grow("tail", e.full() ? 1.3f : 1);
    }
    private static void delver(Shape<Delver> m, Delver e, float swing, float amount, float age, float yaw, float pitch) {
        double t = swing * .8, a = 40 * amount, hit = Math.sin(m.attackTime * Math.PI) * 70; m.turn("legL", wave(t) * a, 0, 0); m.turn("legR", -wave(t) * a, 0, 0); m.turn("body", amount * 6 + wave(age * .06) * 1.5, 0, wave(t) * 4 * amount); m.move("body", 0, Math.abs(wave(t)) * amount, 0);
        m.pair("arm", 0, 0, 0); m.turn("armL", -wave(t) * a * .7 - hit, 0, wave(age * .05) * 2); m.turn("armR", wave(t) * a * .7 - hit * .7, 0, -wave(age * .05) * 2); m.turn("foreL", -hit * .4 - 8 * amount, 0, 0); m.turn("foreR", -hit * .4 - 8 * amount, 0, 0); m.look("head", yaw, pitch * .7f, 45); m.turn("jaw", 6 + wave(age * .09) * 5 + (e.isAggressive() ? 14 : 0), 0, 0);
    }
    private static void dripfang(Shape<Dripfang> m, Dripfang e, float swing, float amount, float age, float yaw, float pitch) {
        // the drawing hangs from a line 49 up; the creature itself is 39 tall
        double open = e.hangs() ? -14 + wave(age * .05) * 1.5 : e.onGround() ? 8 : 34; m.move("body", 0, -10 + (e.hangs() ? 0 : Math.abs(wave(swing * .9)) * 3 * amount), 0); m.turn("body", 0, 0, e.hangs() ? wave(age * .03) * .6 : wave(swing * .9) * 7 * amount); if (e.hangs() || !e.onGround()) m.turn("head", 0, 0, 0); else m.look("head", yaw, 0, 40);
        for (int k = 0; k < 4; k++) m.turn("petal" + k, -open - (e.hangs() ? 0 : wave(swing * .9 + k * Math.PI) * 18 * amount + Math.sin(m.attackTime * Math.PI) * 26), 0, 0);
    }
    private static void brute(Shape<Brute> m, Brute e, float swing, float amount, float age, float yaw, float pitch) {
        double t = swing * .45, a = 30 * amount, hit = Math.sin(m.attackTime * Math.PI) * 95; m.turn("legL", wave(t) * a, 0, 0); m.turn("legR", -wave(t) * a, 0, 0); m.turn("body", amount * 3 + hit * .12, wave(t) * 5 * amount, wave(t) * 3 * amount); m.move("body", 0, wave(age * .05) * .3 + Math.abs(wave(t)) * amount, 0);
        m.turn("armL", -wave(t) * a * .8 - hit, 0, wave(age * .04) * 1.5); m.turn("armR", wave(t) * a * .8 - hit, 0, -wave(age * .04) * 1.5); m.turn("foreL", -hit * .25, 0, 0); m.turn("foreR", -hit * .25, 0, 0); m.look("head", yaw, pitch * .5f, 35);
    }
    private static void maw(Shape<Undermaw> m, Undermaw e, float swing, float amount, float age, float yaw, float pitch) {
        float pt = age - e.tickCount, out = e.out(pt); double t = e.since() + pt, bend = 0, open = -16 + wave(age * .08) * 4; var act = e.act();
        if (act == Undermaw.Act.STRIKE) { bend = t < 18 ? -7 * t / 18 : t < 24 ? -7 + 23 * (t - 18) / 6 : 16 * Math.max(0, 1 - (t - 24) / 10); open = 26; } else if (act == Undermaw.Act.SPIT) { double k = t % 20; open = 12 + 26 * Math.max(0, wave(k / 20 * Math.PI)); bend = k > 14 ? 3 : -2; } else if (act == Undermaw.Act.CALL) { bend = -6 * wave(Math.min(1, t / 40) * Math.PI); open = 34; }
        for (int k = 0; k < 7; k++) m.turn("seg" + k, bend + wave(age * .05 - k * .5) * 1.8, 0, wave(age * .037 - k * .45) * 2.2); m.move("seg0", 0, -68 * (1 - out), 0); m.turn("head", -bend * 2.2 + wave(age * .06) * 3, wave(age * .043) * 6, 0); for (int k = 0; k < 4; k++) m.turn("jaw" + k, -open + wave(age * .11 + k * 1.6) * 3, 0, 0);
    }
    static void init(IEventBus bus) {
        // from outside, the camera stays behind the crystals on the whale's back
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent e) -> { if (e.getCamera().getEntity() != null && e.getCamera().getEntity().getVehicle() instanceof Whale) e.setDistance(Math.max(e.getDistance(), 15)); });
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(Reg.WHALE.get(), c -> new Art<>(c, "whale", 1.8f, MobArt::whale)); e.registerEntityRenderer(Reg.BREATHER.get(), c -> new Art<>(c, "breather", .9f, MobArt::breather)); e.registerEntityRenderer(Reg.MOTH.get(), c -> new Art<>(c, "moth", .3f, MobArt::moth));
            e.registerEntityRenderer(Reg.STALKER.get(), c -> new Art<>(c, "stalker", .5f, MobArt::stalker)); e.registerEntityRenderer(Reg.MITE.get(), c -> new Art<>(c, "mite", .4f, MobArt::mite));
            e.registerEntityRenderer(Reg.DELVER.get(), c -> new Art<>(c, "delver", .5f, MobArt::delver)); e.registerEntityRenderer(Reg.DRIPFANG.get(), c -> new Art<>(c, "dripfang", .5f, MobArt::dripfang)); e.registerEntityRenderer(Reg.BRUTE.get(), c -> new Art<>(c, "brute", 1.1f, MobArt::brute)); e.registerEntityRenderer(Reg.MAW.get(), c -> new Art<>(c, "maw", 0, MobArt::maw));
        });
    }
    private MobArt() { }
}
