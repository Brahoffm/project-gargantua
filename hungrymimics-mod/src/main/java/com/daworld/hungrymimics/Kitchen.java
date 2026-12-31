package com.daworld.hungrymimics;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** What can go into a pot, what comes out of it, and how good it is. */
public final class Kitchen {
    public static final int POOR = 0, NEUTRAL = 1, GOOD = 2, EXCELLENT = 3, PERFECT = 4;
    /** source: v vanilla, c crop, t tree, m made; back: the age a crop goes back to when it is picked */
    public record Ingredient(String name, char source, int back, String style, int color, int hunger, TagKey<Item> tag) { }
    public record Food(String name, int hunger, String base, String dish, Map<String, Integer> parts) {
        public int size() { return parts.values().stream().mapToInt(i -> i).sum(); }
        public boolean cold() { return base.equals("cold"); }
    }
    /** food is null when nothing the pot knows was close enough */
    public record Result(Food food, int quality) { }

    public static final Map<String, Ingredient> INGREDIENTS = new LinkedHashMap<>();
    public static final Map<String, Food> FOODS = new LinkedHashMap<>();
    public static final Map<String, String> FAVORITE = Map.of("ember", "ember_pepper", "frost", "frostmint", "moon", "moonmelon", "honey", "honeybell", "cloud", "cloudcap", "copper", "beef");
    public static final TagKey<Block> HEAT = TagKey.create(Registries.BLOCK, HungryMimics.rl("heat"));
    static {
        for (String l : Lists.INGREDIENTS.strip().split("\n")) { String[] a = l.strip().split("\\|"); INGREDIENTS.put(a[0], new Ingredient(a[0], a[1].charAt(0), a[1].length() > 1 ? a[1].charAt(1) - '0' : 0, a[2], Integer.parseInt(a[3], 16), Integer.parseInt(a[4]), TagKey.create(Registries.ITEM, HungryMimics.rl("ingredient/" + a[0])))); }
        for (String l : Lists.FOODS.strip().split("\n")) { String[] a = l.strip().split("\\|"); Map<String, Integer> m = new LinkedHashMap<>(); for (String p : a[4].split(",")) { String[] q = p.split(" "); m.put(q[1], Integer.parseInt(q[0])); } FOODS.put(a[0], new Food(a[0], Integer.parseInt(a[1]), a[2], a[3], m)); }
    }

    public static Optional<Ingredient> ingredient(ItemStack s) { return s.isEmpty() ? Optional.empty() : INGREDIENTS.values().stream().filter(i -> s.is(i.tag)).findFirst(); }
    /** the pot also swallows food it has no recipe for */
    public static boolean eats(ItemStack s) { return !(s.getItem() instanceof MealItem) && (ingredient(s).isPresent() || s.has(DataComponents.FOOD) && base(s).equals("dry")); }
    /** "dry" for nothing, and for anything that is no soup base */
    public static String base(ItemStack s) {
        if (s.is(Items.WATER_BUCKET) || s.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER)) return "water"; if (s.is(Items.MILK_BUCKET)) return "milk";
        if (s.is(Items.SNOWBALL) || s.is(Items.ICE) || s.is(Items.PACKED_ICE) || s.is(Items.SNOW_BLOCK)) return "cold"; for (String b : List.of("broth", "tomato_sauce", "oil")) if (s.is(HungryMimics.item(b))) return b; return "dry";
    }
    /** empty for what is no dish */
    public static String dish(ItemStack s) { if (s.is(Items.BOWL)) return "bowl"; for (String d : List.of("plate", "mug", "jar")) if (s.is(HungryMimics.item(d))) return d; return ""; }
    public static Item dish(String d) { return d.equals("bowl") ? Items.BOWL : HungryMimics.item(d); }
    public static ItemStack left(ItemStack base) { return base.is(Items.WATER_BUCKET) || base.is(Items.MILK_BUCKET) ? new ItemStack(Items.BUCKET) : base.is(Items.POTION) ? new ItemStack(Items.GLASS_BOTTLE) : ItemStack.EMPTY; }
    public static boolean hot(BlockState under) { return under.is(HEAT) && under.getOptionalValue(BlockStateProperties.LIT).orElse(true); }

    /** The food these ingredients come closest to. One wrong, missing or extra piece costs a step, more cost more, and so does the wrong base. */
    public static Result judge(List<ItemStack> belly, String base, String kind) {
        Map<String, Integer> have = new LinkedHashMap<>(); int strange = 0; for (ItemStack s : belly) { if (s.isEmpty()) continue; var i = ingredient(s); if (i.isPresent()) have.merge(i.get().name, 1, Integer::sum); else strange++; }
        Food best = null; int least = 99, most = 0;
        for (Food f : FOODS.values()) {
            int off = strange * 2, right = 0; for (var e : f.parts.entrySet()) { int h = have.getOrDefault(e.getKey(), 0); right += Math.min(h, e.getValue()); off += Math.abs(h - e.getValue()); } for (var e : have.entrySet()) if (!f.parts.containsKey(e.getKey())) off += e.getValue();
            if (!f.base.equals(base)) off += 2; if (right * 2 < f.size() || off > 6) continue; if (off < least || off == least && right > most) { best = f; least = off; most = right; }
        }
        if (best == null) return new Result(null, POOR); int q = least == 0 ? PERFECT : least == 1 ? EXCELLENT : least == 2 ? GOOD : least <= 4 ? NEUTRAL : POOR;
        if (have.containsKey(FAVORITE.getOrDefault(kind, "")) && q > POOR) q = Math.min(PERFECT, q + 1); return new Result(best, q);
    }

    private static final double[] FILLS = {.25, .55, .8, 1, 1.2}; private static final float[] LASTS = {.1f, .35f, .6f, .8f, 1f};
    private static final int[] SECONDS = {0, 60, 120, 240, 480};
    private static final Map<String, Holder<MobEffect>> GIVES = Map.of("ember_pepper", MobEffects.FIRE_RESISTANCE, "frostmint", MobEffects.WATER_BREATHING, "moonmelon", MobEffects.NIGHT_VISION, "honeybell", MobEffects.REGENERATION, "cloudcap", MobEffects.SLOW_FALLING);
    /** the hunger, and the effect of the five special plants, for a food of this quality; f is null for a mess */
    public static FoodProperties eaten(Food f, int q) {
        int n = f == null ? 1 : Math.max(1, (int) Math.round(f.hunger * FILLS[q])); var b = new FoodProperties.Builder().nutrition(n).saturationModifier(LASTS[q]); Item back = f == null ? Items.BOWL : dish(f.dish); b.usingConvertsTo(back);
        if (f != null && f.dish.matches("mug|jar")) b.alwaysEdible(); if (q == POOR) b.effect(() -> new MobEffectInstance(MobEffects.HUNGER, 200), 1);
        if (f != null && q > POOR) for (String p : f.parts.keySet()) if (GIVES.containsKey(p)) { Holder<MobEffect> e = GIVES.get(p); int t = SECONDS[q] * 20 / (e == MobEffects.REGENERATION ? 8 : 1); b.effect(() -> new MobEffectInstance(e, t), 1); }
        return b.build();
    }
    public static ItemStack meal(Result r) { return meal(r.food, r.quality); }
    public static ItemStack meal(Food f, int q) { ItemStack s = new ItemStack(HungryMimics.item(f == null ? "mystery_slop" : f.name)); s.set(HungryMimics.QUALITY.get(), q); return s; }

    /** how it looks in the book and as a hint */
    public static ItemStack icon(Ingredient i) { return i.source != 'v' ? new ItemStack(HungryMimics.item(i.name)) : net.minecraft.core.registries.BuiltInRegistries.ITEM.getTag(i.tag).filter(t -> t.size() > 0).map(t -> new ItemStack(t.get(0))).orElse(ItemStack.EMPTY); }
    public static ItemStack icon(String base) { return switch (base) { case "dry" -> ItemStack.EMPTY; case "water" -> new ItemStack(Items.WATER_BUCKET); case "milk" -> new ItemStack(Items.MILK_BUCKET); case "cold" -> new ItemStack(Items.ICE); default -> new ItemStack(HungryMimics.item(base)); }; }
    static List<String> plants() { List<String> l = new ArrayList<>(); INGREDIENTS.values().forEach(i -> { if ((i.source == 'c' || i.source == 't') && !FAVORITE.containsValue(i.name)) l.add(i.name); }); return l; }
    static boolean soil(BlockState s) { return s.is(BlockTags.DIRT) || s.is(net.minecraft.world.level.block.Blocks.FARMLAND); }
    private Kitchen() { }
}
