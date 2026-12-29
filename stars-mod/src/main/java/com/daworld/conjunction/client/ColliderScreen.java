package com.daworld.conjunction.client;

import com.daworld.conjunction.Collide;
import com.daworld.conjunction.ColliderMenu;
import com.daworld.conjunction.Conjunction;
import com.daworld.conjunction.Star;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class ColliderScreen extends AbstractContainerScreen<ColliderMenu> {
    private static final ResourceLocation BG = Conjunction.rl("textures/gui/collider.png");
    public ColliderScreen(ColliderMenu m, Inventory i, Component t) { super(m, i, t); imageWidth = 176; imageHeight = 174; }
    @Override protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        g.blit(BG, leftPos, topPos, 0, 0, imageWidth, imageHeight, 512, 256); if (menu.be == null) return; int x = leftPos + 88, y = topPos + 40; Collide n = menu.be.next(); float q = n == null ? 0 : Math.min(1, (menu.be.done + pt) / Math.max(1, menu.be.takes)), t = StarArt.clock();
        // two lights run from the altars to the middle
        for (int side = -1; side < 2; side += 2) for (int k = 0; k < 14; k++) { int px = side * (34 - k * 2), py = (int) Math.round(Math.sin(k * .5 + (side > 0 ? 0 : Math.PI)) * 4) + 4; boolean on = n != null && k <= q * 14; g.fill(x + px, y + py, x + px + 1, y + py + 1, on ? 0xFFFFE8B0 : 0xFF6A5A98); if (on && k == (int) (q * 14)) g.fill(x + px - 1, y + py - 1, x + px + 2, y + py + 2, 0xFFFFFFFF); }
        if (n == null) return; var p = g.pose(); p.pushPose(); p.translate(x, y + 4, 60); p.scale(1, -1, 1); StarArt.star(p, g.bufferSource(), n.out(), .35f + .4f * q, 26 + 6 * q, t); p.popPose(); g.flush();
    }
    @Override protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawCenteredString(font, title, 88, 9, 0xFFE9AE4A); if (menu.be == null) return; Collide n = menu.be.next(); if (n != null) { Component c = n.out().name(); if (font.width(c) < 168) g.drawCenteredString(font, c, 88, 21, 0xFFD9CFF2); }
    }
    @Override public void render(GuiGraphics g, int mx, int my, float pt) { super.render(g, mx, my, pt); renderTooltip(g, mx, my); }
}
