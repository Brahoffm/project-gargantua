package com.daworld.drifter.client;

import com.daworld.drifter.Drifter;
import com.daworld.drifter.Net;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

public final class ClientSetup {
    /** B alone belongs to eight other mods in the pack; nobody has it with Shift */
    static final KeyMapping OPEN = new KeyMapping("key.drifterpacks.open", KeyConflictContext.IN_GAME, KeyModifier.SHIFT, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.drifterpacks");

    public static void init(IEventBus bus) {
        bus.addListener((RegisterMenuScreensEvent e) -> e.register(Drifter.MENU.get(), PackScreen::new));
        bus.addListener((RegisterKeyMappingsEvent e) -> e.register(OPEN));
        bus.addListener((RegisterClientReloadListenersEvent e) -> e.registerReloadListener((ResourceManagerReloadListener) m -> PackArt.forget()));
        bus.addListener((RegisterShadersEvent e) -> { try { e.registerShader(new ShaderInstance(e.getResourceProvider(), Drifter.rl("night"), DefaultVertexFormat.NEW_ENTITY), s -> PackArt.night = s); } catch (IOException x) { throw new UncheckedIOException(x); } });
        bus.addListener((RegisterClientExtensionsEvent e) -> e.registerItem(new IClientItemExtensions() { @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() { return PackArt.AsItem.IT; } }, Drifter.PACKS.stream().map(i -> (Item) i.get()).toArray(Item[]::new)));
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(Drifter.PLACED_BE.get(), c -> new PackArt.Placed()));
        bus.addListener((EntityRenderersEvent.AddLayers e) -> {
            for (var s : e.getSkins()) if (e.getSkin(s) instanceof LivingEntityRenderer<?, ?> r) dress(r);
            for (EntityType<?> t : e.getEntityTypes()) if (e.getRenderer(t) instanceof LivingEntityRenderer<?, ?> r && r.getModel() instanceof HumanoidModel<?>) dress(r);
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> { while (OPEN.consumeClick()) if (Minecraft.getInstance().player != null) PacketDistributor.sendToServer(new Net.Open()); });
        // Inventory Tweaks puts its sort button on every container window; a pack has its own. FTB's row of buttons would lie on the pack's round window; it is in the inventory as always
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (ScreenEvent.Init.Post e) -> { if (e.getScreen() instanceof PackScreen) List.copyOf(e.getListenersList()).stream().filter(l -> l.getClass().getName().startsWith("invtweaks.") || l.getClass().getName().startsWith("dev.ftb.mods.ftblibrary.sidebar.")).forEach(e::removeListener); });
        // and its keys sort the pack the pack's own way: it can't count more than 64 in a slot
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (ScreenEvent.KeyPressed.Pre e) -> { if (e.getScreen() instanceof PackScreen s && s.sorts(k -> k.matches(e.getKeyCode(), e.getScanCode()))) e.setCanceled(true); });
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (ScreenEvent.MouseButtonPressed.Pre e) -> { if (e.getScreen() instanceof PackScreen s && s.sorts(k -> k.matchesMouse(e.getButton()))) e.setCanceled(true); });
    }
    private static <T extends LivingEntity, M extends EntityModel<T>> void dress(LivingEntityRenderer<T, M> r) { r.addLayer(new PackArt.OnBack<>(r)); }
}
