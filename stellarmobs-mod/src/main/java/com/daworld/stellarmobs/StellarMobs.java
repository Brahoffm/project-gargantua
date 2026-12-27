package com.daworld.stellarmobs;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/**
 * Stellar Mobs, an original mod of the Event Horizon pack. All rights reserved.
 * <p>
 * What lives in the Shattered Belt of IronStar Industries. The creatures, their pictures, their movement and what they do were made for this mod; none of it is taken from another mod.
 * It needs IronStar for the world they live in, the air and the power of the Goliath Suit, and the Star Shards. IronStar does not need this mod.
 */
@Mod(StellarMobs.MODID)
public final class StellarMobs {
    @SuppressWarnings("unused") private static final String MARK = "Made for Event Horizon and exclusive to it. (c) 2026 Event Horizon (Brahoffm). All rights reserved: not to be copied, reuploaded or put in other packs.";
    public static final String MODID = "stellarmobs";
    public static ResourceLocation rl(String p) { return ResourceLocation.fromNamespaceAndPath(MODID, p); }
    public StellarMobs(IEventBus bus) { Reg.init(bus); }

    /** for advancements that only code can tell */
    public static void award(ServerPlayer p, String id) { var a = p.server.getAdvancements().get(rl(id)); if (a != null) p.getAdvancements().award(a, "opened"); }
}
