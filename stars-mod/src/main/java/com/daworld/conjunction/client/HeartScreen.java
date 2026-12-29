package com.daworld.conjunction.client;

import com.daworld.conjunction.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The galaxy as a map: stars on their rings, what they have shed on the right, and one star or the whole galaxy below. */
public final class HeartScreen extends AbstractContainerScreen<HeartMenu> {
    private static final ResourceLocation BG = Conjunction.rl("textures/gui/heart.png");
    private static final int GOLD = 0xFFE9AE4A, TEXT = 0xFFD9CFF2, DIM = 0xFF8F86B4, SX = 167, SY = 22, SC = 9, SR = 4, DX = 183, DY = 107, DW = 161, PC = 8, PR = 3;
    private int chosen = -1, shedRow, pickRow, sure; private List<ItemStack> shed = List.of();
    public HeartScreen(HeartMenu m, Inventory i, Component t) { super(m, i, t); imageWidth = 356; imageHeight = 246; }
    private final Fit fit = new Fit();
    @Override public void removed() { super.removed(); fit.close(); }
    @Override protected void init() { if (fit.open(imageWidth + 8, imageHeight + 8)) { width = minecraft.getWindow().getGuiScaledWidth(); height = minecraft.getWindow().getGuiScaledHeight(); } super.init(); }

    private void act(String a, int x, int y) { PacketDistributor.sendToServer(new Net.Act(menu.containerId, a, x, y)); }
    private static Component tr(String k, Object... a) { return Component.translatable("conjunction.ui." + k, a); }
    private boolean in(double mx, double my, int x, int y, int w, int h) { mx -= leftPos; my -= topPos; return mx >= x && my >= y && mx < x + w && my < y + h; }
    static String brief(long n) { return n < 1000 ? "" + n : n < 10_000 ? String.format(java.util.Locale.ROOT, "%.1fk", Math.floor(n / 100.) / 10) : n < 1_000_000 ? n / 1000 + "k" : String.format(java.util.Locale.ROOT, "%.1fm", Math.floor(n / 100_000.) / 10); }
    private Star star() { Star s = chosen < 0 || menu.be == null || !menu.be.open(chosen) ? null : Star.of(menu.slots.get(chosen).getItem()); if (s == null) chosen = -1; return s; }
    private boolean picks(Star s) { return !s.binary() && !s.is("wishing") && s.a().drops().size() > 1; }
    /** shows a star below the map */
    public void choose(int i) { chosen = i; pickRow = 0; sure = 0; }

    @Override protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        g.blit(BG, leftPos, topPos, 0, 0, imageWidth, imageHeight, 512, 256); HeartBE h = menu.be; if (h == null) return; if (sure > 0) sure--; shed = menu.shed(); float t = StarArt.clock(); g.pose().pushPose(); g.pose().translate(leftPos, topPos, 0);
        for (int i = 0; i < HeartBE.STARS; i++) { int[] q = HeartMenu.place(i); if (!h.open(i)) { disc(g, q[0] + 8, q[1] + 8, 9, 0xE00B0914); g.fill(q[0] + 7, q[1] + 7, q[0] + 9, q[1] + 9, 0xFF4A3F70); } else if (i == chosen) ring(g, q[0] + 8, q[1] + 8, GOLD); else if (h.star(i) != null && h.formed) grown(g, q[0] + 8, q[1] + 8, h.grown[i], h.star(i).a().color()); }
        var p = g.pose(); p.pushPose(); p.translate(HeartMenu.CX, HeartMenu.CY, 20); p.scale(1, -1, 1); StarArt.quad(p, g.bufferSource(), "item/star/heart", StarArt.fade(0xFFFFFF, h.formed ? 1 : .4f), 27 + (float) Math.sin(t * 2.2) * 1.2f, 0); p.popPose(); g.flush();
        // what they shed
        int rows = (shed.size() + SC - 1) / SC; shedRow = Math.clamp(shedRow, 0, Math.max(0, rows - SR));
        for (int k = 0; k < SC * SR; k++) { int x = SX + k % SC * 18, y = SY + k / SC * 18, n = k + shedRow * SC; g.fill(x, y, x + 17, y + 17, 0x40221A40); if (n >= shed.size()) continue; ItemStack s = shed.get(n); g.renderItem(s, x, y); count(g, brief(s.getCount()), x, y); if (in(mx, my, x, y, 18, 18)) g.fill(x, y, x + 16, y + 16, 0x60FFFFFF); }
        if (rows > SR) bar(g, SX + SC * 18, SY, SR * 18 - 1, shedRow, rows, SR); if (shed.isEmpty()) g.drawCenteredString(font, tr("empty"), SX + SC * 9, SY + 31, DIM);
        tank(g, 332, Fluids.WATER, menu.state.getInt("water")); tank(g, 341, Fluids.LAVA, menu.state.getInt("lava"));
        Star s = star(); if (s == null) all(g, h); else one(g, h, s, mx, my, t); g.pose().popPose();
    }
    private void count(GuiGraphics g, String n, int x, int y) { if (n.equals("1")) return; var p = g.pose(); p.pushPose(); p.translate(x + 16.5f, y + 16.5f, 200); float k = n.length() > 3 ? .6f : .75f; p.scale(k, k, 1); g.drawString(font, n, -font.width(n), -8, 0xFFFFFFFF, true); p.popPose(); }
    private static void bar(GuiGraphics g, int x, int y, int h, int at, int rows, int see) { g.fill(x, y, x + 2, y + h, 0xFF1B1531); int k = Math.max(6, h * see / rows), o = (h - k) * at / Math.max(1, rows - see); g.fill(x, y + o, x + 2, y + o + k, GOLD); }
    private static void disc(GuiGraphics g, int x, int y, int r, int c) { for (int d = -r; d < r; d++) { int w = (int) Math.round(Math.sqrt(r * r - (d + .5) * (d + .5))); g.fill(x - w, y + d, x + w, y + d + 1, c); } }
    private static void ring(GuiGraphics g, int x, int y, int c) { for (int k = 0; k < 64; k++) { double q = k * Math.PI / 32; int u = (int) Math.floor(x + Math.cos(q) * 9.6), v = (int) Math.floor(y + Math.sin(q) * 9.6); g.fill(u, v, u + 1, v + 1, c); } }
    /** how far a star has grown runs round its place */
    private static void grown(GuiGraphics g, int x, int y, double q, int c) { for (int k = 0; k < 64 * q; k++) { double a = k * Math.PI / 32 - Math.PI / 2; int u = (int) Math.floor(x + Math.cos(a) * 9.1), v = (int) Math.floor(y + Math.sin(a) * 9.1); g.fill(u, v, u + 1, v + 1, 0xFF000000 | c); } }
    private void tank(GuiGraphics g, int x, Fluid f, int n) {
        g.fill(x, SY, x + 7, SY + 71, 0xFF5C4E94); g.fill(x + 1, SY + 1, x + 6, SY + 70, 0xFF0D0A1A); int h = n <= 0 ? 0 : Math.max(1, (int) (69L * n / HeartBE.TANK)); if (h == 0) return; var e = IClientFluidTypeExtensions.of(f); var s = minecraft.getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS).apply(e.getStillTexture()); int c = e.getTintColor(), y = SY + 70;
        g.enableScissor(leftPos + x + 1, topPos + y - h, leftPos + x + 6, topPos + y); for (int k = 0; k < h; k += 16) g.blit(x + 1, y - k - 16, 0, 16, 16, s, (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 1); g.disableScissor();
    }
    private void line(GuiGraphics g, Component c, int x, int y, int col, int room) { var l = font.split(c, room); for (int i = 0; i < Math.min(3, l.size()); i++) g.drawString(font, l.get(i), x, y + i * 10, col, false); }

    /** the whole galaxy: what is missing, or what comes in an hour */
    private void all(GuiGraphics g, HeartBE h) {
        if (!h.formed) { boolean m = h.missing > 0; line(g, tr(m ? "missing" : "blocked", m ? h.missing : h.blocked), DX, DY, 0xFFFF8A6A, DW); line(g, tr(m ? "missing.how" : "blocked.how"), DX, DY + 14, TEXT, DW); return; }
        Map<Item, Double> sum = new LinkedHashMap<>(); double w = h.wander(); boolean any = false; for (int i = 0; i < HeartBE.STARS; i++) if (h.open(i) && h.star(i) != null) { any = true; double v = (i < 4 ? Config.innerNow() : 1) * w; for (var q : h.gifts(i)) sum.merge(q.drop().item(), q.hourly() * v, Double::sum); }
        g.drawString(font, any ? tr("all") : tr("none"), DX, DY, GOLD, false); List<Map.Entry<Item, Double>> l = new ArrayList<>(sum.entrySet()); l.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        for (int k = 0; k < Math.min(12, l.size()); k++) { int x = DX + k % 2 * 82, y = DY + 13 + k / 2 * 17; g.renderItem(new ItemStack(l.get(k).getKey()), x, y); g.drawString(font, tr("hour", StarItem.num(l.get(k).getValue())), x + 19, y + 4, TEXT, false); }
        g.drawString(font, tr("how"), DX, DY + 119, DIM, false);
    }
    private void one(GuiGraphics g, HeartBE h, Star s, int mx, int my, float t) {
        var p = g.pose(); p.pushPose(); p.translate(DX + 15, DY + 17, 60); p.scale(1, -1, 1); StarArt.star(p, g.bufferSource(), s, 1, 42, t); p.popPose(); g.flush(); int x = DX + 38; List<net.minecraft.util.FormattedCharSequence> name = font.split(s.name(), DW - 50);
        int y = DY; for (int i = 0; i < Math.min(2, name.size()); i++, y += 10) g.drawString(font, name.get(i), x, y, GOLD, false); g.drawString(font, s.rankName(), x, y, DIM, false); y += 10;
        g.drawString(font, "x", DX + DW - 6, DY, in(mx, my, DX + DW - 8, DY - 2, 10, 11) ? 0xFFFFFFFF : DIM, false);
        boolean dark = s.is("eclipse") && !HeartBE.night(h.getLevel()), none = s.is("echo") && h.gifts(chosen).isEmpty(); double q = h.grown[chosen];
        if (!s.is("wanderer")) { Component c = dark ? tr("day") : none ? tr("nothing") : q >= 1 ? tr("waits") : tr("grown", (int) (q * 100)); g.drawString(font, c, x, y, TEXT, false); y += 11; g.fill(x, y, x + 104, y + 3, 0xFF1B1531); g.fill(x, y, x + (int) (104 * Math.min(1, q)), y + 3, 0xFF000000 | s.a().color()); }
        y = DY + 46; double v = (chosen < 4 ? Config.innerNow() : 1) * h.wander(); if (s.a().type() == Kinds.Type.WONDER && !s.is("eclipse")) { List<Component> l = new ArrayList<>(); StarItem.about(s, l); line(g, l.getFirst(), DX, y, 0xFFC9A8FF, DW); y += 32; }
        if (!s.is("wishing") && !s.is("wanderer")) for (var i : h.gifts(chosen)) { g.renderItem(new ItemStack(i.drop().item()), DX, y - 4); g.drawString(font, tr("hour", StarItem.num(i.hourly() * v)), DX + 20, y, TEXT, false); y += 18; }
        if (s.nova() && Config.novaNow() > 0) { int c = h.haul(chosen) < Math.min(1, Config.novaNow()) ? 0xFF7A6A90 : in(mx, my, DX + 86, DY + 41, 74, 14) ? 0xFFFFFFFF : 0xFFFF8A6A; g.fill(DX + 86, DY + 41, DX + 160, DY + 55, c); g.fill(DX + 87, DY + 42, DX + 159, DY + 54, 0xFF2A1020); g.drawCenteredString(font, tr(sure > 0 ? "nova.sure" : "nova"), DX + 123, DY + 44, c); }
        if (!picks(s)) return; var d = s.a().drops(); int rows = (d.size() + PC - 1) / PC; pickRow = Math.clamp(pickRow, 0, Math.max(0, rows - PR)); int at = Math.floorMod(s.pick(), d.size());
        g.drawString(font, tr("gives"), DX, DY + 63, DIM, false); for (int k = 0; k < PC * PR && k + pickRow * PC < d.size(); k++) { int n = k + pickRow * PC, a = DX + k % PC * 18, b = DY + 74 + k / PC * 18; g.fill(a, b, a + 17, b + 17, n == at ? GOLD : in(mx, my, a, b, 18, 18) ? 0xFF8F7FD0 : 0xFF3A3160); g.fill(a + 1, b + 1, a + 16, b + 16, 0xFF120E22); p.pushPose(); p.translate(a + .5f, b + .5f, 0); g.renderItem(new ItemStack(d.get(n).item()), 0, 0); p.popPose(); }
        if (rows > PR) bar(g, DX + PC * 18 + 2, DY + 74, PR * 18 - 1, pickRow, rows, PR);
    }
    @Override protected void renderLabels(GuiGraphics g, int mx, int my) { var l = font.split(title, 44); for (int i = 0; i < Math.min(2, l.size()); i++) g.drawString(font, l.get(i), 7, 6 + i * 9, GOLD, false); g.drawString(font, tr("shed"), SX, 7, GOLD, false); }

    private int shedAt(double mx, double my) { if (!in(mx, my, SX, SY, SC * 18, SR * 18)) return -1; int k = (int) (mx - leftPos - SX) / 18 + ((int) (my - topPos - SY) / 18 + shedRow) * SC; return k < shed.size() ? k : -1; }
    private int pickAt(double mx, double my, Star s) { if (s == null || !picks(s) || !in(mx, my, DX, DY + 74, PC * 18, PR * 18)) return -1; int k = (int) (mx - leftPos - DX) / 18 + ((int) (my - topPos - DY - 74) / 18 + pickRow) * PC; return k < s.a().drops().size() ? k : -1; }
    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt); renderTooltip(g, mx, my); HeartBE h = menu.be; if (h == null || !menu.getCarried().isEmpty()) return; Star s = star(); int k = shedAt(mx, my), n = pickAt(mx, my, s);
        if (k >= 0) { List<Component> l = new ArrayList<>(getTooltipFromItem(minecraft, shed.get(k))); l.add(tr("left", String.format(java.util.Locale.ROOT, "%,d", shed.get(k).getCount())).copy().withStyle(ChatFormatting.LIGHT_PURPLE)); l.add(tr("take").copy().withStyle(ChatFormatting.DARK_GRAY)); g.renderComponentTooltip(font, l, mx, my); }
        else if (n >= 0) { var d = s.a().drops().get(n); g.renderComponentTooltip(font, List.of(new ItemStack(d.item()).getHoverName(), tr("hour", StarItem.num(d.hourly() * s.times() * (chosen < 4 ? Config.innerNow() : 1) * h.wander())).copy().withStyle(ChatFormatting.GRAY)), mx, my); }
        else if (s != null && s.nova() && in(mx, my, DX + 86, DY + 41, 74, 14)) g.renderTooltip(font, font.split(tr(h.haul(chosen) < Math.min(1, Config.novaNow()) ? "nova.young" : "nova.tip", StarItem.num(Math.floor(h.haul(chosen) * 10) / 10), StarItem.num(Config.novaNow())), 170), mx, my);
        else for (int f = 0; f < 2; f++) if (in(mx, my, 332 + f * 9, SY, 7, 71)) g.renderComponentTooltip(font, List.of(tr(f == 0 ? "water" : "lava", menu.state.getInt(f == 0 ? "water" : "lava") / 1000, HeartBE.TANK / 1000), tr("bucket").copy().withStyle(ChatFormatting.DARK_GRAY)), mx, my);
        for (int i = 0; i < HeartBE.STARS; i++) { int[] q = HeartMenu.place(i); if (!in(mx, my, q[0], q[1], 16, 16)) continue; if (!h.open(i)) g.renderTooltip(font, tr("locked." + (HeartBE.orbit(i) + 1)), mx, my); else if (menu.slots.get(i).getItem().isEmpty()) g.renderTooltip(font, tr(i < 4 ? "first" : "place"), mx, my); }
    }

    @Override public boolean mouseClicked(double mx, double my, int b) {
        int k = shedAt(mx, my); if (k >= 0 && b < 2) { act("take", Item.getId(shed.get(k).getItem()), hasShiftDown() ? 1 : b == 1 ? 2 : 0); return true; } Star s = star(); int n = pickAt(mx, my, s);
        if (n >= 0) { act("pick", chosen, n); click(); return true; }
        if (s != null && in(mx, my, DX + DW - 8, DY - 2, 10, 11)) { choose(-1); click(); return true; }
        if (s != null && s.nova() && Config.novaNow() > 0 && in(mx, my, DX + 86, DY + 41, 74, 14)) { click(); if (menu.be.haul(chosen) < Math.min(1, Config.novaNow())) return true; if (sure > 0) { act("nova", chosen, 0); sure = 0; } else sure = 400; return true; }
        for (int f = 0; f < 2; f++) if (in(mx, my, 332 + f * 9, SY, 7, 71)) { act("liquid", f, 0); return true; }
        return super.mouseClicked(mx, my, b);
    }
    private void click() { minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1)); }
    /** a right click with an empty pointer looks at a star instead of taking it */
    @Override protected void slotClicked(Slot s, int i, int b, ClickType t) { if (s != null && s.index < HeartBE.STARS && b == 1 && t == ClickType.PICKUP && menu.getCarried().isEmpty() && s.hasItem()) { choose(s.index); click(); return; } super.slotClicked(s, i, b, t); }
    @Override public boolean mouseScrolled(double mx, double my, double dx, double dy) { if (in(mx, my, 163, 18, 186, 80)) { shedRow -= (int) Math.signum(dy); return true; } if (in(mx, my, 178, 102, 171, 137)) { pickRow -= (int) Math.signum(dy); return true; } return super.mouseScrolled(mx, my, dx, dy); }
}
