package com.daworld.ironstar.client;

import com.daworld.ironstar.net.Net;
import com.daworld.ironstar.ship.Dock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** What the wreck still needs, and the button that hands it in. */
public class WreckScreen extends Screen {
    private static final int W = 226, H = 190; private final Dock.WreckBE be; private int left, top;
    WreckScreen(Dock.WreckBE b) { super(Ui.tr("wreck.window")); be = b; }
    public static void open(Dock.WreckBE b) { if (!b.rising()) Minecraft.getInstance().setScreen(new WreckScreen(b)); }
    @Override protected void init() { left = (width - W) / 2; top = (height - H) / 2; }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void tick() { if (be.isRemoved() || be.rising()) onClose(); }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { super.renderBackground(g, mx, my, pt); Ui.window(g, left, top, W, H); }
    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt); g.drawString(font, title, left + 8, top + 5, Ui.AMBER, false); g.drawWordWrap(font, Ui.tr("wreck.text"), left + 8, top + 22, W - 16, Ui.TEXT); Dock.Need[] all = Dock.needs();
        for (int k = 0; k < all.length; k++) { int y = top + 46 + k * 19, n = be.given(k), m = all[k].count(); ItemStack i = new ItemStack(all[k].item()); Ui.box(g, left + 8, y, W - 16, 18, Ui.PLATE, n >= m ? Ui.GREEN : 0xFF3E4A54); g.renderItem(i, left + 11, y + 1); int have = minecraft.player.getInventory().countItem(all[k].item()); g.drawString(font, i.getHoverName(), left + 32, y + 5, Ui.TEXT, false); String c = n + " / " + m; g.drawString(font, c, left + W - 14 - font.width(c), y + 5, n >= m ? Ui.GREEN : have > 0 ? Ui.AMBER : Ui.DIM, false); if (Ui.in(mx, my, left + 10, y, 18, 18)) g.renderTooltip(font, i, mx, my); }
        boolean o = over(mx, my); Ui.box(g, left + 8, top + H - 25, W - 16, 17, o ? 0xFF38444E : Ui.PLATE, o ? 0xFFFFFFFF : Ui.AMBER); g.drawCenteredString(font, Ui.tr("wreck.hand"), left + W / 2, top + H - 20, Ui.TEXT);
    }
    private boolean over(double mx, double my) { return Ui.in(mx, my, left + 8, top + H - 25, W - 16, 17); }
    @Override public boolean mouseClicked(double mx, double my, int b) { if (b == 0 && over(mx, my)) { Ui.click(1); PacketDistributor.sendToServer(new Net.DockDo(be.getBlockPos(), 0, "")); return true; } return super.mouseClicked(mx, my, b); }
    @Override public boolean keyPressed(int k, int sc, int mod) { if (minecraft.options.keyInventory.matches(k, sc)) { onClose(); return true; } return super.keyPressed(k, sc, mod); }
}
