package com.daworld.woodworkershaven.client;

import com.daworld.woodworkershaven.Finish;
import com.daworld.woodworkershaven.PieceBE;
import com.daworld.woodworkershaven.StoreMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.List;

/** The inside of a piece, framed in its own wood or cloth, with its own metal at the corners. */
public final class StoreScreen extends AbstractContainerScreen<StoreMenu> {
    private String frame = "paint:pink", metal = "metal:gold";
    public StoreScreen(StoreMenu m, Inventory i, Component t) { super(m, i, t); imageHeight = 114 + m.rows * 18; inventoryLabelY = imageHeight - 94; look(m.at); }
    private void look(BlockPos at) {
        var l = Minecraft.getInstance().level; if (l == null || !(l.getBlockEntity(at) instanceof PieceBE b)) return; List<String> s = b.looks();
        for (int i = s.size() - 1; i >= 0; i--) { if (b.piece.slots().get(i).kind().equals("metal")) metal = s.get(i); } int m = b.piece.body(); if (m >= 0) frame = s.get(m);
    }
    @Override public void render(GuiGraphics g, int x, int y, float t) { super.render(g, x, y, t); renderTooltip(g, x, y); }
    @Override protected void renderLabels(GuiGraphics g, int x, int y) { g.drawString(font, title, titleLabelX, titleLabelY, 0x5A3A48, false); g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x5A3A48, false); }
    @Override protected void renderBg(GuiGraphics g, float t, int mx, int my) {
        int x = leftPos, y = topPos, w = imageWidth, h = imageHeight; g.fill(x - 7, y - 5, x + w + 9, y + h + 9, 0x50000000); tiles(g, x - 8, y - 8, w + 16, h + 16, frame); g.fill(x - 8, y - 8, x + w + 8, y - 7, 0x50FFFFFF); g.fill(x - 8, y + h + 7, x + w + 8, y + h + 8, 0x40000000);
        int c = Baker.rgb(metal) | 0xFF000000; g.fill(x - 2, y - 2, x + w + 2, y + h + 2, c); g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFFFBF3EE);
        for (int k = 0; k < 4; k++) { int a = k % 2 == 0 ? x - 8 : x + w - 2, b = k < 2 ? y - 8 : y + h - 2; g.fill(a, b, a + 10, b + 10, shade(c)); g.fill(a + 1, b + 1, a + 9, b + 9, c); g.fill(a + 4, b + 4, a + 6, b + 6, shade(c)); }
        for (Slot s : menu.slots) { int a = x + s.x - 1, b = y + s.y - 1; boolean ours = s.index < menu.rows * 9; g.fill(a, b, a + 18, b + 18, ours ? 0xFFD9B9C4 : 0xFFD8CCC6); g.fill(a + 1, b + 1, a + 18, b + 18, 0xFFFFFFFF); g.fill(a + 1, b + 1, a + 17, b + 17, ours ? 0xFFF0DCE2 : 0xFFEDE3DE); }
        g.fill(x + 7, y + 13 + menu.rows * 18 + 6, x + w - 7, y + 14 + menu.rows * 18 + 6, 0x30804A60);
    }
    private static int shade(int c) { return 0xFF000000 | (c >> 16 & 255) * 7 / 10 << 16 | (c >> 8 & 255) * 7 / 10 << 8 | (c & 255) * 7 / 10; }
    /** fills a place with the stuff a part is made of */
    static void tiles(GuiGraphics g, int x, int y, int w, int h, String f) {
        TextureAtlasSprite s = Baker.face(f); int c = Baker.tint(f); g.enableScissor(x, y, x + w, y + h); for (int a = 0; a < w; a += 16) for (int b = 0; b < h; b += 16) g.blit(x + a, y + b, 0, 16, 16, s, (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 1); g.disableScissor();
    }
}
