package com.daworld.ironstar.client;

import com.daworld.ironstar.IronStar;
import com.daworld.ironstar.net.Net;
import com.daworld.ironstar.ship.Dock;
import com.daworld.ironstar.ship.Ship;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Steering: forward is where you look, jump rises and sneak sinks. Beside the hotbar stand speed and power. */
final class Helm {
    static final KeyMapping OUT = new KeyMapping("key.ironstar.ship_out", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, "itemGroup.ironstar");
    static void init(IEventBus bus) {
        bus.addListener((RegisterKeyMappingsEvent e) -> e.register(OUT)); bus.addListener((RegisterGuiLayersEvent e) -> e.registerAbove(VanillaGuiLayers.HOTBAR, IronStar.rl("helm"), (g, d) -> show(g)));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre e) -> { Minecraft mc = Minecraft.getInstance(); if (mc.player == null || !(mc.player.getVehicle() instanceof Ship s)) { in = null; return; } if (in != s) { in = s; told = 3; } if (told > 0 && --told == 0) mc.gui.setOverlayMessage(Ui.tr("helm.help", mc.options.keyInventory.getTranslatedKeyMessage(), OUT.getTranslatedKeyMessage()).withColor(0xDCB066), false); boolean free = mc.screen == null; var o = mc.options; if (s.getFirstPassenger() == mc.player) s.steer(free ? (o.keyUp.isDown() ? 1 : 0) - (o.keyDown.isDown() ? 1 : 0) : 0, free ? (o.keyLeft.isDown() ? 1 : 0) - (o.keyRight.isDown() ? 1 : 0) : 0, free && o.keyJump.isDown(), free && o.keyShift.isDown()); while (OUT.consumeClick()) PacketDistributor.sendToServer(new Net.ShipDo(s.getId(), Dock.OUT, "")); });
        NeoForge.EVENT_BUS.addListener((CalculateDetachedCameraDistanceEvent e) -> { if (e.getCamera().getEntity() != null && e.getCamera().getEntity().getVehicle() instanceof Ship) { e.setDistance(Math.max(e.getDistance(), 24)); rise(e.getCamera()); } });
    }
    private static final java.lang.reflect.Method MOVE = net.neoforged.fml.util.ObfuscationReflectionHelper.findMethod(net.minecraft.client.Camera.class, "move", float.class, float.class, float.class);
    /** from behind, the camera looks over the heart and the rings, not into them; it stops short of a ceiling */
    private static void rise(net.minecraft.client.Camera c) {
        var from = c.getPosition(); var up = new net.minecraft.world.phys.Vec3(c.getUpVector()); var e = c.getEntity(); var hit = e.level().clip(new net.minecraft.world.level.ClipContext(from, from.add(up.scale(10)), net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, e));
        try { MOVE.invoke(c, 0f, (float) Math.max(0, hit.getLocation().distanceTo(from) - 1), 0f); } catch (ReflectiveOperationException x) { throw new IllegalStateException(x); }
    }
    private static void show(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance(); if (mc.options.hideGui || mc.player == null || !(mc.player.getVehicle() instanceof Ship s)) return; int w = 92, x = g.guiWidth() / 2 + 98, y = g.guiHeight() - 32; if (x + w > g.guiWidth()) { x = g.guiWidth() - w - 2; y -= 30; } float p = s.power() / (float) s.room(); int c = p < .15f ? Ui.RED : 0xFF8CE6EE;
        g.fill(x, y, x + w, y + 29, 0xB00E0C1A); g.fill(x, y, x + w, y + 1, 0xFFDCB066); g.fill(x, y + 28, x + w, y + 29, 0xFFDCB066); String v = String.format("%.0f", s.pace * 20); g.drawString(mc.font, Ui.tr("helm.speed", v), x + 5, y + 5, Ui.TEXT, false); String q = Math.round(p * 100) + "%"; g.drawString(mc.font, q, x + w - 5 - mc.font.width(q), y + 5, c, false);
        g.fill(x + 5, y + 17, x + w - 5, y + 23, 0xFF1C1A2C); g.fill(x + 5, y + 17, x + 5 + Mth.ceil((w - 10) * p), y + 23, c); if (s.tickCount % 2 >= 0 && s.power() <= 0) g.drawString(mc.font, Ui.tr("helm.empty"), x + 5, y - 10, Ui.RED, true);
    }
    private static int told; private static Ship in;
    private Helm() { }
}
