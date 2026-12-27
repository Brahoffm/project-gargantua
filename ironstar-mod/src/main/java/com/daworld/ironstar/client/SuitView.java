package com.daworld.ironstar.client;

import com.daworld.ironstar.*;
import com.daworld.ironstar.item.Goliath;
import com.daworld.ironstar.item.Goliath.*;
import com.daworld.ironstar.net.Net;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.Util;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.*;

/** What the wearer of a Goliath Suit sees: the display beside the view, the window with the switches, and the ores its scanner found. */
public final class SuitView {
    /** the window; with Sneak held, a scan */
    static final KeyMapping KEY = new KeyMapping("key.ironstar.suit", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_APOSTROPHE, "itemGroup.ironstar");
    static void init(IEventBus bus) {
        bus.addListener((RegisterKeyMappingsEvent e) -> e.register(KEY)); bus.addListener((RegisterGuiLayersEvent e) -> e.registerAbove(VanillaGuiLayers.HOTBAR, IronStar.rl("suit"), (g, d) -> display(g)));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            Minecraft mc = Minecraft.getInstance(); Player p = mc.player; if (p == null) { ores.clear(); return; }
            while (KEY.consumeClick()) { Tier t = Goliath.whole(p); if (t == null) { if (Goliath.core(p).getItem() instanceof Goliath) p.displayClientMessage(Component.translatable("ironstar.suit.not_whole").withColor(Ui.AMBER), true); } else if (p.isShiftKeyDown() && t.compareTo(Tier.FAULT) >= 0) PacketDistributor.sendToServer(new Net.Suit(-1)); else mc.setScreen(new Window()); }
        });
        NeoForge.EVENT_BUS.addListener(SuitView::outlines); NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> ores.clear());
    }

    // ---- the display
    private static int shade(int c, float k) { return 0xFF000000 | (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k); }
    static void bar(GuiGraphics g, int x, int y, int w, int h, float full, int color) { g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF0B0E11); g.fill(x, y, x + w, y + h, shade(color, .18f)); int f = Math.round(w * full); if (f > 0) { g.fill(x, y, x + f, y + h, shade(color, .85f)); g.fill(x, y, x + f, y + 1, shade(color, 1)); } for (int k = w / 10; k < w; k += w / 10) g.fill(x + k, y, x + k + 1, y + h, 0x60000000); }
    private static final int AIR = 0xFF7FD8FF;
    private static void display(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance(); Player p = mc.player; if (p == null || mc.options.hideGui || p.isSpectator() || mc.getDebugOverlay().showDebugScreen()) return; Tier t = Goliath.whole(p); if (t == null) return; var core = Goliath.core(p); if (!Goliath.set(core, Switch.DISPLAY)) return;
        boolean out = !Goliath.powered(p), blink = mc.gui.getGuiTicks() / 8 % 2 == 0; float l = Goliath.level(core); int c = out || l < .1f ? Ui.RED : 0xFF000000 | t.color, x = 6, y = g.guiHeight() / 2 - 22, w = 80;
        g.fill(x, y, x + w, y + 45, 0xA00B0910); g.fill(x, y, x + 2, y + 45, c); g.fill(x + 2, y, x + w, y + 1, 0x40FFFFFF & 0xFFFFFF | 0x30000000);
        g.drawString(mc.font, Component.translatable("ironstar.suit.name"), x + 6, y + 4, c); String n = t == Tier.HOLE ? "∞" : Math.round(l * 100) + "%"; g.drawString(mc.font, n, x + w - 4 - mc.font.width(n), y + 4, out && blink ? 0xFF802020 : Ui.TEXT);
        if (out) bar(g, x + 7, y + 16, w - 12, 3, Goliath.reserve(core) / (float) Goliath.RESERVE, Ui.RED); else bar(g, x + 7, y + 16, w - 12, 3, l, c);
        float air = Goliath.breath(core); boolean few = air < .15f, none = Goliath.oxygen(core) == 0; int a = few ? Ui.RED : AIR; g.drawString(mc.font, Component.translatable("ironstar.oxygen.name"), x + 6, y + 21, none && blink ? 0xFF802020 : a);
        String left = t == Tier.HOLE ? "∞" : Goliath.time(Goliath.oxygen(core)); g.drawString(mc.font, left, x + w - 4 - mc.font.width(left), y + 21, Ui.TEXT); bar(g, x + 7, y + 32, w - 12, 3, air, a);
        int k = 0; for (Switch s : Switch.values()) if (s != Switch.DISPLAY && t.compareTo(s.from) >= 0) { boolean on = Goliath.uses(p, s) && (s != Switch.FLIGHT || p.getAbilities().flying) && (s != Switch.DRILL || Goliath.drills(p)) && (s != Switch.SWIM || p.isInWater()); int q = x + 7 + k++ * 9; g.fill(q, y + 39, q + 7, y + 42, on ? 0xFF000000 | s.from.color : 0xFF33303C); }
    }

    // ---- the window
    static final class Window extends Screen {
        private static final int W = 248, H = 184, ROWS = 62; private int x, y;
        Window() { super(Component.translatable("ironstar.suit.name")); }
        @Override public boolean isPauseScreen() { return false; }
        @Override protected void init() { x = (width - W) / 2; y = (height - H) / 2; }
        private List<Switch> all(Tier t) { return Arrays.asList(Switch.values()); }
        private int row(double mx, double my) { int k = (int) Math.floor((my - y - ROWS) / 16); return mx >= x + 92 && mx < x + W - 8 && k >= 0 && k <= Switch.values().length ? k : -1; }
        @Override public void render(GuiGraphics g, int mx, int my, float pt) {
            super.render(g, mx, my, pt); Player p = minecraft.player; Tier t = Goliath.whole(p); if (t == null) { onClose(); return; } var core = Goliath.core(p); int c = 0xFF000000 | t.color;
            Ui.window(g, x, y, W, H); g.drawString(font, core.getHoverName(), x + 8, y + 5, c, false); Ui.box(g, x + 8, y + 22, 78, H - 30, Ui.DARK, Ui.EDGE);
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, x + 9, y + 23, x + 85, y + H - 9, 44, .06f, mx, my, p);
            bar(g, x + 93, y + 24, W - 102, 4, Goliath.level(core), c); String n = t == Tier.HOLE ? Component.translatable("ironstar.suit.endless").getString() : String.format("%,d / %,d FE", Goliath.charge(core), t.room); g.drawString(font, n, x + 92, y + 31, Ui.DIM, false);
            bar(g, x + 93, y + 43, W - 102, 4, Goliath.breath(core), Goliath.breath(core) < .15f ? Ui.RED : AIR); g.drawString(font, Goliath.oxygen(core) == Integer.MAX_VALUE ? Component.translatable("ironstar.oxygen.endless") : Component.translatable("ironstar.oxygen.tank", Goliath.time(Goliath.oxygen(core)), Goliath.time(Goliath.tank(core))), x + 92, y + 50, Ui.DIM, false);
            int over = row(mx, my), k = 0;
            for (Switch s : Switch.values()) {
                int q = y + ROWS + k * 16; boolean has = t.compareTo(s.from) >= 0, on = has && Goliath.set(core, s); Ui.box(g, x + 92, q, W - 100, 14, over == k && has ? Ui.PLATE : Ui.DARK, over == k && has ? c : 0xFF3E4A54); g.drawString(font, Component.translatable(s.key()), x + 97, q + 3, has ? Ui.TEXT : 0xFF59626A, false);
                Component v = has ? (on && s == Switch.WIDE ? Component.translatable("ironstar.suit.side", Goliath.side(t), Goliath.side(t)) : Component.translatable(on ? "ironstar.suit.on" : "ironstar.suit.off")) : Component.translatable("ironstar.suit.tier." + s.from.name().toLowerCase(Locale.ROOT)); g.drawString(font, v, x + W - 13 - font.width(v), q + 3, !has ? 0xFF59626A : on ? Ui.GREEN : Ui.DIM, false); k++;
            }
            int q = y + ROWS + k * 16; boolean has = t.compareTo(Tier.FAULT) >= 0; Ui.box(g, x + 92, q, W - 100, 14, over == k && has ? Ui.PLATE : Ui.DARK, over == k && has ? c : 0xFF3E4A54); g.drawString(font, Component.translatable("ironstar.suit.scan"), x + 97, q + 3, has ? Ui.TEXT : 0xFF59626A, false); Component v = has ? KEY.getTranslatedKeyMessage() : Component.translatable("ironstar.suit.tier.fault"); if (has) v = Component.translatable("ironstar.suit.sneak", v); g.drawString(font, v, x + W - 13 - font.width(v), q + 3, has ? Ui.AMBER : 0xFF59626A, false);
            if (over >= 0) g.renderTooltip(font, font.split(Component.translatable(over < k ? Switch.values()[over].key() + ".tip" : "ironstar.suit.scan.tip"), 190), mx, my);
        }
        @Override public boolean mouseClicked(double mx, double my, int b) {
            int k = row(mx, my); Tier t = Goliath.whole(minecraft.player); if (k < 0 || t == null) return super.mouseClicked(mx, my, b); boolean scan = k == Switch.values().length; if (t.compareTo(scan ? Tier.FAULT : Switch.values()[k].from) < 0) return true;
            PacketDistributor.sendToServer(new Net.Suit(scan ? -1 : k)); minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.2f)); if (scan) onClose(); return true;
        }
        @Override public boolean keyPressed(int key, int code, int mods) { if (KEY.matches(key, code) || minecraft.options.keyInventory.matches(key, code)) { onClose(); return true; } return super.keyPressed(key, code, mods); }
    }

    // ---- found ores, seen through the rock for a while
    private record Seen(BlockPos at, int color, long until) { }
    private static final List<Seen> ores = new ArrayList<>(); private static final int SHOWN = 12_000;
    public static void found(List<Net.Ore> all) { ores.clear(); long until = Util.getMillis() + SHOWN; for (Net.Ore o : all) ores.add(new Seen(o.at(), color(BuiltInRegistries.BLOCK.getKey(BuiltInRegistries.BLOCK.byId(o.kind())).getPath()), until)); }
    private static final Map<String, Integer> KNOWN = Map.ofEntries(Map.entry("coal", 0x5A5A5A), Map.entry("iron", 0xE8B796), Map.entry("copper", 0xF08A4B), Map.entry("redstone", 0xFF3030), Map.entry("lapis", 0x4070FF), Map.entry("diamond", 0x5CF0F0), Map.entry("emerald", 0x30E060), Map.entry("quartz", 0xFFF4E8), Map.entry("debris", 0xB07868), Map.entry("gold", 0xFFD83C));
    private static int color(String id) { for (var k : KNOWN.entrySet()) if (id.contains(k.getKey())) return k.getValue(); return net.minecraft.util.Mth.hsvToRgb((id.replace("deepslate_", "").hashCode() & 1023) / 1024f, .55f, 1) & 0xFFFFFF; }
    private static final class Through extends RenderStateShard {
        static final RenderType LINES = RenderType.create("ironstar_ores", DefaultVertexFormat.POSITION_COLOR_NORMAL, VertexFormat.Mode.LINES, 1536, RenderType.CompositeState.builder().setShaderState(RENDERTYPE_LINES_SHADER).setLineState(new LineStateShard(OptionalDouble.of(2.5))).setLayeringState(VIEW_OFFSET_Z_LAYERING).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setWriteMaskState(COLOR_WRITE).setCullState(NO_CULL).setDepthTestState(NO_DEPTH_TEST).createCompositeState(false));
        private Through() { super("", () -> { }, () -> { }); }
    }
    private static void outlines(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ores.isEmpty()) return; long now = Util.getMillis(); var l = Minecraft.getInstance().level; ores.removeIf(o -> o.until < now || l == null || l.getBlockState(o.at).isAir()); if (ores.isEmpty()) return;
        var cam = e.getCamera().getPosition(); PoseStack p = e.getPoseStack(); var b = Minecraft.getInstance().renderBuffers().bufferSource(); VertexConsumer v = b.getBuffer(Through.LINES); p.pushPose(); p.translate(-cam.x, -cam.y, -cam.z);
        for (Seen o : ores) { float a = Math.min(1, (o.until - now) / 2000f) * .9f, r = (o.color >> 16 & 255) / 255f, g = (o.color >> 8 & 255) / 255f, u = (o.color & 255) / 255f; LevelRenderer.renderLineBox(p, v, new net.minecraft.world.phys.AABB(o.at).deflate(.06), r, g, u, a); }
        p.popPose(); com.mojang.blaze3d.systems.RenderSystem.disableDepthTest(); b.endBatch(Through.LINES); com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();      // the game's own "no depth test" leaves the test on if it was on
    }
    private SuitView() { }
}
