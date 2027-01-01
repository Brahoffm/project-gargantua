package com.daworld.ironstar.ship;

import com.daworld.ironstar.Reg11;
import net.minecraft.world.item.Item;

import java.util.Locale;

/** What can be swapped on a ship: its prow, its heart, what floats around it, and what stands in the hold. */
public enum Part {
    MOON(0), LANTERN(0), HORNS(0), STAR(1), MOONS(1), HOLE(1), RINGS(2), SAILS(2), STONES(2), STORAGE(3), OXYGEN(3), WORKSHOP(3), BUNKS(3), BATTERY(3);
    public final int kind;
    Part(int kind) { this.kind = kind; }
    public String id() { return name().toLowerCase(Locale.ROOT); }
    /** the how manieth of its kind */
    public int nth() { return ordinal() - kind * 3; }
    public static Part of(int kind, int n) { return values()[kind * 3 + n]; }
    public Item item() { return Reg11.PARTS.get(this).get(); }
}
