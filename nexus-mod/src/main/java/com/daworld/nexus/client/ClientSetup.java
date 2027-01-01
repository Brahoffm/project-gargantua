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
        bus.addListener((RegisterMenuScreensEvent e) -> e.register(Nexus.MENU.get(), NexusScreen::new)); bus.addListener((RegisterMenuScreensEvent e) -> e.register(Nexus.HALL_MENU.get(), HallScreen::new));
        // a gas looks as its own mod draws it
        bus.addListener((net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent e) -> e.registerFluidType(new net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions() {
            private static final net.minecraft.resources.ResourceLocation PLAIN = net.minecraft.resources.ResourceLocation.withDefaultNamespace("block/water_still");
            @Override public net.minecraft.resources.ResourceLocation getStillTexture() { return PLAIN; }
            @Override public net.minecraft.resources.ResourceLocation getFlowingTexture() { return PLAIN; }
            @Override public net.minecraft.resources.ResourceLocation getStillTexture(net.neoforged.neoforge.fluids.FluidStack s) { var id = Gas.id(s); var t = id == null || !Nexus.GASES ? null : com.daworld.nexus.compat.Chemicals.icon(id); return t == null ? PLAIN : t; }
            @Override public int getTintColor(net.neoforged.neoforge.fluids.FluidStack s) { var id = Gas.id(s); return id == null || !Nexus.GASES ? 0xFFFFFFFF : com.daworld.nexus.compat.Chemicals.tint(id); }
        }, Gas.TYPE.get()));
        bus.addListener((RegisterColorHandlersEvent.Item e) -> e.register((s, layer) -> { var f = s.get(Gas.INSIDE.get()); if (layer != 1 || f == null || f.isEmpty()) return 0xFFFFFFFF; var q = f.copy(); var id = Gas.id(q); return 0xFF000000 | (id != null ? Nexus.GASES ? com.daworld.nexus.compat.Chemicals.colour(id) : 0xFFFFFF : net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions.of(q.getFluid()).getTintColor(q)); }, Gas.FLASK.get()));
        // the machine on its chip or pattern, small
        bus.addListener((net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent e) -> { for (net.minecraft.world.item.Item i : List.of(Nexus.CHIP.get(), Nexus.PATTERN.get())) e.register(i, (g, font, s, x, y) -> { var m = com.daworld.nexus.Chips.machine(s); if (m == null) return false; g.pose().pushPose(); g.pose().translate(x + 3.2, y + 3.2, 95); g.pose().scale(.6f, .6f, .6f); g.renderFakeItem(new net.minecraft.world.item.ItemStack(m), 0, 0); g.pose().popPose(); return true; }); }); bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(Nexus.HALL_BE.get(), HallRenderer::new)); bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(Nexus.CONTROLLER_BE.get(), ControllerRenderer::new));
        bus.addListener((ModelEvent.ModifyBakingResult e) -> { Mesh.forget(); Shape.forget(); for (var part : List.of(Nexus.SHELL.get(), Nexus.HALL_SHELL.get())) for (var s : part.getStateDefinition().getPossibleStates()) { ModelResourceLocation k = BlockModelShaper.stateToModelLocation(s); var m = e.getModels().get(k); if (m != null) e.getModels().put(k, new Skins.Model(m)); } });
        bus.addListener((ModelEvent.BakingCompleted e) -> { Mesh.forget(); Shape.forget(); }); bus.addListener((RegisterColorHandlersEvent.Block e) -> e.register(Skins::color, Nexus.SHELL.get()));
        ControllerBE.seen = Skins::seen; HallBE.seen = Skins::seen; Crew.init(); Net.fly = Drones::fly; Net.world = Ghosts::got; Drones.init(); Ghosts.init();
        // Inventory Tweaks puts its sort button on every container window; this one sorts itself
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (ScreenEvent.Init.Post e) -> { if (e.getScreen() instanceof NexusScreen || e.getScreen() instanceof HallScreen) List.copyOf(e.getListenersList()).stream().filter(l -> l.getClass().getName().startsWith("invtweaks.")).forEach(e::removeListener); });
    }
}
