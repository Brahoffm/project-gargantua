package com.daworld.woodworkershaven.client;

import com.daworld.woodworkershaven.PatternBookItem;
import com.daworld.woodworkershaven.Piece;
import com.daworld.woodworkershaven.PieceBlock;
import com.daworld.woodworkershaven.WoodworkersHaven;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

import org.joml.Vector3f;

import java.util.List;

public final class ClientSetup {
    public static void init(IEventBus bus) {
        bus.addListener((RegisterMenuScreensEvent e) -> e.register(WoodworkersHaven.STORE.get(), StoreScreen::new));
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> { e.registerEntityRenderer(WoodworkersHaven.SEAT.get(), NoopRenderer::new); e.registerBlockEntityRenderer(WoodworkersHaven.PIECE_BE.get(), c -> new WorkRenderer()); });
        bus.addListener((RegisterGuiLayersEvent e) -> e.registerAbove(VanillaGuiLayers.CROSSHAIR, WoodworkersHaven.rl("parts"), Hud::parts));
        bus.addListener(ClientSetup::models); bus.addListener((ModelEvent.BakingCompleted e) -> Baker.forget());
        NeoForge.EVENT_BUS.addListener((RenderHighlightEvent.Block e) -> Hud.outline(e));
        PatternBookItem.open = h -> Minecraft.getInstance().setScreen(new BookScreen(h));
    }
    private static ItemTransforms like(ModelEvent.ModifyBakingResult e, String item) { return e.getModels().get(ModelResourceLocation.inventory(ResourceLocation.withDefaultNamespace(item))).getTransforms(); }
    /** the same, but smaller in one's own view, as these are thicker than flat items */
    private static ItemTransforms near(ItemTransforms t, float s) {
        return new ItemTransforms(t.thirdPersonLeftHand, t.thirdPersonRightHand, small(t.firstPersonLeftHand, s), small(t.firstPersonRightHand, s), t.head, t.gui, t.ground, t.fixed);
    }
    private static ItemTransform small(ItemTransform t, float s) { return new ItemTransform(t.rotation, t.translation, new Vector3f(t.scale).mul(s), t.rightRotation); }
    private static void models(ModelEvent.ModifyBakingResult e) {
        ItemTransforms block = like(e, "stone"), tool = near(like(e, "iron_pickaxe"), .62f), flat = near(like(e, "iron_ingot"), .6f); List<String> tools = List.of("hand_saw", "chisel", "mallet"), flats = List.of("fitting", "works", "pattern_book", "hand_plane");
        for (PieceBlock b : WoodworkersHaven.blocks()) { PieceModel m = new PieceModel(b.piece, false, block); b.getStateDefinition().getPossibleStates().forEach(s -> e.getModels().put(BlockModelShaper.stateToModelLocation(s), m)); e.getModels().put(ModelResourceLocation.inventory(WoodworkersHaven.rl(b.piece.id)), m); }
        for (Piece p : Piece.PROPS) { boolean t = tools.contains(p.id), f = t || flats.contains(p.id); e.getModels().put(ModelResourceLocation.inventory(WoodworkersHaven.rl(p.id)), new PieceModel(p, f, t ? tool : f ? flat : block)); }
    }
}
