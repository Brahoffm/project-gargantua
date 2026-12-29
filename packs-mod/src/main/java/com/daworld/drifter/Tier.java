package com.daworld.drifter;

import net.minecraft.util.StringRepresentable;

/** The ten packs. Every tier has 27 slots more than the one before it and keeps all that one could do. */
public enum Tier implements StringRepresentable {
    LEATHER("leather", 9, 3, 1, 1, 0), IRON("iron", 9, 6, 1, 1, 0), GOLD("gold", 12, 6, 1, 2, 0), DIAMOND("diamond", 12, 6, 1, 2, 0), NETHERITE("netherite", 12, 6, 1, 3, 0),
    NIGHTSTEEL("nightsteel", 14, 6, 2, 3, 250_000), TIDESTEEL("tidesteel", 14, 6, 4, 4, 500_000), BELTIUM("beltium", 14, 6, 8, 4, 1_000_000), FAULTSTEEL("faultsteel", 14, 6, 16, 5, 2_000_000), BLACK_HOLE("black_hole", 14, 6, 64, 5, 0);

    public static final Tier[] ALL = values();
    public final String id;
    /** what the window shows of it at once, how many stacks fit in a slot, how many plug-ins, and how much power it holds */
    public final int cols, rows, stacks, sockets, power;
    Tier(String id, int cols, int rows, int stacks, int sockets, int power) { this.id = id; this.cols = cols; this.rows = rows; this.stacks = stacks; this.sockets = sockets; this.power = power; }
    @Override public String getSerializedName() { return id; }
    public int number() { return ordinal() + 1; }
    public int slots() { return 27 * number(); }
    private boolean from(Tier t) { return compareTo(t) >= 0; }
    public boolean search() { return from(GOLD); }
    public boolean fireproof() { return from(NETHERITE); }
    /** a socket for a singularity, and loose things fly in */
    public boolean pull() { return from(NIGHTSTEEL); }
    public boolean tanks() { return from(TIDESTEEL); }
    public boolean beam() { return from(BELTIUM); }
    /** stays with its owner on death */
    public boolean bound() { return from(FAULTSTEEL); }
    public boolean endless() { return this == BLACK_HOLE; }
    /** slots the menu has room for: the most that a singularity can add is on top */
    public int room() { return slots() + (pull() ? Core.MOST : 0); }
}
