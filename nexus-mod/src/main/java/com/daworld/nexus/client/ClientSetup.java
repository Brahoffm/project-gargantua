package com.daworld.nexus.client;

import com.daworld.nexus.*;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.neoforged.bus.api.*;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;

import java.util.List;

public final class ClientSetup {
    public static void init(IEventBus bus) {
        bus.addListener((RegisterMenuScreensEvent e) -> e.register(Nexus.MENU.get(), NexusScreen::new)); bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(Nexus.CONTROLLER_BE.get(), ControllerRenderer::new));
        bus.addListener((ModelEvent.ModifyBakingResult e) -> { Mesh.forget(); for (var s : Nexus.SHELL.get().getStateDefinition().getPossibleStates()) { ModelResourceLocation k = BlockModelShaper.stateToModelLocation(s); var m = e.getModels().get(k); if (m != null) e.getModels().put(k, new Skins.Model(m)); } });
        bus.addListener((ModelEvent.BakingCompleted e) -> Mesh.forget()); bus.addListener((RegisterColorHandlersEvent.Block e) -> e.register(Skins::color, Nexus.SHELL.get()));
        ControllerBE.seen = Skins::seen; Net.fly = Drones::fly; Net.world = Ghosts::got; Drones.init(); Ghosts.init();
        // Inventory Tweaks puts its sort button on every container window; this one sorts itself
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (ScreenEvent.Init.Post e) -> { if (e.getScreen() instanceof NexusScreen) List.copyOf(e.getListenersList()).stream().filter(l -> l.getClass().getName().startsWith("invtweaks.")).forEach(e::removeListener); });
    }
}
