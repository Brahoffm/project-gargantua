package com.daworld.conjunction.compat;

import com.daworld.conjunction.*;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** In JEI: what makes a star, how stars merge, and which star gives a thing. */
@JeiPlugin
public final class Jei implements IModPlugin {
    public record Page(List<ItemStack> in, List<ItemStack> with, ItemStack out, Kinds.Drop gives) { }
    static final RecipeType<Page> MAKE = RecipeType.create(Conjunction.MODID, "collide", Page.class), GIVE = RecipeType.create(Conjunction.MODID, "gives", Page.class);
    @Override public ResourceLocation getPluginUid() { return Conjunction.rl("jei"); }
    @Override public void registerItemSubtypes(ISubtypeRegistration r) {
        r.registerSubtypeInterpreter(Conjunction.STAR_ITEM.get(), new ISubtypeInterpreter<ItemStack>() {
            @Override public Object getSubtypeData(ItemStack s, UidContext c) { Star q = Star.of(s); return q == null ? null : q.kind() + "/" + q.twin() + "/" + q.rank(); }
            @Override public String getLegacyStringSubtypeInfo(ItemStack s, UidContext c) { Object o = getSubtypeData(s, c); return o == null ? "" : o.toString(); }
        });
    }
    /** every page of the collider */
    public static List<Page> collisions() {
        List<Page> l = new ArrayList<>(); for (var k : Kinds.all().values()) l.add(new Page(List.of(new ItemStack(k.make(), k.count())), Conjunction.CATALYSTS.stream().filter(c -> c.get().tier >= k.tier()).map(c -> new ItemStack(c.get())).toList(), Star.stack(k.id(), 1), null));
        for (int r = 1; r < Star.TOP; r++) for (var k : Kinds.all().values()) l.add(new Page(List.of(Star.stack(k.id(), r)), List.of(Star.stack(k.id(), r)), Star.stack(k.id(), r + 1), null));
        l.add(new Page(List.of(Star.stack("diamond", 1)), List.of(Star.stack("gold", 1)), Star.stack(new Star("diamond", 1, 0, "gold")), null)); return l;
    }
    public static List<Page> gifts() { List<Page> l = new ArrayList<>(); for (var k : Kinds.all().values()) if (!k.id().equals("wishing")) for (int i = 0; i < k.drops().size(); i++) l.add(new Page(List.of(Star.stack(new Star(k.id(), 1, i, ""))), List.of(), new ItemStack(k.drops().get(i).item()), k.drops().get(i))); return l; }
    @Override public void registerCategories(IRecipeCategoryRegistration r) { IGuiHelper g = r.getJeiHelpers().getGuiHelper(); r.addRecipeCategories(new Cat(MAKE, "jei.collide", new ItemStack(Conjunction.COLLIDER_ITEM.get()), g), new Cat(GIVE, "jei.gives", new ItemStack(Conjunction.HEART_ITEM.get()), g)); }
    @Override public void registerRecipes(IRecipeRegistration r) { r.addRecipes(MAKE, collisions()); r.addRecipes(GIVE, gifts()); }
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration r) { r.addRecipeCatalyst(new ItemStack(Conjunction.COLLIDER_ITEM.get()), MAKE); r.addRecipeCatalyst(new ItemStack(Conjunction.HEART_ITEM.get()), GIVE); }

    static final class Cat implements IRecipeCategory<Page> {
        private static final ResourceLocation BG = Conjunction.rl("textures/gui/jei.png"); private final RecipeType<Page> type; private final String name; private final IDrawable icon; private final IDrawableStatic slot;
        Cat(RecipeType<Page> t, String n, ItemStack i, IGuiHelper g) { type = t; name = n; icon = g.createDrawableItemStack(i); slot = g.getSlotDrawable(); }
        @Override public RecipeType<Page> getRecipeType() { return type; }
        @Override public Component getTitle() { return Component.translatable("conjunction." + name); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return 170; }
        @Override public int getHeight() { return 40; }
        @Override public void setRecipe(IRecipeLayoutBuilder b, Page p, IFocusGroup f) {
            boolean make = type == MAKE; b.addSlot(RecipeIngredientRole.INPUT, make ? 14 : 30, 12).setBackground(slot, -1, -1).addItemStacks(p.in); if (make) b.addSlot(RecipeIngredientRole.INPUT, 64, 12).setBackground(slot, -1, -1).addItemStacks(p.with);
            b.addSlot(RecipeIngredientRole.OUTPUT, make ? 138 : 66, 12).setBackground(slot, -1, -1).addItemStack(p.out);
        }
        @Override public void draw(Page p, IRecipeSlotsView v, GuiGraphics g, double mx, double my) {
            g.blit(BG, 0, 0, 0, 0, 170, 40, 512, 256); var font = Minecraft.getInstance().font; boolean make = type == MAKE; int c = 0xFFE9AE4A;
            if (make) { for (int k = 0; k < 15; k++) { int y = 20 + (int) Math.round(Math.sin(k * .8) * 3); g.fill(33 + k * 2, y, 34 + k * 2, y + 1, c); g.fill(33 + k * 2, 40 - y, 34 + k * 2, 41 - y, 0xFFB58CFF); } g.fill(90, 19, 128, 21, c); for (int k = 0; k < 4; k++) g.fill(128 + k, 17 + k, 129 + k, 23 - k, c); }
            else { g.fill(50, 19, 58, 21, c); for (int k = 0; k < 4; k++) g.fill(58 + k, 17 + k, 59 + k, 23 - k, c); var l = font.split(Component.translatable("conjunction.jei.each", StarItem.num(p.gives.hourly())), 82); for (int i = 0; i < l.size(); i++) g.drawString(font, l.get(i), 87, 21 - l.size() * 5 + i * 10, 0xFFD9CFF2, false); }
        }
    }
}
