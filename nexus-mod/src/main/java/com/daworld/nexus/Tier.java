package com.daworld.nexus;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.*;

/** What each of the three sizes can do, what it is built from, and what makes it grow. */
public enum Tier {
    ONE(4, 100_000L, 1_000_000L, 2_000, 250, 0, 8, 64, 1_000_000, 40, 1024, 12, 0, 0, 0,
            "ironstar:rigsteel_plate 192, ironstar:pressteel_plate 128, ironstar:pressure_circuit 16, starhold:pressteel_drum 4, ironstar:pressure_gauge 4", "ironstar:pressteel_plate 1, ironstar:pressure_circuit 4"),
    TWO(5, 10_000_000L, 1_000_000_000L, 10_000, 1_000, 10_000_000L * 1000, 32, 0, 20_000_000, 600, 1024, 24, 128, 32, 4,
            "ironstar:nightsteel_plate 256, ironstar:dusk_processor 24, ironstar:heat_exchanger 8, starhold:nightsteel_drum 4, ironstar:spent_rod 4", "ironstar:duskium 1, starwrought:star_core 32"),
    THREE(6, 1_000_000_000L, 100_000_000_000L, 20_000, 5_000, 1_000_000_000L * 1000, 128, 0, 500_000_000, 8000, 500, 40, 256, 96, 20,
            "starwrought:void_alloy 128, ironstar:core_processor 24, starhold:singularity_drum 2, starwrought:matter_singularity 1, starwrought:tidal_singularity 1, starwrought:light_singularity 1, starwrought:living_singularity 1, starwrought:soul_singularity 1", "");

    /** half the width of its floor without the rim */ public final int r; public final long start, most, liquid; public final int kinds, gear, links, reach, power, use, feed, carriers, map, scan, build; private final String parts, food;
    Tier(int r, long start, long most, int kinds, int gear, long liquid, int links, int reach, int power, int use, int feed, int carriers, int map, int scan, int build, String parts, String food) {
        this.r = r; this.start = start; this.most = most; this.kinds = kinds; this.gear = gear; this.liquid = liquid; this.links = links; this.reach = reach; this.power = power; this.use = use; this.feed = feed; this.carriers = carriers; this.map = map; this.scan = scan; this.build = build; this.parts = parts; this.food = food;
    }
    public int n() { return ordinal() + 1; }
    public Tier next() { return this == THREE ? null : values()[ordinal() + 1]; }
    /** links reach every dimension */ public boolean everywhere() { return this == THREE; }
    public static Map<Item, Integer> list(String s) { Map<Item, Integer> m = new LinkedHashMap<>(); for (String p : s.split(", ")) { String[] q = p.split(" "); if (q.length == 2) BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(q[0])).ifPresent(i -> m.put(i, Integer.parseInt(q[1]))); } return m; }
    public Map<Item, Integer> parts() { return list(parts); }
    int named() { return parts.split(", ").length; }
    private Map<Item, Integer> fed;
    /** how much one of this makes it grow, or 0 */
    public int food(ItemStack s) { return food().getOrDefault(s.getItem(), 0); }
    public Map<Item, Integer> food() {
        if (fed != null) return fed; if (this != THREE) return fed = list(food); Map<Item, Integer> m = new LinkedHashMap<>();
        // any singularity; the pressed ones of higher steps are worth as many as went into them
        BuiltInRegistries.ITEM.entrySet().forEach(e -> { String p = e.getKey().location().getPath(); if (!e.getKey().location().getNamespace().equals("starwrought") || !p.contains("_singularity")) return; char c = p.charAt(p.length() - 1); m.put(e.getValue(), Character.isDigit(c) ? 1 + (c - '0') : 1); }); return fed = m;
    }
}
