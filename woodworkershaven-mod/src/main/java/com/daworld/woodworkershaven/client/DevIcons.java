package com.daworld.woodworkershaven.client;

import com.daworld.woodworkershaven.*;
import com.google.gson.Gson;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;

import java.nio.file.Files;
import java.util.*;

/** Development only: every item of the recipes on a plain ground, and the recipes as the game has them, for the crafting sheets. */
final class DevIcons extends Screen {
    static final int COLS = 14, ROWS = 9, PER = COLS * ROWS; private static final List<ItemStack> ALL = new ArrayList<>();
    private final int page, ground;
    DevIcons(int page, int ground) { super(Component.empty()); this.page = page; this.ground = ground; }
    static int pages() { return (ALL.size() + PER - 1) / PER; }
    private static int of(ItemStack s) { for (int i = 0; i < ALL.size(); i++) if (ItemStack.isSameItemSameComponents(ALL.get(i), s)) return i; ALL.add(s.copyWithCount(1)); return ALL.size() - 1; }
    private static int of(Ingredient i) { return i.isEmpty() ? -1 : of(i.getItems()[0]); }
    static void collect() {
        Minecraft mc = Minecraft.getInstance(); Map<String, Object> out = new LinkedHashMap<>(); List<Object> recipes = new ArrayList<>(), pieces = new ArrayList<>(), names = new ArrayList<>();
        for (var h : mc.level.getRecipeManager().getRecipes()) { if (!h.id().getNamespace().equals("woodworkershaven")) continue; ItemStack r = h.value().getResultItem(mc.level.registryAccess()); int w = h.value() instanceof ShapedRecipe s ? s.getWidth() : 0;
            recipes.add(Map.of("id", h.id().getPath(), "w", w, "in", h.value().getIngredients().stream().map(DevIcons::of).toList(), "out", of(r), "n", r.getCount())); }
        String oak = "minecraft:oak_planks"; Map<String, Integer> wood = new LinkedHashMap<>(); for (String k : new String[]{"plank", "board", "leg", "front"}) wood.put(k, of(WoodworkersHaven.part(k).of(oak, 1))); wood.put("log", of(new ItemStack(Items.OAK_LOG))); wood.put("planks", of(new ItemStack(Items.OAK_PLANKS)));
        for (PieceBlock b : WoodworkersHaven.blocks()) { if (b instanceof WorkBlock) continue; List<int[]> n = new ArrayList<>(); for (Piece.Need q : b.piece.needs()) n.add(new int[]{of(BookScreen.icon(b.piece, q, b.piece.looks())), q.count()}); pieces.add(Map.of("no", b.piece.no, "name", new ItemStack(b).getHoverName().getString(), "room", b.piece.room, "icon", of(new ItemStack(b)), "needs", n)); }
        for (ItemStack s : ALL) names.add(s.getHoverName().getString()); out.put("cols", COLS); out.put("rows", ROWS); out.put("names", names); out.put("wood", wood); out.put("recipes", recipes); out.put("pieces", pieces);
        try { Files.writeString(mc.gameDirectory.toPath().resolve("screenshots/icons.json"), new Gson().toJson(out)); } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float t) { }
    @Override public void render(GuiGraphics g, int mx, int my, float t) {
        g.fill(0, 0, width, height, ground); for (int i = page * PER; i < Math.min(ALL.size(), (page + 1) * PER); i++) { int k = i - page * PER; g.pose().pushPose(); g.pose().translate(k % COLS * 32, k / COLS * 32, 0); g.pose().scale(2, 2, 2); g.renderItem(ALL.get(i), 0, 0); g.pose().popPose(); }
    }
}
