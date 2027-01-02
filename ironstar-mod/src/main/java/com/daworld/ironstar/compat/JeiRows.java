package com.daworld.ironstar.compat;

import com.daworld.ironstar.client.Names;
import com.daworld.ironstar.client.Recipes;
import com.daworld.ironstar.client.Recipes.*;
import com.daworld.ironstar.machine.Making;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.*;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.vanilla.IJeiIngredientInfoRecipe;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.*;
import java.util.regex.Pattern;

/** The recipes that JEI knows, for our own window: those of our mods and the game's in our look, those of other mods the way their authors draw them. */
final class JeiRows implements Recipes.Source {
    private static final Set<String> ROWS = Set.of("smelting", "blasting", "smoking", "campfire_cooking", "stonecutting", "smithing"); private static final Pattern CHANCE = Pattern.compile("(\\d+(?:[.,]\\d+)?) ?%");
    private final IJeiRuntime rt; private final Map<net.minecraft.world.item.Item, Optional<Component>> where = new HashMap<>();
    JeiRows(IJeiRuntime rt) { this.rt = rt; }

    private static RecipeIngredientRole role(Ask a) { return switch (a) { case MAKE -> RecipeIngredientRole.OUTPUT; case HERE -> RecipeIngredientRole.CATALYST; case USED -> RecipeIngredientRole.INPUT; }; }
    private IFocus<ItemStack> focus(ItemStack s, Ask a) { return rt.getJeiHelpers().getFocusFactory().createFocus(role(a), VanillaTypes.ITEM_STACK, s); }
    private List<IRecipeCategory<?>> pages(ItemStack s, Ask a, List<String> only) {
        boolean ours = Names.own(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace());      // what is ours comes from our machines first, and only then out of its block or nuggets
        var m = rt.getRecipeManager(); return only == null ? m.createRecipeCategoryLookup().limitFocus(List.of(focus(s, a))).get().filter(c -> !c.getRecipeType().getUid().getPath().startsWith("tag_recipes")).sorted(Comparator.comparingInt(c -> c.getRecipeType().getRecipeClass() == Fills.class ? 2 : a == Ask.MAKE && ours && Names.own(c.getRecipeType().getUid().getNamespace()) ? 0 : 1)).toList() : only.stream().flatMap(p -> m.getRecipeType(ResourceLocation.parse(p)).<IRecipeCategory<?>>map(t -> m.getRecipeCategory(t)).stream()).toList();
    }
    private ItemStack machine(IRecipeCategory<?> c) { return rt.getRecipeManager().createRecipeCatalystLookup(c.getRecipeType()).getItemStack().findFirst().orElse(ItemStack.EMPTY); }
    /** the game's pages by their block, ours by their own name, since some of our machines share a block */
    private Component title(IRecipeCategory<?> c) { ItemStack s = c.getRecipeType().getUid().getNamespace().equals("minecraft") ? machine(c) : ItemStack.EMPTY; return s.isEmpty() ? c.getTitle() : s.getHoverName(); }

    @Override public List<Line> find(ItemStack s, Ask ask, List<String> only) {
        List<Line> l = new ArrayList<>(); try { for (var c : pages(s, ask, only)) page(c, s, ask, only, l); } catch (RuntimeException e) { oops("a list of recipes", e); } return l;
    }
    private <T> void page(IRecipeCategory<T> c, ItemStack s, Ask ask, List<String> only, List<Line> l) {
        var m = rt.getRecipeManager(); var id = c.getRecipeType().getUid(); var look = m.createRecipeLookup(c.getRecipeType()); if (only == null && ask != Ask.HERE) look = look.limitFocus(List.of(focus(s, ask))); List<T> all = look.get().filter(r -> ask != Ask.HERE || !(r instanceof Fills q) || q.from().is(s.getItem())).toList();      // a machine fills buckets only with its own
        if (all.isEmpty()) return;
        // what is found or explained is a text
        if (all.getFirst() instanceof IJeiIngredientInfoRecipe) { if (ask == Ask.MAKE) for (T r : all) { MutableComponent t = Component.empty(); for (var p : ((IJeiIngredientInfoRecipe) r).getDescription()) { if (!t.getSiblings().isEmpty()) t.append(" "); p.visit((st, x) -> { t.append(Component.literal(x).withStyle(st.withColor((net.minecraft.network.chat.TextColor) null))); return Optional.empty(); }, Style.EMPTY); } l.add(new Note(t)); } return; }
        l.add(new Head(title(c), machine(c))); IFocusGroup f = only != null || ask == Ask.HERE ? rt.getJeiHelpers().getFocusFactory().getEmptyFocusGroup() : rt.getJeiHelpers().getFocusFactory().createFocusGroup(List.of(focus(s, ask)));
        boolean game = id.getNamespace().equals("minecraft"), grid = game && id.getPath().equals("crafting");
        for (T r : all) {
            if (grid) l.add(new Later(62, () -> row(c, r, f))); else if (game && ROWS.contains(id.getPath())) l.add(new Later(24, () -> row(c, r, f)));
            else if (Names.own(id.getNamespace())) { Line q = row(c, r, f); if (!(q instanceof Note)) l.add(q); }      // ours are few, and not all the same height
            else { int h = Math.round(c.getHeight() * Math.min(1, 198f / Math.max(1, c.getWidth()))) + 8; l.add(new Later(h, () -> theirs(c, r, f))); }
        }
        if (l.getLast() instanceof Head) l.removeLast();
    }
    private <T> IRecipeLayoutDrawable<T> layout(IRecipeCategory<T> c, T r, IFocusGroup f) { try { return rt.getRecipeManager().createRecipeLayoutDrawable(c, r, f).orElse(null); } catch (RuntimeException e) { oops(c.getRecipeType().getUid().toString(), e); return null; } }
    private <T> Line row(IRecipeCategory<T> c, T r, IFocusGroup f) {
        var d = layout(c, r, f); if (d == null) return new Note(Component.empty()); List<Cell> in = new ArrayList<>(), out = new ArrayList<>(); List<IRecipeSlotDrawable> slots = new ArrayList<>(); boolean own = c.getRecipeType().getUid().getNamespace().equals("ironstar");
        for (IRecipeSlotView v : d.getRecipeSlotsView().getSlotViews()) if (v instanceof IRecipeSlotDrawable q && v.getRole() != RecipeIngredientRole.RENDER_ONLY) slots.add(q);
        List<IRecipeSlotDrawable> ins = slots.stream().filter(q -> q.getRole() != RecipeIngredientRole.OUTPUT).toList(); int left = ins.stream().mapToInt(q -> q.getRect().getX()).min().orElse(0), top = ins.stream().mapToInt(q -> q.getRect().getY()).min().orElse(0);
        boolean grid = ins.size() >= 9 && ins.stream().map(q -> q.getRect().getY()).distinct().count() > 2;
        for (var q : slots) {
            boolean o = q.getRole() == RecipeIngredientRole.OUTPUT; var items = q.getItemStacks().toList(); var wet = items.isEmpty() ? q.getIngredients(NeoForgeTypes.FLUID_STACK).findFirst().orElse(FluidStack.EMPTY) : FluidStack.EMPTY; if (items.isEmpty() && wet.isEmpty() && (o || !grid)) continue;
            String mark = null; if (o && r instanceof Making m && !m.extra().isEmpty() && ItemStack.isSameItem(items.isEmpty() ? ItemStack.EMPTY : items.getFirst(), m.extra()) && m.chance() < 1) mark = Math.round(m.chance() * 100) + "%"; else if (o && !own && !items.isEmpty() && Names.own(c.getRecipeType().getUid().getNamespace())) mark = chance(q, items.getFirst());
            (o ? out : in).add(new Cell(items, wet, q.getRect().getX() - left, q.getRect().getY() - top, mark, items.isEmpty() && wet.isEmpty() ? null : () -> tip(q)));
        }
        List<Component> how = new ArrayList<>(List.of(title(c))); if (r instanceof Making m && m.kind() != Making.Kind.BENCH) how.add(m.kind() == Making.Kind.CRUSHER ? Component.translatable("ironstar.jei.turns", m.time()) : Component.translatable("ironstar.jei.seconds", m.time() / 20)); return new Row(in, out, grid, how);
    }
    /** what our own pages write into a tooltip about how likely something is */
    private static String chance(IRecipeSlotDrawable q, ItemStack s) { int known = net.minecraft.client.gui.screens.Screen.getTooltipFromItem(net.minecraft.client.Minecraft.getInstance(), s).size(); var t = tip(q); for (int k = Math.min(known, t.size()); k < t.size(); k++) { var m = CHANCE.matcher(t.get(k).getString()); if (m.find()) return m.group(1) + "%"; } return null; }
    private static List<Component> tip(IRecipeSlotDrawable q) { try { return q.getTooltip(); } catch (RuntimeException e) { oops("a tooltip", e); return List.of(); } }

    private <T> Line theirs(IRecipeCategory<T> c, T r, IFocusGroup f) {
        var d = layout(c, r, f); if (d == null) return new Note(Component.empty()); d.setPosition(0, 0);
        return new Native() {
            private boolean bad; private long tick;
            @Override public int wide() { return c.getWidth(); } @Override public int high() { return c.getHeight(); }
            @Override public void draw(GuiGraphics g, double mx, double my) { if (bad) return; long now = net.minecraft.Util.getMillis() / 50; try { if (now != tick) { tick = now; d.tick(); } d.drawRecipe(g, (int) mx, (int) my); } catch (RuntimeException e) { bad = true; oops(c.getRecipeType().getUid().toString(), e); } }
            private Optional<IRecipeSlotDrawable> slot(double mx, double my) { return d.getSlotUnderMouse(mx, my).map(q -> q.slot()); }
            @Override public ItemStack at(double mx, double my) { return slot(mx, my).map(q -> q.getDisplayedItemStack().orElseGet(() -> q.getDisplayedIngredient(NeoForgeTypes.FLUID_STACK).map(w -> new ItemStack(w.getFluid().getBucket())).orElse(ItemStack.EMPTY))).orElse(ItemStack.EMPTY); }
            @Override public List<Component> tip(double mx, double my) { return slot(mx, my).map(JeiRows::tip).orElse(List.of()); }
        };
    }
    @Override public Component madeIn(ItemStack s) { return where.computeIfAbsent(s.getItem(), k -> { try { return pages(s, Ask.MAKE, null).stream().filter(c -> !c.getRecipeType().equals(mezz.jei.api.constants.RecipeTypes.INFORMATION)).map(this::title).findFirst(); } catch (RuntimeException e) { oops("where it is made", e); return Optional.empty(); } }).orElse(null); }
    @Override public boolean book(ItemStack s, Ask ask, List<String> only) {
        if (only == null) rt.getRecipesGui().show(focus(s, ask)); else rt.getRecipesGui().showTypes(only.stream().flatMap(p -> rt.getRecipeManager().getRecipeType(ResourceLocation.parse(p)).<RecipeType<?>>map(t -> t).stream()).toList()); return true;
    }
    private static final Set<String> SAID = new HashSet<>();
    private static void oops(String what, Throwable e) { if (SAID.add(what)) com.mojang.logging.LogUtils.getLogger().error("our recipe window can't show {}", what, e); }
}
