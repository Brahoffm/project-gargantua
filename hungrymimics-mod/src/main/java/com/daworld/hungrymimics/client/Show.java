package com.daworld.hungrymimics.client;

import com.daworld.hungrymimics.Kitchen;
import com.daworld.hungrymimics.PotBE;
import net.minecraft.util.Mth;

/** The little plays of the pot: twenty ways to eat, one kind of joy for each pot, and disgust. t runs from 0 to 1. */
final class Show {
    private static final float PI = Mth.PI; private static final float[] MOUTH = {0, .75f, .45f}, HINGE = {0, .5f, -1.08f};
    private final Pose p; private final float t; private final float[] hand; private int c = 0xffffff;
    Show(Pose p, float t, float[] hand) { this.p = p; this.t = t; this.hand = hand; }

    void play(PotBE b) {
        p.tongue = 0; p.sway = 0; p.squash = 1; p.lift = 0; p.roll = 0;
        switch (b.act) {
            case EAT -> { var i = Kitchen.ingredient(b.bite); c = i.map(Kitchen.Ingredient::color).orElse(0xc08040); eat(i.map(Kitchen.Ingredient::style).orElse("meat")); if (t < .06f) p.tongue = Math.max(p.tongue, 1 - t / .06f); }
            case HAPPY -> { float h = Math.abs(sin(3 * PI * t)); p.open = Pose.IDLE + .16f * h; p.tongue = 1; p.sway = .3f * sin(3 * PI * t); p.lift = .14f * h; p.roll = .06f * sin(3 * PI * t); hearts(t * 2, 7, 1.35f, 1.35f, 1.1f * in(.1f)); }
            case LOVE -> love(b.kind());
            case HATE -> hate();
            case SPIT -> { float g = in(.15f); p.open = Pose.IDLE + .45f * g; p.tongue = 1; p.reach = .7f * g; p.squash = 1 - .1f * g * Math.abs(sin(t * 18)); }
            default -> { }
        }
    }

    // small helpers
    private static float sin(float a) { return Mth.sin(a); }
    private static float cos(float a) { return Mth.cos(a); }
    private static float soft(float x) { x = Mth.clamp(x, 0, 1); return x * x * (3 - 2 * x); }
    /** a value that goes softly through points given as time, value, time, value */
    private float k(float... v) { if (t <= v[0]) return v[1]; for (int i = 2; i < v.length; i += 2) if (t <= v[i]) return v[i - 1] + (v[i + 1] - v[i - 1]) * soft((t - v[i - 2]) / (v[i] - v[i - 2])); return v[v.length - 1]; }
    private float in(float edge) { return soft(t / edge) * soft((1 - t) / edge); }
    private static float rnd(int i, int j) { double x = Math.sin(i * 127.1 + j * 311.7) * 43758.5453; return (float) (x - Math.floor(x)); }
    private static int mix(int a, int b, float u) { int r = 0; for (int s = 0; s <= 16; s += 8) r |= (int) Mth.lerp(u, a >> s & 255, b >> s & 255) << s; return r; }
    private static float[] mix(float[] a, float[] b, float u) { return new float[]{Mth.lerp(u, a[0], b[0]), Mth.lerp(u, a[1], b[1]), Mth.lerp(u, a[2], b[2])}; }
    private static float[] v(float x, float y, float z) { return new float[]{x, y, z}; }
    private void ball(float x, float y, float z, float r, int col, boolean glow) { if (r > .015f) p.shapes.add(new Pose.Shape(x, y, z, r, x, y, z, r, col, glow)); }
    private void tube(float ax, float ay, float az, float bx, float by, float bz, float r, float q, int col, boolean glow) { if (Math.max(r, q) > .012f) p.shapes.add(new Pose.Shape(ax, ay, az, Math.max(r, .004f), bx, by, bz, Math.max(q, .004f), col, glow)); }
    private void tint(int col, float u) { p.tint = 0xFF000000 | mix(0xffffff, col, u); }
    private void food(float[] at, float size, float turn) { if (size > .04f) p.bites.add(new float[]{at[0], at[1], at[2], size, turn}); }
    /** the food flies in from the hand */
    private float[] fly(float a, float b, float[] to, float high) { float u = Mth.clamp((t - a) / (b - a), 0, 1); float[] q = mix(hand, to, u); q[1] += high * 4 * u * (1 - u); return q; }
    private void toss(float until, float size, float turn) { if (t < until) food(fly(-.04f, until, MOUTH, .5f), size * (t > until - .05f ? (until - t) / .05f : 1), turn * t); }
    private void burst(float t0, int n, float speed, float r, float fall, float up, float x, float y, float z, float life, int seed, boolean glow, int... cs) {
        float u = t - t0; if (u < 0 || u > life) return;
        for (int i = 0; i < n; i++) { float a = 2 * PI * (i + rnd(i, seed) * .5f) / n; float qy = y + up * (.6f + rnd(i, 3)) * u * 2 - fall * u * u * 4; ball(x + sin(a) * speed * u * 2, Math.max(qy, -1.15f), z + (Math.abs(cos(a)) * speed * .7f + .3f) * u * 2, 1.35f * r * (float) Math.pow(1 - u / life, .6) * (.7f + .6f * rnd(i, 5)), cs[i % cs.length], glow); }
    }
    private void crumbs(float t0, int n, int seed, int... cs) { burst(t0, n, 1.6f, .1f, 2.2f, 1.1f, 0, .8f, 1.1f, .4f, seed, false, cs); }
    private void hearts(float h, int n, float y, float wide, float s) {
        for (int i = 0; i < n; i++) {
            float u = (h + i / (float) n) % 1; if (u >= .92f) continue; float x = sin(i * 2.4f) * wide * (.5f + u * .5f), z = .35f * cos(i * 2.4f) + .3f, q = s * .9f * (float) Math.pow(Math.max(0, sin(PI * Math.min(1, u * 1.15f + .08f))), .6), hy = y + u;
            if (q > .08f) for (int e = -1; e <= 1; e += 2) tube(x + e * .09f * q, hy + .06f * q, z, x, hy - .13f * q, z, .1f * q, .02f * q, 0xff286e, true);
        }
    }
    private void flames(float t0, float t1, int n, float len, float x, float y, float z, float dx, float dy, float dz) {
        if (t <= t0 || t >= t1) return; float g = soft((t - t0) / .06f) * soft((t1 - t) / .08f);
        for (int i = 0; i < n; i++) { float u = (i / (float) n + t * 5) % 1; ball(x + dx * len * g * u + sin(i * 2.4f + t * 30) * .3f * u, y + dy * len * g * u + cos(i * 3.1f + t * 25) * .2f * u, z + dz * len * g * u, (.1f + .34f * u) * (float) Math.pow(1 - u, .4) * g, new int[]{0xffe65a, 0xff8c0a, 0xff3c00}[Math.min(2, (int) (u * 3))], true); }
    }
    private void smoke(float t0, int n, int col, float x, float y, float z, float r, float rise, float wide, float life, boolean glow) { for (int i = 0; i < n; i++) { float u = (t - t0 - i * .035f) / life; if (u > 0 && u < 1) ball(x + sin(i * 2.4f) * wide * (.3f + u), y + rise * u, z + .2f * cos(i * 2.4f) + .3f * u, r * (.4f + u) * Mth.sqrt(1 - u), col, glow); } }
    /** strings between the jaws, at the edge of the mouth; o is how far it is open */
    private void strings(int n, float gap, float radius, float rim, float o, float low, float mid, int col) {
        for (int i = 0; i < n; i++) { float x = (i - (n - 1) / 2f) * gap, z = Mth.sqrt(radius * radius - x * x), qy = rim - HINGE[1], qz = z - HINGE[2], uy = HINGE[1] + qy * cos(o) + qz * sin(o), uz = HINGE[2] + qz * cos(o) - qy * sin(o), my = (rim + uy) / 2 - .06f, mz = (z + uz) / 2 + .05f; tube(x, rim, z, x, my, mz, low, mid, col, false); tube(x, my, mz, x, uy, uz, mid, low, col, false); }
    }
    private void drips(float t0, float t1, int col, float... xl) { if (t < t0 || t > .9f) return; for (int i = 0; i < xl.length; i += 2) { float l = xl[i + 1] * k(t0, 0, t1, 1) * k(.8f, 1, .9f, 0); tube(xl[i], .45f, 1.2f, xl[i], .45f - l, 1.37f, .05f, .085f * Math.min(1, l * 5), col, false); } }
    /** chewing n times between a and b; -1 outside */
    private float chew(float a, float b, int n, float high) { return t < a || t > b ? -1 : .05f + (high - .05f) * Math.abs(sin(PI * n * (t - a) / (b - a))); }
    /** ends every meal: back to waiting with the tongue out */
    private void end(float open) { float e = k(.86f, 0, 1, 1); p.open = Math.max(0, open + (Pose.IDLE - open) * e); p.tongue = Math.max(p.tongue, e); }
    private void end(float open, float chewing) { end(chewing < 0 ? open : chewing); }

    private void eat(String how) {
        final float idle = Pose.IDLE; int light = mix(c, 0xffffff, .45f), dark = mix(c, 0x201010, .35f);
        switch (how) {
            case "pasta" -> { // slurps the strands
                float s = k(.12f, 0, .72f, 1); if (t < .14f) food(fly(-.05f, .14f, v(.1f, .7f, 1.75f), .5f), 1.6f, 0);
                else for (int j = 0; j < 5; j++) { float x = (j - 2) * .17f + .12f, l = 2.9f * (1 - s) - .12f * j; if (l < .1f) continue; float[] was = null; for (int i = 0; i < 6; i++) { float u = i / 5f, y = .62f - Math.max(0, u - .25f) * l * .72f; float[] q = v(x * (1 + .5f * u) + .13f * sin(u * 5 + t * 26 + j) * u, Math.max(y, -1.12f), 1 + Math.min(u, .3f) * 1.5f + .05f * cos(t * 20 + j) + .4f * Math.max(0, -1 - y)); if (was != null) tube(was[0], was[1], was[2], q[0], q[1], q[2], .068f, .068f, c, false); was = q; } }
                boolean on = t > .15f && t < .72f; p.puff = k(.15f, 0, .7f, 1.3f, .86f, 0); p.roll = on ? .04f * sin(t * 50) : 0; p.squash = on ? 1 + .03f * sin(t * 50) : 1; end(k(0, idle, .12f, .8f, .2f, .2f, .7f, .16f, .76f, .02f, .84f, .02f));
            }
            case "rice" -> { // breathes them in
                for (int i = 0; i < 26; i++) { float u = (t - .05f - rnd(i, 0) * .4f) / .28f; if (u >= 1) continue; u = Math.max(0, u); float a = i * 2.4f + u * 7, r = .55f * (1 - u) * (.3f + rnd(i, 2)); float[] q = mix(v(hand[0] * .8f, -.2f, 2.3f), MOUTH, soft(u)); ball(q[0] + cos(a) * r, q[1] + sin(a) * r * .7f, q[2], .115f * (1 - .3f * u), i % 3 == 0 ? light : c, false); }
                if (t < .3f) food(v(hand[0] * .8f, -.1f, 2.3f), 1.2f * k(0, 1, .3f, .1f), 0);
                p.puff = t > .05f ? k(.1f, -.8f, .6f, -.8f, .72f, 1.6f, .88f, 0) : 0; p.squash = k(.05f, 1, .15f, 1.1f, .62f, 1.08f, .72f, .9f, .86f, 1); p.mz = t > .1f && t < .62f ? .08f * sin(t * 70) : 0; end(k(0, idle, .08f, 1, .62f, 1, .7f, .03f, .8f, .03f));
            }
            case "meat" -> { // throws it up and snaps it
                if (t < .18f) food(fly(-.04f, .18f, v(-.02f, .55f, 1.75f), .3f), 1.7f, t * 20); else if (t < .56f) { float u = (t - .18f) / .38f; food(v(0, .6f + .95f * u + 3.7f * u * (1 - u) * .6f, 1.7f - 1.15f * u), 1.7f, u * 14); }
                if (t < .3f) p.tongue = .62f; crumbs(.57f, 9, 0, c, dark); p.lift = k(.44f, 0, .56f, .5f, .68f, 0); p.squash = k(.36f, 1, .43f, .86f, .52f, 1.1f, .66f, 1, .7f, .84f, .76f, 1); p.puff = k(.56f, 0, .6f, 1, .86f, 0); end(k(0, idle, .14f, .75f, .3f, .62f, .5f, 1.1f, .57f, 0, .66f, 0), chew(.66f, .86f, 3, .3f));
            }
            case "chick" -> { // shakes it like a dog and spits out the bone
                float sh = .5f * sin(t * 62) * k(.2f, 0, .26f, 1, .52f, 1, .58f, 0); if (t < .2f) food(fly(-.04f, .2f, v(.25f, .62f, 1.45f), .5f), 2, 0); else if (t < .58f) food(v(.25f * cos(sh) + 1.45f * sin(sh), .62f, 1.45f * cos(sh) - .25f * sin(sh)), 2, -.3f);
                else if (t > .7f) { float u = (t - .7f) / .24f, a = u * 18, x = 1.5f * u, y = Math.max(-1.1f, .8f + 1.5f * u - 3 * u * u), z = 1.1f + 1.3f * u, bx = .2f * cos(a), by = .2f * sin(a); if (u < 1.1f) { tube(x - bx, y - by, z, x + bx, y + by, z, .06f, .06f, 0xfffaeb, false); ball(x + bx * 1.2f, y + by * 1.2f, z + .05f, .1f, 0xfffaeb, false); ball(x - bx * 1.2f, y - by * 1.2f, z + .05f, .1f, 0xfffaeb, false); } }
                crumbs(.26f, 7, 2, c); crumbs(.4f, 7, 4, light); p.yaw = sh; p.puff = k(.6f, 0, .67f, 1.4f, .73f, 0); end(k(0, idle, .14f, .9f, .21f, .3f, .56f, .3f, .68f, .1f, .72f, .7f, .8f, .4f), chew(.56f, .68f, 2, .3f));
            }
            case "egg" -> { // cracks it on a fang
                if (t < .3f) { float[] q = fly(-.04f, .26f, v(.32f, 1.18f, 1.32f), .4f); if (t > .2f) q[1] += .12f * sin(t * 60); food(q, 1.7f, t * 3); }
                else if (t < .75f) { float u = (t - .3f) / .45f, y = 1.15f - .85f * soft(u * 1.3f); for (int s = -1; s <= 1; s += 2) tube(.32f + s * (.18f + u * .9f), 1.2f + .6f * u - 2.6f * u * u, 1.35f + .5f * u, .32f + s * (.24f + u * .9f), 1.26f + .6f * u - 2.6f * u * u, 1.35f + .5f * u, .2f, .1f, 0xfffaec, false); ball(.32f, y, 1.25f - .3f * u, .17f, c, false); tube(.32f, 1.15f, 1.28f, .32f, y, 1.25f - .3f * u, .05f * (1 - u), .09f * (1 - u) + .01f, 0xffeba0, false); }
                p.tongue = t < .7f ? .4f : 0; p.squash = k(.24f, 1, .29f, .9f, .36f, 1.04f, .45f, 1); p.puff = k(.66f, 0, .72f, .8f, .86f, 0); end(k(0, idle, .2f, .75f, .6f, .8f, .7f, .05f, .8f, .05f));
            }
            case "tomato" -> { // squish
                toss(.3f, 1.8f, 5); burst(.32f, 16, 2.3f, .13f, 2.2f, 1.1f, 0, .8f, 1.1f, .5f, 1, false, c); burst(.5f, 10, 1.5f, .1f, 2.2f, 1.1f, 0, .8f, 1.1f, .4f, 3, false, light); drips(.34f, .6f, c, -.5f, .5f, .15f, .75f, .55f, .4f);
                p.puff = k(.28f, 0, .34f, 1.7f, .5f, .8f, .54f, 1.4f, .8f, 0); p.squash = k(.28f, 1, .34f, .85f, .44f, 1.03f, .52f, .93f, .62f, 1); end(k(0, idle, .2f, .95f, .28f, .6f, .33f, .04f, .46f, .12f, .52f, .03f, .62f, .14f, .68f, .03f, .82f, .03f));
            }
            case "onion" -> { // cries
                toss(.24f, 1.7f, 4); boolean w = t > .35f && t < .9f; if (w) for (int i = 0; i < 12; i++) { float u = (t * 2.6f + i * .31f) % 1; int s = i % 2 * 2 - 1; ball(s * (.72f + .9f * u), 1.15f + .75f * u - 2.6f * u * u, .95f + .35f * u, .13f * (1 - .4f * u), 0x3cb4ff, true); }
                if (w) { p.roll = .09f * sin(t * 42); p.squash = .95f + .02f * sin(t * 60); } end(k(0, idle, .2f, .95f, .26f, .04f, .5f, .05f, .58f, .5f, .84f, .42f), chew(.26f, .5f, 3, .3f));
            }
            case "pepper" -> { // three loud crunches
                int b = (t > .3f ? 1 : 0) + (t > .48f ? 1 : 0) + (t > .66f ? 1 : 0); if (b < 3 && t < .76f) food(fly(-.04f, .2f, v(.05f, .72f, 1.45f), .5f), 2.1f - .55f * b, .3f * b); crumbs(.31f, 8, 0, c, light); crumbs(.49f, 8, 2, c); crumbs(.67f, 10, 5, c, light);
                p.mz = k(.27f, 0, .31f, .22f, .36f, 0, .45f, 0, .49f, .22f, .54f, 0, .63f, 0, .67f, .22f, .72f, 0); p.squash = k(.29f, 1, .31f, .92f, .36f, 1, .47f, 1, .49f, .92f, .54f, 1, .65f, 1, .67f, .9f, .74f, 1); end(k(0, idle, .2f, .85f, .29f, .8f, .31f, .08f, .4f, .75f, .47f, .7f, .49f, .06f, .58f, .7f, .65f, .7f, .67f, .02f, .8f, .02f));
            }
            case "garlic" -> { // stinky breath
                toss(.22f, 1.7f, 6); for (int i = 0; i < 12; i++) { float u = (t - .53f - i * .014f) / .36f; if (u > 0 && u < 1) ball(.2f + 1.3f * u + .5f * sin(i * 2.4f) * u, .85f + .5f * u + .4f * cos(i * 1.7f) * u, 1 + .95f * u, (.1f + .3f * u) * (float) Math.pow(1 - u, .45), 0x96dc3c, false); }
                p.puff = k(.42f, 0, .52f, 1.6f, .6f, -.3f, .8f, 0); p.squash = k(.42f, 1, .52f, .9f, .58f, 1.08f, .8f, 1); end(k(0, idle, .18f, .95f, .24f, .04f, .42f, .03f, .5f, .03f, .56f, .95f, .8f, .9f), chew(.24f, .42f, 2, .3f));
            }
            case "basil" -> { // takes it with the tip of the tongue
                float e = k(.08f, 0, .26f, 1, .36f, 1, .52f, 0); float[] to = v(.55f, 1, 2); if (t < .3f) food(fly(-.04f, .24f, v(.55f, 1.15f, 2.05f), .2f), 1.5f, t * 2); else if (t < .54f) food(mix(v(0, .8f, .9f), v(.55f, 1.18f, 2), e), 1.5f, .6f);
                if (t > .06f && t < .53f) { p.lick = to; p.tongue = .25f + .75f * e; } p.lift = t > .54f && t < .84f ? .03f * Math.abs(sin(t * 50)) : 0; end(k(0, idle, .1f, .4f, .46f, .36f, .53f, .03f), chew(.54f, .84f, 6, .13f));
            }
            case "cheese" -> { // strings from jaw to jaw
                toss(.25f, 2, 1); float o = k(0, idle, .18f, .95f, .26f, .03f, .32f, .03f, .46f, .9f, .56f, .35f, .68f, 1, .76f, .04f, .84f, .04f); boolean on = t > .32f && t < .75f; if (on) { float th = .15f / (1 + 1.1f * o); strings(7, .24f, 1.24f, .55f, o, .1f, th * .6f, c); p.squash = 1 + .05f * (o - .4f); p.roll = .05f * sin(t * 18); } end(o);
            }
            case "straw" -> { // rolls it on the tongue
                float e = k(.02f, 0, .16f, 1, .6f, 1, .72f, 0), u = Math.max(0, (t - .18f) / .42f); float[] to = v(.1f + .2f * sin(t * 26), .95f, 2), tip = mix(v(0, .8f, .95f), to, e); if (t < .18f) { tip[1] += .32f; food(fly(-.04f, .18f, tip, .5f), 1.7f, t * 24); } else if (t < .7f) { tip[1] += .3f + (t < .6f ? .4f * Math.abs(sin(u * PI * 3)) : 0); food(tip, 1.7f, t * 24); }
                if (t < .71f) { p.lick = to; p.tongue = .25f + .75f * e; } p.roll = .05f * sin(t * 26); end(k(0, idle, .1f, .7f, .62f, .7f, .72f, .04f), chew(.72f, .86f, 2, .25f));
            }
            case "honey" -> { // the jaws stick together
                toss(.22f, 1.8f, 3); float o = k(0, idle, .17f, .95f, .23f, .04f, .3f, .04f, .36f, .2f, .4f, .05f, .47f, .28f, .51f, .06f, .6f, .4f, .64f, .36f, .7f, 1, .8f, .6f); boolean on = t > .26f && t < .7f; if (on) { strings(6, .3f, 1.12f, .5f, o, .12f - .1f * o, .13f - .11f * o, c); p.roll = .07f * sin(t * 36); }
                burst(.68f, 10, 1.8f, .11f, 2.2f, 1.1f, 0, .8f, 1.1f, .4f, 0, false, c, light); drips(.28f, .7f, c, -.45f, .45f, .1f, .7f, .6f, .5f); p.squash = k(.24f, 1, .3f, .94f, .36f, 1.07f, .4f, .95f, .47f, 1.09f, .51f, .95f, .6f, 1.14f, .66f, 1.12f, .71f, .92f, .8f, 1); end(o);
            }
            case "moon" -> { // glows and floats
                toss(.26f, 1.9f, 3); float m = k(.32f, 0, .5f, .6f, .7f, .6f, .85f, 0), g = k(.24f, 0, .36f, 1, .76f, 1, .9f, 0); if (g > .05f) for (int i = 0; i < 9; i++) { float a = i * .7f + t * 9; ball(1.75f * cos(a), .5f + m + .5f * sin(i * 2.1f), 1.75f * sin(a), .07f * g, 0xc8d7ff, true); }
                p.lift = m + (m > .1f ? .05f * sin(t * 25) : 0); p.roll = m > .1f ? .1f * sin(t * 12) : 0; tint(0xb4b4ff, g); p.pale = g * .55f; p.glow = g; end(k(0, idle, .2f, 1.05f, .28f, .04f, .4f, .05f, .5f, .34f, .7f, .34f, .78f, .1f));
            }
            case "ember" -> { // breathes fire
                toss(.22f, 1.8f, 6); float r = k(.24f, 0, .46f, 1, .8f, .2f, .9f, 0); flames(.47f, .8f, 28, 2, .15f, .85f, .9f, .6f, .22f, .75f); if (t < .47f) smoke(.26f, 8, 0xe6e6f0, 0, 1.5f, .2f, .2f, 1.4f, .5f, .5f, false); boolean on = t > .25f && t < .47f; p.roll = on ? .04f * sin(t * 90) : 0;
                tint(0xff4628, r * .8f); p.glow = r; p.squash = k(.24f, 1, .44f, .86f, .5f, 1.06f, .76f, 1.03f, .86f, 1); p.puff = k(.24f, 0, .44f, 1.5f, .5f, 0); end(k(0, idle, .17f, .95f, .23f, .03f, .44f, .03f, .49f, .95f, .76f, .85f));
            }
            case "cloudc" -> { // blows up like a balloon
                toss(.24f, 1.8f, 2); float b = k(.28f, 0, .5f, 1, .68f, 1, .74f, 0); burst(.72f, 16, 1.9f, .24f, .3f, .7f, 0, .8f, 1.1f, .27f, 0, false, 0xf5faff, light); p.puff = b * 3.4f; p.squash = 1 + .13f * b; p.lift = k(.4f, 0, .62f, .5f, .7f, .5f, .8f, 0); p.roll = .09f * sin(t * 16) * b; end(k(0, idle, .18f, .95f, .25f, .03f, .7f, .03f, .74f, .8f, .82f, .4f));
            }
            case "mint" -> { // freezes, then shakes it off
                toss(.22f, 1.8f, 4); float z = k(.26f, 0, .38f, 1, .66f, 1, .7f, 0); float[] as = {-1.2f, -.7f, -.25f, .2f, .6f, 1, 1.4f}; if (z > .1f) for (int i = 0; i < 7; i++) tube(1.1f * sin(as[i]), .42f, 1.1f * cos(as[i]), 1.2f * sin(as[i]), .42f - z * (.35f + .3f * rnd(i, 0)), 1.2f * cos(as[i]), .09f, .012f, 0xbefaff, true);
                burst(.68f, 16, 2.1f, .14f, 2.2f, 1.1f, 0, .8f, 1.1f, .4f, 0, true, 0xbefaff, 0x5adcff); if (t < .66f) smoke(.36f, 9, 0xe1faff, 0, .8f, 1.2f, .16f, .5f, .5f, .5f, false); p.mx = t > .36f && t < .68f ? .035f * sin(t * 150) : 0; tint(0x78dcff, z); p.pale = z * .62f; end(k(0, idle, .17f, .95f, .23f, .04f, .3f, .3f, .66f, .3f, .7f, .9f, .8f, .5f));
            }
            case "star" -> { // pops under the lid
                toss(.22f, 1.8f, 8); boolean on = t > .28f && t < .8f; float o = on ? .04f + .3f * Math.abs(sin(t * 48)) * rnd((int) (t * 15), 0) : t < .5f ? k(0, idle, .17f, .95f, .23f, .03f, .28f, .03f) : .1f;
                for (int i = 0; i < 12; i++) { float u = (t - .28f - i * .04f) / .24f; if (u > 0 && u < 1) { float a = i * 2.4f, x = cos(a) * 1.4f * u, y = .95f + 2.2f * u - 2.6f * u * u, z = .5f + sin(a) * .8f * u + .5f * u, r = .21f * (1 - u * .4f); ball(x, y, z, r, 0xfff6d2, false); ball(x + r * .8f, y + r * .3f, z, r * .8f, light, false); ball(x - r * .6f, y + r * .6f, z, r * .7f, 0xfff0be, false); } }
                if (on) { p.lift = .09f * Math.abs(sin(t * 48)); p.roll = .05f * sin(t * 37); } end(o);
            }
            case "plum" -> { // too much sugar
                toss(.2f, 1.8f, 5); float r = (t - .26f) / .56f; boolean on = r > 0 && r < 1; float b = on ? Math.abs(sin(r * PI * 5)) : 0; if (on) { for (int i = 0; i < 10; i++) { float a = i * .63f + t * 22; ball(1.7f * cos(a), .2f + .9f * b + .5f * sin(i * 1.9f), 1.7f * sin(a), .075f, new int[]{c, 0xffe63c, 0x50e6ff}[i % 3], true); } p.mx = .3f * sin(r * PI * 5); p.lift = .6f * b; p.squash = .84f + .22f * b; p.yaw = 2 * PI * soft(r); p.roll = .12f * sin(r * PI * 5); }
                end(on ? .15f + .6f * b : t < .5f ? k(0, idle, .15f, .95f, .21f, .03f, .26f, .05f) : .15f);
            }
            default -> { // melts on the tongue
                float s = k(.22f, 1, .6f, 0); if (t < .22f) food(fly(-.04f, .2f, v(-.05f, .85f, 1.7f), .5f), 1.8f, .3f); else if (t < .62f) { food(v(-.05f, .85f - .12f * (1 - s), 1.7f - .9f * (1 - s)), 1.8f * (.35f + .65f * s), .3f); for (int e = -1; e <= 1; e += 2) tube(-.05f, .75f, 1.6f, -.05f + e * .16f, .55f - .5f * (1 - s), 1.62f, .07f, .09f * (1 - s) + .02f, c, false); }
                if (t < .6f) { p.lick = v(-.08f, .62f, 1.9f); p.tongue = 1; } if (t > .55f) hearts(t * 2, 6, 1.3f, .9f, 1.2f * soft((t - .55f) / .1f) * soft((1 - t) / .1f)); float m = k(.3f, 0, .62f, 1, .8f, 1, .9f, 0); p.squash = 1 - .24f * m; p.puff = .7f * m; p.roll = .05f * sin(t * 14); end(k(0, idle, .15f, .62f, .56f, .5f, .7f, .1f, .84f, .1f));
            }
        }
    }

    private void love(String kind) {
        float b = Math.abs(sin(t * PI * 3)), g = in(.15f); p.tongue = 1;
        switch (kind) {
            case "ember" -> { p.open += .35f * g; flames(.08f, .94f, 28, 1.2f, 0, 1, .4f, 0, 1.4f, .35f); p.squash = 1 + .05f * g; }
            case "frost" -> { p.yaw = 2 * PI * soft(t); p.open += .2f * g; for (int i = 0; i < 16; i++) { float a = i * PI / 8 + t * 8; ball(1.75f * cos(a), .7f + .45f * sin(i * 2 + t * 9), 1.75f * sin(a), .08f * g, i % 2 == 0 ? 0xbefaff : 0x3ce6ff, true); } }
            case "moon" -> { p.lift = (.5f + .07f * sin(t * 18)) * g; p.roll = .12f * sin(t * 9) * g; p.open -= .2f * g; for (int i = 0; i < 14; i++) ball(1.8f * cos(i * .52f + t * 7), .75f + .55f * sin(i * 1.9f + t * 4), 1.8f * sin(i * .52f + t * 7), .085f * g, i % 2 == 0 ? 0xffe25a : 0xd2dcff, true); }
            case "honey" -> { p.roll = .2f * sin(t * PI * 4) * g; p.yaw = .3f * sin(t * PI * 4) * g; p.open += .12f * g; for (int i = 0; i < 12; i++) { float a = i * .8f + t * (6 + i % 3); ball(1.7f * cos(a), 1 + .6f * sin(i * 2.3f + t * 12), 1.4f * sin(a) + .3f, .1f * g, i % 2 == 0 ? 0xffc814 : 0x281814, i % 2 == 0); } }
            case "cloud" -> { p.lift = (.45f + .2f * sin(t * 9)) * g; p.yaw = 2 * PI * soft(t); int[] cs = {0xff6e8c, 0xffdc5a, 0x6ee68c, 0x5ab4ff, 0xc878ff}; for (int i = 0; i < 10; i++) ball(.9f * sin(i * .9f) * (1 + .4f * g), -1, .9f * cos(i * .9f) * (1 + .4f * g), .26f * g, cs[i % 5], false); }
            default -> { p.lift = .4f * b * g; p.squash = 1 - .14f * (1 - b) * g; p.open += .2f * b * g; hearts(t * 1.5f, 12, 1.4f, 1.1f, 1.3f * g); }
        }
    }
    /** goes green, holds it, and lets it out */
    private void hate() {
        float g = soft(t / .12f) * soft((1 - t) / .18f), sh = sin(t * 60) * g; p.open = k(0, Pose.IDLE, .15f, .05f, .32f, .05f, .38f, 1.05f, .6f, .9f, 1, Pose.IDLE); p.tongue = t < .1f ? 1 - t * 10 : k(.36f, 0, .42f, 1); burst(.37f, 14, 1.1f, .17f, 2.2f, .9f, 0, .85f, 1.2f, .5f, 0, false, 0x78c828, 0x50961e);
        tint(0x78dc28, g * .9f); p.puff = k(.05f, 0, .32f, 1.8f, .38f, 0); p.roll = t < .38f ? .05f * sh : 0; p.squash = k(.2f, 1, .34f, .88f, .42f, 1.08f, .6f, 1);
    }
}
