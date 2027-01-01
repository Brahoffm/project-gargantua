package com.daworld.nexus.client;

import com.daworld.nexus.*;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.*;

/** The drones of an Assembly Hall: four to a pad. They only move in the players' games; the server knows nothing of them. All places are as in the drawing of the hall, before it is turned. */
final class Crew {
    static final int CARRIER = 0, PLACER = 1, WELDER = 2, TORCH = 3; static final String[] NAMES = {"carrier", "placer", "welder", "torch"}; static final int[] PAINT = {0xE08A36, 0x4FA39B, 0xE2C24A, 0xC9563D};
    static final class One {
        final int job; /** those of the Rune Pod wear one */ String hat; final Vec3 nest; Vec3 at, was, speed = Vec3.ZERO; float yaw, wasYaw; /** holds a crate, a part or the finished thing */ boolean crate, part; ItemStack item = ItemStack.EMPTY; /** the tool is on */ boolean works, home = true; int clock;
        One(int job, Vec3 nest, int clock) { this.job = job; this.nest = nest; at = was = nest; this.clock = clock; }
        Vec3 at(float pt) { return was.lerp(at, pt); } float yaw(float pt) { return Mth.rotLerp(pt, wasYaw, yaw); } float lean(float pt) { return (float) Math.min(.35, speed.horizontalDistance() * 1.4); }
        void go(Vec3 to, float quick) { was = at; wasYaw = yaw; Vec3 d = to.subtract(at); double most = .34 * quick, l = d.length(); Vec3 want = l < 1e-4 ? Vec3.ZERO : d.scale(Math.min(l * .16, most) / l); speed = speed.lerp(want, .3); at = at.add(speed); }
        void look(Vec3 to) { double x = to.x - at.x, z = to.z - at.z; if (x * x + z * z > .01) yaw = Mth.approachDegrees(yaw, (float) Math.toDegrees(Math.atan2(x, z)), 14); }
    }
    /** what one player's game remembers about a pad: the last thing on it, so that it can still be carried off when the next one begins */
    static final class Spot { ItemStack last = ItemStack.EMPTY; HallBE.View view; float done; /** counts down while the finished thing still stands there */ int rest; ItemStack out = ItemStack.EMPTY; }
    static final class Team { final int level; int pod; /** those that carry for the Rune Pod come last */ final List<One> porters = new ArrayList<>(); final List<One> ones = new ArrayList<>(); final Spot[] spots; Team(int level) { this.level = level; var p = Halls.of(level); spots = new Spot[p.pads().size()]; for (int i = 0; i < spots.length; i++) spots[i] = new Spot(); int floors = level == 3 ? 2 : 1, cols = spots.length / floors, rows = level == 1 ? 1 : 2, half = p.nests().size() / floors, row = half / rows, wide = 4 / rows; /* the nearest nests belong to a pad */ for (int i = 0; i < spots.length; i++) for (int k = 0; k < 4; k++) ones.add(new One(k, p.nests().get(i / cols * half + k / wide * row + i % cols * wide + k % wide), i * 37)); } }
    private static final Map<HallBE, Team> TEAMS = new IdentityHashMap<>();
    static void gone(HallBE b) { TEAMS.remove(b); } static void clear() { TEAMS.clear(); }
    static Team of(HallBE b) { Team t = TEAMS.get(b); if (t == null || t.level != b.level) TEAMS.put(b, t = new Team(b.level)); if (t.pod != b.pod) { t.pod = b.pod; t.ones.removeAll(t.porters); t.porters.clear(); for (int i = 0; i < b.pod; i++) { One o = new One(CARRIER, round(b, i, 0), i * 47); o.home = false; o.hat = new String[]{"hat_blue", "hat_black", "hat_red"}[i]; t.porters.add(o); } t.ones.addAll(t.porters); } return t; }
    /** round the spire, where they wait */ private static Vec3 round(HallBE b, int i, float time) { var q = Halls.pod(b.level); double a = time * .02 + i * 2.094; return new Vec3(q.getX() + Math.sin(a) * 2.35, 4.3 + .25 * Math.sin(time * .03 + i * 2), q.getZ() + Math.cos(a) * 2.35); }
    /** out of the hall with a part, over to the spire, and back for the next */
    private static void port(HallBE b, One o, int i, long now, Minecraft mc) {
        o.clock++; boolean busy = b.runs && b.rites.stream().anyMatch(Objects::nonNull); var q = Halls.pod(b.level); if (!busy) { o.part = false; Vec3 to = round(b, i, now % 72000); o.go(to, .8f); o.look(o.at.add(o.speed.x * 20, 0, o.speed.z * 20)); return; }
        int c = o.clock % 150; Vec3 in = new Vec3(q.getX() - 4.1, 3.3, q.getZ() + (i - 1) * 1.5), at = new Vec3(q.getX() - 1.5 + i * 1.5, 2.9 + i * .3, q.getZ() + (i == 1 ? 1.75 : 1.35)); o.part = c >= 62 && c < 124; o.go(c < 62 ? in : at, 1.1f); o.look(c < 62 ? in : new Vec3(q.getX(), 2, q.getZ())); if (c == 124) click(b, new Vec3(q.getX(), 2.4, q.getZ()), SoundEvents.AMETHYST_BLOCK_CHIME, .5f, 1.1f, mc);
    }
    static void init() { NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> { var mc = Minecraft.getInstance(); if (mc.level == null) { TEAMS.clear(); return; } if (mc.isPaused()) return; for (HallBE b : List.copyOf(Skins.HALLS)) if (b.level > 0 && !b.raising && b.getLevel() == mc.level && mc.player != null && b.getBlockPos().closerThan(mc.player.blockPosition(), 96)) tick(b, mc); }); }

    /** how big things stand on a pad, and how high */
    static float size(Shape s) { return s.solid ? 1.45f : 2f; }
    /** flat things lie leaning back, so that the crew has room above them */ static final float LEAN = 52; private static final double UP = Math.cos(Math.toRadians(LEAN)), BACK = Math.sin(Math.toRadians(LEAN));
    static void lay(com.mojang.blaze3d.vertex.PoseStack p, Shape s, Vec3 pad) { float k = size(s); p.translate(pad.x, pad.y + (s.solid ? .02 - s.lo[1] * k : .3), pad.z + (s.solid ? 0 : .5 * k * BACK)); if (!s.solid) p.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-LEAN)); p.scale(k, k, k); p.translate(-.5, 0, -.5); }
    static Vec3 place(Shape s, Vec3 pad, float[] v) { float k = size(s); if (!s.solid) return new Vec3(pad.x + (v[0] - .5f) * k, pad.y + .3 + v[1] * k * UP, pad.z + (.5 - v[1]) * k * BACK); return new Vec3(pad.x + (v[0] - .5f) * k, pad.y + .02 - s.lo[1] * k + v[1] * k, pad.z + (v[2] - .5f) * k); }
    private static void tick(HallBE b, Minecraft mc) {
        Team t = of(b); var plan = Halls.of(b.level); long now = mc.level.getGameTime(); int each = (t.ones.size() - t.porters.size()) / t.spots.length; for (int i = 0; i < t.porters.size(); i++) port(b, t.porters.get(i), i, now, mc);
        for (int i = 0; i < t.spots.length; i++) {
            Spot s = t.spots[i]; HallBE.View v = i < b.pads.size() ? b.pads.get(i) : null; if (v != null && v.item().isEmpty()) v = null; boolean fresh = v != null && (s.view == null || !ItemStack.isSameItemSameComponents(v.item(), s.last) || v.left() > s.view.left() + 5);
            if (s.view != null && (v == null || fresh) && s.done > .8f) { s.out = s.last; s.rest = 34; } if (s.rest > 0 && --s.rest == 0) s.out = ItemStack.EMPTY; s.view = v; s.done = v == null ? 0 : v.done(now, b.runs); if (v != null) s.last = v.item();
            Vec3 pad = plan.pads().get(i); Shape sh = v == null ? null : Shape.of(v.item());
            for (int k = 0; k < each; k++) { One o = t.ones.get(i * each + k); work(b, o, s, sh, pad, b.runs, mc, now); if (!o.home) for (int j = 0; j < each; j++) { One q = t.ones.get(i * each + j); if (q == o || q.home) continue; /* they keep out of each other's way */ double x = o.at.x - q.at.x, z = o.at.z - q.at.z, d = Math.sqrt(x * x + z * z); if (Math.abs(o.at.y - q.at.y) > 1.1 || d > 1.25) continue; if (d < .01) { x = o.job - q.job; d = Math.abs(x); } double f = (1.25 - d) * .16 / d; o.at = o.at.add(x * f, 0, z * f); } }
        }
    }
    private static void work(HallBE b, One o, Spot s, Shape sh, Vec3 pad, boolean runs, Minecraft mc, long now) {
        o.clock++; o.works = false; boolean busy = s.view != null && runs && s.done < 1; float swing = o.clock * .045f + o.job * 2.1f;
        if (o.job == CARRIER && !s.out.isEmpty()) {                          // takes the finished thing away, up and out over the front
            o.home = false; o.crate = false; boolean has = !o.item.isEmpty(); if (!has) { o.go(pad.add(0, 2.35, 0), 1.6f); if (s.rest < 16) { o.item = s.out; s.out = ItemStack.EMPTY; s.rest = 0; o.clock = 0; } } return;
        }
        if (o.job == CARRIER && !o.item.isEmpty()) { Vec3 out = new Vec3(pad.x * .6, pad.y + 2.9, 3.2); o.go(o.at.z < .5 ? out : new Vec3(out.x, pad.y + 7, 6), 1.5f); o.look(out.add(0, 0, 9)); if (o.clock > 42) { o.item = ItemStack.EMPTY; } return; }
        if (!busy) { o.crate = o.part = false; if (o.home) { o.was = o.at = o.nest; o.wasYaw = o.yaw; o.yaw = Mth.approachDegrees(o.yaw, 0, 8); o.speed = Vec3.ZERO; return; } Vec3 to = o.at.distanceTo(o.nest) > 1.4 ? o.nest.add(0, .35, .5) : o.nest; o.go(to, 1.1f); o.look(o.at.add(0, 0, 4)); if (o.at.distanceTo(o.nest) < .06) o.home = true; return; }
        o.home = false; Vec3 mid = place(sh, pad, sh.seam(s.done, swing * .5f)), top = pad.add(0, 2.55, 0);
        switch (o.job) {
            case CARRIER -> {                                                // in with a crate, down beside the work, and out again for more
                int c = o.clock % 130; Vec3 far = new Vec3(pad.x * .7 + 1, pad.y + 3.1, 2.6), drop = pad.add(1.05, 1.15, .95); o.crate = c < 62; o.go(c < 58 ? c < 26 ? pad.add(1.05, 2.9, 1.1) : drop : far, 1.15f); o.look(c < 58 ? pad : far); if (c == 61) click(b, pad, SoundEvents.BARREL_CLOSE, .16f, 1.3f, mc);
            }
            case PLACER -> {                                                 // from the crate to the seam with one part at a time
                int c = o.clock % 44; o.part = c < 24; Vec3 pick = pad.add(1.0, 1.5, .85), set = new Vec3(mid.x, mid.y + .95, mid.z); o.go(c < 24 ? set : pick, 1.5f); o.look(c < 24 ? pad : pick); if (c == 23) click(b, pad, SoundEvents.COPPER_GRATE_PLACE, .22f, 1.2f, mc);
            }
            case WELDER -> { double a = swing * .7; Vec3 to = new Vec3(mid.x + Math.sin(a) * .75, mid.y + .8, mid.z + Math.cos(a) * .75); o.go(to, 1); o.look(mid); o.works = o.at.distanceTo(to) < .95 && o.clock % 50 < 34; if (o.works && o.clock % 9 == 0) click(b, pad, SoundEvents.LAVA_EXTINGUISH, .035f, 2, mc); }
            default -> { Vec3 seam = place(sh, pad, sh.seam(Math.max(0, s.done - .05f), swing * .5f + 2.6f)), to = new Vec3(seam.x, seam.y + 1.0, seam.z + (sh.solid ? 0 : .05)); o.go(to, .9f); o.look(top.add(0, 0, 2)); o.works = o.at.distanceTo(to) < .95 && o.clock % 70 < 44; if (o.works && o.clock % 20 == 0) click(b, pad, SoundEvents.FIRE_AMBIENT, .12f, 1.5f, mc); }
        }
    }
    private static void click(HallBE b, Vec3 pad, SoundEvent s, float loud, float high, Minecraft mc) { Vec3 w = world(b, pad); mc.level.playLocalSound(w.x, w.y, w.z, s, SoundSource.BLOCKS, loud, high * (.92f + mc.level.random.nextFloat() * .16f), false); }
    static Vec3 world(HallBE b, Vec3 p) { float[] t = Mesh.turn((float) p.x, (float) p.z, b.facing()); var c = b.centre(b.level); return new Vec3(c.getX() + .5 + t[0], c.getY() + p.y, c.getZ() + .5 + t[1]); }
}
