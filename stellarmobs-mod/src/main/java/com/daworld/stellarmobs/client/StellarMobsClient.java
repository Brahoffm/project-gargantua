package com.daworld.stellarmobs.client;

import com.daworld.stellarmobs.StellarMobs;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(value = StellarMobs.MODID, dist = Dist.CLIENT)
public final class StellarMobsClient { public StellarMobsClient(IEventBus bus) { MobArt.init(bus); } }
