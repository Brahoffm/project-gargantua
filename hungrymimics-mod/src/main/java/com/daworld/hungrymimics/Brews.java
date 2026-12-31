package com.daworld.hungrymimics;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** All the rules of the Blaze Brewer: what it knows, how good a brew is, and what mixing potions does. */
public final class Brews {
    /** seconds: 0 for what works at once; most: the highest level it can reach, counted from 0 */
    public record Brew(String name, Holder<MobEffect> effect, int seconds, int most, Map<String, Integer> parts) { public int size() { return parts.values().stream().mapToInt(i -> i).sum(); } }
    public record Result(Brew brew, int quality, int fire) { public Result(Brew b, int q) { this(b, q, PLAIN); } }
    /** how the fire burned: a roaring one makes it stronger, one that was kept low makes it last longer */
    public static final int PLAIN = 0, ROAR = 1, SLOW = 2; static final int HOUR = 20 * 60 * 60;
    /** name | effect | seconds when good | highest level | parts */
    private static final String LIST = """
            swiftness|speed|180|2|1 nether_wart,2 sugar,1 ginger
            strength|strength|180|2|1 nether_wart,2 blaze_powder,1 chili_pepper
            healing|instant_health|0|2|1 nether_wart,2 glistering_melon_slice,1 strawberry
            regeneration|regeneration|45|2|1 nether_wart,1 ghast_tear,1 honeybell
            fire_resistance|fire_resistance|180|0|1 nether_wart,1 magma_cream,1 ember_pepper
            night_vision|night_vision|180|0|1 nether_wart,1 golden_carrot,1 moonmelon
            water_breathing|water_breathing|180|0|1 nether_wart,1 pufferfish,1 frostmint
            slow_falling|slow_falling|90|0|1 nether_wart,1 phantom_membrane,1 cloudcap
            leaping|jump_boost|180|2|1 nether_wart,1 rabbit_foot,2 carrot
            invisibility|invisibility|180|0|1 nether_wart,1 fermented_spider_eye,1 golden_carrot,1 onion
            haste|haste|180|2|1 nether_wart,2 cocoa_beans,1 gold_ingot
            stone_skin|resistance|90|1|1 nether_wart,2 iron_ingot,1 cabbage
            golden_heart|absorption|120|3|1 nether_wart,1 golden_apple,1 honeycomb
            luck|luck|300|2|1 nether_wart,1 emerald,1 rabbit_foot
            floating|levitation|15|1|1 nether_wart,2 chorus_fruit,1 feather
            dolphin|dolphins_grace|120|0|1 nether_wart,2 prismarine_crystals,1 lemon
            poison|poison|45|1|1 nether_wart,2 spider_eye,1 poisonous_potato
            harming|instant_damage|0|2|1 nether_wart,1 fermented_spider_eye,2 rotten_flesh
            slowness|slowness|90|3|1 nether_wart,1 fermented_spider_eye,2 slime_ball
            weakness|weakness|90|1|1 fermented_spider_eye,1 sugar,1 celery
            """;
    public static final Map<String, Brew> ALL = new LinkedHashMap<>();
    /** parts the kitchen does not know, and their color in the bottle */
    private static final Map<String, Integer> OTHERS = new LinkedHashMap<>();
    static {
        Object[] c = {"nether_wart", 0x9a1e28, "blaze_powder", 0xffa81e, "glistering_melon_slice", 0xf0705a, "ghast_tear", 0xd6ecec, "magma_cream", 0xd8761e, "golden_carrot", 0xf0b428, "pufferfish", 0xe8c030, "phantom_membrane", 0xb8b4a0, "rabbit_foot", 0xb48858, "fermented_spider_eye", 0x8a2a4a, "cocoa_beans", 0x7a4a26, "gold_ingot", 0xfad64a, "iron_ingot", 0xc8c8cc, "golden_apple", 0xf4c83a, "honeycomb", 0xe89a1e, "emerald", 0x2ecc62, "chorus_fruit", 0x9a6aa8, "feather", 0xe8e8ee, "prismarine_crystals", 0x8ad4c4, "spider_eye", 0xa01e34, "poisonous_potato", 0x9ab84a, "rotten_flesh", 0x8a5a34, "slime_ball", 0x72c060};
        for (int i = 0; i < c.length; i += 2) OTHERS.put((String) c[i], (Integer) c[i + 1]);
        for (String l : LIST.strip().split("\n")) {
            String[] a = l.strip().split("\\|"); Map<String, Integer> m = new LinkedHashMap<>(); for (String p : a[4].split(",")) { String[] q = p.split(" "); if (!OTHERS.containsKey(q[1]) && !Kitchen.INGREDIENTS.containsKey(q[1])) throw new IllegalStateException(q[1]); m.put(q[1], Integer.parseInt(q[0])); }
            ALL.put(a[0], new Brew(a[0], BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.withDefaultNamespace(a[1])).orElseThrow(), Integer.parseInt(a[2]), Integer.parseInt(a[3]), m));
        }
    }
    private static Item other(String n) { return BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(n)); }
    private static final java.util.Set<String> USED = new java.util.HashSet<>(); static { ALL.values().forEach(b -> USED.addAll(b.parts.keySet())); }
    /** the name of a brewing part, empty for anything else */
    public static String part(ItemStack s) { if (s.isEmpty()) return ""; for (String n : OTHERS.keySet()) if (s.is(other(n))) return n; return Kitchen.ingredient(s).map(Kitchen.Ingredient::name).filter(USED::contains).orElse(""); }
    public static ItemStack icon(String part) { return OTHERS.containsKey(part) ? new ItemStack(other(part)) : Kitchen.icon(Kitchen.INGREDIENTS.get(part)); }
    public static PotionContents inside(ItemStack s) { return s.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY); }
    /** a potion to drink that does something, and so can be mixed */
    public static boolean potion(ItemStack s) { return s.is(Items.POTION) && inside(s).hasEffects(); }
    public static boolean takes(ItemStack s) { return potion(s) || honey(s) || !part(s).isEmpty(); }
    /** honey makes finished potions last twice as long */
    public static boolean honey(ItemStack s) { return s.is(Items.HONEY_BOTTLE); }
    public static boolean boost(ItemStack s) { return s.is(Items.REDSTONE) || s.is(Items.GLOWSTONE_DUST) || s.is(Items.GUNPOWDER) || s.is(Items.DRAGON_BREATH); }
    public static int color(ItemStack s) { if (potion(s)) return inside(s).getColor() & 0xFFFFFF; if (honey(s)) return 0xF0A020; String p = part(s); return OTHERS.containsKey(p) ? OTHERS.get(p) : p.isEmpty() ? 0x888888 : Kitchen.INGREDIENTS.get(p).color(); }

    /** All right is perfect. Every wrong, missing or extra part costs; more than four off is no potion at all. */
    public static Result judge(List<ItemStack> in, int fire) {
        Map<String, Integer> have = new LinkedHashMap<>(); for (ItemStack s : in) if (!s.isEmpty()) have.merge(part(s), 1, Integer::sum); Brew best = null; int least = 99, most = 0;
        for (Brew b : ALL.values()) {
            int off = 0, right = 0; for (var e : b.parts.entrySet()) { int h = have.getOrDefault(e.getKey(), 0); right += Math.min(h, e.getValue()); off += Math.abs(h - e.getValue()); } for (var e : have.entrySet()) if (!b.parts.containsKey(e.getKey())) off += e.getValue();
            if (right * 2 < b.size() || off > 4) continue; if (off < least || off == least && right > most) { best = b; least = off; most = right; }
        }
        if (best == null) return new Result(null, Kitchen.POOR, fire); int q = least == 0 ? Kitchen.PERFECT : least == 1 ? Kitchen.GOOD : least == 2 ? Kitchen.NEUTRAL : Kitchen.POOR; return new Result(best, q, fire);
    }
    private static final double[] LASTS = {.15, .5, 1, 1.5, 2};
    /** the finished bottle for a recipe */
    public static ItemStack make(Result r, ItemStack boost) {
        List<MobEffectInstance> l = new ArrayList<>(); if (r.brew == null) { l.add(new MobEffectInstance(MobEffects.CONFUSION, 200)); return bottle("murky", l, 0x5a5a3c, Kitchen.POOR, boost); }
        Brew b = r.brew; boolean better = r.fire == ROAR && r.quality < Kitchen.PERFECT; int q = better ? r.quality + 1 : r.quality, up = (r.fire == ROAR && !better ? 1 : 0) + ((b.seconds == 0 ? q >= Kitchen.EXCELLENT : q == Kitchen.PERFECT) ? 1 : 0); double t = b.seconds * 20 * LASTS[q]; if (boost.is(Items.GLOWSTONE_DUST)) { up++; if (b.most > 0) t /= 2; } if (boost.is(Items.REDSTONE)) t *= 2; if (r.fire == SLOW) t *= 1.5;
        l.add(new MobEffectInstance(b.effect, b.seconds == 0 ? 1 : (int) t, Math.min(up, b.most))); if (q == Kitchen.POOR) l.add(new MobEffectInstance(MobEffects.CONFUSION, 200)); ItemStack s = bottle(b.name, l, b.effect.value().getColor(), q, boost); s.set(HungryMimics.BREW.get(), b.name); return s;
    }
    /** All effects of the potions in one bottle. Of the same effect the higher level stays; equal levels add their time together. */
    public static ItemStack mix(List<ItemStack> in, ItemStack boost, int fire) {
        double t = Math.pow(2, in.stream().filter(Brews::honey).count()) * (fire == SLOW ? 1.5 : fire == ROAR ? 1.25 : 1); List<ItemStack> potions = in.stream().filter(Brews::potion).toList();
        if (potions.size() == 1) { ItemStack p = potions.get(0), s = boost.is(Items.GUNPOWDER) || boost.is(Items.DRAGON_BREATH) ? p.transmuteCopy(boost.is(Items.GUNPOWDER) ? Items.SPLASH_POTION : Items.LINGERING_POTION, 1) : p.copyWithCount(1); List<MobEffectInstance> l = new ArrayList<>(); inside(p).getAllEffects().forEach(e -> l.add(longer(e, t))); Component name = p.getHoverName(); s.set(DataComponents.POTION_CONTENTS, new PotionContents(Optional.empty(), Optional.of(inside(p).getColor() & 0xFFFFFF), List.copyOf(l))); s.set(DataComponents.ITEM_NAME, boost.is(Items.GUNPOWDER) || boost.is(Items.DRAGON_BREATH) ? Component.translatable("brew.hungrymimics." + (boost.is(Items.GUNPOWDER) ? "splash" : "cloud"), name) : name.copy()); return s; }
        Mixtures.Mixture own = special(potions);
        Map<Holder<MobEffect>, MobEffectInstance> all = new LinkedHashMap<>(); int r = 0, g = 0, b = 0, n = 0;
        for (ItemStack s : in) if (potion(s)) { int c = color(s); r += c >> 16 & 255; g += c >> 8 & 255; b += c & 255; n++; for (MobEffectInstance e : inside(s).getAllEffects()) all.merge(e.getEffect(), new MobEffectInstance(e), Brews::better); }
        List<MobEffectInstance> l = new ArrayList<>(); if (own != null) l.add(longer(new MobEffectInstance(own.effect(), Mixtures.STEP), t)); all.values().forEach(e -> l.add(longer(e, t))); return bottle(own != null ? own.name() : "mixed", l, own != null ? own.effect().get().getColor() : n == 0 ? 0 : r / n << 16 | g / n << 8 | b / n, own != null || fire == ROAR ? Kitchen.PERFECT : Kitchen.GOOD, boost);
    }
    /** how a special mixture looks when it is done */
    public static ItemStack show(Mixtures.Mixture m) { return mix(List.of(make(new Result(ALL.get(m.one()), Kitchen.PERFECT), ItemStack.EMPTY), make(new Result(ALL.get(m.two()), Kitchen.PERFECT), ItemStack.EMPTY)), ItemStack.EMPTY, PLAIN); }
    private static MobEffectInstance longer(MobEffectInstance e, double t) { return e.getEffect().value().isInstantenous() || e.isInfiniteDuration() || e.getDuration() >= HOUR ? new MobEffectInstance(e) : new MobEffectInstance(e.getEffect(), (int) Math.min(HOUR, e.getDuration() * t), e.getAmplifier(), e.isAmbient(), e.isVisible(), e.showIcon()); }
    /** what exactly two Perfect potions of ours become, or null */
    public static Mixtures.Mixture special(List<ItemStack> potions) { if (potions.size() != 2) return null; Mixtures.Mixture m = pair(potions); return m != null && potions.stream().allMatch(s -> Mixtures.perfect(s, s.get(HungryMimics.BREW.get()))) ? m : null; }
    /** the same, whatever their quality */
    public static Mixtures.Mixture pair(List<ItemStack> potions) { String a = potions.size() == 2 ? potions.get(0).get(HungryMimics.BREW.get()) : null, b = a == null ? null : potions.get(1).get(HungryMimics.BREW.get()); return b == null ? null : Mixtures.of(a, b); }
    /** can honey do anything for these */
    public static boolean stretches(List<ItemStack> in) { return in.stream().filter(Brews::potion).anyMatch(s -> { for (MobEffectInstance e : inside(s).getAllEffects()) if (!e.getEffect().value().isInstantenous() && !e.isInfiniteDuration() && e.getDuration() < HOUR) return true; return false; }); }
    private static final int MOST_TIME = 20 * 60 * 20;
    private static MobEffectInstance better(MobEffectInstance a, MobEffectInstance b) { if (a.getAmplifier() != b.getAmplifier()) return a.getAmplifier() > b.getAmplifier() ? a : b; if (a.getEffect().value().isInstantenous() || a.isInfiniteDuration()) return a; if (b.isInfiniteDuration()) return b; return new MobEffectInstance(a.getEffect(), Math.max(Math.max(a.getDuration(), b.getDuration()), Math.min(MOST_TIME, a.getDuration() + b.getDuration())), a.getAmplifier()); }
    private static ItemStack bottle(String name, List<MobEffectInstance> l, int color, int q, ItemStack boost) {
        boolean cloud = boost.is(Items.DRAGON_BREATH), splash = boost.is(Items.GUNPOWDER); ItemStack s = new ItemStack(cloud ? Items.LINGERING_POTION : splash ? Items.SPLASH_POTION : Items.POTION); s.set(DataComponents.POTION_CONTENTS, new PotionContents(Optional.empty(), Optional.of(color), List.copyOf(l)));
        Component n = Component.translatable("brew.hungrymimics." + name); s.set(DataComponents.ITEM_NAME, cloud || splash ? Component.translatable("brew.hungrymimics." + (cloud ? "cloud" : "splash"), n) : n); s.set(HungryMimics.QUALITY.get(), q); List<Component> lore = new ArrayList<>(); lore.add(Component.translatable("quality.hungrymimics." + q).withStyle(x -> x.withItalic(false).withColor(MealItem.LOOK[q]))); if (Mixtures.ALL.containsKey(name)) lore.add(Component.translatable("mixture.hungrymimics." + name).withStyle(x -> x.withItalic(false).withColor(net.minecraft.ChatFormatting.GRAY)));
        s.set(DataComponents.LORE, new ItemLore(lore)); return s;
    }
    private Brews() { }
}
