package com.daworld.stellarmobs;

import com.daworld.ironstar.Reg;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.SimpleTier;

import java.util.List;

/** The Umbral Cleaver, out of the teeth of the Undermaw: a heavy blade that hits half as hard again where it is dark. */
public class Cleaver extends SwordItem {
    public static final Tier TIER = new SimpleTier(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 4000, 10, 10, 18, () -> Ingredient.of(Reg.part("umbrite_ingot")));
    public Cleaver(Properties p) { super(TIER, p.fireResistant().rarity(Rarity.EPIC).attributes(SwordItem.createAttributes(TIER, 7, -2.7f))); }
    public static boolean dark(Entity e) { return e.level().getMaxLocalRawBrightness(BlockPos.containing(e.getX(), e.getEyeY(), e.getZ())) < 5; }
    @Override public float getAttackDamageBonus(Entity e, float n, DamageSource s) { return dark(e) ? n * .5f : 0; }
    @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) { out.add(Component.translatable("item.stellarmobs.umbral_cleaver.tip").withColor(0xB98CFF)); }
}
