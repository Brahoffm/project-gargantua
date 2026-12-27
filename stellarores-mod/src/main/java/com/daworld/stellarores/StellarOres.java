package com.daworld.stellarores;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/**
 * Stellar Ores, an original mod of the Project Gargantua pack. All rights reserved.
 * <p>
 * Our own answer to one problem: many mods bring their own version of the same metal. This mod gives the pack one version of each ore, metal, gem and alloy.
 * The code, the pictures, the recipes and the places where the ores grow were made for this mod; none of it is taken from another mod.
 * <ul>
 * <li>With other mods: through the shared "c:" tags, and through our own recipes for their machines (data/stellarores/recipe/compat). Those only load when the mod they are for is there.
 * <li>With our own mods: the sieve, drill and fuser of Starwrought, and the Sundered Belt and the Gargantua Guide of IronStar Industries.
 * </ul>
 */
@Mod(StellarOres.MODID)
public final class StellarOres {
    @SuppressWarnings("unused") private static final String MARK = "Made for Project Gargantua and exclusive to it. (c) 2026 Project Gargantua. All rights reserved: not to be copied, reuploaded or put in other packs.";
    public static final String MODID = "stellarores";
    public static ResourceLocation rl(String p) { return ResourceLocation.fromNamespaceAndPath(MODID, p); }
    public StellarOres(IEventBus bus) { Reg.init(bus); }
}
