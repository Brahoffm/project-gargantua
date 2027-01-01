package com.daworld.ironstar.client;

import com.daworld.ironstar.Reg11;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.*;

/** Stage 11 on the player's own computer: the doors, the ship, its windows, and what changes in the sky. */
final class Farther {
    static void init(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> { e.registerBlockEntityRenderer(Reg11.DOOR_BE.get(), c -> new DoorArt()); e.registerEntityRenderer(Reg11.SHIP_ENTITY.get(), ShipArt::new); });
        bus.addListener((RegisterMenuScreensEvent e) -> e.register(Reg11.DOCK_MENU.get(), DockScreen::new)); bus.addListener((RegisterClientReloadListenersEvent e) -> e.registerReloadListener((ResourceManagerReloadListener) ShipArt::load));
        bus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(DarkDisc::compass)); Helm.init(bus);
    }
    private Farther() { }
}
