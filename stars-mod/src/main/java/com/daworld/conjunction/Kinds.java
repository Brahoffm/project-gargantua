package com.daworld.conjunction;

import com.google.gson.JsonParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Every kind of star, from data/conjunction/stars.json (tools/star_data.py writes it). A kind whose items aren't in the game isn't either. */
public final class Kinds {
    public enum Type { ORE, WORLD, WONDER }
    /** one thing a star gives, and how many of it a Dwarf gives in an hour */
    public record Drop(String key, Item item, double rate) {
        public double hourly() { return Config.rate(key, rate); }
        public boolean water() { return item == Items.WATER_BUCKET; } public boolean lava() { return item == Items.LAVA_BUCKET; } public boolean liquid() { return water() || lava(); }
    }
    public record Kind(String id, Type type, int color, int tier, Item make, int count, List<Drop> drops) {
        public String key() { return "conjunction.star." + id; }
        public Drop drop(int pick) { return drops.get(Math.floorMod(pick, drops.size())); }
    }
    private record Raw(String id, Type type, int color, int tier, String make, int count, List<Map.Entry<String, Double>> drops) { }
    private static final List<Raw> RAW = read(); private static Map<String, Kind> all; private static Map<Item, Kind> made;
    public static final String BINARY = "binary";

    private static List<Raw> read() {
        try (var in = new InputStreamReader(Objects.requireNonNull(Kinds.class.getResourceAsStream("/data/conjunction/stars.json")), StandardCharsets.UTF_8)) {
            List<Raw> o = new ArrayList<>();
            for (var e : JsonParser.parseReader(in).getAsJsonArray()) {
                var j = e.getAsJsonObject(); List<Map.Entry<String, Double>> d = new ArrayList<>(); for (var x : j.getAsJsonArray("drops")) d.add(Map.entry(x.getAsJsonArray().get(0).getAsString(), x.getAsJsonArray().get(1).getAsDouble()));
                o.add(new Raw(j.get("id").getAsString(), Type.valueOf(j.get("type").getAsString().toUpperCase(Locale.ROOT)), Integer.parseInt(j.get("color").getAsString().substring(1), 16), j.get("tier").getAsInt(), j.get("make").getAsString(), j.get("count").getAsInt(), d));
            }
            return o;
        } catch (java.io.IOException x) { throw new java.io.UncheckedIOException(x); }
    }
    /** the rates as they are without a settings file: "iron/minecraft:iron_ingot=25.0" */
    static List<String> defaults() { List<String> o = new ArrayList<>(); for (Raw r : RAW) for (var d : r.drops) if (d.getValue() > 0) o.add(r.id + "/" + d.getKey() + "=" + d.getValue()); return o; }

    /** only once every item is registered */
    public static Map<String, Kind> all() {
        if (all == null) {
            Map<String, Kind> m = new LinkedHashMap<>(); Map<Item, Kind> by = new HashMap<>();
            for (Raw r : RAW) {
                List<Drop> d = new ArrayList<>(); for (var x : r.drops) { Item i = item(x.getKey()); if (i != Items.AIR) d.add(new Drop(r.id + "/" + x.getKey(), i, x.getValue())); }
                Item mk = item(r.make); if (mk == Items.AIR || d.isEmpty() && !r.drops.isEmpty()) continue; Kind k = new Kind(r.id, r.type, r.color, r.tier, mk, r.count, List.copyOf(d)); m.put(r.id, k); by.put(mk, k);
            }
            made = by; all = Collections.unmodifiableMap(m);
        }
        return all;
    }
    private static Item item(String id) { return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).orElse(Items.AIR); }
    public static Kind of(String id) { return all().get(id); }
    public static Kind made(ItemStack s) { all(); return s.isEmpty() ? null : made.get(s.getItem()); }
}
