package com.daworld.starhewn.client;

import com.daworld.starhewn.Hewn;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Development only: starts the picture tour. Not in the jar for players. */
@EventBusSubscriber(modid = Hewn.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
final class DevHook { @SubscribeEvent static void on(FMLClientSetupEvent e) { e.enqueueWork(DevHewn::init); } }
