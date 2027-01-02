package com.daworld.ironstar.client;

import com.daworld.ironstar.IronStar;
import com.daworld.ironstar.client.Recipes.*;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.*;

/** Everything about one item in one window: how it is made, what it makes when it is a machine, and what it goes into. Every item in it opens its own page; "<" goes back. */
public final class ItemScreen extends Screen {
    /** pages: for machines that share an item, the recipe pages that are theirs, as ids; name: what such a machine is called */
    private record Page(ItemStack stack, Component name, List<String> pages) { }
    private record Spot(int x, int y, ItemStack stack, List<Component> more, java.util.function.Supplier<List<Component>> tip) { }
    static final int W = 348, H = 226, LIST = 126, WIDE = 206, TOP = 41, ROOM = 160;

    private final Screen parent; private final Deque<Page> back = new ArrayDeque<>(); private Page page; private Ask ask; private final EnumMap<Ask, List<Line>> lines = new EnumMap<>(Ask.class);
    private final Map<Line, Line> made = new IdentityHashMap<>(); private final List<Spot> spots = new ArrayList<>(); private int[] tops = {0}; private double scroll; private boolean pulling; private int x0, y0; private List<Component> what = List.of(); private int[] chapter;
    private Native over; private double overX, overY;

    private ItemScreen(Screen parent, Page p, Ask first) { super(Component.translatable("ironstar.item.title")); this.parent = parent; page = p; ask = first; }

    /** the page of an item, with a way back to whatever is open now */
    public static void open(ItemStack s, Ask first) { if (!s.isEmpty()) go(new Page(s.copyWithCount(1), null, null), first); }
    /** all that a machine makes */
    public static void machine(ItemStack s, Component name, List<String> pages) { go(new Page(s.copyWithCount(1), name, pages), Ask.HERE); }
    private static void go(Page p, Ask first) {
        var mc = Minecraft.getInstance(); Ui.click(1); if (!(mc.screen instanceof ItemScreen i)) { mc.setScreen(new ItemScreen(mc.screen, p, first)); return; }
        if (ItemStack.isSameItemSameComponents(i.page.stack, p.stack) && p.pages == null) { if (first != null && !i.list(first).isEmpty()) i.show(first); return; } i.back.push(i.page); i.page = p; i.ask = first; i.load();
    }
    private void back() { if (back.isEmpty()) { onClose(); return; } Ui.click(.9f); page = back.pop(); ask = page.pages != null ? Ask.HERE : null; load(); }
    @Override public void onClose() { minecraft.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }

    // ---- what there is to say
    private List<Line> list(Ask a) { return lines.computeIfAbsent(a, k -> Recipes.source.find(page.stack, k, k == Ask.HERE ? page.pages : null)); }
    private void load() {
        lines.clear(); made.clear(); chapter = GuideScreen.about(page.stack); what = what(page.stack);
        if (ask == null || list(ask).isEmpty()) ask = !list(Ask.MAKE).isEmpty() ? Ask.MAKE : !list(Ask.HERE).isEmpty() ? Ask.HERE : !list(Ask.USED).isEmpty() ? Ask.USED : Ask.MAKE; show(ask);
    }
    private void show(Ask a) { ask = a; scroll = 0; var l = list(a); tops = new int[l.size() + 1]; for (int k = 0; k < l.size(); k++) tops[k + 1] = tops[k] + high(l.get(k)); }
    private int high(Line l) { return switch (l) { case Head h -> 14; case Note n -> font.split(n.text(), WIDE - 12).size() * 10 + 10; case Row r -> high(r) + 2; case Native n -> Math.round(n.high() * scale(n)) + 10; case Later q -> q.high() + 2; }; }
    /** one or two lines about it: our own help line, what the guide says first, or its tooltip */
    private List<Component> what(ItemStack s) {
        var id = BuiltInRegistries.ITEM.getKey(s.getItem()); String k = "tip." + id.getNamespace() + "." + id.getPath(); if (I18n.exists(k)) return List.of(Component.translatable(k)); String first = GuideScreen.first(s); if (first != null) return List.of(Component.literal(first));
        if (!Names.own(id.getNamespace())) return List.of(); var l = getTooltipFromItem(minecraft, s); return l.size() < 2 ? List.of() : l.subList(1, l.size()).stream().filter(t -> !t.getString().isBlank()).limit(3).toList();
    }
    @Override protected void init() { x0 = (width - W) / 2; y0 = (height - H) / 2; double was = scroll; if (lines.isEmpty()) load(); else { show(ask); scroll = Math.min(was, most()); } }
    private int most() { return Math.max(0, tops[tops.length - 1] - ROOM); }

    // ---- the window
    private static final Ask[] TABS = {Ask.MAKE, Ask.HERE, Ask.USED};
    private Component tab(Ask a) { long n = Recipes.count(list(a)); return Ui.tr("item." + a.name().toLowerCase(Locale.ROOT)).append(n > 0 ? "  " + n : ""); }
    /** where a tab stands and how wide it is; the three share the room over the list */
    private int[] at(Ask a) { int x = x0 + LIST, sum = 0; for (Ask t : TABS) sum += font.width(tab(t)); int room = W - LIST - 12; float s = Math.min(1, (room - 15f) / sum); int pad = (int) (room - sum * s) / 3; for (Ask t : TABS) { int w = (int) (font.width(tab(t)) * s) + pad; if (t == a) return new int[]{x, w}; x += w + 1; } return new int[]{x, 0}; }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { super.renderBackground(g, mx, my, pt); Ui.window(g, x0, y0, W, H); }
    private void button(GuiGraphics g, Component t, int x, int y, int w, int h, boolean on, boolean hot, boolean any) {
        Ui.box(g, x, y, w, h, on ? 0xFF33291A : hot && any ? 0xFF2A333B : Ui.DARK, on ? Ui.AMBER : hot && any ? 0xFFFFFFFF : 0xFF3E4A54); float s = Math.min(1, (w - 4f) / font.width(t));
        g.pose().pushPose(); g.pose().translate(x + (w - font.width(t) * s) / 2, y + (h - 7 * s) / 2, 0); g.pose().scale(s, s, 1); g.drawString(font, t, 0, 0, on ? Ui.AMBER : any ? Ui.TEXT : 0xFF5C6872, false); g.pose().popPose();
    }
    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt); spots.clear(); over = null; Component name = page.name != null ? page.name : page.stack.getHoverName();
        button(g, Component.literal("<"), x0 + 6, y0 + 3, 12, 11, true, false, true); button(g, Component.literal("x"), x0 + W - 18, y0 + 3, 12, 11, false, Ui.in(mx, my, x0 + W - 18, y0 + 3, 12, 11), true); g.drawString(font, font.plainSubstrByWidth(name.getString(), W - 50), x0 + 22, y0 + 5, Ui.AMBER, false);
        // the thing itself
        Ui.box(g, x0 + 8, y0 + 22, 110, 92, Ui.DARK, Ui.EDGE); g.enableScissor(x0 + 9, y0 + 23, x0 + 117, y0 + 113); big(g, page.stack, x0 + 63, y0 + 68); g.disableScissor(); boolean onBig = Ui.in(mx, my, x0 + 8, y0 + 22, 110, 92);
        g.drawString(font, font.plainSubstrByWidth(mod(page.stack), 112), x0 + 8, y0 + 119, Ui.DIM, false); int room = (chapter != null ? H - 45 : H - 26) - 133, n = room / 10, y = y0 + 133; var text = what.stream().flatMap(t -> font.getSplitter().splitLines(t, 110, Style.EMPTY).stream()).toList();
        for (int k = 0; k < Math.min(n, text.size()); k++, y += 10) { FormattedText t = text.get(k); if (k == n - 1 && text.size() > n) t = FormattedText.composite(font.substrByWidth(t, 98), FormattedText.of("...")); g.drawString(font, net.minecraft.locale.Language.getInstance().getVisualOrder(t), x0 + 8, y, Ui.TEXT, false); }
        boolean cut = text.size() > n && Ui.in(mx, my, x0 + 8, y0 + 133, 110, n * 10);
        if (chapter != null) button(g, Ui.tr("item.read"), x0 + 8, y0 + H - 43, 110, 15, true, false, true); if (book()) button(g, Ui.tr("item.jei"), x0 + 8, y0 + H - 24, 110, 15, false, Ui.in(mx, my, x0 + 8, y0 + H - 24, 110, 15), true);
        // the tabs and the list
        for (Ask a : TABS) { int[] p = at(a); button(g, tab(a), p[0], y0 + 22, p[1], 15, a == ask, Ui.in(mx, my, p[0], y0 + 22, p[1], 15), !list(a).isEmpty()); }
        int x = x0 + LIST, top = y0 + TOP; var l = list(ask); scroll = Math.clamp(scroll, 0, most()); boolean inside = Ui.in(mx, my, x, top, WIDE, ROOM);
        if (l.isEmpty()) { int ty = top + 8; for (var line : font.split(Ui.tr("item.none." + ask.name().toLowerCase(Locale.ROOT)), WIDE - 12)) { g.drawString(font, line, x + 6, ty, Ui.DIM, false); ty += 10; } }
        g.enableScissor(x, top, x + WIDE, top + ROOM); int k = Arrays.binarySearch(tops, (int) scroll); if (k < 0) k = -k - 2;
        for (; k >= 0 && k < l.size() && tops[k] < scroll + ROOM; k++) line(g, ready(l.get(k)), x, top + tops[k] - (int) scroll, inside ? mx : -999, inside ? my : -999);
        g.disableScissor(); if (most() > 0) { int all = tops[tops.length - 1], bar = Math.max(12, ROOM * ROOM / all), off = (int) ((ROOM - bar) * scroll / most()); g.fill(x0 + W - 9, top, x0 + W - 6, top + ROOM, Ui.DARK); g.fill(x0 + W - 9, top + off, x0 + W - 6, top + off + bar, Ui.AMBER); }
        g.drawString(font, Ui.tr("item.how"), x, y0 + H - 15, Ui.DIM, false);
        // what the mouse is on
        if (inside) for (Spot s : spots) if (Ui.in(mx, my, s.x, s.y, 16, 16)) { List<Component> t = new ArrayList<>(s.tip != null ? s.tip.get() : List.of()); if (t.isEmpty()) { if (s.more.isEmpty() && !s.stack.isEmpty()) t.addAll(getTooltipFromItem(minecraft, s.stack)); t.addAll(s.more); } if (!s.stack.isEmpty()) t.add(Ui.tr("item.click").withColor(Ui.AMBER)); g.renderComponentTooltip(font, t, mx, my); return; }
        if (inside && over != null) { var t = over.tip(overX, overY); if (!t.isEmpty()) g.renderComponentTooltip(font, t, mx, my); return; }
        if (onBig) g.renderTooltip(font, page.stack, mx, my); else if (cut) g.renderTooltip(font, what.stream().flatMap(t -> font.split(t, 200).stream()).toList(), mx, my);
    }
    private boolean book() { return com.daworld.ironstar.client.GuideScreen.jei != null; }
    static String mod(ItemStack s) { String id = BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace(); String k = id + ".mod"; return I18n.exists(k) ? I18n.get(k) : net.neoforged.fml.ModList.get().getModContainerById(id).map(c -> c.getModInfo().getDisplayName()).orElse(id); }

    /** turns a block slowly and swings anything flat, as large as the box allows */
    private void big(GuiGraphics g, ItemStack s, int cx, int cy) {
        var r = minecraft.getItemRenderer(); var model = r.getModel(s, minecraft.level, null, 0); boolean solid = model.isGui3d() && !model.isCustomRenderer(); float t = Util.getMillis() / 50f; var p = g.pose(); p.pushPose(); p.translate(cx, cy, 150);
        if (solid) {
            var shape = model.getTransforms().gui.scale; float z = 52 * Math.clamp(shape.x() / .625f, .15f, 1.4f); p.scale(z, -z, z); p.mulPose(Axis.XP.rotationDegrees(26)); p.mulPose(Axis.YP.rotationDegrees(t * .8f % 360)); Lighting.setupFor3DItems();
            r.render(s, ItemDisplayContext.NONE, false, p, g.bufferSource(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, model);
        } else { p.scale(64, -64, 64); p.mulPose(Axis.YP.rotationDegrees((float) Math.sin(t * .04) * 28)); if (model.usesBlockLight()) Lighting.setupFor3DItems(); else Lighting.setupForFlatItems(); r.render(s, ItemDisplayContext.GUI, false, p, g.bufferSource(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, model); }
        g.flush(); p.popPose(); Lighting.setupFor3DItems();
    }

    // ---- recipes
    private Line ready(Line l) { return l instanceof Later q ? made.computeIfAbsent(l, k -> q.line().get()) : l; }
    private static float scale(Native n) { return Math.min(1, (WIDE - 8f) / Math.max(1, n.wide())); }
    private static int per(Row r) { return Math.min(5, Math.max(1, r.in().size())); }
    /** outputs next to each other; more than three go on below */
    private static int outs(Row r) { return Math.min(r.out().size() > 3 ? 4 : 3, Math.max(1, r.out().size())); }
    private static int wide(List<Cell> l) { return l.stream().mapToInt(Cell::x).max().orElse(0) + 18; }
    private static int tall(List<Cell> l) { return l.stream().mapToInt(Cell::y).max().orElse(0) + 18; }
    private static int high(Row r) { return r.grid() ? tall(r.in()) + 8 : Math.max((r.in().size() + per(r) - 1) / per(r), (r.out().size() + outs(r) - 1) / outs(r)) * 19 + 5; }
    private void line(GuiGraphics g, Line l, int x, int y, int mx, int my) {
        switch (l) {
            case Head h -> { var p = g.pose(); p.pushPose(); p.translate(x + 1, y + 1, 0); p.scale(.7f, .7f, 1); if (!h.icon().isEmpty()) g.renderItem(h.icon(), 0, 0); p.popPose(); g.drawString(font, h.name(), x + 15, y + 3, Ui.AMBER, false); int w = font.width(h.name()); if (x + 20 + w < x + WIDE) g.fill(x + 20 + w, y + 7, x + WIDE, y + 8, 0xFF3E4A54); }
            case Note n -> { Ui.box(g, x, y, WIDE, high(n) - 2, 0xFF182026, 0xFF3E4A54); int ty = y + 4; for (var t : font.split(n.text(), WIDE - 12)) { g.drawString(font, t, x + 6, ty, Ui.TEXT, false); ty += 10; } }
            case Row r -> row(g, r, x, y, mx, my);
            case Native n -> { float s = scale(n); int w = Math.round(n.wide() * s) + 8, h = Math.round(n.high() * s) + 8, nx = x + (WIDE - w) / 2; Ui.box(g, nx, y, w, h, 0xFFC6C6C6, 0xFF3E4A54); double ix = (mx - nx - 4) / s, iy = (my - y - 4) / s; var p = g.pose(); p.pushPose(); p.translate(nx + 4, y + 4, 0); p.scale(s, s, 1); n.draw(g, ix, iy); p.popPose(); if (Ui.in(mx, my, nx, y, w, h)) { over = n; overX = ix; overY = iy; } }
            case Later q -> { }
        }
    }
    private void row(GuiGraphics g, Row r, int x, int y, int mx, int my) {
        int h = high(r); Ui.box(g, x, y, WIDE, h, 0xFF182026, 0xFF3E4A54); int end;
        if (r.grid()) { for (Cell c : r.in()) cell(g, c, x + 5 + c.x(), y + 5 + c.y(), 0xFF3E4A54); end = 5 + wide(r.in()); }
        else { int k = 0, n = per(r); for (Cell c : r.in()) { cell(g, c, x + 5 + k % n * 19, y + 5 + k / n * 19, 0xFF3E4A54); k++; } end = 5 + n * 19; }
        int ax = r.grid() ? end + 5 : Math.max(67, end + 3), mid = y + h / 2; boolean arrow = ax + 60 < WIDE; if (arrow) { HeatScreen.arrow(g, x + ax, mid - 7, 18, Ui.AMBER); if (Ui.in(mx, my, x + ax, mid - 7, 18, 14)) spots.add(new Spot(mx - 1, my - 1, ItemStack.EMPTY, r.how(), null)); ax += 25; }
        int k = 0, n = arrow ? outs(r) : 1, lines = Math.max(1, (r.out().size() + n - 1) / n), oy = mid - lines * 19 / 2 + 2; for (Cell c : r.out()) { cell(g, c, x + ax + k % n * 19, oy + k / n * 19, Ui.AMBER); k++; }
        if (r.out().isEmpty() || !arrow) return; Cell c = r.out().getFirst(); Component t = c.items().isEmpty() ? c.fluid().getHoverName() : c.items().getFirst().getHoverName(); int tx = ax + n * 19 + 4, room = WIDE - tx - 3; if (room < 24) return;
        float s = font.width(t) <= room ? 1 : .75f; var l = font.split(Component.literal(t.getString()), (int) (room / s)); int show = Math.min(l.size(), h > 40 ? 4 : 2); float ly = mid - show * 10 * s / 2 + 1; for (int i = 0; i < show; i++) { var p = g.pose(); p.pushPose(); p.translate(x + tx, ly + i * 10 * s, 0); p.scale(s, s, 1); g.drawString(font, l.get(i), 0, 0, Ui.TEXT, false); p.popPose(); }
    }
    private void cell(GuiGraphics g, Cell c, int x, int y, int edge) {
        Ui.box(g, x - 1, y - 1, 18, 18, Ui.DARK, edge); String n = null; if (!c.items().isEmpty()) { ItemStack s = now(c.items()); g.renderItem(s, x, y); g.renderItemDecorations(font, s, x, y); n = c.mark(); spot(c, s, x, y, List.of()); if (n != null) small(g, n, x - 1, y - 1, false); return; }
        FluidStack f = c.fluid(); if (f.isEmpty()) return; Ui.liquid(g, f, x, y, 16, 16); int a = f.getAmount(); small(g, a >= 10000 ? a / 1000 + "B" : String.valueOf(a), x + 17, y + 10, true);
        spot(c, new ItemStack(f.getFluid().getBucket()), x, y, List.of(f.getHoverName(), Component.literal(String.format(Locale.ROOT, "%,d mB", a)).withColor(Ui.AMBER)));
    }
    private void spot(Cell c, ItemStack s, int x, int y, List<Component> more) { spots.add(new Spot(x, y, s, more, c.items().size() > 1 ? null : c.tip())); }
    private void small(GuiGraphics g, String s, int x, int y, boolean right) { var p = g.pose(); p.pushPose(); float z = s.length() > 3 ? .7f : .85f; p.translate(right ? x - font.width(s) * z : x + 1, y + (right ? (1 - z) * 8 : 1), 200); p.scale(z, z, 1); g.drawString(font, s, 0, 0, 0xFFFFFFFF, true); p.popPose(); }
    /** the page's own item where a slot takes it, otherwise all it takes by turns */
    private ItemStack now(List<ItemStack> l) { for (ItemStack s : l) if (s.is(page.stack.getItem())) return s; return l.get((int) (Util.getMillis() / 1200 % l.size())); }

    /** the small note over a name in a text */
    static void note(GuiGraphics g, Font font, ItemStack s, int mx, int my, int width, int height) {
        List<Component> l = new ArrayList<>(List.of(s.getHoverName())); Component in = Recipes.source.madeIn(s); l.add(in != null ? Ui.tr("item.made", in).withColor(Ui.DIM) : Component.literal(mod(s)).withColor(Ui.DIM)); l.add(Ui.tr("item.more").withColor(Ui.AMBER));
        int w = Math.max(25 + font.width(l.getFirst()), 5 + Math.max(font.width(l.get(1)), font.width(l.get(2)))) + 5, x = Math.clamp(mx - w / 2, 4, Math.max(4, width - w - 4)), y = my + 14 + 42 > height ? my - 48 : my + 14; var p = g.pose(); p.pushPose(); p.translate(0, 0, 400);
        g.fill(x - 1, y - 1, x + w + 1, y + 43, 0xFF0B0812); Ui.box(g, x, y, w, 42, 0xF8100818, 0xFF5A3A9A); g.renderItem(s, x + 5, y + 4); g.drawString(font, l.getFirst(), x + 25, y + 8, 0xFFFFFFFF, false); p.translate(0, 0, 200); g.drawString(font, l.get(1), x + 5, y + 21, Ui.DIM, false); g.drawString(font, l.get(2), x + 5, y + 31, Ui.AMBER, false); p.popPose();
    }

    // ---- hands
    @Override public boolean mouseClicked(double mx, double my, int b) {
        if (b == 3) { back(); return true; } if (b > 1) return super.mouseClicked(mx, my, b); if (Ui.in(mx, my, x0 + 6, y0 + 3, 12, 11)) { back(); return true; } if (Ui.in(mx, my, x0 + W - 18, y0 + 3, 12, 11)) { Ui.click(.9f); onClose(); return true; }
        for (Ask a : TABS) { int[] p = at(a); if (Ui.in(mx, my, p[0], y0 + 22, p[1], 15)) { if (!list(a).isEmpty()) { Ui.click(1); show(a); } return true; } }
        if (chapter != null && Ui.in(mx, my, x0 + 8, y0 + H - 43, 110, 15)) { Ui.click(1); GuideScreen.open(chapter[0], chapter[1]); return true; }
        if (book() && Ui.in(mx, my, x0 + 8, y0 + H - 24, 110, 15)) { Ui.click(1); Recipes.source.book(page.stack, ask, ask == Ask.HERE ? page.pages : null); return true; }
        if (most() > 0 && Ui.in(mx, my, x0 + W - 11, y0 + TOP, 8, ROOM)) { pulling = true; pull(my); return true; }
        if (Ui.in(mx, my, x0 + LIST, y0 + TOP, WIDE, ROOM)) {
            for (Spot s : spots) if (!s.stack.isEmpty() && Ui.in(mx, my, s.x, s.y, 16, 16)) { open(s.stack, b == 0 ? null : Ask.USED); return true; }
            if (over != null) { ItemStack s = over.at(overX, overY); if (!s.isEmpty()) { open(s, b == 0 ? null : Ask.USED); return true; } }
        }
        return super.mouseClicked(mx, my, b);
    }
    private void pull(double my) { int bar = Math.max(12, ROOM * ROOM / tops[tops.length - 1]); scroll = Math.clamp((my - y0 - TOP - bar / 2.) / (ROOM - bar), 0, 1) * most(); }
    @Override public boolean mouseReleased(double mx, double my, int b) { pulling = false; return super.mouseReleased(mx, my, b); }
    @Override public boolean mouseDragged(double mx, double my, int b, double dx, double dy) { if (!pulling) return super.mouseDragged(mx, my, b, dx, dy); pull(my); return true; }
    @Override public boolean mouseScrolled(double mx, double my, double sx, double sy) { scroll = Math.clamp(scroll - sy * 26, 0, most()); return true; }
    @Override public boolean keyPressed(int k, int scan, int mod) { if (k == 259) { back(); return true; } if (minecraft.options.keyInventory.matches(k, scan)) { onClose(); return true; } return super.keyPressed(k, scan, mod); }
}
