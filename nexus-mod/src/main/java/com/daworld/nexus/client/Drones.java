package com.daworld.nexus.client;

import com.daworld.nexus.*;
import com.daworld.nexus.build.Plan;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.*;

/** The drones in the air. They are only drawn, by each player's own game: to the server there are none. */
final class Drones {
    private static final int FAR = 110;
    static final class One {
        final ControllerBE home; final int job, spot; final Vec3 a, b, up, over; final float len; final int all, stay = 16; final ItemStack item; int age; Vec3 was = Vec3.ZERO;
        One(ControllerBE h, int job, int spot, Vec3 a, Vec3 b, ItemStack item) { home = h; this.job = job; this.spot = spot; this.item = item; this.a = a; double d = Math.hypot(b.x - a.x, b.z - a.z); if (d > FAR) b = new Vec3(Mth.lerp(FAR / d, a.x, b.x), Math.max(a.y, b.y) + 18, Mth.lerp(FAR / d, a.z, b.z)); this.b = b; double y = Math.max(a.y, b.y) + 3 + Math.min(d, FAR) * .09; up = new Vec3(Mth.lerp(.12, a.x, b.x), y, Mth.lerp(.12, a.z, b.z)); over = new Vec3(Mth.lerp(.88, a.x, b.x), y, Mth.lerp(.88, a.z, b.z)); len = (float) (a.distanceTo(up) + up.distanceTo(over) + over.distanceTo(b)); all = Math.max(14, (int) (len / (job == 1 ? 1.1f : 1.35f))); }
        /** out, a moment there, and home again */
        Vec3 at(float t) { float s = t < all ? t / all : t < all + stay ? 1 : 1 - (t - all - stay) / all; s = Mth.clamp(s, 0, 1); s = s * s * (3 - 2 * s) * .7f + s * .3f; Vec3 p = a.lerp(up, s), q = up.lerp(over, s), r = over.lerp(b, s), x = p.lerp(q, s), y = q.lerp(r, s); return x.lerp(y, s); }
        boolean over() { return age > all * 2 + stay; }
    }
    static final List<One> ALL = new ArrayList<>(); static int flown; private record Bee(Vec3 at, Vec3 was) { } private static final Map<String, Bee[]> CREWS = new HashMap<>();

    static boolean[] away(ControllerBE b) { boolean[] w = null; for (One o : ALL) if (o.home == b && o.spot >= 0) { if (w == null) w = new boolean[64]; if (o.spot < 64) w[o.spot] = true; } return w; }
    static void fly(Net.Fly f) {
        var l = Minecraft.getInstance().level; if (l == null || ALL.size() > 60 || !(l.getBlockEntity(f.home()) instanceof ControllerBE b) || b.level == 0 || b.raising) return; var t = Towers.of(b.level, b.style); boolean[] w = away(b); int job = Math.clamp(f.job(), 0, 2), k = -1; for (int i = 0, n = l.random.nextInt(Math.max(1, t.spots().size())); i < t.spots().size(); i++) { int j = (i + n) % t.spots().size(); if (t.spots().get(j).job() == job && (w == null || !w[j])) { k = j; break; } }
        float[] q = k >= 0 ? Mesh.turn(t.spots().get(k).x(), t.spots().get(k).z(), b.facing()) : Mesh.turn(t.cx(), t.cz(), b.facing()); BlockPos c = b.centre(); Vec3 a = new Vec3(c.getX() + .5 + q[0], c.getY() + (k >= 0 ? t.spots().get(k).y() : t.cy() + 1.5), c.getZ() + .5 + q[1]); ALL.add(new One(b, job, k, a, f.to().add(0, 1.1, 0), f.item())); flown++;
    }
    static void home(BlockPos p, int job) { ALL.removeIf(o -> o.home.getBlockPos().equals(p) && (job < 0 || o.job == job) && o.age < o.all && turnBack(o)); }
    private static boolean turnBack(One o) { o.age = o.all + o.stay + (o.all - o.age); return false; }
    static void init() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> { var mc = Minecraft.getInstance(); if (mc.level == null) { ALL.clear(); CREWS.clear(); LAST.clear(); if (!Skins.HERE.isEmpty()) Skins.clear(); return; } if (mc.isPaused()) return; ALL.removeIf(o -> { o.age++; return o.over() || o.home.isRemoved(); }); bees(mc); });
        NeoForge.EVENT_BUS.addListener(Drones::draw);
    }
    private record Crew(Look look, long seen) { } private static final Map<String, Crew> LAST = new HashMap<>();
    private static void bees(Minecraft mc) {
        Set<String> live = new HashSet<>(); for (var s : Ghosts.sites) {
            if (s.rests() || s.latest().length == 0) continue; String id = s.id().toString(); live.add(id); Bee[] c = CREWS.computeIfAbsent(id, k -> new Bee[s.crew()]); long time = mc.level.getGameTime();
            for (int i = 0; i < c.length; i++) { Vec3 to = BlockPos.of(s.latest()[i % s.latest().length]).getCenter().add(Math.sin(time * .05 + i * 2.1) * 1.6, 1.9 + .4 * Math.sin(time * .08 + i), Math.cos(time * .05 + i * 2.1) * 1.6); Vec3 at = c[i] == null ? to.add(0, 6, 0) : c[i].at; Vec3 d = to.subtract(at); double n = d.length(); c[i] = new Bee(at.add(n > .5 ? d.scale(Math.min(1, .5 / n)) : d.scale(.3)), at); }
            LAST.put(id, new Crew(s.look(), time));
        }
        // when all is done they look at it for a moment and fly off
        long now = mc.level.getGameTime(); CREWS.entrySet().removeIf(x -> { if (live.contains(x.getKey())) return false; long t = now - LAST.get(x.getKey()).seen(); if (t < 0 || t > 80) { LAST.remove(x.getKey()); return true; } Bee[] c = x.getValue(); for (int i = 0; i < c.length; i++) if (c[i] != null) c[i] = new Bee(t < 25 ? c[i].at.add(0, .03, 0) : c[i].at.add(Math.sin(i * 1.3) * .25, .45, Math.cos(i * 1.3) * .25), c[i].at); return false; });
    }
    static int bees() { return CREWS.values().stream().mapToInt(b -> b.length).sum(); }
    private static void draw(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || ALL.isEmpty() && CREWS.isEmpty()) return; var mc = Minecraft.getInstance(); PoseStack p = e.getPoseStack(); var b = mc.renderBuffers().bufferSource(); Vec3 eye = e.getCamera().getPosition(); float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        for (One o : ALL) { float t = o.age + pt; Vec3 at = o.at(t), next = o.at(t + 1), d = next.subtract(at); boolean back = o.age > o.all; one(mc, p, b, eye, e, at, d, o.home.looks[o.job], o.job, back == (o.job != 2) ? o.item : ItemStack.EMPTY, t); }
        for (var x : CREWS.entrySet()) { Bee[] c = x.getValue(); Crew s = LAST.get(x.getKey()); if (s != null) for (int i = 0; i < c.length; i++) if (c[i] != null) { Vec3 at = c[i].was.lerp(c[i].at, pt); one(mc, p, b, eye, e, at, c[i].at.subtract(c[i].was), s.look(), 2, ItemStack.EMPTY, mc.level.getGameTime() % 7200 + pt + i * 7); if (mc.level.random.nextInt(24) == 0) mc.level.addParticle(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, at.x, at.y - .8, at.z, 0, -.1, 0); } }
        b.endBatch();
    }
    private static void one(Minecraft mc, PoseStack p, MultiBufferSource b, Vec3 eye, RenderLevelStageEvent e, Vec3 at, Vec3 d, Look look, int job, ItemStack item, float t) {
        if (at.distanceToSqr(eye) > 160 * 160 || !e.getFrustum().isVisible(AABB.ofSize(at, 3, 3, 3))) return; int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(at)); light = LightTexture.pack(Math.max(11, LightTexture.block(light)), LightTexture.sky(light)); double flat = Math.hypot(d.x, d.z); float speed = (float) Math.min(1, d.length() / 1.2);
        p.pushPose(); p.translate(at.x - eye.x, at.y - eye.y + Math.sin(t * .13) * .05, at.z - eye.z); if (flat > .005) p.mulPose(Axis.YP.rotation((float) Mth.atan2(d.x, d.z))); p.mulPose(Axis.XP.rotationDegrees((float) Mth.clamp(-d.y * 40, -30, 30) + speed * 6));
        p.pushPose(); p.scale(1.15f, 1.15f, 1.15f); Mesh.drone(p, b.getBuffer(RenderType.cutout()), look, job, light);
        if (!item.isEmpty()) { p.pushPose(); p.translate(0, -.44, 0); p.scale(.62f, .62f, .62f); mc.getItemRenderer().renderStatic(item, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, p, b, mc.level, 0); p.popPose(); } p.popPose();
        if (look.trail() > 0) for (int k = 0; k < 7; k++) { float f = (k + t * .5f % 1) / 7, s = (1 - f) * (.25f + .75f * speed); p.pushPose(); p.translate(Math.sin(t * .7 + k * 2.4) * .07 * k, Math.cos(t * .9 + k * 1.7) * .05 * k, -.55 - f * (.5 + 2.2 * speed)); if (look.trail() == 1) Glow.spot(p, b, Glow.SOFT, .26f * (1 - f * .6f), 0, Look.LIGHT[look.lights()], s); else Glow.spot(p, b, Glow.STAR, .2f + .1f * (k % 3), t * .05f + k, k % 2 == 0 ? Look.LIGHT[look.lights()] : 0xFFFFFF, s * (.6f + .4f * Mth.sin(t * .5f + k * 2))); p.popPose(); }
        if (!look.name().isEmpty() && at.distanceToSqr(eye) < 24 * 24) { p.pushPose(); p.translate(0, .75, 0); p.last().pose().set(name(e, at, eye)); mc.font.drawInBatch(look.name(), -mc.font.width(look.name()) / 2f, 0, 0xFFFFFFFF, false, p.last().pose(), b, net.minecraft.client.gui.Font.DisplayMode.NORMAL, 0x50000000, light); p.popPose(); } p.popPose();
    }
    private static org.joml.Matrix4f name(RenderLevelStageEvent e, Vec3 at, Vec3 eye) { return new org.joml.Matrix4f().translation((float) (at.x - eye.x), (float) (at.y - eye.y + .85), (float) (at.z - eye.z)).rotate(e.getCamera().rotation()).scale(.02f, -.02f, .02f); }
}
