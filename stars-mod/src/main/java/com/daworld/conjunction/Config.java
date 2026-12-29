package com.daworld.conjunction;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The settings, all in config/conjunction-server.toml. */
public final class Config {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();
    static final ModConfigSpec.DoubleValue SPEED = B.comment("Every star gives this many times as much").defineInRange("speed", 1, .01, 1000);
    static final ModConfigSpec.DoubleValue INNER = B.comment("How much faster the four stars of the first orbit are").defineInRange("firstOrbit", 2, 1, 100.);
    static final ModConfigSpec.DoubleValue WANDERER = B.comment("How much faster a Wanderer makes all other stars, for each of its ranks").defineInRange("wanderer", .05, 0, 10);
    static final ModConfigSpec.IntValue ROOM = B.comment("How many of one item a galaxy keeps before its stars wait").defineInRange("room", 16384, 64, 1_000_000_000);
    static final ModConfigSpec.DoubleValue NOVA = B.comment("How many hours of its work a Quasar gives at once when it is blown up. 0 turns it off").defineInRange("supernovaHours", 4, 0, 1000.);
    static final ModConfigSpec.IntValue COLLIDE = B.comment("Ticks for one collision").defineInRange("collisionTicks", 60, 1, 72000);
    static final ModConfigSpec.ConfigValue<List<? extends String>> RATES = B.comment("What a Dwarf gives in an hour. Each rank gives twice as much as the one before").defineListAllowEmpty("rates", Kinds::defaults, () -> "iron/minecraft:iron_ingot=25.0", o -> o instanceof String s && s.matches("[a-z_]+/[a-z0-9_.-]+:[a-z0-9_/.-]+=[0-9.]+"));
    static final ModConfigSpec SPEC = B.build();
    private static Map<String, Double> rates;

    static void changed() { rates = null; }
    static boolean ready() { return SPEC.isLoaded(); }
    /** for windows, which may be up before the settings are */
    public static double innerNow() { return ready() ? INNER.get() : 2; } public static double novaNow() { return ready() ? NOVA.get() : 4; }
    static double rate(String key, double def) {
        if (!ready()) return def; Map<String, Double> r = rates;
        if (r == null) { r = new HashMap<>(); for (String s : RATES.get()) { int i = s.lastIndexOf('='); try { r.put(s.substring(0, i), Double.parseDouble(s.substring(i + 1))); } catch (NumberFormatException e) { Conjunction.LOG.warn("not a rate: {}", s); } } rates = r; }
        return r.getOrDefault(key, def) * SPEED.get();
    }
}
