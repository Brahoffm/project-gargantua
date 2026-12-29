package com.daworld.drifter;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/** What a singularity in the socket does. The first five each do one thing; a Black Hole does all of it, the Cosmic Black Hole all of it twice as strongly. */
public record Core(boolean matter, boolean tidal, boolean light, boolean living, boolean soul, float level, int color) {
    /** the most slots any singularity adds */
    public static final int MOST = 270;
    public static final Core NONE = new Core(false, false, false, false, false, 0, 0);
    private static final String[] KIND = {"matter", "tidal", "light", "living", "soul"}; private static final int[] COLOR = {0xFFD8AA82, 0xFF59C8FF, 0xFFFFD75A, 0xFF6EDC5A, 0xFFFF5A6E};

    public static Core of(ItemStack s) {
        if (s.isEmpty()) return NONE; var id = BuiltInRegistries.ITEM.getKey(s.getItem()); if (!id.getNamespace().equals("starwrought")) return NONE;
        switch (id.getPath()) {
            case "black_hole_singularity" -> { return new Core(true, true, true, true, true, 5, 0xFFFFE6C0); }
            case "black_hole_singularity_1" -> { return new Core(true, true, true, true, true, 7.5f, 0xFFFFE6C0); }
            case "cosmic_black_hole" -> { return new Core(true, true, true, true, true, 10, 0xFFE6D4FF); }
            default -> { }
        }
        for (int k = 0; k < 5; k++) {
            String n = KIND[k] + "_singularity"; if (!id.getPath().startsWith(n)) continue; String rest = id.getPath().substring(n.length());
            float l = rest.isEmpty() ? .5f : rest.matches("_[1-5]") ? rest.charAt(1) - '0' : 0; if (l > 0) return new Core(k == 0, k == 1, k == 2, k == 3, k == 4, l, COLOR[k]);
        }
        return NONE;
    }
    public boolean any() { return level > 0; }
    /** Matter: 14 slots for a plain one, then 27 for each step */
    public int slots() { return matter ? Math.round(27 * level) : 0; }
    /** Tidal: buckets of lava and of one other liquid */
    public int buckets() { return !tidal ? 0 : level < 1 ? 512 : level >= 5 ? Math.round(2048 * level / 5) : 512 + 256 * (int) level; }
    /** Light: power a second */
    public int power() { return light ? Math.round(2000 * level) : 0; }
    /** Living: how many ticks between two half hearts, and how much more a meal fills */
    public int healing() { return living ? Math.max(30, Math.round(200 - 17 * level)) : 0; }
    public float meals() { return living ? .1f * level : 0; }
    /** Soul: this much more experience from what is killed */
    public float souls() { return soul ? .2f * level : 0; }
}
