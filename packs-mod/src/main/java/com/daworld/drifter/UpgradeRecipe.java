package com.daworld.drifter;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;

/** A pack made out of the one before it: all that is inside, its name and its power go along. */
public final class UpgradeRecipe extends ShapedRecipe {
    public UpgradeRecipe(ShapedRecipe r) { super(r.getGroup(), r.category(), r.pattern, r.getResultItem(null), r.showNotification()); }
    @Override public ItemStack assemble(CraftingInput in, HolderLookup.Provider reg) {
        ItemStack out = super.assemble(in, reg); for (int i = 0; i < in.size(); i++) if (in.getItem(i).getItem() instanceof PackItem) { out.applyComponents(in.getItem(i).getComponentsPatch()); break; } return out;
    }
    @Override public RecipeSerializer<?> getSerializer() { return Drifter.UPGRADE.get(); }

    public static final class Serializer implements RecipeSerializer<UpgradeRecipe> {
        private static final MapCodec<UpgradeRecipe> CODEC = ShapedRecipe.Serializer.CODEC.xmap(UpgradeRecipe::new, r -> r);
        private static final StreamCodec<RegistryFriendlyByteBuf, UpgradeRecipe> STREAM = ShapedRecipe.Serializer.STREAM_CODEC.map(UpgradeRecipe::new, r -> r);
        @Override public MapCodec<UpgradeRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, UpgradeRecipe> streamCodec() { return STREAM; }
    }
}
