package com.daworld.woodworkershaven.client;

import com.daworld.woodworkershaven.Finish;
import com.daworld.woodworkershaven.Net;
import com.daworld.woodworkershaven.Piece;
import com.daworld.woodworkershaven.PieceBlock;
import com.daworld.woodworkershaven.WoodworkersHaven;
import com.daworld.woodworkershaven.WorkBlock;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The pattern book: every piece by room, what goes into it, and the button that opens the book at it. */
public final class BookScreen extends Screen {
    static final int W = 356, H = 218, COLS = 6, ROWS = 6, CELL = 26; private static final int INK = 0xFF5A3A48, SOFT = 0xFF9A7484, ROSE = 0xFFD67898, GOLD = 0xFFD9AE5E;
    private static String room = "", want = ""; private static int scroll; private static Piece shown;
    private final boolean off; private final Fit fit = new Fit(); private final List<String> rooms = new ArrayList<>(List.of("")); private List<PieceBlock> list = List.of(); private EditBox find; private int x, y;
    public BookScreen(InteractionHand h) { super(Component.translatable("item.woodworkershaven.pattern_book")); off = h == InteractionHand.OFF_HAND; for (Piece p : Piece.ALL) if (!rooms.contains(p.room)) rooms.add(p.room); }

    /** how a part looks on a page */
    public static ItemStack icon(Piece p, Piece.Need n, List<String> looks) { return n.part().equals("glass") ? new ItemStack(Items.GLASS_PANE, n.count()) : WoodworkersHaven.part(n.part()).of(n.slot() < 0 ? "" : List.of("board", "leg", "front").contains(n.part()) && !Finish.wood(looks.get(n.slot())) ? "minecraft:oak_planks" : looks.get(n.slot()), n.count()); }
    static String title(String room) { return room.isEmpty() ? Component.translatable("woodworkershaven.all").getString() : room; }

    @Override protected void init() {
        if (fit.open(W + 8, H + 8)) { var w = minecraft.getWindow(); width = w.getGuiScaledWidth(); height = w.getGuiScaledHeight(); } x = (width - W) / 2; y = (height - H) / 2;
        find = new EditBox(font, x + 96, y + 13, 74, 12, Component.translatable("woodworkershaven.search")); find.setBordered(false); find.setTextColor(0x5A3A48); find.setTextShadow(false); find.setHint(Component.translatable("woodworkershaven.search").withColor(0xB79AA6)); find.setValue(want); find.setResponder(s -> { want = s; scroll = 0; fill(); }); addRenderableWidget(find); fill();
        ItemStack s = minecraft.player.getItemInHand(off ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND); PieceBlock b = com.daworld.woodworkershaven.PatternBookItem.chosen(s); if (shown == null) shown = b == null ? list.isEmpty() ? Piece.ALL.get(11) : list.getFirst().piece : b.piece;
    }
    private void fill() { String q = want.toLowerCase(Locale.ROOT); list = WoodworkersHaven.blocks().stream().filter(b -> !(b instanceof WorkBlock) && (room.isEmpty() || b.piece.room.equals(room)) && b.piece.name.toLowerCase(Locale.ROOT).contains(q)).toList(); }
    private int last() { return Math.max(0, (list.size() + COLS - 1) / COLS - ROWS); }
    private static boolean in(double mx, double my, int a, int b, int w, int h) { return mx >= a && my >= b && mx < a + w && my < b + h; }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float t) {
        super.renderBackground(g, mx, my, t); g.fill(x + 3, y + 4, x + W + 4, y + H + 5, 0x60000000); StoreScreen.tiles(g, x, y, W, H, "cloth:hot"); g.renderOutline(x, y, W, H, 0xFF9C4668); g.renderOutline(x + 2, y + 2, W - 4, H - 4, GOLD);
        g.fill(x + 6, y + 6, x + W / 2 + 2, y + H - 6, 0xFFFCF4F0); g.fill(x + W / 2 + 4, y + 6, x + W - 6, y + H - 6, 0xFFFCF4F0); for (int i = 0; i < 8; i++) { int a = 0x18 - i * 3; g.fill(x + W / 2 + 1 - i, y + 6, x + W / 2 + 2 - i, y + H - 6, a << 24); g.fill(x + W / 2 + 4 + i, y + 6, x + W / 2 + 5 + i, y + H - 6, a << 24); }
        for (int k = 0; k < 4; k++) { int a = k % 2 == 0 ? x : x + W - 9, b = k < 2 ? y : y + H - 9; g.fill(a, b, a + 9, b + 9, GOLD); g.fill(a + 3, b + 3, a + 6, b + 6, 0xFF9C6F2C); }
    }
    @Override public void render(GuiGraphics g, int mx, int my, float t) {
        super.render(g, mx, my, t); ItemStack tip = ItemStack.EMPTY; g.fill(x + 94, y + 23, x + 172, y + 24, 0xFFE3C3CE);
        // the room, with an arrow on either side
        g.drawString(font, "<", x + 11, y + 13, in(mx, my, x + 8, y + 9, 10, 14) ? ROSE : SOFT, false); g.drawString(font, ">", x + 85, y + 13, in(mx, my, x + 82, y + 9, 10, 14) ? ROSE : SOFT, false); fitted(g, title(room), x + 50, y + 13, 62, INK, true);
        for (int i = 0; i < COLS * ROWS; i++) { int n = i + scroll * COLS; if (n >= list.size()) break; PieceBlock b = list.get(n); int a = x + 10 + i % COLS * CELL, c = y + 29 + i / COLS * (CELL + 2); boolean on = b.piece == shown, over = in(mx, my, a, c, CELL - 2, CELL);
            g.fill(a, c, a + CELL - 2, c + CELL, on ? 0xFFF3C6D5 : over ? 0xFFF9E1E9 : 0xFFF5EAE6); if (on) g.renderOutline(a, c, CELL - 2, CELL, ROSE); g.pose().pushPose(); g.pose().translate(a + 12, c + 13, 0); g.pose().scale(1.3f, 1.3f, 1); g.renderItem(new ItemStack(b), -8, -8); g.pose().popPose(); if (over) tip = new ItemStack(b); }
        if (last() > 0) { int h = ROWS * (CELL + 2) - 2, k = Math.max(12, h * ROWS / (last() + ROWS)), a = y + 29 + (h - k) * scroll / last(); g.fill(x + 168, y + 29, x + 171, y + 29 + h, 0xFFF0DEE4); g.fill(x + 168, a, x + 171, a + k, ROSE); }
        g.drawString(font, Component.translatable("woodworkershaven.pieces", list.size()), x + 11, y + H - 17, SOFT, false);
        if (shown != null) { ItemStack p = page(g, mx, my, t); if (!p.isEmpty()) tip = p; } if (!tip.isEmpty()) g.renderTooltip(font, tip, mx, my);
    }
    private void fitted(GuiGraphics g, String s, int cx, int cy, int most, int color, boolean mid) { float k = Math.min(1, most / (float) font.width(s)); g.pose().pushPose(); g.pose().translate(cx, cy + (1 - k) * 4, 0); g.pose().scale(k, k, 1); g.drawString(font, s, mid ? -font.width(s) / 2 : 0, 0, color, false); g.pose().popPose(); }
    private ItemStack page(GuiGraphics g, int mx, int my, float t) {
        int a = x + W / 2 + 10, w = W / 2 - 22; ItemStack tip = ItemStack.EMPTY; PieceBlock b = WoodworkersHaven.block(shown.id); fitted(g, b.getName().getString(), a + w / 2, y + 12, w, INK, true); fitted(g, shown.room + "  -  " + Component.translatable("woodworkershaven.size", shown.w(), shown.d(), shown.h()).getString(), a + w / 2, y + 23, w, SOFT, true);
        g.fill(a, y + 35, a + w, y + 109, 0xFFF7E8EC); g.renderOutline(a, y + 35, w, 74, 0xFFEACBD5); spin(g, new ItemStack(b), a + w / 2, y + 72, 60);
        int i = 0; List<String> l = shown.looks(); g.drawString(font, Component.translatable("woodworkershaven.needs"), a, y + 114, INK, false);
        for (Piece.Need n : shown.needs()) { int c = a + i % 5 * 31, d = y + 126 + i / 5 * 20; ItemStack s = icon(shown, n, l); g.fill(c, d, c + 18, d + 18, 0xFFF3E4E0); g.renderItem(s, c + 1, d + 1); g.drawString(font, "" + n.count(), c + 20, d + 6, INK, false); if (in(mx, my, c, d, 29, 18)) tip = s; i++; }
        boolean over = in(mx, my, a + 8, y + H - 29, w - 16, 18); g.fill(a + 8, y + H - 29, a + w - 8, y + H - 11, over ? 0xFFE88CAB : ROSE); g.renderOutline(a + 8, y + H - 29, w - 16, 18, GOLD); String s = Component.translatable("woodworkershaven.build").getString(); g.drawString(font, s, a + w / 2 - font.width(s) / 2, y + H - 24, 0xFFFFFFFF, false); return tip;
    }
    static void spin(GuiGraphics g, ItemStack s, int cx, int cy, float size) {
        var mc = Minecraft.getInstance(); var m = mc.getItemRenderer().getModel(s, null, null, 0); g.pose().pushPose(); g.pose().translate(cx, cy, 200); g.pose().scale(size, -size, size); g.pose().mulPose(Axis.XP.rotationDegrees(24)); g.pose().mulPose(Axis.YP.rotationDegrees(180 + (float) Math.sin(net.minecraft.Util.getMillis() / 1600d) * 42 + 24));
        com.mojang.blaze3d.platform.Lighting.setupForFlatItems(); g.pose().translate(-.5, -.5, -.5); for (var q : m.getRenderPasses(s, true)) for (var r : q.getRenderTypes(s, true)) mc.getItemRenderer().renderModelLists(q, s, net.minecraft.client.renderer.LightTexture.FULL_BRIGHT, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, g.pose(), g.bufferSource().getBuffer(r)); g.flush(); com.mojang.blaze3d.platform.Lighting.setupFor3DItems(); g.pose().popPose();
    }
    private void click() { minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.1f)); }
    @Override public boolean mouseClicked(double mx, double my, int k) {
        for (int s : new int[]{-1, 1}) if (in(mx, my, s < 0 ? x + 8 : x + 82, y + 9, 10, 14)) { room = rooms.get(Math.floorMod(rooms.indexOf(room) + s, rooms.size())); scroll = 0; fill(); click(); return true; }
        for (int i = 0; i < COLS * ROWS; i++) { int n = i + scroll * COLS; if (n < list.size() && in(mx, my, x + 10 + i % COLS * CELL, y + 29 + i / COLS * (CELL + 2), CELL - 2, CELL)) { shown = list.get(n).piece; click(); return true; } }
        if (shown != null && in(mx, my, x + W / 2 + 18, y + H - 29, W / 2 - 38, 18)) { PacketDistributor.sendToServer(new Net.Choose(shown.id, off)); click(); onClose(); return true; } return super.mouseClicked(mx, my, k);
    }
    @Override public boolean mouseScrolled(double mx, double my, double a, double b) { int n = Math.clamp(scroll - (int) Math.signum(b), 0, last()); if (n != scroll) scroll = n; return true; }
    @Override public void removed() { fit.close(); super.removed(); }
    @Override public boolean isPauseScreen() { return false; }
}
