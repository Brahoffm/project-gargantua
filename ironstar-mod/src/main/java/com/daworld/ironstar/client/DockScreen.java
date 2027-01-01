package com.daworld.ironstar.client;

import com.daworld.ironstar.Reg11;
import com.daworld.ironstar.net.Net;
import com.daworld.ironstar.ship.*;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/** The dock: the ship on the left, turning, and everything that can be changed on it on the right. */
public class DockScreen extends AbstractContainerScreen<Dock.DockMenu> {
    private EditBox name; private int named = -1; private float turn = 30, tilt = -12; private boolean drags; private final Inventory inv;
    public DockScreen(Dock.DockMenu m, Inventory i, Component t) { super(m, i, t); inv = i; imageWidth = 348; imageHeight = 230; }
    @Override protected void init() { super.init(); name = new EditBox(font, leftPos + 9, topPos + 125, 158, 14, Ui.tr("dock.name")); name.setMaxLength(24); name.setHint(Ui.tr("dock.name").withColor(0x6A7680)); name.setResponder(s -> { if (named >= 0) send(Dock.NAME, s, false); }); addRenderableWidget(name); named = -1; }
    private void send(int what, String t, boolean click) { if (click) Ui.click(1); PacketDistributor.sendToServer(new Net.DockDo(menu.dock.getBlockPos(), what, t)); }
    private boolean has(Item i) { Player p = inv.player; if (p.hasInfiniteMaterials() || inv.countItem(i) > 0) return true; for (int k = 0; k < 18; k++) if (menu.getSlot(k).getItem().is(i)) return true; return false; }
    private static final int RX = 178;
    private int[] part(Part p) { return p.kind < 3 ? new int[]{RX + 46 + p.nth() * 39, 19 + p.kind * 18, 37, 17} : new int[]{RX + 46 + p.nth() * 23, 73, 21, 17}; }
    private static int[] swatch(int what, int c) { return new int[]{RX + 46 + c * 7, 93 + what * 11, 7, 9}; }
    @Override protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos; Ui.window(g, x, y, imageWidth, imageHeight); Ui.slots(g, x, y, menu.slots); Ui.box(g, x + 8, y + 19, 160, 103, 0xFF0A0A16, Ui.EDGE); Ship s = menu.dock.ship(); mx -= x; my -= y; if (s == null) { g.drawWordWrap(font, Ui.tr("dock.none"), x + 18, y + 58, 142, Ui.DIM); return; }
        if (named != s.getId()) { named = -1; name.setValue(s.hasCustomName() ? s.getCustomName().getString() : ""); named = s.getId(); } if (!drags) turn += pt * .25f;
        g.enableScissor(x + 9, y + 20, x + 167, y + 121); var p = g.pose(); p.pushPose(); p.translate(x + 88, y + 70, 200); p.scale(6.2f, -6.2f, 6.2f); p.mulPose(Axis.XP.rotationDegrees(-tilt)); p.mulPose(Axis.YP.rotationDegrees(turn)); p.translate(0, -3, 1.2); RenderSystem.enableDepthTest(); Lighting.setupForEntityInInventory(); var b = g.bufferSource(); ShipArt.draw(p, b, LightTexture.FULL_BRIGHT, ShipArt.look(s, pt)); b.endBatch(); Lighting.setupFor3DItems(); p.popPose(); g.disableScissor();
        String[] rows = {"prow", "heart", "around", "extras"}; for (int k = 0; k < 4; k++) g.drawString(font, Ui.tr("dock." + rows[k]), x + RX, y + 24 + k * 18, Ui.DIM, false);
        for (Part q : Part.values()) { int[] r = part(q); boolean on = s.has(q), can = on || has(q.item()), o = Ui.in(mx, my, r[0], r[1], r[2], r[3]); Ui.box(g, x + r[0], y + r[1], r[2], r[3], on ? 0xFF2C4238 : o && can ? 0xFF38444E : Ui.PLATE, on ? Ui.GREEN : o && can ? Ui.AMBER : 0xFF3E4A54); g.renderFakeItem(new ItemStack(q.item()), x + r[0] + r[2] / 2 - 8, y + r[1]); if (!can) { p.pushPose(); p.translate(0, 0, 200); g.fill(x + r[0] + 1, y + r[1] + 1, x + r[0] + r[2] - 1, y + r[1] + r[3] - 1, 0x901E252B); p.popPose(); } }
        String[] what = {"hull", "metal", "glow"}; for (int w = 0; w < 3; w++) { g.drawString(font, Ui.tr("dock." + what[w]), x + RX, y + 93 + w * 11, Ui.DIM, false); for (int c = 0; c < 17; c++) { int[] r = swatch(w, c); int col = c == 16 ? new int[]{0xFF625F96, 0xFFDCB066, 0xFF8CE6EE}[w] : DyeColor.byId(c).getTextureDiffuseColor() | 0xFF000000; boolean on = s.dye(w) == (c == 16 ? -1 : c), o = Ui.in(mx, my, r[0], r[1], r[2], r[3]); g.fill(x + r[0], y + r[1], x + r[0] + 7, y + r[1] + 9, on ? 0xFFFFFFFF : o ? Ui.AMBER : 0xFF11161A); g.fill(x + r[0] + 1, y + r[1] + 1, x + r[0] + 6, y + r[1] + 8, col); if (c < 16 && !on && !has(DyeItem.byColor(DyeColor.byId(c)))) g.fill(x + r[0] + 1, y + r[1] + 4, x + r[0] + 6, y + r[1] + 5, 0xA0000000); } }
        text(g, 0, Ui.tr(s.drive() ? "dock.drive_off" : "dock.drive_on"), s.drive() || has(Reg11.DRIVE.get()), mx, my); if (s.drive()) text(g, 1, Ui.tr("dock.socket", s.sockets()), true, mx, my);
    }
    private static int[] below(int k) { return new int[]{RX + k * 82, 126, 80, 14}; }
    private void text(GuiGraphics g, int k, Component t, boolean can, int mx, int my) { int[] r = below(k); boolean o = Ui.in(mx, my, r[0], r[1], r[2], r[3]); Ui.box(g, leftPos + r[0], topPos + r[1], r[2], r[3], o && can ? 0xFF38444E : Ui.PLATE, o && can ? Ui.AMBER : 0xFF3E4A54); g.drawCenteredString(font, t, leftPos + r[0] + r[2] / 2, topPos + r[1] + 3, can ? Ui.TEXT : 0xFF5E6A74); }
    @Override protected void renderLabels(GuiGraphics g, int mx, int my) { g.drawString(font, title, 8, 5, Ui.AMBER, false); String e = String.format("%,d kFE", menu.power() / 1000); g.drawString(font, e, imageWidth - 8 - font.width(e), 5, Ui.DIM, false); g.drawString(font, Ui.tr("dock.stock"), 8, 186, Ui.DIM, false); Ship s = menu.dock.ship(); if (s != null) g.drawString(font, Ui.tr("dock.charge", Math.round(100f * s.power() / s.room())), 8, 198, 0xFF8CE6EE, false); }
    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt); renderTooltip(g, mx, my); Ship s = menu.dock.ship(); if (s == null) return; int x = mx - leftPos, y = my - topPos;
        for (Part q : Part.values()) { int[] r = part(q); if (Ui.in(x, y, r[0], r[1], r[2], r[3])) { ItemStack i = new ItemStack(q.item()); g.renderTooltip(font, java.util.stream.Stream.concat(java.util.stream.Stream.of(i.getHoverName().getVisualOrderText()), font.split(Component.translatable("tip.ironstar." + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(q.item()).getPath()).withColor(0x9AA7B0), 180).stream()).toList(), mx, my); } }
        for (int w = 0; w < 3; w++) for (int c = 0; c < 17; c++) { int[] r = swatch(w, c); if (Ui.in(x, y, r[0], r[1], r[2], r[3])) g.renderTooltip(font, c == 16 ? Ui.tr("dock.plain") : DyeItem.byColor(DyeColor.byId(c)).getDescription(), mx, my); } int[] r = below(1); if (s.drive() && Ui.in(x, y, r[0], r[1], r[2], r[3])) g.renderTooltip(font, font.split(Ui.tr(s.sockets() < Ship.FULL ? "dock.socket.tip" : "dock.socket.full"), 180), mx, my);
    }
    @Override public boolean mouseClicked(double mx, double my, int b) {
        int x = (int) mx - leftPos, y = (int) my - topPos; Ship s = menu.dock.ship(); if (b == 0 && s != null) {
            for (Part q : Part.values()) { int[] r = part(q); if (Ui.in(x, y, r[0], r[1], r[2], r[3])) { if (q.kind == 3 || !s.has(q)) send(q.ordinal(), "", true); return true; } } for (int w = 0; w < 3; w++) for (int c = 0; c < 17; c++) { int[] r = swatch(w, c); if (Ui.in(x, y, r[0], r[1], r[2], r[3])) { send(Dock.HULL + w * 20 + c, "", true); return true; } }
            int[] r = below(0); if (Ui.in(x, y, r[0], r[1], r[2], r[3])) { send(Dock.DRIVE, "", true); return true; } r = below(1); if (s.drive() && Ui.in(x, y, r[0], r[1], r[2], r[3])) { send(Dock.SOCKET, "", true); return true; } if (Ui.in(x, y, 9, 20, 158, 101)) { drags = true; return true; } }
        return super.mouseClicked(mx, my, b);
    }
    @Override public boolean mouseDragged(double mx, double my, int b, double dx, double dy) { if (drags) { turn += (float) dx; tilt = Math.clamp(tilt - (float) dy, -80, 80); return true; } return super.mouseDragged(mx, my, b, dx, dy); }
    @Override public boolean mouseReleased(double mx, double my, int b) { drags = false; return super.mouseReleased(mx, my, b); }
    @Override public boolean keyPressed(int k, int sc, int mod) { if (name.isFocused() && k != 256) { name.keyPressed(k, sc, mod); return true; } return super.keyPressed(k, sc, mod); }
}
