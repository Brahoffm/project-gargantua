package com.daworld.nexus;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.StringUtil;

/** How one kind of drone looks: hull, two paints, lights, trail and a name. Looks only. */
public record Look(int hull, int body, int trim, int lights, int trail, String name) {
    public static final String[] HULLS = {"shuttle", "dart", "saucer", "rotor"}, STYLES = {"original", "station", "airport", "monolith"}, TRAILS = {"none", "sparks", "stars"}, JOBS = {"carrier", "scout", "builder"};
    public static final String[] PAINTS = {"white", "orange", "yellow", "lime", "green", "cyan", "sky", "blue", "purple", "magenta", "pink", "red", "brown", "black", "gray", "silver"};
    public static final int[] PAINT = {0xE2E6EC, 0xF07A22, 0xF8C02C, 0x76C428, 0x427830, 0x1C96A0, 0x4AB0E2, 0x3648B0, 0x8234B8, 0xC448BA, 0xEE92B0, 0xB22A26, 0x74482A, 0x22222A, 0x4A5058, 0x989CA0};
    public static final int[] LIGHT = {0xFFB03C, 0x6EE6FF, 0xBE78FF, 0x96FF6E, 0xFF5A50, 0xF5FAFF, 0xFF8CD2, 0xFFDC6E};
    public static final Look[] FIRST = {new Look(0, 0, 1, 0, 1, ""), new Look(0, 0, 6, 1, 1, ""), new Look(0, 0, 2, 7, 1, "")};
    public CompoundTag save() { CompoundTag t = new CompoundTag(); t.putIntArray("l", new int[]{hull, body, trim, lights, trail}); t.putString("n", name); return t; }
    /** also takes what a player sent, so nothing in it is trusted */
    public static Look load(CompoundTag t, Look or) { int[] a = t.getIntArray("l"); if (a.length != 5) return or; String n = StringUtil.filterText(t.getString("n")).strip(); return new Look(in(a[0], 4), in(a[1], 16), in(a[2], 16), in(a[3], 8), in(a[4], 3), n.substring(0, Math.min(16, n.length()))); }
    private static int in(int v, int n) { return Math.floorMod(v, n); }
}
