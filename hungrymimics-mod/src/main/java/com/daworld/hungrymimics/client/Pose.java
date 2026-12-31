package com.daworld.hungrymimics.client;

import com.daworld.hungrymimics.PotBE;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/** How the pot stands at one moment. Lengths are those of the sculpt, where the pot is about three wide and its feet are at -1.25. */
final class Pose {
    static final float IDLE = .62f;
    /** a tube from a to b, or a ball when both are the same; a flat one is a square rod */
    record Shape(float ax, float ay, float az, float ar, float bx, float by, float bz, float br, int color, boolean glow, boolean flat) {
        Shape(float ax, float ay, float az, float ar, float bx, float by, float bz, float br, int color, boolean glow) { this(ax, ay, az, ar, bx, by, bz, br, color, glow, false); }
    }
    /** how far the lid is open, how far the tongue is out (0 to 1), its sway, squash, lift, turn and tilt, puffed cheeks */
    float open = IDLE, tongue = 1, sway, squash = 1, lift, mx, mz, yaw, roll, puff, reach, glow, pale;
    /** where the tip of the tongue wants to be, or null */
    float[] lick; int tint = -1;
    /** the food: x y z size turn */
    final List<float[]> bites = new ArrayList<>(); final List<Shape> shapes = new ArrayList<>();
    /** see-through shapes, with their strength in the color */
    final List<Shape> glass = new ArrayList<>();
    /** how bright what glows is, and the color of what is in the mouth */
    float heat = 1; int brew = -1;

    /** hand: where the food comes from */
    static Pose of(PotBE b, float time, float part, float[] hand) {
        Pose p = new Pose(); float w = Mth.lerp(part, b.awakeBefore, b.awake); w = w * w * (3 - 2 * w); float phase = (b.getBlockPos().asLong() * 31 & 63) / 10f, s = Mth.sin(time * .105f + phase);
        p.open = Mth.lerp(w, .015f * (1 + s), IDLE + .05f * s); p.tongue = w < .35f ? 0 : (w - .35f) / .65f; p.sway = .09f * s; p.squash = 1 + Mth.lerp(w, .03f, .012f) * s; float fly = b.kind().equals("cloud") ? .12f + .07f * s : 0;
        if (b.act == PotBE.Act.NONE) { if (b.cooking()) { float a = time * .5f; p.open = .05f + .16f * Math.abs(Mth.sin(a)); p.tongue = 0; p.squash = 1 - .05f * Mth.sin(2 * a); p.roll = .05f * Mth.sin(a); } }
        else new Show(p, Math.min(1, (b.actAge + part) / b.act.ticks), hand).play(b);
        p.lift += fly; return p;
    }
}
