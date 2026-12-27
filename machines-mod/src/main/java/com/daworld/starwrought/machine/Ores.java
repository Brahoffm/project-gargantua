package com.daworld.starwrought.machine;

import com.daworld.starwrought.Starwrought;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What the Star Orrery can take apart. It needs no recipe files: any metal of any mod counts that has a raw form and a dust in the shared c: tags.
 * An item in starwrought:never_spun is left out.
 */
public final class Ores {
    /** how it goes in: how many at a time, how much dust one planet makes of that, and for how many ores it counts */
    public enum Form {
        ORE("ores/", 1, 1, 1), RAW("raw_materials/", 3, 2, 1), BLOCK("storage_blocks/raw_", 1, 6, 3);
        final String tag; public final int need, each, weight;
        Form(String tag, int need, int each, int weight) { this.tag = tag; this.need = need; this.each = each; this.weight = weight; }
    }
    public record Ore(Form form, Item dust) { public ItemStack made(int planets) { return new ItemStack(dust, form.each * planets); } }

    private static final TagKey<Item> NEVER = TagKey.create(Registries.ITEM, Starwrought.rl("never_spun"));
    /** whose dust it is when several mods have one; ours come first, as in the pack's own merge settings */
    private static final List<String> FIRST = List.of("minecraft", "stellarores", "starlinks", "ironstar", "starwrought", "mekanism", "immersiveengineering", "create", "modern_industrialization");
    private static final Map<Item, Optional<Ore>> KNOWN = new ConcurrentHashMap<>();
    /** the tags have been read again */
    public static void forget() { KNOWN.clear(); }

    private static TagKey<Item> tag(String path) { return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path)); }
    private static List<Item> in(String path) { return BuiltInRegistries.ITEM.getTag(tag(path)).map(t -> t.stream().map(h -> h.value()).filter(i -> i != Items.AIR && !new ItemStack(i).is(NEVER)).toList()).orElse(List.of()); }
    private static int rank(Item i) { int k = FIRST.indexOf(BuiltInRegistries.ITEM.getKey(i).getNamespace()); return k < 0 ? FIRST.size() : k; }
    private static Optional<Item> dust(String metal) { return in(Form.RAW.tag + metal).isEmpty() ? Optional.empty() : in("dusts/" + metal).stream().min(java.util.Comparator.comparingInt(Ores::rank).thenComparing(i -> BuiltInRegistries.ITEM.getKey(i))); }

    public static Optional<Ore> of(ItemStack s) { return s.isEmpty() ? Optional.empty() : KNOWN.computeIfAbsent(s.getItem(), i -> find(new ItemStack(i))); }
    private static Optional<Ore> find(ItemStack s) {
        if (s.is(NEVER)) return Optional.empty();
        List<String> tags = s.getTags().map(TagKey::location).filter(t -> t.getNamespace().equals("c")).map(ResourceLocation::getPath).sorted().toList();
        for (Form f : Form.values()) for (String t : tags) if (t.startsWith(f.tag)) { var d = dust(t.substring(f.tag.length())); if (d.isPresent()) return Optional.of(new Ore(f, d.get())); }
        return Optional.empty();
    }

    /** for the recipe pages: everything one metal can go in as */
    public record Page(List<ItemStack> in, Ore ore) { }
    public static List<Page> pages() {
        List<Page> out = new ArrayList<>();
        BuiltInRegistries.ITEM.getTagNames().map(TagKey::location).filter(t -> t.getNamespace().equals("c") && t.getPath().startsWith(Form.RAW.tag)).map(t -> t.getPath().substring(Form.RAW.tag.length())).sorted().forEach(metal -> dust(metal).ifPresent(d -> {
            for (Form f : Form.values()) {
                List<ItemStack> in = in(f.tag + metal).stream().map(i -> new ItemStack(i, f.need)).filter(s -> of(s).filter(o -> o.form == f && o.dust == d).isPresent()).toList();
                if (!in.isEmpty()) out.add(new Page(in, new Ore(f, d)));
            }
        }));
        return out;
    }
}
