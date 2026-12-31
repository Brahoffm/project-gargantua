package com.daworld.woodworkershaven.client;

import com.daworld.woodworkershaven.WoodworkersHaven;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Development only: lets the tour open recipe pages. */
@JeiPlugin
@SuppressWarnings({"unchecked", "rawtypes"})
public final class DevJei implements IModPlugin {
    private static IJeiRuntime run;
    @Override public ResourceLocation getPluginUid() { return WoodworkersHaven.rl("dev"); }
    @Override public void onRuntimeAvailable(IJeiRuntime r) { run = r; }
    static void piece(ItemStack s) {
        var g = run.getRecipesGui(); var type = run.getRecipeManager().getRecipeType(WoodworkersHaven.rl("assembly")).orElseThrow(); var c = run.getRecipeManager().getRecipeCategory(type);
        g.showRecipes((mezz.jei.api.recipe.category.IRecipeCategory) c, run.getRecipeManager().createRecipeLookup(type).limitFocus(List.of(run.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, s))).get().map(o -> (Object) o).toList(), List.of());
    }
    static void show(ItemStack s) { run.getRecipesGui().show(List.of(run.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, s))); }
}
