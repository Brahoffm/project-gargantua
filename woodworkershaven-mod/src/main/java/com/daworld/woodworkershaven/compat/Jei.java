package com.daworld.woodworkershaven.compat;

import com.daworld.woodworkershaven.Finish;
import com.daworld.woodworkershaven.Piece;
import com.daworld.woodworkershaven.PieceBlock;
import com.daworld.woodworkershaven.WoodworkersHaven;
import com.daworld.woodworkershaven.WorkBlock;
import com.daworld.woodworkershaven.client.BookScreen;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/** JEI: how the parts are made and what goes into every piece. */
@JeiPlugin
public final class Jei implements IModPlugin {
    public record Work(ItemStack on, ItemStack tool, ItemStack from, ItemStack to) { }
    static final RecipeType<PieceBlock> BUILD = RecipeType.create(WoodworkersHaven.MODID, "assembly", PieceBlock.class); static final RecipeType<Work> WORK = RecipeType.create(WoodworkersHaven.MODID, "workshop", Work.class);
    @Override public ResourceLocation getPluginUid() { return WoodworkersHaven.rl("jei"); }
    @Override public void registerItemSubtypes(ISubtypeRegistration r) {
        for (String k : List.of("cloth", "paint", "enamel", "fitting", "top")) r.registerSubtypeInterpreter(WoodworkersHaven.part(k), new mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter<>() {
            @Override public Object getSubtypeData(ItemStack s, mezz.jei.api.ingredients.subtypes.UidContext c) { return Finish.of(s); }
            @Override public String getLegacyStringSubtypeInfo(ItemStack s, mezz.jei.api.ingredients.subtypes.UidContext c) { return Finish.of(s); } });
    }
    @Override public void registerCategories(IRecipeCategoryRegistration r) { IGuiHelper g = r.getJeiHelpers().getGuiHelper(); r.addRecipeCategories(new Workshop(g), new Assembly(g)); }
    @Override public void registerRecipes(IRecipeRegistration r) {
        String oak = "minecraft:oak_planks"; ItemStack horse = new ItemStack(WoodworkersHaven.work("sawhorse")), bench = new ItemStack(WoodworkersHaven.work("carpenters_bench"));
        r.addRecipes(WORK, List.of(new Work(horse, new ItemStack(WoodworkersHaven.SAW.get()), new ItemStack(Items.OAK_LOG), WoodworkersHaven.part("plank").of(oak, WorkBlock.PER_LOG)), new Work(horse, new ItemStack(WoodworkersHaven.SAW.get()), new ItemStack(Items.OAK_PLANKS), WoodworkersHaven.part("plank").of(oak, WorkBlock.PER_BLOCK)),
            new Work(bench, new ItemStack(WoodworkersHaven.PLANE.get()), WoodworkersHaven.part("plank").of(oak, 1), WoodworkersHaven.part("board").of(oak, 1)), new Work(bench, new ItemStack(WoodworkersHaven.CHISEL.get()), WoodworkersHaven.part("plank").of(oak, 1), WoodworkersHaven.part("leg").of(oak, 2)), new Work(bench, new ItemStack(WoodworkersHaven.MALLET.get()), WoodworkersHaven.part("board").of(oak, 2), WoodworkersHaven.part("front").of(oak, 1))));
        r.addRecipes(BUILD, WoodworkersHaven.blocks().stream().filter(b -> !(b instanceof WorkBlock)).toList());
    }
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration r) { r.addRecipeCatalyst(new ItemStack(WoodworkersHaven.work("sawhorse")), WORK); r.addRecipeCatalyst(new ItemStack(WoodworkersHaven.work("carpenters_bench")), WORK); r.addRecipeCatalyst(new ItemStack(WoodworkersHaven.BOOK.get()), BUILD); r.addRecipeCatalyst(new ItemStack(WoodworkersHaven.MALLET.get()), BUILD); }

    private static final class Workshop implements IRecipeCategory<Work> {
        private final IDrawable icon, slot, arrow; Workshop(IGuiHelper g) { icon = g.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(WoodworkersHaven.SAW.get())); slot = g.getSlotDrawable(); arrow = g.getRecipeArrow(); }
        @Override public RecipeType<Work> getRecipeType() { return WORK; } @Override public Component getTitle() { return Component.translatable("woodworkershaven.jei.work"); } @Override public IDrawable getIcon() { return icon; } @Override public int getWidth() { return 140; } @Override public int getHeight() { return 44; }
        @Override public void setRecipe(IRecipeLayoutBuilder b, Work w, IFocusGroup f) { b.addSlot(RecipeIngredientRole.INPUT, 5, 5).setBackground(slot, -1, -1).addItemStack(w.from); b.addSlot(RecipeIngredientRole.CATALYST, 29, 5).setBackground(slot, -1, -1).addItemStack(w.tool); b.addSlot(RecipeIngredientRole.CATALYST, 53, 5).setBackground(slot, -1, -1).addItemStack(w.on); b.addSlot(RecipeIngredientRole.OUTPUT, 114, 5).setBackground(slot, -1, -1).addItemStack(w.to); }
        @Override public void draw(Work w, IRecipeSlotsView v, GuiGraphics g, double x, double y) { arrow.draw(g, 80, 5); g.drawString(Minecraft.getInstance().font, Component.translatable("woodworkershaven.jei.work.how"), 4, 30, 0x5A3A48, false); }
    }
    private static final class Assembly implements IRecipeCategory<PieceBlock> {
        private final IDrawable icon, slot; Assembly(IGuiHelper g) { icon = g.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(WoodworkersHaven.MALLET.get())); slot = g.getSlotDrawable(); }
        @Override public RecipeType<PieceBlock> getRecipeType() { return BUILD; } @Override public Component getTitle() { return Component.translatable("woodworkershaven.jei.build"); } @Override public IDrawable getIcon() { return icon; } @Override public int getWidth() { return 150; } @Override public int getHeight() { return 68; }
        @Override public ResourceLocation getRegistryName(PieceBlock b) { return WoodworkersHaven.rl("assembly/" + b.piece.id); }
        @Override public void setRecipe(IRecipeLayoutBuilder b, PieceBlock p, IFocusGroup f) { int i = 0; for (Piece.Need n : p.piece.needs()) { b.addSlot(RecipeIngredientRole.INPUT, 5 + i % 5 * 19, 5 + i / 5 * 19).setBackground(slot, -1, -1).addItemStack(BookScreen.icon(p.piece, n, p.piece.looks())); i++; } b.addSlot(RecipeIngredientRole.OUTPUT, 122, 14).setBackground(slot, -1, -1).addItemStack(new ItemStack(p)); }
        @Override public void draw(PieceBlock p, IRecipeSlotsView v, GuiGraphics g, double x, double y) { g.drawString(Minecraft.getInstance().font, Component.translatable("woodworkershaven.jei.build.how"), 4, 56, 0x5A3A48, false); }
    }
}
