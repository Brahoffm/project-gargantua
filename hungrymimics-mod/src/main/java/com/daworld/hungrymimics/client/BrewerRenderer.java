package com.daworld.hungrymimics.client;

import com.daworld.hungrymimics.BrewerBE;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;

/** The Blaze Brewer: its body is a model; the fire, the rods, the arms and the flasks are drawn by hand. */
final class BrewerRenderer implements BlockEntityRenderer<BrewerBE> {
    @Override public void render(BrewerBE b, float part, PoseStack pose, MultiBufferSource out, int light, int overlay) {
        boolean far = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(Vec3.atCenterOf(b.getBlockPos())) > 36; Pose p = pose(b, b.getLevel().getGameTime() % 100000 + part, part, far);
        pose.pushPose(); pose.translate(.5, 0, .5); pose.mulPose(Axis.YP.rotationDegrees(-b.facing().toYRot())); PotRenderer.draw("brewer", PotRenderer.BREWER, p, far, pose, out, light, overlay, 1); PotRenderer.shapes(p, pose, out, light, overlay, 1); if (!far) PotRenderer.bites(p, b.drop, b.getLevel(), pose, out, light, overlay); pose.popPose();
    }
    @Override public AABB getRenderBoundingBox(BrewerBE b) { return new AABB(b.getBlockPos()).inflate(1); }

    // one moment of the show, as numbers: single ones first, then points in space; a flask has its place and the way its neck points
    private static final int OPEN = 0, FIRE = 1, HEAT = 2, PUFF = 3, SQUASH = 4, STEAM = 5, BOIL = 6, HOLD = 7, POUR = 8, TONGUE = 9, FOAM = 10, FULL = 11, GRAB = 12, OUT = 13, RIGHT = 14, LEFT = 17, FLASK_R = 20, FLASK_L = 26, FLASK_C = 32, NEW = 38, ALL = 44;
    /** a moment made from another one with some things changed */
    private static float[] from(float[] a, float[]... set) { a = a.clone(); for (float[] s : set) System.arraycopy(s, 1, a, (int) s[0], s.length - 1); return a; }
    private static float[] s(int at, float... v) { float[] o = new float[v.length + 1]; o[0] = at; System.arraycopy(v, 0, o, 1, v.length); return o; }
    private static final float[] SLEEP = from(new float[ALL], s(OPEN, .04f, .10f, .08f, 0, 1), s(FULL, 1), s(RIGHT, 1.62f, -.62f, .95f, -1.62f, -.62f, .95f), s(FLASK_R, 1.7f, .9f, 1.35f, 0, 1, 0), s(FLASK_L, -1.7f, .9f, 1.35f, 0, 1, 0), s(FLASK_C, 0, 2, 1.5f, 0, 1, 0), s(NEW, 0, .15f, .9f, 0, 1, 0));
    private static final float[] AWAKE = from(SLEEP, s(OPEN, .40f, .22f, .3f), s(TONGUE, .8f), s(RIGHT, 1.9f, .35f, 1.15f, -1.9f, .35f, 1.15f));
    private static final float[] REST = from(SLEEP, s(OPEN, .13f, .25f, .35f), s(RIGHT, 1.95f, 1.25f, .75f, -1.95f, 1.25f, .75f)), PUSH = from(REST, s(OPEN, .10f, .62f, 1, .5f, .93f, 1, 1));
    private static final float[] TAKE = from(SLEEP, s(OPEN, .5f, .5f, .45f), s(BOIL, .3f, 1, 0, .5f), s(RIGHT, 1.7f, 1, 1.1f, -1.7f, 1, 1.1f));
    private static final float[] TILT = from(TAKE, s(OPEN, .62f, .45f, .4f), s(BOIL, 0, 1, 0, 1), s(FLASK_R, .8f, 1.22f, 1.8f, -.86f, -.5f, -.05f), s(FLASK_L, -.94f, 1.22f, 1.8f, .86f, -.5f, -.05f), s(FLASK_C, -.06f, 1.98f, 2.05f, 0, -.92f, -.4f)), DRINK = from(TILT, s(POUR, 1), s(FULL, .9f)), DRUNK = from(DRINK, s(FULL, .1f)), EMPTY = from(DRUNK, s(POUR, 0), s(FULL, 0));
    private static final float[] CHOMP = from(SLEEP, s(OPEN, .03f, .4f, .5f, .9f, .94f), s(FOAM, 1, 0), s(RIGHT, 1.75f, .85f, 1.1f, -1.75f, .85f, 1.1f)), CHEEKS = from(CHOMP, s(PUFF, 2.2f, 1.05f), s(FOAM, 0));
    private static final float[] SPIT = from(CHOMP, s(OPEN, .62f, .55f, .6f, 0, .97f), s(FOAM, 0), s(OUT, 1), s(RIGHT, 1.55f, .65f, 1.75f), s(NEW, 0, .18f, 1, 0, .3f, 1)), FLY = from(SPIT, s(OPEN, .5f), s(NEW, .75f, 1.35f, 2.1f, .6f, .3f, -.6f)), CATCH = from(SPIT, s(OPEN, .34f, .35f, .3f), s(TONGUE, .5f), s(GRAB, 1), s(NEW, 1.45f, .8f, 1.95f, .05f, 1, .05f));
    private static final int G = BrewerBE.GRUNT, R = BrewerBE.REACH, P = BrewerBE.POUR, C = BrewerBE.CHOMP, K = BrewerBE.CHEEKS, S = BrewerBE.SPIT;
    private static final int[] WHEN = {0, G, R, R + 16, P, P + 6, C - 10, C - 5, C, K, S, S + 1, S + 8, S + 16, BrewerBE.TOTAL}; private static final float[][] WHAT = {AWAKE, REST, REST, TAKE, TILT, DRINK, DRUNK, EMPTY, CHOMP, CHOMP, CHEEKS, SPIT, FLY, CATCH, CATCH};
    private static float soft(float x) { x = Mth.clamp(x, 0, 1); return x * x * (3 - 2 * x); }
    private static float[] between(float[] a, float[] b, float u) { float[] o = new float[ALL]; for (int i = 0; i < ALL; i++) o[i] = Mth.lerp(u, a[i], b[i]); return o; }
    private static float[] at(float t, float time) {
        if (t >= G && t < R) { float u = (t - G) % 26 / 26, g = soft(u / .3f) * soft((1 - u) / .3f); float[] k = between(REST, PUSH, g); k[SQUASH] += .012f * g * Mth.sin(time * 3); return k; }
        int i = 0; while (i < WHEN.length - 2 && t > WHEN[i + 1]) i++; float u = (t - WHEN[i]) / (WHEN[i + 1] - WHEN[i]); float[] k = between(WHAT[i], WHAT[i + 1], WHAT[i + 1] == FLY || WHAT[i + 1] == CATCH ? Mth.clamp(u, 0, 1) : soft(u)); k[OUT] = t >= S ? 1 : 0; if (t > C + 4 && t < K) { float c = Math.abs(Mth.sin((t - C) * .3f)); k[OPEN] = .03f + .16f * c; k[SQUASH] = 1 - .09f * (1 - c); } return k;
    }

    static Pose still() { return build(from(AWAKE, s(FIRE, .3f)), 0, new int[3], new int[3], 0, true, false); }
    static Pose pose(BrewerBE b, float time, float part, boolean far) {
        float w = soft(Mth.lerp(part, b.awakeBefore, b.awake)), t = b.at(part), phase = (b.getBlockPos().asLong() * 31 & 63) / 10f, breath = Mth.sin(time * .105f + phase), fire = Mth.lerp(part, b.fireBefore, b.fire); float[] k;
        if (t >= 0) k = at(t, time); else { k = between(SLEEP, AWAKE, w); k[OPEN] += .04f * breath * w; k[SQUASH] += .015f * breath; if (b.act == BrewerBE.DONE) k = between(CATCH, k, soft((b.actAge + part - 14) / 14)); k[OUT] = b.act == BrewerBE.DONE && b.actAge < 18 ? 1 : 0; if (k[OUT] == 1) k[GRAB] = 1; }
        float roll = t >= G && t < R ? .022f * k[STEAM] * Mth.sin(time * 2.3f) : t > C && t < K ? .05f * Mth.sin((t - C) * .3f) : 0, hop = 0; if (b.act == BrewerBE.PUSH) { float g = 1 - (b.actAge + part) / 13; k[STEAM] = Math.max(k[STEAM], g); k[HEAT] = Math.max(k[HEAT], g); k[FIRE] += .25f * g; k[SQUASH] -= .06f * g; }
        if (b.act == BrewerBE.PET) { float u = (b.actAge + part) / 31, h = Math.abs(Mth.sin(u * 9.42f)); hop = .14f * h; k[OPEN] = .45f + .15f * h; roll = .06f * Mth.sin(u * 9.42f); k[RIGHT + 1] += .5f * h; k[LEFT + 1] += .5f * h; }
        k[FIRE] += .75f * fire; k[HEAT] = Math.min(1, k[HEAT] + .5f * fire); Pose p = build(k, time, b.flask, b.filled, b.mix, far, true); p.roll = roll; p.lift = hop; p.sway = .09f * breath;
        if (!far && b.dropAge < 10 && t < 0) { float u = (b.dropAge + part) / 10; float[] o = flask(k, b.dropSlot, time); p.bites.add(new float[]{o[0], o[1] + .45f + 1.1f * (1 - u * u), o[2], .75f * (u > .8f ? (1 - u) * 5 : 1), time * .2f}); } return p;
    }

    private static float[] v(float x, float y, float z) { return new float[]{x, y, z}; }
    private static float[] unit(float x, float y, float z) { float l = Math.max(1e-5f, Mth.sqrt(x * x + y * y + z * z)); return v(x / l, y / l, z / l); }
    private static void ball(Pose p, float[] a, float r, int col, boolean glow) { if (r > .012f) p.shapes.add(new Pose.Shape(a[0], a[1], a[2], r, a[0], a[1], a[2], r, col, glow)); }
    private static void tube(Pose p, float[] a, float[] b, float r, float q, int col, boolean glow) { p.shapes.add(new Pose.Shape(a[0], a[1], a[2], r, b[0], b[1], b[2], Math.max(q, .004f), col, glow)); }
    /** a square blaze rod */
    private static void rod(Pose p, float[] a, float[] b, float r, int col) { p.shapes.add(new Pose.Shape(a[0], a[1], a[2], r, b[0], b[1], b[2], r, col, true, true)); }
    private static float[] on(float[] a, float[] d, float l) { return v(a[0] + d[0] * l, a[1] + d[1] * l, a[2] + d[2] * l); }
    /** the bowl with the fire sits on the lid and leans back with it */
    private static float[] bowl(float[] k) { float c = Mth.cos(k[OPEN]), n = Mth.sin(k[OPEN]), y = 1.28f - .05f, z = 1.14f; return v(0, (.05f + y * c + z * n + 1.25f) * k[SQUASH] - 1.25f, -1.14f + z * c - y * n); }
    /** place and neck of one of the three floating flasks */
    private static float[] flask(float[] k, int i, float time) {
        float s = time / 20, a = i == 0 ? 1.05f : i == 1 ? -1.05f : Mth.PI, r = 1.12f + .32f * k[FIRE], h = soft(k[HOLD]), jit = .03f * k[BOIL] * Mth.sin(time * 2 + i * 2); a += .1f * Mth.sin(s * .8f + i); float[] o = bowl(k); int at = i == 0 ? FLASK_R : i == 1 ? FLASK_L : FLASK_C;
        float x = o[0] + r * Mth.sin(a), y = o[1] + .5f + .3f * k[FIRE] + .1f * Mth.sin(s * 2.2f + i * 2) + (i == 2 ? .35f : 0), z = o[2] + r * Mth.cos(a) * (i < 2 ? .75f : .6f); float[] u = unit(Mth.lerp(h, .12f * Mth.sin(s * 1.7f + i), k[at + 3]), Mth.lerp(h, 1, k[at + 4]), Mth.lerp(h, .12f * Mth.cos(s * 1.3f + i), k[at + 5]));
        return new float[]{Mth.lerp(h, x, k[at]) + jit, Mth.lerp(h, y, k[at + 1]), Mth.lerp(h, z, k[at + 2]) + jit, u[0], u[1], u[2]};
    }
    private static void bottle(Pose p, float[] o, int color, float full) {
        float[] c = v(o[0], o[1], o[2]), u = v(o[3], o[4], o[5]); if (full > .03f) { float r = .235f * (float) Math.cbrt(Math.min(1, full)); ball(p, v(c[0], c[1] - (.25f - r) * .8f, c[2]), r, color, true); }
        p.glass.add(new Pose.Shape(c[0], c[1], c[2], .29f, c[0], c[1], c[2], .29f, 0x2CD8ECF6, false)); float[] a = on(c, u, .3f), b = on(c, u, .5f); p.glass.add(new Pose.Shape(a[0], a[1], a[2], .1f, b[0], b[1], b[2], .09f, 0x4CD8ECF6, false)); tube(p, on(c, u, .5f), on(c, u, .53f), .115f, .115f, 0x4C5560, false);
    }
    private static final int ROD = 0xFFBE4C, STONE = 0x6E6270, HOT = 0xFF7A1E, CLAW = 0xE8DCC8;
    /** arms, claws, rods, fire, flasks and foam around the model */
    private static Pose build(float[] k, float time, int[] flask, int[] filled, int mix, boolean far, boolean bottles) {
        Pose p = new Pose(); float s = time / 20; p.open = k[OPEN]; p.puff = k[PUFF]; p.squash = k[SQUASH]; p.tongue = k[TONGUE]; p.heat = .16f + .84f * k[HEAT]; p.brew = 0xFF000000 | (mix >> 16 & 255) * 7 / 9 << 16 | (mix >> 8 & 255) * 7 / 9 << 8 | (mix & 255) * 7 / 9; float[] base = bowl(k); float f = k[FIRE];
        for (int i = 0; i < 6; i++) { float a = 1.047f * i + s * 1.1f, r = .6f + .16f * f, y = base[1] + .3f + .16f * f + .13f * Mth.sin(a * 2 + s * 2 + i); float[] c = v(base[0] + r * Mth.sin(a), y, base[2] + r * Mth.cos(a)); rod(p, on(c, v(0, 1, 0), -.27f), on(c, v(0, 1, 0), .27f), .1f, ROD); }
        float high = .34f + 1.35f * f, wide = .21f + .2f * f;
        for (int i = 0; i < 7; i++) { boolean mid = i == 6; float a = i * 1.0472f + .4f, c = mid ? 0 : 1, hh = high * (mid ? 1 : .5f + .34f * ((i * 37 % 10) / 10f)) * (.78f + .22f * Mth.sin(s * (7 + i) + i * 2.3f)), nx = Mth.sin(a) * c, nz = Mth.cos(a) * c, wx = Mth.sin(s * 6 + i * 1.7f) * .07f * (.5f + f), wz = Mth.cos(s * 5 + i * 2.1f) * .07f * (.5f + f);
            float[] low = v(base[0] + nx * wide * .55f, base[1] + .04f, base[2] + nz * wide * .55f), m = v(base[0] + nx * wide * 1.1f + wx * .6f, base[1] + hh * .42f, base[2] + nz * wide * 1.1f + wz * .6f), tip = v(base[0] + nx * wide + wx * 2.4f, base[1] + hh, base[2] + nz * wide + wz * 2.4f); tube(p, low, m, wide * (mid ? .8f : .5f), wide * (mid ? .55f : .34f), mid ? 0xFFE27A : 0xFFB030, true); tube(p, m, tip, wide * (mid ? .56f : .345f), .01f, mid ? 0xFFB838 : 0xFF7A14, true); }
        if (f > .35f) for (int i = 0; i < 6; i++) { float u = (s * .9f + i * .173f) % 1, a = i * 2.4f + u; ball(p, v(base[0] + wide * 1.3f * Mth.sin(a), base[1] + high * (.5f + .8f * u), base[2] + wide * 1.3f * Mth.cos(a)), .05f * (1 - u), 0xFFC850, true); }
        float[][] all = {flask(k, 0, time), flask(k, 1, time), flask(k, 2, time), {k[NEW], k[NEW + 1], k[NEW + 2], 0, 0, 0}}; float[] nu = unit(k[NEW + 3], k[NEW + 4], k[NEW + 5]); System.arraycopy(nu, 0, all[3], 3, 3);
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? 1 : -1, at = i == 0 ? RIGHT : LEFT; float[] sh = v(side * 1.3f * (1 + .1f * k[PUFF]), -.18f, .3f), hand = v(k[at], k[at + 1], k[at + 2]); int hold = i == 0 && k[GRAB] > .01f ? 3 : k[HOLD] > .6f ? i : -1; float grip = hold == 3 ? k[GRAB] : hold < 0 ? 0 : (k[HOLD] - .6f) / .4f;
            if (hold >= 0) { float[] o = all[hold], neck = on(o, v(o[3], o[4], o[5]), .28f), d = v(sh[0] - neck[0], sh[1] - neck[1], sh[2] - neck[2]); float dot = d[0] * o[3] + d[1] * o[4] + d[2] * o[5]; d = unit(d[0] - o[3] * dot, d[1] - o[4] * dot, d[2] - o[5] * dot); float[] to = on(neck, d, .3f); for (int j = 0; j < 3; j++) hand[j] = Mth.lerp(grip, hand[j], to[j]); }
            arm(p, sh, hand, hand[1] < 1.2f ? v(side, -.45f, -.5f) : v(side, -.2f, .1f), grip > .97f ? on(all[hold], v(all[hold][3], all[hold][4], all[hold][5]), .28f) : null, k[HEAT]);
        }
        if (far || !bottles) return p;
        for (int i = 0; i < 3; i++) { float full = k[FULL] * filled[i] * .47f; bottle(p, all[i], flask[i], full); if (k[BOIL] > .05f && filled[i] > 0) for (int j = 0; j < 3; j++) { float u = (s * 1.6f + j / 3f + i * .2f) % 1; ball(p, v(all[i][0] + .05f * Mth.sin(j * 4 + s * 5), all[i][1] + .5f + .5f * u, all[i][2]), .055f * (1 - u) * k[BOIL], flask[i], true); }
            if (k[POUR] > .05f && filled[i] > 0) { float[] a = on(all[i], v(all[i][3], all[i][4], all[i][5]), .52f), e = v(i == 0 ? .12f : i == 1 ? -.24f : -.06f, .1f, i == 2 ? 1.5f : 1.35f); float u = Math.min(1, k[POUR] * 1.3f); for (int j = 0; j < 3; j++) e[j] = Mth.lerp(u, a[j], e[j]); float[] m = v((a[0] + e[0] * 2) / 3, (a[1] * 2 + e[1]) / 3, (a[2] + e[2]) / 2); tube(p, a, m, .06f, .055f, flask[i], true); tube(p, m, e, .055f, .05f, flask[i], true); } }
        if (k[OUT] > .5f) bottle(p, all[3], mix, .92f);
        if (k[FOAM] > .05f) for (int j = 0; j < 22; j++) { float a = -1.75f + 3.5f * j / 21, u = (s * 1.1f + j * .618f) % 1, o = 1.36f + .1f * u, r = (.07f + .12f * (j * 7 % 10) / 10f) * k[FOAM] * (1 - .45f * u); ball(p, v(o * Mth.clamp(1.45f * Mth.sin(a), -1, 1), .02f + .42f * u * u, o * Mth.clamp(1.45f * Mth.cos(a), -1, 1)), Math.min(r, .185f), mix, false); }
        if (k[STEAM] > .05f) for (int j = 0; j < 14; j++) { int side = j % 2 == 0 ? -1 : 1; float u = (s * 1.5f + j / 14f) % 1; ball(p, v(side * (1.42f + .85f * u), .1f + .5f * u * u + .06f * Mth.sin(j * 3), .75f + .25f * Mth.sin(j * 2)), Math.min(.185f, (.1f + .13f * u) * k[STEAM] * (1 - u * u * u * u)), 0xDED6DC, false); }
        return p;
    }
    /** two rods with stone joints; around: what the claws close on, or null */
    private static void arm(Pose p, float[] sh, float[] w, float[] bend, float[] around, float heat) {
        float l = 1.12f; float[] d = v(w[0] - sh[0], w[1] - sh[1], w[2] - sh[2]); float far = Mth.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]); if (far > 2 * l * .98f) { w = on(sh, unit(d[0], d[1], d[2]), 2 * l * .98f); d = v(w[0] - sh[0], w[1] - sh[1], w[2] - sh[2]); far = 2 * l * .98f; }
        float h = Mth.sqrt(Math.max(.01f, l * l - far * far / 4)), dot = (bend[0] * d[0] + bend[1] * d[1] + bend[2] * d[2]) / (far * far); float[] b = unit(bend[0] - d[0] * dot, bend[1] - d[1] * dot, bend[2] - d[2] * dot), elbow = on(v((sh[0] + w[0]) / 2, (sh[1] + w[1]) / 2, (sh[2] + w[2]) / 2), b, h); int joint = heat > .7f ? 0x86665E : STONE;
        rod(p, sh, elbow, .15f, ROD); rod(p, elbow, w, .15f, ROD); ball(p, sh, .18f, joint, false); ball(p, elbow, .175f, joint, false); ball(p, w, .185f, joint, false);
        float[] dir = around == null ? unit(w[0] - elbow[0], w[1] - elbow[1], w[2] - elbow[2]) : unit(around[0] - w[0], around[1] - w[1], around[2] - w[2]), u = Math.abs(dir[2]) < .9f ? unit(dir[1], -dir[0], 0) : v(1, 0, 0), c = v(dir[1] * u[2] - dir[2] * u[1], dir[2] * u[0] - dir[0] * u[2], dir[0] * u[1] - dir[1] * u[0]);
        for (int i = 0; i < 4; i++) { float a = 1.571f * i + .5f; float[] n = v(u[0] * Mth.cos(a) + c[0] * Mth.sin(a), u[1] * Mth.cos(a) + c[1] * Mth.sin(a), u[2] * Mth.cos(a) + c[2] * Mth.sin(a)), e = on(on(w, n, .13f), dir, .12f), g = on(on(w, n, .17f), dir, .28f); tube(p, e, g, .075f, .06f, joint, false); tube(p, g, on(on(w, n, .06f), dir, .42f), .055f, .01f, CLAW, false); }
    }
}
