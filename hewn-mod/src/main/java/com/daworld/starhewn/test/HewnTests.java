package com.daworld.starhewn.test;

import com.daworld.starhewn.Hewn;
import com.google.gson.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** That every block can be made, mined, seen and turned back. */
@GameTestHolder(Hewn.MODID)
@PrefixGameTestTemplate(false)
public final class HewnTests {
    private static void check(GameTestHelper h, List<String> bad, String done) { com.mojang.logging.LogUtils.getLogger().info("HEWN {}", done); if (!bad.isEmpty()) h.fail(bad.size() + " wrong: " + bad.subList(0, Math.min(12, bad.size()))); h.succeed(); }
    private static JsonElement read(String p) { try (var s = HewnTests.class.getResourceAsStream(p)) { return s == null ? null : JsonParser.parseReader(new InputStreamReader(s, StandardCharsets.UTF_8)); } catch (IOException e) { throw new UncheckedIOException(e); } }
    private static void models(JsonElement e, Set<String> out) { if (e.isJsonObject()) for (var x : e.getAsJsonObject().entrySet()) { if (x.getKey().equals("model") || x.getKey().equals("parent")) out.add(x.getValue().getAsString()); else models(x.getValue(), out); } else if (e.isJsonArray()) e.getAsJsonArray().forEach(x -> models(x, out)); }
    private static String at(String kind, String id, String end) { var r = ResourceLocation.parse(id); return "/assets/" + r.getNamespace() + "/" + kind + "/" + r.getPath() + end; }

    /** every state has a model, every model its pictures, every block a name */
    @GameTest(template = "arena") public static void looks(GameTestHelper h) {
        List<String> bad = new ArrayList<>(); var names = read("/assets/starhewn/lang/en_us.json").getAsJsonObject(); int pics = 0;
        for (var e : Hewn.B.entrySet()) { String n = e.getKey(); if (!names.has("block.starhewn." + n)) bad.add("no name " + n); Set<String> m = new HashSet<>(); JsonElement s = read(at("blockstates", "starhewn:" + n, ".json")), i = read(at("models/item", "starhewn:" + n, ".json")); if (s == null || i == null) { bad.add("no state or item " + n); continue; } models(s, m); models(i, m);
            if (s.getAsJsonObject().has("variants")) { var v = s.getAsJsonObject().getAsJsonObject("variants"); long want = e.getValue().get() instanceof StairBlock ? 40 : e.getValue().get() instanceof SlabBlock || e.getValue().get() instanceof RotatedPillarBlock ? 3 : 1; if (v.size() != want) bad.add(n + " has " + v.size() + " variants"); }
            for (String q : m) { if (q.startsWith("minecraft:")) continue; JsonElement o = read(at("models", q, ".json")); if (o == null) { bad.add("no model " + q + " for " + n); continue; } var t = o.getAsJsonObject().getAsJsonObject("textures"); if (t != null) for (var x : t.entrySet()) { pics++; String p = x.getValue().getAsString(); if (!p.startsWith("#") && HewnTests.class.getResource(at("textures", p, ".png")) == null) bad.add("no picture " + p); } } }
        check(h, bad, Hewn.B.size() + " blocks, " + pics + " pictures looked up");
    }
    /** each drops itself, a double slab two, and needs a pickaxe */
    @GameTest(template = "arena") public static void drops(GameTestHelper h) {
        List<String> bad = new ArrayList<>(); var l = h.getLevel(); BlockPos p = h.absolutePos(new BlockPos(2, 2, 2)); ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
        for (var e : Hewn.B.entrySet()) { Block b = e.getValue().get(); var s = b.defaultBlockState(); int want = 1; if (b instanceof SlabBlock) { s = s.setValue(SlabBlock.TYPE, SlabType.DOUBLE); want = 2; } var d = Block.getDrops(s, l, p, null, null, pick);
            if (d.size() != 1 || !d.getFirst().is(b.asItem()) || d.getFirst().getCount() != want) bad.add(e.getKey() + " drops " + d); if (!s.is(BlockTags.MINEABLE_WITH_PICKAXE) || !pick.isCorrectToolForDrops(s)) bad.add(e.getKey() + " no pickaxe");
            if (b instanceof StairBlock != s.is(BlockTags.STAIRS) || b instanceof SlabBlock != s.is(BlockTags.SLABS) || b instanceof WallBlock != s.is(BlockTags.WALLS)) bad.add(e.getKey() + " tags"); }
        check(h, bad, "drops of " + Hewn.B.size());
    }
    /** the stonecutter makes every one from the plain block, turns full blocks back into it, and offers nothing twice */
    @GameTest(template = "arena") public static void cutting(GameTestHelper h) {
        List<String> bad = new ArrayList<>(); var m = h.getLevel().getRecipeManager(); var reg = h.getLevel().registryAccess(); Map<Item, Map<Item, Integer>> from = new HashMap<>(); int[] n = {0};
        for (var r : m.getAllRecipesFor(RecipeType.STONECUTTING)) { ItemStack out = r.value().getResultItem(reg); boolean ours = r.id().getNamespace().equals("starhewn"); if (ours) n[0]++; for (ItemStack i : r.value().getIngredients().getFirst().getItems()) { boolean of = ours || BuiltInRegistries.ITEM.getKey(i.getItem()).getNamespace().equals("starhewn"); if (from.computeIfAbsent(i.getItem(), k -> new HashMap<>()).put(out.getItem(), out.getCount()) != null && of) bad.add(r.id() + " again"); } }
        Map<Item, Item> plain = new HashMap<>(); List<String> all = new ArrayList<>(); for (String s : Hewn.STONES) all.add(s.equals("meteorite") ? "stellarores:meteorite" : List.of("husk", "bog", "cinder").contains(s) ? "ironstar:" + s + "_bricks" : "ironstar:" + s); for (String[] k : new String[][]{Hewn.METALS, Hewn.GEMS}) for (String s : k) all.add((List.of("silicon", "charcoal").contains(s) ? "starlinks:" : "stellarores:") + s + "_block");
        for (String s : all) { Item i = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(s)).orElse(null); if (i == null || !from.containsKey(i)) { bad.add("nothing from " + s); continue; } from.get(i).forEach((o, c) -> { if (BuiltInRegistries.ITEM.getKey(o).getNamespace().equals("starhewn")) { if (plain.put(o, i) != null) bad.add(o + " from two"); if (c != (Block.byItem(o) instanceof SlabBlock ? 2 : 1)) bad.add(o + " x" + c); } }); }
        for (var e : Hewn.B.entrySet()) { Item i = e.getValue().get().asItem(), p = plain.get(i); Block b = e.getValue().get(); if (p == null) { bad.add("cannot be cut: " + e.getKey()); continue; } boolean part = b instanceof SlabBlock || b instanceof StairBlock || b instanceof WallBlock; if (part ? from.containsKey(i) : !Integer.valueOf(1).equals(from.getOrDefault(i, Map.of()).get(p))) bad.add(e.getKey() + (part ? " can be cut again" : " does not go back")); }
        check(h, bad, n[0] + " stonecutter recipes, " + all.size() + " plain blocks");
    }
    /** in the crafting grid each of ours gives just the one thing */
    @GameTest(template = "arena") public static void crafting(GameTestHelper h) {
        List<String> bad = new ArrayList<>(); var m = h.getLevel().getRecipeManager(); int n = 0;
        for (var r : m.getAllRecipesFor(RecipeType.CRAFTING)) { if (!r.id().getNamespace().equals("starhewn") || !(r.value() instanceof ShapedRecipe s)) continue; n++; List<ItemStack> l = new ArrayList<>(); for (Ingredient i : s.getIngredients()) l.add(i.isEmpty() ? ItemStack.EMPTY : i.getItems()[0].copyWithCount(1));
            var a = m.getRecipesFor(RecipeType.CRAFTING, CraftingInput.of(s.getWidth(), s.getHeight(), l), h.getLevel()); if (a.size() != 1) bad.add(a.stream().map(RecipeHolder::id).toList().toString()); }
        check(h, bad, n + " crafting recipes");
    }
    /** with Rechiseled its chisel knows every full block, slab and stair of ours. Asked by name, so that we do not need that mod to build */
    @GameTest(template = "arena", timeoutTicks = 200) public static void chisel(GameTestHelper h) {
        if (!ModList.get().isLoaded("rechiseled")) { check(h, List.of(), "chisel: Rechiseled is not here"); return; } List<String> bad = new ArrayList<>(); int n = 0;
        try {
            Class<?> c = Class.forName("com.supermartijn642.rechiseled.api.chiseling.ChiselingRecipeManager"); Object man = c.getMethod("get", net.minecraft.world.level.LevelReader.class).invoke(null, h.getLevel()); var find = c.getMethod("getRecipeForItem", net.minecraft.world.level.ItemLike.class);
            for (var e : Hewn.B.entrySet()) { if (e.getValue().get() instanceof WallBlock) continue; Item i = e.getValue().get().asItem(); Object r = find.invoke(man, i); if (r == null) bad.add(e.getKey()); else n++; }
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        check(h, bad, "chisel knows " + n);
    }
}
