package com.daworld.hungrymimics.client;

import com.daworld.hungrymimics.*;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** The menu of the Blaze Brewer and of the Spellbook: the mimic lives in the middle, its words stand below. */
abstract class MimicScreen<M extends MimicMenu<?>> extends AbstractContainerScreen<M> {
    final int label, name, deep, trim; final ResourceLocation back, bits; boolean book; private String line; private long lineUntil; private final PotRenderer.Body body; private final String mesh; private final int size;
    MimicScreen(M m, Inventory inv, Component title, String skin, String mesh, PotRenderer.Body body, int size, int... c) { super(m, inv, title); imageWidth = 256; imageHeight = 236; label = c[0]; name = c[1]; deep = c[2]; trim = c[3]; back = HungryMimics.rl("textures/gui/" + skin + ".png"); bits = HungryMimics.rl("textures/gui/" + skin + "_bits.png"); this.mesh = mesh; this.body = body; this.size = size; }
    @Override protected void init() { super.init(); for (int i = 0; i < 4; i++) addRenderableWidget(new Plate(i)); }
    static MutableComponent t(String k, Object... a) { return Component.translatable("gui.hungrymimics." + k, a); }
    static MutableComponent said(String k, Object... a) { return Component.translatable("say.hungrymimics." + k, a); }
    void say(String k) { line = k; lineUntil = System.currentTimeMillis() + 3500; }
    void quiet() { line = null; }
    void send(int button) { PacketDistributor.sendToServer(new PotMenu.Press(menu.containerId, button)); }
    void shut() { book = menu.covered = false; }

    abstract String word(int button);
    abstract int icon(int button);
    abstract void click(int button);
    abstract Pose pose(float time, float part);
    abstract ItemStack bite();
    abstract Component words();
    /** -1: all fangs dark */
    abstract int fangs();
    abstract Component fangsName(int n);
    abstract void upper(GuiGraphics g, int x, int y, int mx, int my, float part);
    abstract void labels(GuiGraphics g);
    abstract void page(GuiGraphics g, int x, int y, int mx, int my);
    abstract void tips(GuiGraphics g, int mx, int my);

    private final class Plate extends AbstractButton {
        final int what; Plate(int what) { super(leftPos + (what < 2 ? 6 : 216), topPos + (what % 2 == 0 ? 156 : 188), 34, 28, Component.empty()); this.what = what; }
        @Override public Component getMessage() { return t(what == 2 ? book ? "back" : "book" : what == 3 ? "pet" : word(what)); }
        @Override protected void renderWidget(GuiGraphics g, int mx, int my, float part) { g.blit(bits, getX(), getY(), icon(what) * 36, isHoveredOrFocused() ? 54 : 24, 34, 28, 256, 128); middle(g, getMessage(), getX() + 17, getY() + 16, what == 0 ? 0xffce82 : 0xcec2b8); }
        @Override public void onPress() { setFocused(false); MimicScreen.this.setFocused(null); if (what == 2) { book = !book; menu.covered = book; return; } if (menu.mimic == null) return; shut(); click(what); }
        @Override protected void updateWidgetNarration(NarrationElementOutput o) { defaultButtonNarrationText(o); }
    }
    void middle(GuiGraphics g, Component c, int x, int y, int col) { FormattedCharSequence s = c.getVisualOrderText(); g.drawString(font, s, x - font.width(s) / 2, y, col, true); }
    int text(GuiGraphics g, Component c, int x, int y, int wide, int col) { for (var s : font.split(c, wide)) { g.drawString(font, s, x, y, col, true); y += 10; } return y; }

    @Override protected void renderBg(GuiGraphics g, float part, int mx, int my) {
        int x = leftPos, y = topPos; g.blit(back, x, y, 0, 0, 256, 236); if (menu.mimic == null) return;
        if (book) { g.fill(x + 9, y + 20, x + 247, y + 123, 0xFF000000 | deep); page(g, x, y, mx, my); }
        else { g.enableScissor(x + 10, y + 21, x + 246, y + 122); living(g, x + 126, y + 120, part); g.disableScissor(); g.pose().pushPose(); g.pose().translate(0, 0, 250); g.blit(bits, x, y + 20, 0, 0, 256, 22, 256, 128); g.pose().popPose(); upper(g, x, y, mx, my, part); }
        middle(g, line != null && System.currentTimeMillis() < lineUntil ? said(line) : words(), x + 128, y + 128, 0xe2d6c8); int q = fangs(); Component n = q < 0 ? Component.empty() : fangsName(q); int fx = x + 128 - (60 + (q < 0 ? 0 : font.width(n) + 5)) / 2;
        for (int i = 0; i < 5; i++) g.blit(bits, fx + i * 12, y + 139, (q < 0 || i > q ? 0 : q == 4 ? 2 : q == 0 ? 3 : 1) * 12, 84, 12, 10, 256, 128); if (q >= 0) g.drawString(font, n, fx + 64, y + 140, q == 4 ? 0xffd86e : q == 0 ? 0xc48a64 : 0xeedec4, true);
    }
    private void living(GuiGraphics g, int x, int y, float part) {
        Pose p = pose(minecraft.level.getGameTime() % 100000 + part, part); g.flush(); var pose = g.pose(); pose.pushPose(); pose.translate(x, y, 120); pose.scale(size, -size, size); pose.mulPose(Axis.XP.rotation(.13f)); var up = new org.joml.Vector3f(0, -1, 0); com.mojang.blaze3d.systems.RenderSystem.setShaderLights(up, up);
        var out = g.bufferSource(); PotRenderer.draw(mesh, body, p, false, pose, out, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1); PotRenderer.shapes(p, pose, out, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1); out.endBatch(); Lighting.setupForFlatItems(); PotRenderer.bites(p, bite(), minecraft.level, pose, out, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY); out.endBatch(); pose.popPose(); Lighting.setupFor3DItems();
    }
    @Override public boolean keyPressed(int key, int scan, int mods) { if (book && key == GLFW.GLFW_KEY_ESCAPE) { shut(); return true; } return super.keyPressed(key, scan, mods); }
    @Override public void render(GuiGraphics g, int mx, int my, float part) { super.render(g, mx, my, part); renderTooltip(g, mx, my); if (menu.mimic != null && menu.getCarried().isEmpty()) tips(g, mx, my); }
    void tip(GuiGraphics g, Component c, int mx, int my) { g.renderTooltip(font, font.split(c, 170), mx, my); }
    @Override protected void renderLabels(GuiGraphics g, int mx, int my) { middle(g, title, 128, 5, name); if (!book) labels(g); }
    static void tick(net.minecraft.client.Minecraft mc) { mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN, 1)); }
}
