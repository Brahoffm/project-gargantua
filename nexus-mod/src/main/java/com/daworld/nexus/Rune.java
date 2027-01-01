package com.daworld.nexus;

import com.google.gson.*;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;

import java.util.*;

/**
 * The rune circuits of the Rune Pod. Each knows the rituals of one kind of magic, and runs on a charge of just that magic instead of power.
 * For the planner a rune is the machine that does the ritual; what it costs stands where other machines have their power.
 */
public enum Rune {
    SOURCE(0xB884FF, "ars_nouveau:source_gem 500, ars_nouveau:source_gem_block 2000"),
    BLOOD(0xE0524E, "neovitae:essentia_vitae_source 1"),
    STARLIGHT(0x8CD4FF, "astralsorcery:liquid_starlight 1"),
    AURA(0x86DC7C, "naturesaura:gold_leaf 10000, minecraft:dandelion 5000, minecraft:poppy 5000, minecraft:cornflower 5000, minecraft:oxeye_daisy 5000, minecraft:azure_bluet 5000, minecraft:allium 5000, minecraft:blue_orchid 5000, minecraft:lily_of_the_valley 5000, minecraft:red_tulip 5000, minecraft:orange_tulip 5000, minecraft:white_tulip 5000, minecraft:pink_tulip 5000"),
    SPIRIT(0xD8A6E8, "occultism:demons_dream_essence 500, occultism:otherworld_essence 2000, occultism:afrit_essence 10000"),
    ALCHEMY(0xF2C45A, "theurgy:mercury_shard 800, theurgy:mercury_crystal 3200");

    /** what fills it, and how much one piece or one millibucket gives */ public record Fuel(Key key, int worth) { }
    public final int color; private final String fuels; private List<Fuel> found;
    Rune(int c, String f) { color = c; fuels = f; }
    public String id() { return name().toLowerCase(Locale.ROOT); }
    public Item item() { return Nexus.RUNES.get(this).get(); }
    public static Rune of(Item i) { return i instanceof AsItem r ? r.rune : null; }
    /** those of mods that are there; empty when its magic isn't in the game */
    public List<Fuel> fuels() {
        if (found == null) { List<Fuel> l = new ArrayList<>(); for (String s : fuels.split(", ")) { String[] q = s.split(" "); ResourceLocation id = ResourceLocation.parse(q[0]); int n = Integer.parseInt(q[1]); BuiltInRegistries.ITEM.getOptional(id).filter(i -> i != Items.AIR).ifPresentOrElse(i -> l.add(new Fuel(Key.of(i), n)), () -> BuiltInRegistries.FLUID.getOptional(id).ifPresent(f -> l.add(new Fuel(Key.of(f), n)))); } found = List.copyOf(l); } return found;
    }
    public static final class AsItem extends Item {
        public final Rune rune; public AsItem(Rune r, Properties p) { super(p); rune = r; }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) { l.add(Nexus.tr("rune.tip").withStyle(ChatFormatting.GRAY)); l.add(Nexus.tr("rune.does." + rune.id()).withStyle(ChatFormatting.DARK_GRAY)); l.add(Nexus.tr("rune.fuel." + rune.id()).withStyle(ChatFormatting.DARK_PURPLE)); }
    }

    // ---------- the rituals of other mods, all brought into one form: in, wet, keep, out, time, charge
    static final Map<String, Rune> DOES = new LinkedHashMap<>();
    static {
        for (String s : "enchanting_apparatus imbuement glyph crush".split(" ")) DOES.put("ars_nouveau:" + s, SOURCE); for (String s : "ara_vitae_recipe alchemytable hellfire_forge array athanor".split(" ")) DOES.put("neovitae:" + s, BLOOD); for (String s : "altar_crafting infusion focal_combine".split(" ")) DOES.put("astralsorcery:" + s, STARLIGHT);
        for (String s : "naturesaura:altar naturesaura:tree_ritual naturesaura:offering rootsclassic:ritual".split(" ")) DOES.put(s, AURA); for (String s : "ritual spirit_fire crystallize crushing".split(" ")) DOES.put("occultism:" + s, SPIRIT); for (String s : "calcination accumulation distillation digestion fermentation incubation liquefaction reformation".split(" ")) DOES.put("theurgy:" + s, ALCHEMY);
    }
    private static final List<String> ORBS = List.of("weak", "apprentice", "magician", "master", "archmage", "transcendent"), ALTARS = List.of("illumination", "resonance", "luminance", "radiance");
    private static JsonObject item(String id) { JsonObject o = new JsonObject(); o.addProperty("item", id); return o; }
    /** one of these from the given step on has to lie in the Nexus */ private static JsonArray from(List<String> all, int i, String before) { JsonArray a = new JsonArray(); for (String s : all.subList(Math.clamp(i, 0, all.size() - 1), all.size())) a.add(item(before + s)); return a; }
    private static String name(JsonElement e) { String s = e.getAsString(); return s.substring(s.indexOf(':') + 1).toLowerCase(Locale.ROOT); }
    private static final class Form {
        final JsonObject o; final JsonArray in = new JsonArray(), wet = new JsonArray(), keep = new JsonArray(), out = new JsonArray(); double charge; int time = 200; Form(JsonObject o) { this.o = o; }
        JsonElement get(String f) { JsonElement e = o.remove(f); if (e == null) throw new IllegalArgumentException("no " + f); return e; }
        double number(String f, double or) { JsonElement e = o.remove(f); return e == null ? or : e.getAsDouble(); }
        void in(String... f) { for (String s : f) if (o.has(s)) in.add(get(s)); } void all(String f) { if (o.has(f)) in.addAll(get(f).getAsJsonArray()); }
        /** some mods write down what kind of thing comes out, and that is always just a thing */
        void out(JsonElement e) { if (e instanceof JsonArray a) { a.forEach(this::out); return; } if (e instanceof JsonObject q && q.has("type")) { String t = name(q.get("type")); if (!t.equals("item") && !t.equals("tag")) throw new IllegalArgumentException("a " + t + " comes out"); q.remove("type"); } out.add(e); }
        void drop(String... f) { for (String s : f) o.remove(s); }
        /** what is left over isn't understood, so it stays where the reader finds it */
        void done() { o.add("in", in); o.add("wet", wet); o.add("keep", keep); o.add("out", out); o.addProperty("time", Math.clamp(time, 20, 2400)); o.addProperty("charge", Math.max(100, charge)); }
    }
    static void form(String type, JsonObject json) {
        Form f = new Form(json); JsonObject o = json;
        switch (type) {
            case "ars_nouveau:enchanting_apparatus" -> { f.in("reagent"); f.all("pedestalItems"); f.charge = f.number("sourceCost", 0); f.out(f.get("result")); f.drop("keepNbtOfReagent"); }
            case "ars_nouveau:imbuement" -> { f.in("input"); f.charge = f.number("source", 0); f.out(f.get("output")); if (o.has("pedestalItems")) f.keep.addAll(f.get("pedestalItems").getAsJsonArray()); }
            case "ars_nouveau:glyph" -> { f.all("inputs"); f.charge = f.number("exp", 0) * 20; f.out(f.get("output")); }
            case "ars_nouveau:crush" -> { f.in("input"); f.time = 60; f.drop("skip_block_place"); for (JsonElement e : f.get("output").getAsJsonArray()) { JsonObject q = e.getAsJsonObject(); q.remove("maxRange"); f.out.add(q); } }
            // the bigger orb or altar a ritual asks for has to be there, but isn't used up
            case "neovitae:ara_vitae_recipe" -> { f.in("input"); f.charge = f.number("bloodNeeded", 0); f.time = (int) Math.min(2400, f.charge / Math.max(1, f.number("craftSpeed", 5))); int t = (int) f.number("minTier", 0); if (t > 0) f.keep.add(from(ORBS, t - 1, "neovitae:blood_orb_")); f.out(f.get("output")); f.drop("drainSpeed"); }
            case "neovitae:alchemytable" -> { f.all("input"); f.charge = f.number("syphon", 0); f.time = (int) f.number("ticks", 200); int t = (int) f.number("upgradeLevel", 0); if (t > 0) f.keep.add(from(ORBS, t - 1, "neovitae:blood_orb_")); f.out(f.get("output")); }
            case "neovitae:hellfire_forge" -> { f.all("inputs"); f.charge = f.number("drain", 0) * 20; f.out(f.get("output")); f.drop("minDrain", "spiritusType"); }
            case "neovitae:array" -> { if (!o.has("output")) throw new IllegalArgumentException("it only has an effect"); f.in("baseinput", "addedinput"); f.charge = 500 + f.number("ev_cost", 0); f.out(f.get("output")); f.drop("texture"); }
            case "neovitae:athanor" -> { f.all("inputs"); f.keep.add(f.get("tool")); if (o.has("input_fluid")) f.wet.add(f.get("input_fluid")); f.charge = 200; if (o.has("spiritus_costs")) for (var e : f.get("spiritus_costs").getAsJsonObject().entrySet()) f.charge += e.getValue().getAsDouble() * 20; f.out(f.get("guaranteed_outputs")); f.drop("chance_outputs", "spiritus_boost"); }
            case "astralsorcery:altar_crafting" -> altar(f, o);
            case "astralsorcery:infusion" -> { f.in("item_input"); f.time = (int) f.number("duration", 200); f.charge = 1000; f.out(f.get("output")); if (!name(f.get("fluid_input")).equals("liquid_starlight")) throw new IllegalArgumentException("another liquid"); f.drop("fluid_consumption_chance", "consume_multiple_fluids", "accept_chalice_input"); }
            case "astralsorcery:focal_combine" -> { f.all("inputs"); f.time = (int) f.number("duration", 400); f.charge = o.has("required_constellation") ? 2000 : 1000; f.out(f.get("outputs")); f.drop("required_constellation", "color"); }
            case "naturesaura:altar" -> { f.in("input"); if (o.has("catalyst")) f.keep.add(f.get("catalyst")); f.charge = f.number("aura", 0); f.time = (int) f.number("time", 200); f.out(f.get("output")); }
            case "naturesaura:tree_ritual" -> { f.in("sapling"); f.all("ingredients"); f.charge = 20_000; f.time = (int) f.number("time", 200); f.out(f.get("output")); }
            case "naturesaura:offering" -> { f.in("input", "start_item"); f.charge = 10_000; f.out(f.get("output")); }
            case "rootsclassic:ritual" -> { if (!name(f.get("effect")).equals("crafting")) throw new IllegalArgumentException("it only has an effect"); f.all("ingredients"); f.all("incenses"); f.charge = 5000 * (1 + f.number("level", 0)); JsonObject q = f.get("effectConfig").getAsJsonObject(); f.out(q.remove("result")); if (!q.isEmpty()) throw new IllegalArgumentException("unknown " + q.keySet()); f.drop("color", "secondaryColor"); }
            case "occultism:ritual" -> { // only those that make a thing; the stronger the spirit, the more it wants, and a life is paid with charge
                String t = name(f.get("ritual_type")), p = name(f.get("pentacle_id")); if (!Set.of("craft", "craft_with_spirit_name", "craft_miner_spirit").contains(t)) throw new IllegalArgumentException(t + " makes no thing");
                f.all("ingredients"); f.in("activation_item"); f.charge = p.endsWith("marid") ? 10_000 : p.endsWith("afrit") ? 4000 : p.endsWith("djinni") ? 1500 : 500; if (o.has("entity_to_sacrifice")) { f.charge += 5000; f.drop("entity_to_sacrifice"); } f.time = (int) Math.min(2400, f.number("duration", 30) * 20); f.out(f.get("result")); f.drop("ritual_dummy"); }
            case "occultism:spirit_fire" -> { f.in("ingredient"); f.charge = 200; f.time = 60; f.out(f.get("result")); }
            case "occultism:crystallize", "occultism:crushing" -> { f.in("ingredient"); f.charge = 200 * Math.max(1, f.number("min_tier", 1)); f.time = (int) f.number("crushing_time", f.number("crystallize_time", 200)); f.out(f.get("result")); f.drop("ignore_crushing_multiplier", "ignore_crystallize_multiplier", "max_tier"); }
            default -> { // Theurgy
                f.in("ingredient", "sulfur", "mercury", "salt", "solute"); f.all("ingredients"); f.all("sources"); for (String s : new String[]{"evaporant", "fluid", "solvent"}) if (o.has(s)) f.wet.add(f.get(s)); if (o.has("target")) f.keep.add(f.get("target")); f.charge = f.number("mercuryFlux", 100); f.time = (int) f.number("time", 100); f.out(f.get("result")); }
        } f.done();
    }
    private static void altar(Form f, JsonObject o) {
        JsonObject g = f.get("grid").getAsJsonObject(), key = g.getAsJsonObject("key"); for (String p : new String[]{"pattern", "relay_pattern"}) if (g.has(p)) for (JsonElement r : g.getAsJsonArray(p)) for (char c : r.getAsString().toCharArray()) { if (c == ' ') continue; JsonObject k = key.getAsJsonObject("" + c); if (k == null) throw new IllegalArgumentException("no " + c + " in the key"); JsonElement i = k.get("ingredient").deepCopy(); if (name(k.get("type")).equals("item")) f.in.add(i); else { JsonObject q = new JsonObject(); q.add("ingredient", i); q.addProperty("amount", 1000); f.wet.add(q); } }
        f.all("required_additional_inputs"); for (JsonElement e : f.get("required_fluid").getAsJsonArray()) f.wet.add(e); int t = ALTARS.indexOf(name(f.get("required_type"))); if (t < 0) throw new IllegalArgumentException("unknown altar"); f.charge = 500 << t; for (JsonElement e : f.get("required_lumen").getAsJsonArray()) f.charge += e.getAsJsonObject().get("amount").getAsDouble(); f.charge += 1000 * f.get("required_starlight").getAsJsonArray().size(); if (o.has("focus_constellation")) { f.charge += 1000; f.drop("focus_constellation"); }
        boolean grows = false; for (JsonElement e : f.get("output_modifiers").getAsJsonArray()) { String m = name(e.getAsJsonObject().get("type")); if (m.equals("set_block")) grows = true; else if (!m.equals("update_research_tier")) throw new IllegalArgumentException(m); }
        // an altar grows out of the smaller one
        if (grows) f.in.add(item("astralsorcery:altar_" + ALTARS.get(t))); else f.keep.add(from(ALTARS, t, "astralsorcery:altar_")); if (f.number("base_focus_shatter_chance", 0) > 0) throw new IllegalArgumentException("it breaks its focus"); f.time = (int) f.number("duration", 100) * 2; f.out(f.get("outputs")); f.drop("effects", "may_chain", "only_night");
    }
}
