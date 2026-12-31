package com.daworld.hungrymimics.client;

import com.daworld.hungrymimics.HungryMimics;
import com.daworld.hungrymimics.PotBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

public final class ClientSetup {
    public static void init(IEventBus bus) {
        Seen.init(bus);
        // Inventory Tweaks puts its buttons on every container window; here they would cover ours
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, (net.neoforged.neoforge.client.event.ScreenEvent.Init.Post e) -> { if (e.getScreen() instanceof PotScreen || e.getScreen() instanceof MimicScreen<?>) java.util.List.copyOf(e.getListenersList()).stream().filter(l -> l.getClass().getName().startsWith("invtweaks.")).forEach(e::removeListener); });
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(HungryMimics.POT_BE.get(), c -> new PotRenderer()));
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> { e.registerBlockEntityRenderer(HungryMimics.BREWER_BE.get(), c -> new BrewerRenderer()); e.registerBlockEntityRenderer(HungryMimics.BOOK_BE.get(), c -> new BookRenderer()); });
        bus.addListener((net.neoforged.neoforge.client.event.RegisterMenuScreensEvent e) -> e.register(HungryMimics.MENU.get(), PotScreen::new));
        bus.addListener((net.neoforged.neoforge.client.event.RegisterMenuScreensEvent e) -> { e.register(HungryMimics.BREWER_MENU.get(), BrewerScreen::new); e.register(HungryMimics.BOOK_MENU.get(), BookScreen::new); });
        bus.addListener((RegisterClientReloadListenersEvent e) -> e.registerReloadListener((ResourceManagerReloadListener) m -> PotMesh.forget()));
        bus.addListener((RegisterClientExtensionsEvent e) -> e.registerItem(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer r;
            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() { if (r == null) r = new InHand(); return r; }
        }, java.util.stream.Stream.<Block>concat(HungryMimics.blocks().stream(), java.util.stream.Stream.of(HungryMimics.BREWER.get(), HungryMimics.SPELLBOOK.get())).map(Block::asItem).toArray(Item[]::new)));
    }
    /** the pot as an item: the same creature, holding still */
    private static final class InHand extends BlockEntityWithoutLevelRenderer {
        InHand() { super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels()); }
        @Override public void renderByItem(ItemStack s, ItemDisplayContext c, PoseStack pose, MultiBufferSource b, int light, int overlay) {
            if (s.is(HungryMimics.BREWER.asItem()) || s.is(HungryMimics.SPELLBOOK.asItem())) { boolean brewer = s.is(HungryMimics.BREWER.asItem()); int up = c == ItemDisplayContext.GUI ? -1 : 1; Pose p = brewer ? BrewerRenderer.still() : new Pose(); pose.pushPose(); pose.translate(.5, 0, .5); PotRenderer.draw(brewer ? "brewer" : "spellbook", brewer ? PotRenderer.BREWER : PotRenderer.BOOK, p, true, pose, b, light, overlay, up); PotRenderer.shapes(p, pose, b, light, overlay, up); pose.popPose(); return; }
            if (s.getItem() instanceof BlockItem i && i.getBlock() instanceof PotBlock p) { pose.pushPose(); pose.translate(.5, 0, .5); PotRenderer.draw(p.kind, new Pose(), true, pose, b, light, overlay, c == ItemDisplayContext.GUI ? -1 : 1); pose.popPose(); }
        }
    }
}
