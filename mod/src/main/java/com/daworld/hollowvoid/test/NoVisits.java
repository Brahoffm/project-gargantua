package com.daworld.hollowvoid.test;

import com.daworld.hollowvoid.rift.RiftConfig;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** Development only (-Ddwquests.noVisits=true): the Merchant doesn't come by himself while something is tested. */
@EventBusSubscriber(modid = "dwquests")
final class NoVisits { @SubscribeEvent static void on(ServerStartedEvent e) { if (Boolean.getBoolean("dwquests.noVisits")) RiftConfig.VISITS.set(false); } }
