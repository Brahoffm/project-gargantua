package com.daworld.ironstar.client;

import com.daworld.ironstar.IronStar;
import com.daworld.ironstar.item.Goliath;
import com.daworld.ironstar.item.Goliath.Switch;
import com.daworld.ironstar.net.Net;
import com.daworld.ironstar.world.Weight;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

/** What weight and pressure look like: the gauge in the visor, the cracks in it, and a world that is upside down where things fall up. */
public final class Heavy {
    private static final Net.Load NOTHING = new Net.Load(1, -1, 0, 0);
    private static Net.Load now = NOTHING; private static float needle, cracks, roll, rollWas;
    public static void told(Net.Load m) { now = m; }

    static void init(IEventBus bus) {
        bus.addListener((RegisterGuiLayersEvent e) -> { e.registerBelow(VanillaGuiLayers.HOTBAR, IronStar.rl("visor_cracks"), (g, d) -> cracks(g)); e.registerAbove(VanillaGuiLayers.HOTBAR, IronStar.rl("pressure"), (g, d) -> gauge(g)); });
        var on = NeoForge.EVENT_BUS; on.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> { now = NOTHING; needle = cracks = roll = rollWas = 0; });
        on.addListener((ClientTickEvent.Post e) -> tick());
        on.addListener((ViewportEvent.ComputeCameraAngles e) -> { float r = Mth.lerp((float) e.getPartialTick(), rollWas, roll); if (r > .01f) e.setRoll(e.getRoll() + 180 * r * r * (3 - 2 * r)); });
        // night vision makes the fog as bright as it can be, and then every island far away is a flat, glaring shape
        on.addListener((ViewportEvent.ComputeFogColor e) -> { var l = Minecraft.getInstance().level; if (l == null || !com.daworld.ironstar.world.Belt.here(l) && l.dimension() != Weight.HOLLOW) return; float most = Math.max(e.getRed(), Math.max(e.getGreen(), e.getBlue())), k = .14f / Math.max(.14f, most); if (l.dimension() == Weight.HOLLOW) { e.setRed(.05f); e.setGreen(.035f); e.setBlue(.08f); } else { e.setRed(e.getRed() * k); e.setGreen(e.getGreen() * k); e.setBlue(e.getBlue() * k); } });
        // upside down, both the mouse and the keys for left and right go the other way
        on.addListener((CalculatePlayerTurnEvent e) -> { if (roll > .5f) e.setMouseSensitivity(-(e.getMouseSensitivity() * .6 + .4) / .6); });
        on.addListener((MovementInputUpdateEvent e) -> { if (roll > .5f) { var i = e.getInput(); i.leftImpulse = -i.leftImpulse; } });
        on.addListener((RenderPlayerEvent.Pre e) -> { if (Weight.turned(e.getEntity())) { Player p = e.getEntity(); var s = e.getPoseStack(); float a = 180 - Mth.rotLerp(e.getPartialTick(), p.yBodyRotO, p.yBodyRot); s.pushPose(); s.translate(0, p.getBbHeight(), 0); s.mulPose(Axis.YP.rotationDegrees(a)); s.mulPose(Axis.ZP.rotationDegrees(180)); s.mulPose(Axis.YP.rotationDegrees(-a)); flipped = p; } });
        on.addListener((RenderPlayerEvent.Post e) -> { if (flipped == e.getEntity()) { e.getPoseStack().popPose(); flipped = null; } });
    }
    private static Player flipped;
    private static void tick() {
        LocalPlayer p = Minecraft.getInstance().player; if (p == null) return; boolean turned = Weight.turned(p); rollWas = roll; roll = Mth.approach(roll, turned ? 1 : 0, .1f);
        needle += (share() - needle) * .2f; cracks += (now.strain() / 100f - cracks) * .25f; if (Minecraft.getInstance().isPaused()) return; Vec3 v = p.getDeltaMovement();
        // on a ceiling there is no ground to jump from, and in the open nothing to push against, so both are done here
        if (turned && p.verticalCollision && !p.verticalCollisionBelow && p.input.jumping) p.setDeltaMovement(v.x, -.42, v.z);
        else if (Weight.floats(p) && !p.onGround() && !p.isInWater()) p.setDeltaMovement(v.x, (v.y + (p.input.jumping ? .03 : 0) - (p.input.shiftKeyDown ? .03 : 0)) * .9, v.z);
    }
    /** where the needle stands: the limit of the suit is always at three quarters */
    private static float share() { return now.press() <= 0 ? 0 : now.bears() == Integer.MAX_VALUE ? Math.min(.6f, now.press() / 300f) : now.bears() == 0 ? 1 : Math.min(1, now.press() * .75f / now.bears()); }

    private static boolean visor(Player p) { var mc = Minecraft.getInstance(); return p != null && !mc.options.hideGui && !p.isSpectator() && Goliath.whole(p) != null; }
    private static void gauge(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance(); Player p = mc.player; if (now.press() < 0 || !visor(p) || mc.getDebugOverlay().showDebugScreen() || !Goliath.set(Goliath.core(p), Switch.DISPLAY)) return;
        int x = 6, y = g.guiHeight() / 2 + 27, cx = x + 21, cy = y + 21; boolean over = now.press() > now.bears(), blink = over && mc.gui.getGuiTicks() / 6 % 2 == 0; var s = g.pose();
        g.fill(x, y, x + 80, y + 42, 0xA00B0910); g.fill(x, y, x + 2, y + 42, over ? Ui.RED : 0xFF000000 | Goliath.whole(p).color); RenderSystem.enableBlend(); g.blit(IronStar.rl("textures/gui/pressure_gauge.png"), x + 3, y + 3, 0, 0, 36, 36, 36, 36);
        for (int k = 0; k <= 24; k++) { float q = k / 24f; int c = q > .75f ? 0xFFFF5A48 : q > .6f ? 0xFFFFC63A : 0xFF6EFFA8; s.pushPose(); s.translate(cx, cy, 0); s.mulPose(Axis.ZP.rotationDegrees(-130 + 260 * q)); s.scale(.5f, .5f, 1); g.fill(-1, -28, 1, -22, c); s.popPose(); }
        s.pushPose(); s.translate(cx, cy, 0); s.mulPose(Axis.ZP.rotationDegrees(-130 + 260 * needle + (over ? (float) Math.sin(p.tickCount * 1.7) * 3 : 0))); s.scale(.5f, .5f, 1); g.fill(-1, -21, 1, 3, 0xFFFFFFFF); s.popPose(); g.fill(cx - 1, cy - 1, cx + 1, cy + 1, 0xFFD88434);
        g.drawString(mc.font, Component.translatable("ironstar.press.name"), x + 42, y + 5, 0xFF93A0AA); g.drawString(mc.font, String.valueOf(now.press()), x + 42, y + 15, blink ? 0xFF802020 : over ? Ui.RED : Ui.TEXT); g.drawString(mc.font, Component.translatable("ironstar.press.weight", String.format("%.2f", now.weight()).replaceAll("0$", "")), x + 42, y + 28, 0xFF9CC8FF);
    }
    private static void cracks(GuiGraphics g) {
        Player p = Minecraft.getInstance().player; if (cracks < .05f || !visor(p)) return; RenderSystem.enableBlend(); RenderSystem.disableDepthTest(); RenderSystem.depthMask(false); int w = g.guiWidth(), h = g.guiHeight();
        for (int k = 1; k <= 3; k++) { float from = new float[]{.2f, .5f, .8f}[k - 1], a = Math.clamp((cracks - from) / .14f, 0f, 1f); if (a <= 0) continue; g.setColor(1, 1, 1, a * .9f); ResourceLocation t = IronStar.rl("textures/gui/visor_cracks_" + k + ".png"); g.blit(t, 0, 0, w, h, 0, 0, 480, 270, 480, 270); }
        g.setColor(1, 1, 1, 1); RenderSystem.depthMask(true); RenderSystem.enableDepthTest();
    }
    private Heavy() { }
}
