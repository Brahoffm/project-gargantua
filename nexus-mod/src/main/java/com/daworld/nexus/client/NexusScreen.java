package com.daworld.nexus.client;

import com.daworld.nexus.*;
import com.daworld.nexus.build.Plan;
import com.daworld.nexus.scout.Scouts;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;

import java.util.*;

/** The desk of a Nexus: storage and orders, scouts, builder, master control, looks, growing and rules. */
public final class NexusScreen extends AbstractContainerScreen<NexusMenu> {
    static final int BACK = 0xFF1E252B, PLATE = 0xFF2A333B, DARK = 0xFF11161A, EDGE = 0xFF62727F, SLOT = 0xFF3E4A54, AMBER = 0xFFF2A33A, WARM = 0xFF5A4222, TEXT = 0xFFEDE7D8, DIM = 0xFF93A0AA, GREEN = 0xFF7CE08A, RED = 0xFFFF7460, GOLD = 0xFFFFDC96, SKY = 0xFF78D2FF;
    private static final int W = 264, H = 222; private static final String[] TABS = {"storage", "scouts", "builder", "control", "look", "grow", "rules"}; private static final int[] CREW = {0xFFFF963C, 0xFF78D2FF, 0xFFFAC83C};
    private static final ItemStack[] ICONS = new ItemStack[7]; private static int icons;
    private final Fit fit = new Fit(); private EditBox find, amount, keep, limit, place, allow, plan, drone; private Key pick; private int first, sort, linkTop, placeTop, planTop, job; private boolean tower, slide, lands; private int buying = -1; private double zoom = 1, px, pz, dragX, dragZ; private boolean drag; private ResourceLocation map; private DynamicTexture paint; private CompoundTag drawn; private Ghosts.Shape model; private String modelOf = ""; private String seek = ""; private int time; private String said = "";
    private record Hot(int x, int y, int w, int h, Runnable r, Component tip) { } private final List<Hot> hot = new ArrayList<>();

    public NexusScreen(NexusMenu m, Inventory i, Component t) { super(m, i, t); imageWidth = W; imageHeight = H; inventoryLabelY = -999; titleLabelY = -999; }
    static MutableComponent tr(String k, Object... a) { return Nexus.tr("gui." + k, a); }
    private CompoundTag s() { return menu.state; } private int level() { return s().getInt("level"); }
    private EditBox box(int x, int y, int w, int max, String hint) { EditBox b = new EditBox(font, leftPos + x, topPos + y, w, 10, Component.empty()); b.setBordered(false); b.setMaxLength(max); b.setTextColor(TEXT & 0xFFFFFF); if (hint != null) b.setHint(tr(hint).withStyle(net.minecraft.ChatFormatting.DARK_GRAY)); addRenderableWidget(b); return b; }
    @Override protected void init() {
        if (fit.open(W + 8, H + 8)) { var w = minecraft.getWindow(); width = w.getGuiScaledWidth(); height = w.getGuiScaledHeight(); } super.init(); String[] was = find == null ? null : new String[]{find.getValue(), amount.getValue(), place.getValue()};
        find = box(34, 24, 92, 60, "search"); amount = box(174, 71, 47, 9, null); keep = box(218, 100, 34, 9, "none"); limit = box(218, 113, 34, 9, "none"); place = box(191, 34, 64, 40, "find"); allow = box(33, 170, 90, 16, "player"); plan = box(168, 24, 72, 24, null); drone = box(164, 172, 88, 16, "noname");
        if (was != null) { find.setValue(was[0]); amount.setValue(was[1]); place.setValue(was[2]); } else amount.setValue("64"); find.setResponder(q -> { first = 0; search(); }); amount.setResponder(q -> pick()); place.setResponder(q -> placeTop = 0); shown(); search();
    }
    @Override public void removed() { super.removed(); fit.close(); if (paint != null) paint.close(); paint = null; if (model != null) model.close(); model = null; }
    private void shown() { int t = menu.tab; boolean st = t == NexusMenu.STORE && level() > 0; find.visible = st; amount.visible = st && pick != null && pick.isItem(); keep.visible = limit.visible = st && pick != null; place.visible = t == NexusMenu.SCOUT && level() > 1; allow.visible = t == NexusMenu.RULES && level() > 0; plan.visible = t == NexusMenu.BUILD && s().contains("sel"); drone.visible = t == NexusMenu.LOOK && level() > 0 && !tower; for (EditBox b : new EditBox[]{find, amount, keep, limit, place, allow, plan, drone}) if (!b.visible && b.isFocused()) { b.setFocused(false); setFocused(null); } }
    // ---------- to the server
    private void send(String what, CompoundTag t) { PacketDistributor.sendToServer(new Net.Do(menu.containerId, what, t)); }
    private void send(String what, int i) { CompoundTag t = new CompoundTag(); t.putInt("i", i); send(what, t); }
    private void send(String what, String q) { CompoundTag t = new CompoundTag(); t.putString("q", q); send(what, t); }
    private void send(String what, Key k, long n) { CompoundTag t = new CompoundTag(); t.put("k", k.save(minecraft.level.registryAccess())); t.putLong("n", n); send(what, t); }
    private void search() { CompoundTag t = new CompoundTag(); t.putString("q", find.getValue()); t.putInt("sort", sort); t.putInt("i", first); send("find", t); }
    private void pick() { if (pick != null) send("pick", pick, number(amount.getValue())); }
    /** also takes 64k, 2.5m and 1b */
    static long number(String s) { s = s.strip().toLowerCase(Locale.ROOT).replace(",", ""); if (s.isEmpty()) return 0; double f = switch (s.charAt(s.length() - 1)) { case 'k' -> 1e3; case 'm' -> 1e6; case 'b' -> 1e9; case 't' -> 1e12; default -> 1; }; try { return (long) Math.min(1e12, Math.max(0, Double.parseDouble(f > 1 ? s.substring(0, s.length() - 1) : s) * f)); } catch (NumberFormatException e) { return 0; } }
    private void choose(Key k) { pick = k; menu.say = null; shown(); keep.setValue(""); limit.setValue(""); fresh = true; pick(); } private boolean fresh;
    void tab(int t) { if (t != NexusMenu.STORE) adding = -1; menu.tab = t; send("tab", t); menu.state = keepBasics(); shown(); setFocused(null); }
    private CompoundTag keepBasics() { CompoundTag t = new CompoundTag(); for (String k : new String[]{"level", "energy", "maxEnergy", "use", "runs", "style", "light", "pieces", "size", "kinds", "mostKinds", "links"}) if (s().contains(k)) t.put(k, s().get(k)); return t; }

    // ---------- drawing helpers
    private static void fill(GuiGraphics g, int x, int y, int w, int h, int c) { if (w > 0 && h > 0) g.fill(x, y, x + w, y + h, c); }
    static void box(GuiGraphics g, int x, int y, int w, int h, int f, int e) { fill(g, x, y, w, h, e); fill(g, x + 1, y + 1, w - 2, h - 2, f); }
    private void small(GuiGraphics g, Component t, int x, int y, int c) { g.pose().pushPose(); g.pose().translate(x, y, 0); g.pose().scale(.75f, .75f, 1); g.drawString(font, t, 0, 0, c, false); g.pose().popPose(); }
    private void small(GuiGraphics g, String t, int x, int y, int c) { small(g, Component.literal(t), x, y, c); }
    private String cut(String t, int w) { return font.width(t) <= w ? t : font.plainSubstrByWidth(t, w - 4) + ".."; }
    private void bar(GuiGraphics g, int x, int y, int w, int h, double u, int c) { box(g, x, y, w, h, DARK, SLOT); fill(g, x + 1, y + 1, (int) ((w - 2) * Math.clamp(u, 0, 1)), h - 2, c); }
    private boolean in(int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; } private int mx, my;
    private void button(GuiGraphics g, int x, int y, int w, int h, Component t, boolean on, boolean can, Runnable r) { button(g, x, y, w, h, t, on, can, r, null); }
    private void button(GuiGraphics g, int x, int y, int w, int h, Component t, boolean on, boolean can, Runnable r, Component tip) {
        boolean over = in(x, y, w, h); box(g, x, y, w, h, on && can ? WARM : DARK, over && can ? 0xFFFFFFFF : on && can ? AMBER : SLOT); int tw = font.width(t); float f = Math.min(1, (w - 4f) / Math.max(1, tw)); g.pose().pushPose(); g.pose().translate(x + w / 2f - tw * f / 2, y + h / 2f - 4 * f + .5f, 0); g.pose().scale(f, f, 1); g.drawString(font, t, 0, 0, !can ? 0xFF59656E : on ? GOLD : TEXT, false); g.pose().popPose(); if (can || tip != null) hot.add(new Hot(x, y, w, h, can ? r : null, tip));
    }
    private void item(GuiGraphics g, ItemStack s, int x, int y, String n) { g.renderItem(s, x, y); if (n != null) { g.pose().pushPose(); g.pose().translate(x + 16.5f - font.width(n) * .6f, y + 11, 200); g.pose().scale(.6f, .6f, 1); g.drawString(font, n, 0, 0, 0xFFFFFFFF, true); g.pose().popPose(); } }
    private void thing(GuiGraphics g, Key k, int x, int y, String n) {
        if (k.isItem()) { item(g, k.one(), x, y, n); return; } var f = k.fluid(1); var e = IClientFluidTypeExtensions.of(f.getFluid()); var t = minecraft.getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS).apply(e.getStillTexture(f)); int c = e.getTintColor(f); g.blit(x, y, 0, 16, 16, t, (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 1); if (n != null) item(g, ItemStack.EMPTY, x, y, n);
    }
    /** no wider than a slot: 8kB, not 8600B */
    private static String tight(Key k, long n) { if (k.isItem()) return Hub.big(n); String[] u = {"m", "", "k", "M", "B", "T"}; int i = 0; while (n >= 1000 && i < 5) { n /= 1000; i++; } return n + u[i] + (n < 100 || i == 1 ? "B" : ""); }
    private static String amount(Key k, long n) { return Hub.amount(k, n); }
    private Key key(CompoundTag t) { return Key.load(minecraft.level.registryAccess(), t); }

    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
        for (int i = 0; icons == 0 && i < 7; i++) ICONS[i] = new ItemStack(switch (i) { case 0 -> net.minecraft.world.item.Items.CHEST_MINECART; case 1 -> net.minecraft.world.item.Items.COMPASS; case 2 -> net.minecraft.world.item.Items.BRICK; case 3 -> net.minecraft.world.item.Items.REDSTONE; case 4 -> net.minecraft.world.item.Items.BRUSH; case 5 -> Nexus.CONTROLLER_ITEM.get(); default -> net.minecraft.world.item.Items.WRITABLE_BOOK; }); icons = 1;
        shown(); hot.clear(); mx = mouseX - leftPos; my = mouseY - topPos; super.render(g, mouseX, mouseY, pt); for (Hot h : hot) if (h.tip != null && in(h.x, h.y, h.w, h.h) && menu.getCarried().isEmpty()) { g.renderTooltip(font, font.split(h.tip, 190), mouseX, mouseY); return; }
        if (menu.tab == NexusMenu.STORE) { Net.Row r = row(mx, my); if (r != null && menu.getCarried().isEmpty()) { Key k = r.key(); List<Component> l = new ArrayList<>(k.isItem() ? getTooltipFromItem(minecraft, r.item()) : List.of(r.fluid().getHoverName())); l.add(r.n() == 0 ? tr("make_it").withStyle(net.minecraft.ChatFormatting.AQUA) : tr("stored", k.isItem() ? String.format(Locale.ROOT, "%,d", r.n()) : String.format(Locale.ROOT, "%,.1f B", r.n() / 1000.)).withStyle(net.minecraft.ChatFormatting.GOLD)); g.renderTooltip(font, l, Optional.empty(), k.isItem() ? r.item() : ItemStack.EMPTY, mouseX, mouseY); return; } }
        renderTooltip(g, mouseX, mouseY);
    }
    @Override protected void renderBg(GuiGraphics g, float pt, int a, int b) {
        g.pose().pushPose(); g.pose().translate(leftPos, topPos, 0); int t = menu.tab;
        for (int i = 0; i < 7; i++) { int k = i; box(g, 0, 20 + i * 27, 26, 25, i == t ? BACK : DARK, i == t ? AMBER : EDGE); g.renderItem(ICONS[i], 5, 24 + i * 27); hot.add(new Hot(0, 20 + i * 27, 24, 25, () -> tab(k), tr("tab." + TABS[i]))); }
        fill(g, 24, 0, W - 24, H, 0xFF0B0E11); box(g, 25, 1, W - 26, H - 2, BACK, EDGE); fill(g, 26, 2, W - 28, 13, PLATE); for (int k = 0; k < W - 28; k += 8) { fill(g, 26 + k, 15, Math.min(4, W - 28 - k), 1, AMBER); fill(g, 25 + Math.max(1, k), 16, Math.min(4, W - 28 - k), 1, AMBER); } fill(g, 24, 22 + t * 27, 2, 21, BACK);
        g.drawString(font, tr("title." + TABS[t], Nexus.tr("name." + level())), 32, 5, AMBER, false);
        if (level() > 0) { String q = s().getBoolean("runs") ? "" : tr("no_power").getString(); if (!q.isEmpty()) small(g, q, 256 - (int) (font.width(q) * .75), 6, RED); else if (t == 0) { q = tr("sum", s().getInt("links"), Hub.big(s().getInt("kinds"))).getString(); small(g, q, 256 - (int) (font.width(q) * .75), 6, DIM); } }
        if (level() == 0 && t != NexusMenu.GROW) { g.drawWordWrap(font, tr("first"), 40, 40, 200, TEXT); } else if ((t == 1 || t == 2) && level() == 1) g.drawWordWrap(font, tr("later"), 40, 40, 200, TEXT);
        else switch (t) { case 0 -> { storage(g); if (adding >= 0) { g.pose().pushPose(); g.pose().translate(0, 0, 300); box(g, 29, 137, 165, 13, WARM, AMBER); small(g, tr("supply.pick"), 34, 141, GOLD); g.pose().popPose(); } } case 1 -> scouts(g); case 2 -> builder(g, pt); case 3 -> control(g); case 4 -> look(g); case 5 -> grow(g); default -> rules(g); }
        if (t == 0 && level() > 0 || t == 5) for (Slot q : menu.slots) box(g, q.x - 1, q.y - 1, 18, 18, DARK, SLOT);
        if (menu.say != null && net.minecraft.Util.getMillis() - menu.said < 6000) { var l = font.split(menu.say, 220); int h = l.size() * 9 + 6, w = l.stream().mapToInt(font::width).max().orElse(0) + 10, x = 24 + (W - 24 - w) / 2; g.pose().pushPose(); g.pose().translate(0, 0, 350); box(g, x, H - 4 - h, w, h, DARK, menu.good ? GREEN : AMBER); int y = H - h; for (var q : l) { g.drawString(font, q, x + 5, y, menu.good ? GREEN : GOLD, false); y += 9; } g.pose().popPose(); }
        g.pose().popPose();
    }
    @Override protected void renderLabels(GuiGraphics g, int x, int y) { }

    // ---------- storage and orders
    /** orders go to all free pads of the hall; stays until the game is closed */ private static boolean spread;
    private static String time(long ticks) { long t = Math.max(1, Math.ceilDiv(ticks, 20)); return t < 60 ? t + "s" : t < 3600 ? t / 60 + "m" + (t % 60 == 0 ? "" : " " + t % 60 + "s") : t / 3600 + "h" + (t % 3600 < 60 ? "" : " " + t % 3600 / 60 + "m"); }
    private Net.Row row(int x, int y) { if (x < 30 || y < 38 || x >= 30 + 7 * 18 || y >= 38 + 5 * 18 + 5) return null; int c = (x - 30) / 18, r = (y - 38) / 19, i = r * 7 + c; return r < 5 && i < menu.page.rows().size() ? menu.page.rows().get(i) : null; }
    private int most() { return Math.max(0, Math.ceilDiv(menu.page.total(), 7) - 5); }
    private void storage(GuiGraphics g) {
        box(g, 30, 21, 100, 13, DARK, SLOT); button(g, 132, 21, 32, 13, tr("sort." + sort), false, true, () -> { sort = (sort + 1) % 3; first = 0; search(); }, tr("sort"));
        for (int i = 0; i < 35; i++) { int x = 30 + i % 7 * 18, y = 38 + i / 7 * 19; Net.Row r = i < menu.page.rows().size() ? menu.page.rows().get(i) : null; Key k = r == null ? null : r.key(); boolean on = k != null && k.equals(pick); box(g, x, y, 18, 18, DARK, on ? AMBER : SLOT); if (k != null) thing(g, k, x + 1, y + 1, r.n() == 0 ? "+" : tight(k, r.n())); if (in(x, y, 18, 18)) fill(g, x + 1, y + 1, 16, 16, 0x50FFFFFF); }
        box(g, 157, 38, 7, 94, DARK, SLOT); if (most() > 0) fill(g, 158, 39 + (int) (76. * Math.min(1, (double) menu.page.first() / most())), 5, 16, EDGE); else fill(g, 158, 39, 5, 92, 0xFF1C2329);
        box(g, 168, 21, 90, 111, PLATE, PLATE); CompoundTag s = s(); Key k = s.contains("k") ? key(s.getCompound("k")) : null;
        if (pick != null) {
            box(g, 172, 25, 18, 18, DARK, SLOT); thing(g, pick, 173, 26, null); small(g, cut(Hub.name(pick).getString(), 84), 194, 26, TEXT); boolean same = pick.equals(k); long has = same ? s.getLong("has") : 0; small(g, tr("stored", amount(pick, has)), 194, 35, DIM);
            if (pick.isItem()) {
                int i = 0; for (int n : new int[]{1, 16, 64}) button(g, 172 + i++ * 28, 47, 26, 14, Component.literal("" + n), false, has > 0, () -> send("take", pick, n), tr("take", n));
                box(g, 172, 69, 50, 13, DARK, SLOT); CompoundTag n = same ? s.getCompound("needs") : new CompoundTag(); boolean can = n.getBoolean("can"); int parts = n.getInt("parts"); long slow = n.getLong("time"), fast = n.getLong("fast"), takes = spread && parts > 1 ? fast : slow;
                small(g, can && takes > 0 ? tr("make.time", time(takes)) : tr("make"), 172, 63, DIM); if (s.getBoolean("hall")) { box(g, 214, 62, 6, 6, spread ? AMBER : DARK, in(214, 61, 40, 8) ? 0xFFFFFFFF : spread ? AMBER : EDGE); small(g, tr("spread"), 222, 63, spread ? GOLD : DIM); hot.add(new Hot(214, 61, 40, 8, () -> spread = !spread, !can || slow <= 0 || parts <= 1 ? tr("spread.tip") : tr("spread.saves", parts, time(fast), time(slow)))); } button(g, 224, 69, 30, 13, tr("order"), true, can && s.getBoolean("runs"), () -> { CompoundTag t = new CompoundTag(); t.put("k", pick.save(minecraft.level.registryAccess())); t.putLong("n", number(amount.getValue())); t.putBoolean("give", hasShiftDown()); t.putBoolean("spread", spread); send("order", t); }, tr("order.tip"));
                ListTag l = n.getList("list", 10); if (same && !l.isEmpty()) { int x = 172; small(g, tr(can ? "uses" : "lacks"), x, 85, can ? DIM : RED); x = 194; for (Tag q : l) { Key w = key((CompoundTag) q); if (w == null || x > 240) continue; g.pose().pushPose(); g.pose().translate(x, 83, 0); g.pose().scale(.75f, .75f, 1); thing(g, w, 0, 0, amount(w, ((CompoundTag) q).getLong("n"))); g.pose().popPose(); hot.add(new Hot(x, 83, 13, 13, null, Component.literal(amount(w, ((CompoundTag) q).getLong("n")) + " ").append(Hub.name(w)))); x += 15; } } else if (same && n.contains("can") && !can) small(g, tr("norecipe"), 172, 85, DIM);
            } else small(g, tr("bucket"), 172, 50, DIM);
            small(g, tr("keep"), 172, 101, DIM); box(g, 214, 98, 40, 12, DARK, SLOT); small(g, tr("limit"), 172, 114, DIM); box(g, 214, 111, 40, 12, DARK, SLOT); hot.add(new Hot(170, 98, 43, 12, null, tr("keep.tip"))); hot.add(new Hot(170, 111, 43, 12, null, tr("limit.tip")));
            if (same && fresh) { fresh = false; if (s.getLong("keep") > 0) keep.setValue("" + s.getLong("keep")); if (s.getLong("limit") > 0) limit.setValue("" + s.getLong("limit")); }
        } else g.drawWordWrap(font, tr("choose"), 173, 28, 82, DIM);
        box(g, 198, 141, 60, 75, DARK, SLOT); long size = Math.max(1, s.getLong("size")); small(g, tr("pieces", Hub.big(s.getLong("pieces")), Hub.big(size)), 202, 145, TEXT); bar(g, 202, 152, 52, 4, (double) s.getLong("pieces") / size, AMBER); small(g, tr("kinds", Hub.big(s.getInt("kinds")), Hub.big(s.getInt("mostKinds"))), 202, 159, TEXT); bar(g, 202, 166, 52, 4, s.getInt("kinds") / (double) Math.max(1, s.getInt("mostKinds")), GREEN); small(g, tr("power"), 202, 173, TEXT); bar(g, 202, 180, 52, 4, s.getInt("energy") / (double) Math.max(1, s.getInt("maxEnergy")), RED); hot.add(new Hot(198, 171, 60, 14, null, tr("power.tip", Hub.big(s.getInt("energy")), Hub.big(s.getInt("maxEnergy")), Hub.big(s.getInt("use"))))); hot.add(new Hot(198, 143, 60, 28, null, tr("space.tip", String.format(Locale.ROOT, "%,d", s.getLong("pieces")), String.format(Locale.ROOT, "%,d", s.getLong("size")), s.getInt("gear"), s.getInt("mostGear"), Hub.big(s.getLong("liquid")), Hub.big(s.getLong("mostLiquid")))));
        if (s.contains("job")) { small(g, tr("jobs", s.getInt("jobs")), 202, 189, DIM); small(g, cut(s.getString("job"), 70), 202, 197, TEXT); bar(g, 202, 205, 52, 5, s.getInt("jobDone") / 100., SKY); } else { small(g, tr("last"), 202, 189, DIM); small(g, cut(s.getString("last").isEmpty() ? "-" : s.getString("last"), 70), 202, 197, TEXT); if (!s.getString("last").isEmpty()) small(g, tr("done"), 202, 205, GREEN); }
    }

    // ---------- scouts
    private static final int MX = 31, MY = 23, MS = 150;
    private void repaint() {
        CompoundTag m = menu.map; if (m == drawn || !m.contains("map")) return; drawn = m; int w = m.getInt("side") * Scouts.DOTS; byte[] b = m.getByteArray("map"); if (w <= 0 || b.length != w * w) return; if (paint == null || paint.getPixels() == null || paint.getPixels().getWidth() != w) { if (paint != null) paint.close(); paint = new DynamicTexture(w, w, false); map = minecraft.getTextureManager().register("nexus_map", paint); }
        ListTag p = m.getList("palette", 8); int[] c = new int[Math.max(256, p.size())]; var reg = minecraft.level.registryAccess().registryOrThrow(Registries.BIOME); for (int i = 1; i < p.size(); i++) c[i] = color(p.getString(i), reg.get(ResourceLocation.parse(p.getString(i)))); NativeImage im = paint.getPixels();
        for (int z = 0; z < w; z++) for (int x = 0; x < w; x++) { int v = b[z * w + x] & 255, q; if (v == 0) q = (x + z) % 6 == 0 ? 0xFF1E262E : 0xFF161C24; else { q = c[v]; if (z > 0 && b[(z - 1) * w + x] != 0 && b[(z - 1) * w + x] != b[z * w + x]) q = dark(q, .86f); } im.setPixelRGBA(x, z, 0xFF000000 | (q & 255) << 16 | q & 0xFF00 | q >> 16 & 255); } paint.upload();
    }
    private static int dark(int c, float f) { return 0xFF000000 | (int) ((c >> 16 & 255) * f) << 16 | (int) ((c >> 8 & 255) * f) << 8 | (int) ((c & 255) * f); }
    private static int color(String id, net.minecraft.world.level.biome.Biome b) {
        String n = id.substring(id.indexOf(':') + 1); int j = (id.hashCode() >> 3 & 15) - 7, c; if (n.contains("ocean")) c = n.contains("deep") ? 0x284E98 : n.contains("warm") ? 0x3C96C8 : 0x3E6EBE; else if (n.contains("river")) c = 0x4A82D0; else if (n.contains("snow") || n.contains("frozen") || n.contains("ice")) c = 0xE4ECF4; else if (n.contains("desert") || n.contains("beach") || n.contains("dune")) c = 0xDCCB92; else if (n.contains("badlands") || n.contains("mesa") || n.contains("canyon")) c = 0xC2743C; else if (n.contains("peak") || n.contains("stony") || n.contains("mountain") || n.contains("cliff")) c = 0x8C8E96; else if (n.contains("nether") || n.contains("crimson")) c = 0x8A2A2A; else if (n.contains("end")) c = 0xD8D89A; else if (b != null) { c = b.getGrassColor(0, 0); c = dark(c, n.contains("forest") || n.contains("jungle") || n.contains("taiga") || n.contains("woods") ? .72f : .95f); } else c = 0x7AA85A;
        int r = 0; for (int k = 0; k < 24; k += 8) r |= Math.clamp((c >> k & 255) + j, 0, 255) << k; return r;
    }
    private double dot() { return MS * zoom / Math.max(1, menu.map.getInt("side") * Scouts.DOTS); }
    private int sx(double blockX) { int side = menu.map.getInt("side"); return (int) Math.round(MX + MS / 2. + ((blockX / 32 - (menu.map.getInt("x") - side / 2) * 4.) - side * 2. - px) * dot()); } private int sz(double blockZ) { int side = menu.map.getInt("side"); return (int) Math.round(MY + MS / 2. + ((blockZ / 32 - (menu.map.getInt("z") - side / 2) * 4.) - side * 2. - pz) * dot()); }
    private void mark(GuiGraphics g, int x, int y, int c, String n) { if (x < MX + 2 || y < MY + 2 || x > MX + MS - 3 || y > MY + MS - 3) return; fill(g, x - 3, y - 3, 6, 6, 0xFF0A0C10); fill(g, x - 2, y - 2, 4, 4, c); if (n != null) { g.pose().pushPose(); g.pose().translate(x + 5, y - 3, 0); g.pose().scale(.7f, .7f, 1); g.drawString(font, n, 0, 0, 0xFFFFFFFF, true); g.pose().popPose(); } }
    private List<String> places() { List<String> l = new ArrayList<>(); String q = place.getValue().toLowerCase(Locale.ROOT).strip(); for (Tag t : s().getList("find", 8)) if (t.getAsString().startsWith("~") == lands && (q.isEmpty() || t.getAsString().replace('_', ' ').contains(q) || t.getAsString().contains(q))) l.add(t.getAsString()); return l; }
    private void scouts(GuiGraphics g) {
        box(g, 29, 21, 154, 154, DARK, EDGE); repaint(); CompoundTag s = s(), m = menu.map; int side = m.getInt("side"); String tip = null;
        if (paint != null && side > 0) {
            g.enableScissor(leftPos + MX, topPos + MY, leftPos + MX + MS, topPos + MY + MS); int w = side * 4; double d = dot(); int x0 = (int) Math.round(MX + MS / 2. - (w / 2. + px) * d), y0 = (int) Math.round(MY + MS / 2. - (w / 2. + pz) * d), z = (int) Math.round(w * d); g.blit(map, x0, y0, z, z, 0, 0, w, w, w, w);
            String chosen = seek; for (Tag q : m.getList("spots", 10)) { CompoundTag c = (CompoundTag) q; int x = sx(c.getInt("x")), y = sz(c.getInt("z")); if (x < MX || y < MY || x > MX + MS || y > MY + MS) continue; boolean on = c.getString("w").equals(chosen); fill(g, x - 1, y - 1, on ? 3 : 2, on ? 3 : 2, on ? 0xFFFFD65A : 0xC0FFFFFF); if (Math.abs(mx - x) < 3 && Math.abs(my - y) < 3) tip = Scouts.label(c.getString("w")) + "  " + c.getInt("x") + ", " + c.getInt("z"); }
            if (s.contains("lastWhat")) mark(g, sx(s.getInt("lastX")), sz(s.getInt("lastZ")), 0xFFFFD65A, Scouts.label(s.getString("lastWhat"))); mark(g, sx(s.getInt("midX")), sz(s.getInt("midZ")), 0xFFFFFFFF, tr(s.getInt("world") == 0 ? "here" : s.getInt("world") == 1 ? "here.nether" : "here.end").getString()); for (Tag q : s.getList("scouts", 10)) { CompoundTag c = (CompoundTag) q; if (!c.getBoolean("flies") || !c.getString("seeks").isEmpty()) continue; int x = sx(((m.getInt("x") - side / 2 + c.getInt("x")) * 8 + 4) * 16), y = sz(((m.getInt("z") - side / 2 + c.getInt("z")) * 8 + 4) * 16); if (x < MX + 3 || y < MY + 3 || x > MX + MS - 4 || y > MY + MS - 4) continue; fill(g, x - 3, y, 7, 1, SKY); fill(g, x, y - 3, 1, 7, SKY); fill(g, x - 1, y - 1, 3, 3, 0xFFFFFFFF); }
            g.disableScissor(); if (in(MX, MY, MS, MS)) { int bx = (int) (((mx - MX - MS / 2.) / d + px + side * 2.) * 32 + (m.getInt("x") - side / 2) * 128), bz = (int) (((my - MY - MS / 2.) / d + pz + side * 2.) * 32 + (m.getInt("z") - side / 2) * 128); int dx = (int) Math.floor((mx - x0) / d), dz = (int) Math.floor((my - y0) / d); byte[] b = m.getByteArray("map"); if (tip == null && dx >= 0 && dz >= 0 && dx < w && dz < w && b[dz * w + dx] != 0) tip = Scouts.label(m.getList("palette", 8).getString(b[dz * w + dx] & 255)) + "  " + bx + ", " + bz; if (tip != null && !drag) hot.add(new Hot(MX, MY, MS, MS, null, Component.literal(tip))); }
        } else small(g, tr("map.none"), 60, 95, DIM);
        button(g, 187, 19, 38, 11, tr("buildings"), !lands, true, () -> { lands = false; placeTop = 0; }, tr("buildings.tip")); button(g, 226, 19, 32, 11, tr("biomes"), lands, true, () -> { lands = true; placeTop = 0; }, tr("biomes.tip")); box(g, 187, 31, 71, 13, DARK, SLOT); box(g, 187, 45, 71, 44, DARK, SLOT); List<String> l = places(); placeTop = Math.clamp(placeTop, 0, Math.max(0, l.size() - 5)); for (int i = 0; i < 5 && i + placeTop < l.size(); i++) { String q = l.get(i + placeTop); boolean on = q.equals(seek); if (on || in(188, 47 + i * 8, 69, 8)) fill(g, 188, 46 + i * 8, 69, 9, on ? WARM : PLATE); small(g, cut(Scouts.label(q), 88), 190, 48 + i * 8, on ? GOLD : TEXT); hot.add(new Hot(188, 47 + i * 8, 69, 8, () -> seek = q, Component.literal(Scouts.label(q) + " (" + q.substring(q.startsWith("~") ? 1 : 0, q.indexOf(':')) + ")"))); }
        button(g, 187, 91, 71, 13, tr("send"), true, !seek.isEmpty(), () -> send("seek", seek)); int y = 108, n = 0; ListTag all = s.getList("scouts", 10); for (Tag q : all) { CompoundTag c = (CompoundTag) q; n++; boolean f = c.getBoolean("flies"), h = !c.getString("seeks").isEmpty(); if (y > 137) break; small(g, tr("scout", n), 188, y, TEXT); small(g, h ? tr("searching") : f ? tr("mapping") : tr("athome"), 222, y, h ? GOLD : DIM); bar(g, 188, y + 7, 70, 4, h ? c.getInt("p") / 100. : f ? (net.minecraft.Util.getMillis() / 20 % 100) / 100. : 0, SKY); y += 13; }
        small(g, tr("mapped", (int) Math.min(100, 100 * s.getInt("tiles") / Math.max(1, side * side * Math.PI / 4))), 188, 148, DIM); if (s.contains("lastWhat")) { small(g, cut(Scouts.label(s.getString("lastWhat")), 92), 188, 158, GOLD); small(g, tr("blocks", (int) Math.hypot(s.getInt("lastX") - s.getInt("midX"), s.getInt("lastZ") - s.getInt("midZ"))), 188, 166, TEXT); } else if (!s.getString("nothing").isEmpty()) small(g, tr("nothing"), 188, 158, RED);
        button(g, 29, 179, 50, 14, tr("zoom_in"), false, zoom < 8, () -> zoom = Math.min(8, zoom * 1.5)); button(g, 82, 179, 50, 14, tr("zoom_out"), false, zoom > 1, () -> { zoom = Math.max(1, zoom / 1.5); if (zoom == 1) px = pz = 0; }); button(g, 135, 179, 48, 14, tr("center"), false, true, () -> px = pz = 0); button(g, 187, 179, 71, 14, tr("mark"), false, s.contains("lastWhat"), () -> minecraft.gui.getChat().addMessage(Component.literal("[name:\"" + Scouts.label(s().getString("lastWhat")) + "\", x:" + s().getInt("lastX") + ", y:80, z:" + s().getInt("lastZ") + ", dim:" + s().getString("dim") + "]")), tr("mark.tip")); for (int i = 0; i < 3; i++) { int w = i; boolean has = i == 0 || s.getBoolean("gate" + (i - 1)); button(g, 29 + i * 77, 197, 75, 14, tr("world." + i), buying < 0 ? s.getInt("world") == i : buying == i - 1, true, () -> { if (has) { buying = -1; if (s().getInt("world") != w) { seek = ""; px = pz = 0; send("world", w); } } else buying = buying == w - 1 ? -1 : w - 1; }, tr(has ? "world.tip" : "gate.tip")); }
        small(g, tr("map.tip2"), 30, 214, DIM);
        if (buying >= 0 && s.getBoolean("gate" + buying)) buying = -1; if (buying >= 0) {
            g.pose().pushPose(); g.pose().translate(0, 0, 200); hot.removeIf(h -> h.x() < MX + MS && h.y() < 176); box(g, 33, 40, 146, 122, DARK, AMBER); g.drawString(font, tr("gate." + buying), 40, 46, GOLD, false); small(g, tr("gate.what"), 40, 58, DIM); int gy = 66; boolean paid = true;
            for (Tag q : s.getList("gateParts" + buying, 10)) { CompoundTag c = (CompoundTag) q; Key k = key(c); if (k == null) continue; boolean ok = c.getLong("has") >= c.getInt("n"); paid &= ok; g.pose().pushPose(); g.pose().translate(40, gy, 0); g.pose().scale(.7f, .7f, .7f); g.renderItem(k.stack(1), 0, 0); g.pose().popPose(); small(g, cut(Hub.name(k).getString(), 110), 54, gy + 3, TEXT); String of = Hub.big(Math.min(c.getLong("has"), 99999)) + " / " + c.getInt("n"); small(g, of, 172 - (int) (font.width(of) * .75f), gy + 3, ok ? GREEN : AMBER); gy += 13; }
            int w = buying; button(g, 40, 142, 132, 14, tr("gate.build"), true, paid, () -> send("gate", w), tr("gate.build.tip")); g.pose().popPose();
        }
    }

    // ---------- builder
    private void builder(GuiGraphics g, float pt) {
        CompoundTag s = s(); ListTag all = s.getList("plans", 10); box(g, 29, 21, 130, 120, 0xFF18202A, EDGE); boolean site = s.getBoolean("site"); String sel = s.getString("sel");
        if (all.isEmpty()) { g.drawWordWrap(font, tr("scan.how"), 34, 30, 120, TEXT); } else preview(g, s, pt);
        if (!sel.isEmpty()) {
            box(g, 164, 21, 80, 13, DARK, SLOT); if (!plan.isFocused()) { String n = ""; for (Tag t : all) if (((CompoundTag) t).getString("id").equals(sel)) n = ((CompoundTag) t).getString("name"); if (!plan.getValue().equals(n)) plan.setValue(n); } button(g, 246, 21, 12, 13, Component.literal("x"), false, !site, () -> send("drop", 0), tr("drop.tip"));
            int[] d = s.getIntArray("dims"); small(g, tr("dims", d[0], d[1], d[2], Hub.big(d[3])), 164, 37, DIM); int y = 45; for (Tag t : s.getList("needs", 10)) { CompoundTag c = (CompoundTag) t; Key k = key(c); if (k == null) continue; box(g, 164, y, 18, 18, DARK, SLOT); item(g, k.one(), 165, y + 1, null); small(g, cut(Hub.name(k).getString(), 94), 185, y + 2, TEXT); boolean ok = c.getLong("has") >= c.getInt("n"); small(g, tr("of", Hub.big(c.getInt("n")), Hub.big(c.getLong("has"))), 185, y + 10, ok ? GREEN : AMBER); y += 19; } if (s.getInt("kindsNeeded") > 5) small(g, tr("more", s.getInt("kindsNeeded") - 5), 164, 141, DIM);
            if (site) { int st = s.getInt("stands"), per = (int) Math.min(100, 100L * st / Math.max(1, d[3])); boolean down = s.getBoolean("down"); small(g, tr(down ? "taking" : "percent", per), 30, 146, TEXT); String w = s.getInt("blocked") > 0 ? tr("blocked", s.getInt("blocked")).getString() : !s.getString("lacks").isEmpty() ? tr("needs", s.getString("lacks")).getString() : ""; small(g, cut(w, 170), 90, 146, AMBER); bar(g, 29, 154, 229, 8, down ? 0 : per / 100., AMBER); } else small(g, tr("place.how"), 30, 150, DIM);
            button(g, 29, 166, 55, 14, site ? tr(s.getBoolean("paused") ? "go" : "pause") : tr("place"), true, true, () -> { if (site) send("pause", 0); else { send("place", 0); } }, site ? null : tr("place.tip")); button(g, 87, 166, 55, 14, tr("finish"), false, site, () -> send("stop", 0), tr("finish.tip")); button(g, 145, 166, 55, 14, tr("down"), false, site, () -> send("down", 0), tr("down.tip"));
        } button(g, 203, 166, 55, 14, tr("scanner"), false, true, () -> send("tool", 1), tr("scanner.tip"));
        planTop = Math.clamp(planTop, 0, Math.max(0, Math.ceilDiv(all.size(), 4) - 2)); for (int i = 0; i < 8 && i + planTop * 4 < all.size(); i++) { CompoundTag c = all.getCompound(i + planTop * 4); String id = c.getString("id"); button(g, 29 + i % 4 * 58, 184 + i / 4 * 16, 55, 13, Component.literal(cut(c.getString("name"), 70)), id.equals(sel), true, () -> { plan.setFocused(false); setFocused(null); send("plan", id); }, c.getBoolean("site") ? tr("in_work") : null); }
    }
    private void preview(GuiGraphics g, CompoundTag s, float pt) {
        String id = s.getString("sel"); if (id.isEmpty() || !s.hasUUID("nexus")) return; Plan p = Ghosts.plan(s.getUUID("nexus"), id); if (p == null) return; if (!id.equals(modelOf) || model == null) { if (model != null) model.close(); model = Ghosts.make(p, Rotation.NONE, BlockPos.ZERO, false); modelOf = id; } g.flush(); g.enableScissor(leftPos + 30, topPos + 22, leftPos + 158, topPos + 140); float z = 100f / (float) Math.max(p.h * 1.25, Math.hypot(p.w, p.d)); Matrix4f v = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(g.pose().last().pose()).translate(94, 81, 150).scale(z, -z, z).rotateX(.5f).rotateY((net.minecraft.Util.getMillis() % 36000) / 36000f * 6.2832f).translate(-p.w / 2f, -p.h / 2f, -p.d / 2f); Ghosts.show(model, v, RenderSystem.getProjectionMatrix(), false); g.disableScissor();
    }

    // ---------- master control
    private static final long[] STEPS = {1, 4, 8, 16, 32, 64, 128, 256, 512, 1024, 2048, 4096};
    /** the link that is waiting for a click on what it should get, or -1 */ private int adding = -1;
    private void rule(String what, int i, int j, long n) { CompoundTag t = new CompoundTag(); t.putInt("i", i); t.putInt("j", j); t.putLong("n", n); send(what, t); }
    private void add(Key k) { CompoundTag t = new CompoundTag(); t.putInt("i", adding); t.put("k", k.save(minecraft.level.registryAccess())); send("supAdd", t); adding = -1; tab(NexusMenu.CONTROL); }
    @Override protected void slotClicked(Slot s, int i, int b, net.minecraft.world.inventory.ClickType c) { if (adding >= 0 && s != null && s.hasItem() && menu.tab == NexusMenu.STORE) { add(Key.of(s.getItem())); return; } super.slotClicked(s, i, b, c); }
    /** a picture of the block a dock sits on */
    private static ItemStack icon(String id) { ResourceLocation r = ResourceLocation.tryParse(id); Item i = r == null || id.isEmpty() ? null : net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(r).asItem(); return new ItemStack(i == null || i == net.minecraft.world.item.Items.AIR ? Nexus.DOCK_ITEM.get() : i); }
    private void supply(GuiGraphics g, CompoundTag q) {
        int i = q.getInt("i"), st = q.getInt("s"); g.renderItem(icon(q.getString("w")), 29, 19); g.drawString(font, cut(q.getString("n"), 120), 48, 24, GOLD, false); button(g, 212, 21, 46, 13, tr("supply.close"), false, true, () -> send("supply", -1));
        small(g, tr(st == 1 ? "far.tip" : st == 2 ? "gone.tip" : st == 3 ? "supply.stopped" : "supply.what"), 30, 37, st == 0 ? DIM : AMBER); ListTag l = q.getList("rules", 10);
        for (int j = 0; j < l.size(); j++) {
            CompoundTag c = l.getCompound(j); Key k = key(c.getCompound("k")); if (k == null) continue; int y = 47 + j * 21, r = j; long n = c.getLong("n"), have = c.getLong("have"); boolean all = c.getBoolean("all"); String gr = c.getString("g"); box(g, 29, y, 229, 20, PLATE, PLATE); box(g, 30, y + 1, 18, 18, DARK, SLOT); thing(g, k, 31, y + 2, null);
            small(g, cut((all ? tr("group." + gr) : Hub.name(k)).getString(), 92), 52, y + 3, TEXT); small(g, c.getBoolean("out") ? tr("supply.out") : tr("supply.have", Hub.big(have)), 52, y + 11, c.getBoolean("out") ? RED : have >= n ? GREEN : AMBER);
            button(g, 124, y + 4, 46, 12, tr(all ? "supply.all" : "supply.only"), all, !gr.isEmpty(), () -> rule("supAll", i, r, 0), gr.isEmpty() ? tr("supply.alone.tip") : tr("supply.all.tip", tr("group." + gr)));
            long down = 1, up = STEPS[STEPS.length - 1]; for (long v : STEPS) if (v < n) down = v; for (int v = STEPS.length - 1; v >= 0; v--) if (STEPS[v] > n) up = STEPS[v]; long d = down, u = up;
            button(g, 174, y + 4, 12, 12, Component.literal("-"), false, n > 1, () -> rule("supSet", i, r, d)); String v = Hub.big(n); g.drawString(font, v, 204 - font.width(v) / 2, y + 6, TEXT, false); button(g, 222, y + 4, 12, 12, Component.literal("+"), false, n < STEPS[STEPS.length - 1], () -> rule("supSet", i, r, u)); button(g, 242, y + 4, 12, 12, Component.literal("x"), false, true, () -> rule("supDrop", i, r, 0));
        }
        if (l.isEmpty()) { g.drawWordWrap(font, tr("supply.none"), 34, 56, 215, DIM); if (q.getBoolean("usual")) button(g, 34, 100, 126, 15, tr("supply.usual"), true, true, () -> send("supUsual", i), tr("supply.usual.tip")); }
        button(g, 29, 176, 126, 15, tr("supply.add"), true, l.size() < com.daworld.nexus.Supply.MOST, () -> { adding = i; tab(NexusMenu.STORE); }, tr("supply.add.tip")); boolean b = q.getBoolean("back"); button(g, 159, 176, 99, 15, tr(b ? "supply.back" : "supply.leave"), b, true, () -> send("supBack", i), tr(b ? "supply.back.tip" : "supply.leave.tip"));
    }
    private void control(GuiGraphics g) {
        CompoundTag s = s(); if (s.contains("sup")) { supply(g, s.getCompound("sup")); return; } int lv = level(); Tier t = Tier.values()[lv - 1]; for (int i = 0; i < 3; i++) {
            int y = 21 + i * 32, k = i; boolean has = lv > 1 || i == 0, on = s.getBoolean("on" + i); box(g, 29, y, 229, 29, PLATE, PLATE); g.drawString(font, tr("crew." + i), 35, y + 4, CREW[i], false); int all = i == 0 ? t.carriers : i == 1 ? s.getInt("scouts") : lv == 3 ? 6 : 4, busy = i == 0 ? Math.min(all, s.getInt("jobs") * 2) : i == 1 ? s.getInt("flying") : s.getInt("sites") > 0 ? all : 0;
            Component w = !has ? tr("from2") : !on ? tr("off") : i == 0 ? s.getInt("jobs") > 0 ? tr("jobs", s.getInt("jobs")) : tr("ready") : i == 1 ? busy > 0 ? tr("mapping") : tr("athome") : s.contains("site") ? Component.literal(cut(s.getString("site"), 60) + ", " + s.getInt("sitePart") + "%") : tr("athome"); small(g, w, 35, y + 17, DIM); if (has) { g.drawString(font, tr("count", busy, all), 118, y + 4, TEXT, false); bar(g, 118, y + 17, 64, 5, busy / (double) Math.max(1, all), CREW[i]); }
            button(g, 188, y + 7, 32, 15, tr("home"), false, has, () -> send("home", k), tr("home.tip")); button(g, 222, y + 7, 32, 15, tr(on ? "on" : "off"), on, has, () -> send("on", k)); }
        ListTag l = s.getList("all", 10); small(g, tr("linked", l.size(), t.links), 30, 119, AMBER); boolean b = s.getBoolean("busy"); Component q = tr("server").append(": ").append(tr(b ? "busy" : "smooth", s.getInt("ms"))); int qw = (int) (font.width(q) * .75f); small(g, q, 257 - qw, 119, b ? RED : GREEN); hot.add(new Hot(257 - qw, 117, qw, 9, null, tr("care.text")));
        linkTop = Math.clamp(linkTop, 0, Math.max(0, l.size() - 5));
        for (int i = 0; i < 5 && i + linkTop < l.size(); i++) {
            int y = 128 + i * 13, k = i + linkTop; CompoundTag c = l.getCompound(k); int st = c.getInt("s"); boolean farm = c.getBoolean("farm"), sup = c.getBoolean("supply"); box(g, 29, y, 229, 12, DARK, SLOT); ItemStack ic = icon(c.getString("w")); g.pose().pushPose(); g.pose().translate(31, y + 1, 0); g.pose().scale(.62f, .62f, .62f); g.renderItem(ic, 0, 0); g.pose().popPose(); small(g, cut(c.getString("n"), 112), 44, y + 3, st == 2 ? RED : st == 1 ? DIM : TEXT);
            BlockPos p = BlockPos.of(c.getLong("p")); hot.add(new Hot(30, y, 100, 12, null, Component.literal(c.getString("n")).append("\n").append(ic.getHoverName()).append("\n").append(tr(sup ? "dock.gets" : "dock.has", sup ? c.getInt("rules") : c.getInt("slots"))).append("\n" + p.getX() + ", " + p.getY() + ", " + p.getZ() + ", " + Scouts.label("x:" + c.getString("d")))));
            if (sup) button(g, 132, y + 1, 48, 10, tr("supply.set"), c.getInt("rules") == 0, true, () -> send("supply", k), tr("supply.set.tip")); else if (st == 1 || st == 2) small(g, tr(st == 1 ? "dock.far" : "dock.lost"), 133, y + 3, st == 2 ? RED : DIM); else { bar(g, 132, y + 3, 26, 6, c.getInt("f") / 100., GREEN); small(g, c.getInt("f") + "%", 161, y + 3, DIM); }
            button(g, 183, y + 1, 60, 10, tr(sup ? "supply" : farm ? "farm" : "store"), farm || sup, true, () -> send("farm", k), tr(st == 2 ? "gone.tip" : st == 1 ? "far.tip" : sup ? "supply.tip" : farm ? "farm.tip" : "store.tip")); button(g, 245, y + 1, 12, 10, Component.literal("x"), false, true, () -> send("unlink", k), tr("unlink"));
        }
        if (l.isEmpty()) g.drawWordWrap(font, tr("links.none"), 32, 132, 220, DIM); if (l.size() > 5) small(g, tr("dock.more", linkTop + 1, Math.min(l.size(), linkTop + 5)), 122, 119, DIM);
        button(g, 29, 197, 126, 15, tr("link"), true, true, () -> send("tool", 0), tr("link.tip")); button(g, 159, 197, 99, 15, tr("all_home"), false, true, () -> send("home", -1), tr("home.tip"));
    }

    // ---------- looks
    private void change(java.util.function.UnaryOperator<Look> f, boolean all) { Look n = f.apply(Look.load(s().getCompound("look" + job), Look.FIRST[job])); CompoundTag t = new CompoundTag(); t.putInt("i", job); t.put("look", n.save()); t.putBoolean("all", all); send("look", t); }
    private void swatch(GuiGraphics g, int x, int y, int c, boolean on, Runnable r, Component tip) { box(g, x, y, 11, 11, 0xFF000000 | c, on ? 0xFFFFFFFF : in(x, y, 11, 11) ? GOLD : SLOT); hot.add(new Hot(x, y, 11, 11, r, tip)); }
    private void drone(GuiGraphics g, Look l, int j, float x, float y, float z, ItemStack carry) { var p = g.pose(); p.pushPose(); p.translate(x, y, 160); p.scale(z, -z, z); p.mulPose(Axis.XP.rotationDegrees(28)); p.mulPose(Axis.YP.rotationDegrees((net.minecraft.Util.getMillis() % 14400) / 40f)); Mesh.drone(p, g.bufferSource().getBuffer(RenderType.cutout()), l, j, LightTexture.FULL_BRIGHT); g.flush(); p.popPose(); }
    private void towerPic(GuiGraphics g, int x, int y, int w, int h, int style, float turn) {
        int lv = level(); var t = Towers.of(lv, style); float z = Math.min(h / (t.high() + 5f), w / (Tier.values()[lv - 1].r * 2.95f)); g.enableScissor(leftPos + x, topPos + y, leftPos + x + w, topPos + y + h); var p = g.pose(); p.pushPose(); p.translate(x + w / 2f, y + h * .84f, 200); p.scale(z, -z, z); p.mulPose(Axis.XP.rotationDegrees(26)); p.mulPose(Axis.YP.rotationDegrees(turn)); var b = g.bufferSource(); Mesh.of("tower_" + lv + "_" + style).draw(p, b.getBuffer(RenderType.cutout()), LightTexture.FULL_BRIGHT, -1, -1, Look.LIGHT[s().getInt("light")], 1); Look[] l = new Look[3]; for (int i = 0; i < 3; i++) l[i] = Look.load(s().getCompound("look" + i), Look.FIRST[i]); ControllerRenderer.tower(p, b, t, lv, s().getInt("light"), l, null, (net.minecraft.Util.getMillis() % 3_600_000) / 50f, true, LightTexture.FULL_BRIGHT, null); g.flush(); p.popPose(); g.disableScissor();
    }
    private void look(GuiGraphics g) {
        CompoundTag s = s(); button(g, 29, 21, 60, 14, tr("drones"), !tower, true, () -> tower = false); button(g, 92, 21, 60, 14, tr("tower"), tower, true, () -> tower = true);
        if (!tower) {
            for (int i = 0; i < 3; i++) { int k = i; button(g, 29 + i * 42, 38, 40, 14, tr("crew." + i), i == job, true, () -> { job = k; drone.setFocused(false); setFocused(null); }); } Look l = Look.load(s.getCompound("look" + job), Look.FIRST[job]); box(g, 29, 55, 124, 92, 0xFF18202A, EDGE); drone(g, l, job, 91, 100, 62, ItemStack.EMPTY); for (int i = 0; i < 4; i++) { int k = i; box(g, 29 + i * 31, 151, 29, 28, 0xFF18202A, i == l.hull() ? AMBER : in(29 + i * 31, 151, 29, 28) ? 0xFFFFFFFF : SLOT); drone(g, new Look(i, l.body(), l.trim(), l.lights(), 0, ""), job, 43.5f + i * 31, 165, 15, ItemStack.EMPTY); hot.add(new Hot(29 + i * 31, 151, 29, 28, () -> change(q -> new Look(k, q.body(), q.trim(), q.lights(), q.trail(), q.name()), false), tr("hull." + i))); } small(g, tr("hull", tr("hull." + l.hull())), 30, 184, DIM);
            for (int r = 0; r < 2; r++) { int y = 22 + r * 38, w = r; g.drawString(font, tr(r == 0 ? "body" : "trim"), 160, y, TEXT, false); for (int i = 0; i < 16; i++) { int k = i; swatch(g, 160 + i % 8 * 12, y + 10 + i / 8 * 12, Look.PAINT[i], (r == 0 ? l.body() : l.trim()) == i, () -> change(q -> w == 0 ? new Look(q.hull(), k, q.trim(), q.lights(), q.trail(), q.name()) : new Look(q.hull(), q.body(), k, q.lights(), q.trail(), q.name()), false), tr("paint." + i)); } }
            g.drawString(font, tr("lights"), 160, 98, TEXT, false); for (int i = 0; i < 8; i++) { int k = i; swatch(g, 160 + i * 12, 108, Look.LIGHT[i], l.lights() == i, () -> change(q -> new Look(q.hull(), q.body(), q.trim(), k, q.trail(), q.name()), false), tr("light." + i)); } g.drawString(font, tr("trail"), 160, 125, TEXT, false); for (int i = 0; i < 3; i++) { int k = i; button(g, 160 + i * 33, 135, 31, 14, tr("trail." + i), l.trail() == i, true, () -> change(q -> new Look(q.hull(), q.body(), q.trim(), q.lights(), k, q.name()), false)); } g.drawString(font, tr("name"), 160, 158, TEXT, false); box(g, 160, 168, 98, 14, DARK, SLOT); if (!drone.isFocused() && !drone.getValue().equals(l.name())) drone.setValue(l.name());
            button(g, 160, 188, 98, 15, tr("paint_all"), true, true, () -> change(q -> q, true), tr("paint_all.tip"));
        } else {
            box(g, 29, 38, 124, 146, 0xFF18202A, EDGE); int st = s.getInt("style"); towerPic(g, 30, 39, 122, 144, want < 0 ? st : want, (net.minecraft.Util.getMillis() % 36000) / 100f); g.drawString(font, Nexus.tr("name." + level()), 30, 188, GOLD, false); small(g, tr("same"), 30, 199, DIM); for (int i = 0; i < 4; i++) { int x = 160 + i % 2 * 50, y = 22 + i / 2 * 64, k = i; box(g, x, y, 48, 52, 0xFF18202A, i == (want < 0 ? st : want) ? AMBER : in(x, y, 48, 52) ? 0xFFFFFFFF : SLOT); towerPic(g, x + 1, y + 1, 46, 50, i, 30); String n = tr("style." + i).getString(); small(g, n, x + 24 - (int) (font.width(n) * .375f), y + 54, i == st ? GOLD : DIM); hot.add(new Hot(x, y, 48, 52, () -> want = k, null)); }
            g.drawString(font, tr("lights"), 160, 153, TEXT, false); for (int i = 0; i < 8; i++) { int k = i; swatch(g, 160 + i * 12, 163, Look.LIGHT[i], s.getInt("light") == i, () -> send("light", k), tr("light." + i)); } button(g, 160, 182, 98, 15, tr("restyle"), true, want >= 0 && want != st, () -> send("style", want), tr("restyle.tip"));
        }
    }
    int want = -1;

    // ---------- growing
    private void grow(GuiGraphics g) {
        CompoundTag s = s(); int y = 21; if (s.contains("next")) { g.drawString(font, tr("build", Nexus.tr("name." + s.getInt("next"))), 30, y, GOLD, false); ListTag l = s.getList("parts", 10); boolean all = true; for (int i = 0; i < l.size(); i++) { CompoundTag c = l.getCompound(i); Key k = key(c); if (k == null) continue; int x = 30 + i % 4 * 57, yy = 32 + i / 4 * 21; box(g, x, yy, 18, 18, DARK, SLOT); item(g, k.one(), x + 1, yy + 1, null); boolean ok = c.getInt("has") >= c.getInt("n"); all &= ok; small(g, c.getInt("has") + "/" + c.getInt("n"), x + 21, yy + 6, ok ? GREEN : AMBER); hot.add(new Hot(x, yy, 55, 18, null, Hub.name(k))); } button(g, 30, 76, 80, 14, tr("hand_in"), !all, !all, () -> send("pay", 0), tr("hand_in.tip")); button(g, 114, 76, 80, 14, tr("raise"), all, all, () -> send("upgrade", 0)); } else g.drawString(font, tr("topmost"), 30, y, GOLD, false);
        if (level() > 0) { long size = s.getLong("size"), most = Math.max(1, s.getLong("most")); g.drawString(font, tr("room", Hub.big(size), Hub.big(most)), 30, 95, TEXT, false); bar(g, 30, 105, 228, 6, Math.log10(Math.max(1, size)) / Math.log10(most), AMBER); if (size < most) { small(g, tr("feed"), 30, 117, DIM); int x = 62; for (Tag t : s.getList("food", 10)) { CompoundTag c = (CompoundTag) t; Key k = key(c); if (k == null || x > 160) continue; item(g, k.one(), x, 114, null); hot.add(new Hot(x, 114, 16, 16, null, tr("food", Hub.name(k), Hub.big(c.getLong("n"))))); x += 18; } button(g, 184, 115, 74, 14, tr("feed_all"), true, true, () -> send("feed", 0), tr("feed.tip")); } else small(g, tr("grown"), 30, 117, GREEN); }
        ListTag old = s.getList("old", 10); if (!old.isEmpty()) { small(g, tr("old"), 30, 98, DIM); for (int i = 0; i < Math.min(2, old.size()); i++) { CompoundTag c = old.getCompound(i); UUID id = c.getUUID("id"); button(g, 30, 106 + i * 15, 228, 13, tr("bring_back", Nexus.tr("name." + c.getInt("level")), c.getInt("kinds")), true, true, () -> { CompoundTag t = new CompoundTag(); t.putUUID("id", id); send("recall", t); }); } }
        box(g, 198, 141, 60, 75, DARK, SLOT); int yy = 145; for (var q : font.split(tr("grow.text"), 70)) { if (yy > 208) break; g.pose().pushPose(); g.pose().translate(202, yy, 0); g.pose().scale(.75f, .75f, 1); g.drawString(font, q, 0, 0, DIM, false); g.pose().popPose(); yy += 8; }
    }

    // ---------- rules
    private void rules(GuiGraphics g) {
        CompoundTag s = s(); int r = s.getInt("gearRule"); g.drawString(font, tr("gear"), 30, 23, TEXT, false); for (int i = 0; i < 3; i++) { int k = i; button(g, 30 + i * 76, 34, 74, 14, tr("gear." + i), r == i, true, () -> send("gear", k), tr("gear.tip." + i)); }
        g.drawString(font, tr("extra"), 30, 56, TEXT, false); boolean b = s.getBoolean("burn"); button(g, 30, 67, 112, 14, tr("extra.0"), !b, true, () -> { if (b) send("burn", 0); }, tr("extra.tip.0")); button(g, 144, 67, 112, 14, tr("extra.1"), b, true, () -> { if (!b) send("burn", 0); }, tr("extra.tip.1"));
        g.drawString(font, tr("pipes"), 30, 89, TEXT, false); boolean o = s.getBoolean("out"); button(g, 30, 100, 112, 14, tr("pipes.0"), !o, true, () -> { if (o) send("out", 0); }, tr("pipes.tip.0")); button(g, 144, 100, 112, 14, tr("pipes.1"), o, true, () -> { if (!o) send("out", 0); }, tr("pipes.tip.1"));
        g.drawString(font, tr("who", s.getString("owner")), 30, 124, TEXT, false); ListTag l = s.getList("allowed", 10); for (int i = 0; i < Math.min(8, l.size()); i++) { CompoundTag c = l.getCompound(i); UUID id = c.getUUID("id"); int x = 30 + i % 2 * 114, y = 136 + i / 2 * 14; if (y > 155) y = 186 + (i - 4) / 2 * 14; box(g, x, y, 112, 12, DARK, SLOT); small(g, c.getString("n"), x + 4, y + 3, TEXT); button(g, x + 100, y + 1, 11, 10, Component.literal("x"), false, true, () -> { CompoundTag t = new CompoundTag(); t.putUUID("id", id); send("forbid", t); }); } if (l.isEmpty()) small(g, tr("nobody"), 30, 139, DIM); box(g, 30, 167, 98, 13, DARK, SLOT); button(g, 132, 167, 60, 13, tr("allow"), true, true, () -> { if (!allow.getValue().isBlank()) { send("allow", allow.getValue()); allow.setValue(""); } }, tr("allow.tip"));
    }

    // ---------- mouse and keys
    private void click() { minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1)); }
    @Override public boolean mouseClicked(double x, double y, int b) {
        int ax = (int) x - leftPos, ay = (int) y - topPos; mx = ax; my = ay; for (Hot h : List.copyOf(hot)) if (h.r != null && in(h.x, h.y, h.w, h.h)) { click(); commit(); h.r.run(); return true; }
        if (menu.tab == NexusMenu.STORE && level() > 0) {
            if (in(157, 38, 7, 94)) { slide = true; mouseDragged(x, y, b, 0, 0); return true; } if (in(30, 21, 100, 13) && b == 1) { find.setValue(""); setFocused(find); return true; }
            if (in(30, 38, 126, 94)) { Net.Row r = row(ax, ay); ItemStack c = menu.getCarried(); if (r != null && !r.key().isItem() && !c.isEmpty()) { if (Gas.is(r.key())) { send("fill", r.key(), 1); return true; } if (c.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.ITEM) instanceof net.neoforged.neoforge.fluids.capability.IFluidHandlerItem f && f.drain(Integer.MAX_VALUE, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE).isEmpty()) { send("fill", r.key(), 1); return true; } } if (!c.isEmpty()) { CompoundTag t = new CompoundTag(); t.putBoolean("one", b == 1); send("put", t); return true; } if (r == null) return true; Key k = r.key(); click(); if (adding >= 0) { if (k.isItem()) add(k); return true; } if (hasShiftDown() && k.isItem() && r.n() > 0) { send("take", k, k.stackSize()); return true; } if (b == 1 && k.isItem() && r.n() > 0) { CompoundTag t = new CompoundTag(); t.put("k", k.save(minecraft.level.registryAccess())); t.putLong("n", k.stackSize()); t.putBoolean("hold", true); send("take", t); return true; } commit(); choose(k); return true; }
        }
        if (menu.tab == NexusMenu.SCOUT && in(MX, MY, MS, MS)) { drag = true; dragX = x; dragZ = y; return true; }
        var had = getFocused(); boolean done = super.mouseClicked(x, y, b); boolean box = false; for (var q : children()) if (q instanceof EditBox e && e.visible && e.isMouseOver(x, y)) box = true; if (!box && had instanceof EditBox e) { commit(); e.setFocused(false); setFocused(null); } return done;
    }
    /** what was typed counts once one goes on to something else */
    private void commit() {
        if (pick != null && menu.tab == NexusMenu.STORE && !fresh && s().contains("k") && pick.equals(key(s().getCompound("k")))) { long a = number(keep.getValue()), b = number(limit.getValue()); if (a != s().getLong("keep") && keep.isFocused()) send("keep", pick, a); if (b != s().getLong("limit") && limit.isFocused()) send("limit", pick, b); }
        if (plan.isFocused() && plan.visible && !plan.getValue().isBlank()) send("namePlan", plan.getValue()); if (drone.isFocused() && drone.visible) { String n = drone.getValue(); change(q -> new Look(q.hull(), q.body(), q.trim(), q.lights(), q.trail(), n), false); }
    }
    @Override public boolean mouseDragged(double x, double y, int b, double dx, double dy) {
        if (slide) { int f = (int) Math.round(Math.clamp((y - topPos - 47) / 76, 0, 1) * most()); if (f != first) { first = f; search(); } return true; } if (drag && menu.map.getInt("side") > 0) { double lim = menu.map.getInt("side") * 2 * (1 - 1 / zoom); px = Math.clamp(px - (x - dragX) / dot(), -lim, lim); pz = Math.clamp(pz - (y - dragZ) / dot(), -lim, lim); dragX = x; dragZ = y; return true; } return super.mouseDragged(x, y, b, dx, dy);
    }
    @Override public boolean mouseReleased(double x, double y, int b) { slide = drag = false; return super.mouseReleased(x, y, b); }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) {
        int d = v > 0 ? -1 : 1; mx = (int) x - leftPos; my = (int) y - topPos; switch (menu.tab) { case NexusMenu.STORE -> { int f = Math.clamp(first + d, 0, most()); if (f != first) { first = f; search(); } } case NexusMenu.SCOUT -> { if (in(187, 45, 71, 44)) placeTop += d; else { zoom = Math.clamp(zoom * (d < 0 ? 1.25 : .8), 1, 8); if (zoom == 1) px = pz = 0; } } case NexusMenu.CONTROL -> linkTop += d; case NexusMenu.BUILD -> planTop += d; default -> { return super.mouseScrolled(x, y, h, v); } } return true;
    }
    @Override public boolean keyPressed(int k, int c, int m) {
        if (getFocused() instanceof EditBox e && e.isFocused() && k != InputConstants.KEY_ESCAPE) { if (k == InputConstants.KEY_RETURN || k == InputConstants.KEY_NUMPADENTER) { commit(); if (e == allow && !allow.getValue().isBlank()) { send("allow", allow.getValue()); allow.setValue(""); } e.setFocused(false); setFocused(null); return true; } e.keyPressed(k, c, m); return true; } return super.keyPressed(k, c, m);
    }
    @Override public void onClose() { commit(); super.onClose(); }
    @Override protected boolean hasClickedOutside(double x, double y, int l, int t, int b) { return x < l || y < t || x >= l + W || y >= t + H; }
}
