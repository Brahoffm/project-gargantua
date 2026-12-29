package com.daworld.conjunction.client;

import com.daworld.conjunction.Conjunction;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.List;

public final class ClientSetup {
    public static void init(IEventBus bus) {
        bus.addListener((RegisterMenuScreensEvent e) -> { e.register(Conjunction.HEART_MENU.get(), HeartScreen::new); e.register(Conjunction.COLLIDER_MENU.get(), ColliderScreen::new); });
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> { e.registerBlockEntityRenderer(Conjunction.HEART_BE.get(), HeartRenderer::new); e.registerBlockEntityRenderer(Conjunction.COLLIDER_BE.get(), ColliderRenderer::new); });
        bus.addListener((RegisterClientExtensionsEvent e) -> e.registerItem(new IClientItemExtensions() { @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() { return StarArt.AsItem.IT; } }, Conjunction.STAR_ITEM.get()));
        // Inventory Tweaks puts its sort button on every container window; stars on their orbits aren't to be sorted
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (ScreenEvent.Init.Post e) -> { if (e.getScreen() instanceof HeartScreen || e.getScreen() instanceof ColliderScreen) List.copyOf(e.getListenersList()).stream().filter(l -> l.getClass().getName().startsWith("invtweaks.")).forEach(e::removeListener); });
    }
}
