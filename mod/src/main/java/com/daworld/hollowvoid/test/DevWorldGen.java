package com.daworld.hollowvoid.test;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** Development only (-Ddwquests.genworld=true): the dev server makes its world and stops, so the test client can load it. */
@EventBusSubscriber(modid = "dwquests")
final class DevWorldGen { @SubscribeEvent static void on(ServerStartedEvent e) { if (Boolean.getBoolean("dwquests.genworld")) e.getServer().halt(false); } }
