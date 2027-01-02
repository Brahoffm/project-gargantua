package com.daworld.ironstar.client;

import com.daworld.ironstar.compat.JeiMachines;
import com.daworld.ironstar.machine.Making;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.*;

/** Recipes straight from the game, for a pack without JEI: crafting, furnaces and the machines of this mod. */
final class PlainRows implements Recipes.Source {
    private static ItemStack machine(Recipe<?> r) { return r instanceof Making m ? new ItemStack(JeiMachines.of(m.kind())) : r instanceof AbstractCookingRecipe c ? c.getToastSymbol() : new ItemStack(Items.CRAFTING_TABLE); }
    private static Component name(Recipe<?> r) { return r instanceof Making m ? Ui.tr("jei." + m.kind().id) : machine(r).getHoverName(); }
    private static boolean known(Recipe<?> r) { return r instanceof Making || r instanceof AbstractCookingRecipe || r instanceof CraftingRecipe && !r.isSpecial(); }
    private static ItemStack bucket(FluidStack f) { return f.isEmpty() ? ItemStack.EMPTY : new ItemStack(f.getFluid().getBucket()); }
    private static Recipes.Cell cell(List<ItemStack> l, int x, int y) { return new Recipes.Cell(l, FluidStack.EMPTY, x, y, null, null); }
    private static Recipes.Cell cell(FluidStack f) { return new Recipes.Cell(List.of(), f, 0, 0, null, null); }
    private static List<ItemStack> out(Recipe<?> r) { return r instanceof Making m ? List.of(m.result(), m.extra(), bucket(m.pours()), bucket(m.also())) : List.of(r.getResultItem(Minecraft.getInstance().level.registryAccess())); }

    private static boolean fits(Recipe<?> r, ItemStack s, Recipes.Ask ask) {
        return switch (ask) {
            case MAKE -> out(r).stream().anyMatch(o -> o.is(s.getItem())); case HERE -> machine(r).is(s.getItem());
            case USED -> r.getIngredients().stream().anyMatch(i -> !i.isEmpty() && i.test(s)) || r instanceof Making m && m.liquids().stream().anyMatch(q -> Arrays.stream(q.getFluids()).anyMatch(f -> bucket(f).is(s.getItem())));
        };
    }
    @Override public List<Recipes.Line> find(ItemStack s, Recipes.Ask ask, List<String> pages) {
        var level = Minecraft.getInstance().level; if (level == null) return List.of(); Map<String, List<Recipes.Line>> all = new LinkedHashMap<>();
        for (RecipeHolder<?> h : level.getRecipeManager().getOrderedRecipes()) {
            Recipe<?> r = h.value(); if (!known(r) || (pages == null ? !fits(r, s, ask) : !(r instanceof Making m && pages.contains("ironstar:" + m.kind().id)))) continue;
            all.computeIfAbsent(name(r).getString(), k -> new ArrayList<>(List.of(new Recipes.Head(name(r), machine(r))))).add(row(r));
        }
        return all.values().stream().flatMap(List::stream).toList();
    }
    private static Recipes.Row row(Recipe<?> r) {
        List<Recipes.Cell> in = new ArrayList<>(), out = new ArrayList<>();
        if (r instanceof Making m) {
            m.in().forEach(i -> in.add(cell(List.of(i.getItems()), 0, 0))); m.liquids().forEach(q -> { if (q.getFluids().length > 0) in.add(cell(q.getFluids()[0])); });
            if (!m.result().isEmpty()) out.add(cell(List.of(m.result()), 0, 0)); if (!m.extra().isEmpty()) out.add(new Recipes.Cell(List.of(m.extra()), FluidStack.EMPTY, 0, 0, Math.round(m.chance() * 100) + "%", null));
            if (!m.pours().isEmpty()) out.add(cell(m.pours())); if (!m.also().isEmpty()) out.add(cell(m.also())); return new Recipes.Row(in, out, false, List.of(name(r)));
        }
        var l = r.getIngredients(); boolean grid = r instanceof CraftingRecipe; int cols = r instanceof ShapedRecipe s ? s.getWidth() : 3;
        if (grid) for (int k = 0; k < 9; k++) { int n = k % 3 < cols ? k / 3 * cols + k % 3 : 99; in.add(cell(n < l.size() ? List.of(l.get(n).getItems()) : List.of(), k % 3 * 18, k / 3 * 18)); } else l.forEach(i -> in.add(cell(List.of(i.getItems()), 0, 0)));
        out.add(cell(out(r), 0, 0)); return new Recipes.Row(in, out, grid, List.of(name(r)));
    }
    @Override public Component madeIn(ItemStack s) { return find(s, Recipes.Ask.MAKE, null).stream().filter(l -> l instanceof Recipes.Head).map(l -> ((Recipes.Head) l).name()).findFirst().orElse(null); }
}
