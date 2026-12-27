package com.daworld.vault.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Development only: starts our own tour. Jars for players may leave it out with the tour, so nothing in the mod itself refers to either. */
@EventBusSubscriber(modid = "dwvault", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
final class DevHook { @SubscribeEvent static void on(FMLClientSetupEvent e) { e.enqueueWork(DevBankShowcase::init); } }
