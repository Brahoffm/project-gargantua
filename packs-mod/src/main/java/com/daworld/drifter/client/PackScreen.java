package com.daworld.drifter.client;

import com.daworld.drifter.Core;
import com.daworld.drifter.Drifter;
import com.daworld.drifter.Net;
import com.daworld.drifter.PackMenu;
import com.daworld.drifter.PlugItem;
import com.daworld.drifter.Powers;
import com.daworld.drifter.Tier;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

/**
 * The window of a pack is the pack: its round window on the left with the power as a ring of lights round it, in a frame made of the tier's own material.
 * What stands still is a picture (tools/pack_art.py draws it); all that moves or changes is drawn here.
 */
public final class PackScreen extends AbstractContainerScreen<PackMenu> {
    private record Theme(int bg, int panel, int edge, int trim, int dark, int acc) { }
    private static Theme th(int bg, int panel, int edge, int trim, int dark, int acc) { return new Theme(0xFF000000 | bg, 0xFF000000 | panel, 0xFF000000 | edge, 0xFF000000 | trim, 0xFF000000 | dark, 0xFF000000 | acc); }
    private static final Theme[] THEMES = {
            th(0x1d120b, 0x2c1b10, 0x6b4526, 0xb98352, 0x5d3a1f, 0xe8b06a), th(0x15120f, 0x241e19, 0x5d5650, 0xc9ced6, 0x5f6570, 0xe6ebf2), th(0x1a0d1e, 0x2a1530, 0x6d4a2a, 0xf2c33a, 0x8a5b12, 0xffd84a), th(0x071a1e, 0x0d282d, 0x1f6a6c, 0x5ff0e0, 0x1c6a6a, 0x7ffbee), th(0x120e10, 0x1e181b, 0x50444a, 0x8a7780, 0x2f282c, 0xff8a4a),
            th(0x0b0f1c, 0x151b2e, 0x3d4866, 0xe4e7ee, 0x4a5270, 0xffa23e), th(0x04141f, 0x0a2230, 0x1f5a74, 0xc3d3dc, 0x2c5468, 0x59e8ff), th(0x120d20, 0x1e1734, 0x5a4a86, 0x9d8fc4, 0x463a6c, 0xff9a4a), th(0x06140f, 0x0d231a, 0x27614a, 0x7fb79c, 0x1f4636, 0x6effa8), th(0x05040b, 0x0d0b18, 0x3c3760, 0xffffff, 0x262240, 0xd9ccff)};
    private static final int[] DOTS = {0xFFD99A5B, 0xFFDFE3E8, 0xFFFFD84A, 0xFF5FF0E0, 0xFFB89AA0, 0xFFFFA23E, 0xFF59E8FF, 0xFFC9A4FF, 0xFF6EFFA8, 0xFFFFFFFF};
    private static final int WHITE = -1, GRAY = 0xFF9696B2, XP = 0xFF9DFF4A, R = 40, CX = PackMenu.CX, CY = PackMenu.CY, GX = PackMenu.GX, GY = PackMenu.GY;
    private final Tier tier; private final Theme th; private final boolean last; private final int w, h, grid, iy;
    private EditBox search; private int row; private int[] which = {}; private boolean dragging; private String said = ""; private long saidAt; private CompoundTag seen;

    public PackScreen(PackMenu m, Inventory inv, Component title) { super(m, inv, title); tier = m.tier; th = THEMES[tier.ordinal()]; last = tier == Tier.BLACK_HOLE; imageWidth = w = m.width; imageHeight = h = m.height; grid = tier.cols * 18; iy = h - 85; }

    private final Fit fit = new Fit();
    @Override public void removed() { super.removed(); fit.close(); }
    @Override protected void init() {
        if (fit.open(w + 56, h + 8)) { width = minecraft.getWindow().getGuiScaledWidth(); height = minecraft.getWindow().getGuiScaledHeight(); }
        String was = search == null ? "" : search.getValue(); super.init(); search = new EditBox(font, leftPos + w - 101, topPos + 13, 84, 10, ui("search")); search.setBordered(false); search.setMaxLength(30); search.setHint(ui("search").withColor(mix(GRAY, th.bg, .25f) & 0xFFFFFF)); search.setTextColor(0xFFFFFF); search.setValue(was);
        if (tier.search()) addRenderableWidget(search); else search.visible = false; look(true);
    }
    private static net.minecraft.network.chat.MutableComponent ui(String s, Object... a) { return Component.translatable("drifterpacks.ui." + s, a); }
    /** whether this was a key that Inventory Tweaks sorts a window with; over one's own slots it still sorts those */
    boolean sorts(java.util.function.Predicate<net.minecraft.client.KeyMapping> pressed) {
        if (search.isFocused() || !menu.getCarried().isEmpty()) return false; boolean own = hoveredSlot != null && hoveredSlot.index >= menu.own();
        for (var k : minecraft.options.keyMappings) if ((k.getName().equals("key.invtweaks_sort_inventory.desc") || !own && k.getName().equals("key.invtweaks_sort_either.desc")) && pressed.test(k)) { click(); act("sort", 0); return true; }
        return false;
    }
    private void act(String what, int arg) { PacketDistributor.sendToServer(new Net.Act(menu.containerId, what, arg)); }
    private Core core() { return menu.store.boost(); }

    // ---------- which slots are in view
    private int rows() { return Math.max(0, (which.length + tier.cols - 1) / tier.cols - tier.rows); }
    private void look(boolean force) {
        String q = search.getValue().toLowerCase(Locale.ROOT).strip(); int[] now = q.isEmpty() ? IntStream.range(0, menu.store.reach()).toArray() : IntStream.range(0, menu.room).filter(i -> like(menu.store.getItem(i), q)).toArray();
        if (!force && Arrays.equals(now, which)) return; which = now; row = Mth.clamp(row, 0, rows()); menu.show(row, which);
    }
    private static boolean like(ItemStack s, String q) { if (s.isEmpty()) return false; var id = BuiltInRegistries.ITEM.getKey(s.getItem()); return q.startsWith("@") ? id.getNamespace().contains(q.substring(1)) : s.getHoverName().getString().toLowerCase(Locale.ROOT).contains(q) || id.getPath().contains(q); }
    private void scroll(int to) { to = Mth.clamp(to, 0, rows()); if (to != row) { row = to; menu.show(row, which); } }
    @Override protected void containerTick() { super.containerTick(); look(false); if (menu.state != seen) { seen = menu.state; if (seen.contains("say")) { said = seen.getString("say"); saidAt = net.minecraft.Util.getMillis(); } } }

    // ---------- drawing
    static int mix(int a, int b, float k) { k = Mth.clamp(k, 0, 1); int c = 0; for (int s = 24; s >= 0; s -= 8) c |= (int) Mth.lerp(k, a >>> s & 255, b >>> s & 255) << s; return c; }
    private static int rain(float a) { return mix(PackArt.rainbow(a, 0), WHITE, .38f); }
    private void text(GuiGraphics g, Component s, int x, int y, int c) { g.drawString(font, s, x, y, c); }
    private void mid(GuiGraphics g, Component s, int x, int y, int c) { g.drawString(font, s, x - font.width(s) / 2, y, c); }
    private static void box(GuiGraphics g, int x0, int y0, int x1, int y1, int fill, int edge) { g.fill(x0 + 1, y0, x1, y0 + 1, edge); g.fill(x0 + 1, y1, x1, y1 + 1, edge); g.fill(x0, y0 + 1, x0 + 1, y1, edge); g.fill(x1, y0 + 1, x1 + 1, y1, edge); g.fill(x0 + 1, y0 + 1, x1, y1, fill); }
    private static void disc(GuiGraphics g, float cx, float cy, float r, int c) { for (int dy = -Mth.floor(r); dy <= Mth.floor(r); dy++) { float q = Mth.sqrt(Math.max(0, r * r - dy * dy)); g.fill(Mth.floor(cx - q), Mth.floor(cy + dy), Mth.ceil(cx + q), Mth.floor(cy + dy) + 1, c); } }
    private static void blit(GuiGraphics g, String n, int x, int y, int w, int h, int tw, int th) { g.blit(Drifter.rl("textures/gui/" + n + ".png"), x, y, w, h, 0, 0, tw, th, tw, th); }

    @Override protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos, cx = x + CX, cy = y + CY; float t = PackArt.clock(); RenderSystem.enableBlend(); Core c = core(); int glow = c.any() ? c.color() : th.acc;
        if (last) night(g, x, y, t); blit(g, tier.id, x - 22, y - 22, w + 44, h + 44, w + 44, h + 44);
        if (last) wheel(g, cx, cy, t); else {
            blit(g, "window_" + tier.id, cx - 42, cy - 42, 84, 84, 252, 252);
            if (tier != Tier.LEATHER) { float full = tier.power == 0 ? 1 : menu.state.getInt("power") / (float) tier.power; for (int i = 0; i < 40; i++) { float a = -Mth.HALF_PI + i / 40f * Mth.TWO_PI; int px = Mth.floor(cx + Mth.cos(a) * (R + 6.5f)), py = Mth.floor(cy + Mth.sin(a) * (R + 6.5f)); boolean on = i / 40f < full; g.fill(px - 1, py - 1, px + 2, py + 2, on ? mix(glow, WHITE, .15f + .35f * Math.max(0, Mth.sin(t * 2.2f - i * .32f))) : mix(th.dark, 0xFF000000, .45f)); } }
        }
        if (last) { g.fill(x + GX - 3, y + 10, x + GX + font.width(title) + 3, y + 23, 0xB0080614); if (menu.store.plug(PlugItem.Kind.XP) > 0) g.fill(x + GX - 3, iy + y - 14, x + GX + 38, iy + y - 2, 0xB0080614); g.fill(cx - 27, y + CY + R + 13, cx + 27, y + CY + R + 25, 0xB0080614); }
        text(g, title, x + GX, y + 13, th.acc); if (tier.search()) box(g, x + w - 106, y + 10, x + w - 15, y + 23, mix(th.bg, 0xFF000000, .4f), search.isFocused() ? th.acc : th.edge);
        if (rows() > 0) { int sx = x + GX + grid + 3, len = tier.rows * 18 - 2, all = rows() + tier.rows, k = Math.max(8, len * tier.rows / all), at = (len - k) * row / rows(); box(g, sx, y + GY, sx + 4, y + GY + len, mix(th.bg, 0xFF000000, .5f), th.edge); g.fill(sx + 1, y + GY + 1 + at, sx + 4, y + GY + at + k, th.acc); }
        boolean xp = menu.store.plug(PlugItem.Kind.XP) > 0; if (xp) xpBar(g, x, y + iy - 12, mx, my); else rule(g, x + GX, x + GX + grid, y + iy - 9);
        rack(g, x + w, y + 36); if (tier.pull()) socket(g, cx + 37, cy + 37, c, t); tanks(g, x, y, t);
        mid(g, ui("slots", menu.store.capacity()), cx, y + CY + R + 15, WHITE);
        for (int i = 0; i < 10; i++) { int gx = cx - 41 + i * 9, gy = y + CY + R + 27; int k = i <= tier.ordinal() ? DOTS[i] : mix(th.dark, 0xFF000000, .3f); for (int d = 0; d < 7; d++) { int q = 3 - Math.abs(d - 3); if (i == tier.ordinal()) g.fill(gx + 2 - q, gy + d, gx + 5 + q, gy + d + 1, WHITE); if (i != tier.ordinal() || d > 0 && d < 6) g.fill(gx + 3 - q, gy + d, gx + 4 + q, gy + d + 1, k); } }
        for (int i = 0; i < BUTTONS.length && (i == 0 || tier.pull()); i++) button(g, i, mx, my);
    }

    /** the last pack: a night sky whose stars are drawn into the black hole in its window */
    private void night(GuiGraphics g, int x, int y, float t) {
        blit(g, "night", x, y, w, h, w, h); g.flush(); g.enableScissor(x, y, x + w, y + h); float hx = x + CX, hy = y + CY; var p = g.pose();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE); p.pushPose(); p.translate(hx, hy, 0); p.mulPose(Axis.ZP.rotation(t / 3 * Mth.TWO_PI / 3)); blit(g, "arms", -400, -400, 800, 800, 512, 512); p.popPose(); RenderSystem.defaultBlendFunc();
        RandomSource r = RandomSource.create(9);
        for (int i = 0; i < 230; i++) { float a = r.nextFloat() * w, b = r.nextFloat() * h, f = .3f + .7f * Math.abs(Mth.sin(t * (1 + i % 2) + r.nextFloat() * 6)); f *= Math.min(1, Mth.sqrt((a - CX) * (a - CX) + (b - CY) * (b - CY)) / 70); int c = mix(0xFF1E1E46, i % 3 == 0 ? 0xFFFFE1BE : i % 3 == 1 ? 0xFFBED7FF : WHITE, f), px = x + (int) a, py = y + (int) b; g.fill(px, py, px + 1, py + 1, c); if (i % 23 == 0) { c = mix(0xFF141432, c, .55f); g.fill(px - 1, py, px, py + 1, c); g.fill(px + 1, py, px + 2, py + 1, c); g.fill(px, py - 1, px + 1, py, c); g.fill(px, py + 1, px + 1, py + 2, c); } }
        VertexConsumer v = g.bufferSource().getBuffer(RenderType.gui()); var m = p.last().pose();
        for (int i = 0; i < 190; i++) {
            float a = r.nextFloat() * Mth.TWO_PI, from = r.nextFloat(), tint = r.nextFloat(); boolean big = r.nextFloat() < .3f;
            for (int lap = 0; lap < 4; lap++) {
                float way = Mth.frac((from + lap + t / 3) / 4), q = far(way); if (q < 17) continue; float near = Math.max(0, 1 - q / 190), step = (2 + near * 26) * (.0022f + .0016f * near) / 4; int c = mix(0xFFEBF0FF, rain(tint), .15f + .7f * near); float ax = at(a, way, true), ay = at(a, way, false); if (Math.abs(ax - w / 2f + CX) > w / 2f + 30 || Math.abs(ay - h / 2f + CY) > h / 2f + 30) continue;
                float bx = ax, by = ay; for (int j = 1; j <= 4; j++) { float u = Math.max(0, way - j * step), nx = at(a, u, true), ny = at(a, u, false); line(v, m, hx + bx, hy + by, hx + nx, hy + ny, mix(c, c & 0xFFFFFF, (j - 1) / 4f), mix(c, c & 0xFFFFFF, j / 4f)); bx = nx; by = ny; }
                int px = Mth.floor(hx + ax), py = Mth.floor(hy + ay), z = big && near < .7f ? 2 : 1, k = z == 2 ? mix(c, WHITE, .6f) : WHITE; v.addVertex(m, px, py, 0).setColor(k); v.addVertex(m, px, py + z, 0).setColor(k); v.addVertex(m, px + z, py + z, 0).setColor(k); v.addVertex(m, px + z, py, 0).setColor(k);
            }
        }
        g.flush(); g.disableScissor(); RenderSystem.enableBlend();
    }
    private static float far(float way) { return 400 * (float) Math.pow(1 - way, .55); }
    private static float at(float a, float way, boolean x) { float q = far(way), g = a + 1.5f * (float) Math.log(400 / (q + 9)); return (x ? Mth.cos(g) : Mth.sin(g)) * q; }
    private static void line(VertexConsumer v, org.joml.Matrix4f m, float ax, float ay, float bx, float by, int ca, int cb) {
        float dx = bx - ax, dy = by - ay, l = Mth.sqrt(dx * dx + dy * dy); if (l < .01f) return; float nx = -dy / l * .45f, ny = dx / l * .45f; ax += .5f; ay += .5f; bx += .5f; by += .5f;
        v.addVertex(m, ax - nx, ay - ny, 0).setColor(ca); v.addVertex(m, ax + nx, ay + ny, 0).setColor(ca); v.addVertex(m, bx + nx, by + ny, 0).setColor(cb); v.addVertex(m, bx - nx, by - ny, 0).setColor(cb);
    }
    private void wheel(GuiGraphics g, int cx, int cy, float t) {
        int f = (int) (t * 10.7f) & 31; RenderSystem.enableBlend(); g.blit(Drifter.rl("textures/gear/hole.png"), cx - 55, cy - 55, f % 8 * 110, f / 8 * 110, 110, 110, 880, 440);
        for (int i = 0; i < 48; i++) { float a = i / 48f * Mth.TWO_PI, k = (float) Math.pow(Math.max(0, Mth.cos(Mth.TWO_PI * (i / 48f - t / 3))), 6); int x = Mth.floor(cx + Mth.cos(a) * 52), y = Mth.floor(cy + Mth.sin(a) * 52), z = k > .3f ? 1 : 0; g.fill(x - 1, y - 1, x + 1 + z, y + 1 + z, mix(mix(rain(i / 48f), 0xFF141228, .45f), WHITE, k)); }
    }

    private void rule(GuiGraphics g, int x0, int x1, int y) {
        int m = (x0 + x1) / 2; for (int x = x0; x < x1; x += 2) g.fill(x, y, x + 2, y + 1, mix(last ? rain((x - x0) / (float) (x1 - x0)) : th.trim, th.bg, .15f + .8f * (float) Math.pow(Math.abs(x - m) / (float) (m - x0), 1.5)));
        for (int d = -4; d <= 4; d++) { int q = 4 - Math.abs(d); g.fill(m - q, y + d, m + q + 1, y + d + 1, th.trim); if (q > 0) g.fill(m - q + 1, y + d, m + q, y + d + 1, th.dark); } g.fill(m - 1, y - 1, m + 2, y + 2, th.acc);
    }
    private int[] xpButton(int i) { int bx = GX + 34 + grid - 96 + 4 + i * 29; return new int[]{bx, iy - 15, bx + 27, iy - 3}; }
    private void xpBar(GuiGraphics g, int x, int y, int mx, int my) {
        int xp = menu.state.getInt("xp"), lv = Powers.level(xp); float part = (xp - Powers.points(lv)) / (float) Math.max(1, Powers.points(lv + 1) - Powers.points(lv)); int bx = x + GX + 40, bw = grid - 102;
        text(g, ui("xp", lv), x + GX, y - 1, XP); box(g, bx, y, bx + bw, y + 6, 0xFF0A1206, 0xFF466E28); int e = bx + 2 + Math.round((bw - 3) * part); g.fill(bx + 2, y + 2, e, y + 5, 0xFF6EDC32); g.fill(bx + 2, y + 2, e, y + 3, 0xFFD7FF82); for (int i = 1; i < 10; i++) g.fill(bx + i * bw / 10, y + 1, bx + i * bw / 10 + 1, y + 6, 0xFF1E3212);
        for (int i = 0; i < 2; i++) { int[] b = xpButton(i); boolean on = in(mx, my, b); box(g, x + b[0], topPos + b[1], x + b[2], topPos + b[3], on ? mix(th.panel, XP, .3f) : th.panel, on ? XP : 0xFF466E28); mid(g, ui(i == 0 ? "take" : "save"), x + b[0] + 14, topPos + b[1] + 2, XP); }
    }
    private void rack(GuiGraphics g, int x, int y) {
        int n = tier.sockets; box(g, x - 2, y - 8, x + 25, y + n * 22 + 5, mix(th.bg, 0xFF000000, .2f), th.dark); box(g, x - 1, y - 7, x + 24, y + n * 22 + 4, mix(th.bg, 0xFF000000, .2f), th.trim);
        for (int i = 0; i < n; i++) { ItemStack s = menu.store.plugs[i]; int c = s.getItem() instanceof PlugItem p ? 0xFF000000 | p.kind.color : th.edge, q = y + i * 22; box(g, x + 3, q, x + 20, q + 17, s.isEmpty() ? th.panel : mix(th.panel, c, .3f), s.isEmpty() ? mix(th.edge, th.bg, .3f) : c); if (s.isEmpty()) { g.fill(x + 9, q + 8, x + 15, q + 10, mix(th.edge, th.bg, .4f)); g.fill(x + 11, q + 6, x + 13, q + 12, mix(th.edge, th.bg, .4f)); } }
    }
    private void socket(GuiGraphics g, int x, int y, Core c, float t) {
        disc(g, x, y, 14, th.trim); disc(g, x, y, 13, th.dark); if (c.any()) disc(g, x, y, 11.5f, mix(c.color(), WHITE, .3f + .3f * Mth.sin(t * 2))); disc(g, x, y, 10.5f, 0xFF05040C);
        for (int a = 0; a < 4; a++) { float q = a * Mth.HALF_PI + Mth.PI / 4; int px = Mth.floor(x + Mth.cos(q) * 12.5f), py = Mth.floor(y + Mth.sin(q) * 12.5f); g.fill(px - 1, py - 1, px + 2, py + 2, c.any() ? c.color() : th.edge); }
    }

    private record Tank(int x, int w, CompoundTag of, int i) { }
    private List<Tank> tankList() { var l = menu.state.getList("tanks", Tag.TAG_COMPOUND); List<Tank> out = new ArrayList<>(); for (int i = 0; i < l.size(); i++) out.add(new Tank(GX + (i == 0 ? 8 : l.size() < 3 ? grid - 31 : i == 1 ? grid - 43 : grid - 20), l.size() < 3 || i == 0 ? 22 : 19, l.getCompound(i), i)); return out; }
    private static Fluid fluid(CompoundTag t) { return t.getString("f").isEmpty() ? Fluids.EMPTY : BuiltInRegistries.FLUID.get(ResourceLocation.parse(t.getString("f"))); }
    private void tanks(GuiGraphics g, int x, int y, float t) {
        List<Tank> all = tankList(); int rim = last ? 0xFF968CC8 : th.trim, y0 = y + iy + 4, y1 = y + iy + 60;
        for (Tank k : all) {
            int a = x + k.x, b = a + k.w; boolean endless = k.of.getBoolean("e"); Fluid f = fluid(k.of); box(g, a + k.w / 4, y0 - 4, b - k.w / 4, y0, th.dark, rim); box(g, a, y0, b, y1, mix(th.bg, 0xFF000000, .5f), rim);
            int n = k.of.getInt("n"), top = f == Fluids.EMPTY ? y1 : endless ? y0 + 3 : Math.min(y1 - 3, y1 - 2 - Math.round((y1 - y0 - 5) * Math.min(1, n / (float) Math.max(1, k.of.getInt("of")))));
            if (f != Fluids.EMPTY) {
                var ext = IClientFluidTypeExtensions.of(f); var s = minecraft.getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(ext.getStillTexture()); int c = ext.getTintColor(new FluidStack(f, 1000)); g.enableScissor(a + 3, top, b - 2, y1 - 2); for (int q = y1 - 2; q > top - 16; q -= 16) for (int o = a + 3; o < b; o += 16) g.blit(o, q - 16, 0, 16, 16, s, (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 1);
                g.fill(a + 3, top, b - 2, top + 1, 0x70FFFFFF); g.fill(a + 5, top + 3, a + 6, y1 - 6, 0x60FFFFFF); for (int i = 0; i < 6; i++) { float up = Mth.frac(t * (.12f + i * .03f) + i * .37f); int bx = a + 5 + i * 5 % (k.w - 8), by = (int) (y1 - 4 - up * (y1 - top - 4)); g.fill(bx, by, bx + 1, by + 1, 0x90FFFFFF); } g.disableScissor();
            }
            Component name = endless ? ui("endless") : f != Fluids.EMPTY ? Component.literal(n >= 1_000_000 ? String.format(Locale.ROOT, "%.1fk", n / 100_000 / 10f) : n >= 10_000 || n % 1000 == 0 ? "" + n / 1000 : String.format(Locale.ROOT, "%.1f", n / 1000f)) : all.size() > 2 ? ui(k.i == 1 ? "lava" : "any") : ui("empty"); mid(g, name, (a + b + 1) / 2, y1 + 5, endless ? 0xFF9CD4FF : f == Fluids.EMPTY ? mix(GRAY, th.bg, .3f) : WHITE);
        }
    }

    private static final String[] BUTTONS = {"sort", "pull", "beam", "bound"};
    private int[] place(int i) { int y = CY + R + 38 + i * 17; return new int[]{11, y, 103, y + 14}; }
    private boolean has(int i) { return i == 0 || (i == 1 ? tier.pull() : i == 2 ? tier.beam() : tier.bound()); }
    private boolean in(double mx, double my, int[] b) { return mx >= leftPos + b[0] && mx <= leftPos + b[2] && my >= topPos + b[1] && my <= topPos + b[3]; }
    private void button(GuiGraphics g, int i, int mx, int my) {
        int[] b = place(i); int x = leftPos + b[0], y = topPos + b[1]; boolean ok = has(i), on = ok && i < 3 && in(mx, my, b), off = i == 1 && !menu.state.getBoolean("pull"); int c = ok ? off ? GRAY : th.acc : mix(GRAY, th.bg, .5f);
        box(g, x, y, x + 92, y + 14, ok ? on ? mix(th.panel, th.acc, .28f) : th.panel : mix(th.panel, th.bg, .6f), !ok ? mix(th.edge, th.bg, .5f) : on ? th.acc : last ? rain(i / 4f) : th.trim);
        int q = x + 5, r = y + 3;
        switch (i) {
            case 0 -> { for (int k = 0; k < 3; k++) g.fill(q, r + k * 3, q + 9 - k * 3, r + 2 + k * 3, c); }
            case 1 -> { g.fill(q, r, q + 3, r + 6, c); g.fill(q + 6, r, q + 9, r + 6, c); g.fill(q + 1, r + 6, q + 8, r + 8, c); g.fill(q + 3, r + 8, q + 6, r + 9, c); g.fill(q, r, q + 3, r + 2, WHITE); g.fill(q + 6, r, q + 9, r + 2, WHITE); }
            case 2 -> { for (int k = 0; k < 7; k++) g.fill(q + k, r + 7 - k, q + k + 2, r + 9 - k, c); g.fill(q + 3, r, q + 9, r + 2, c); g.fill(q + 7, r, q + 9, r + 6, c); }
            default -> { box(g, q, r, q + 5, r + 5, 0, c); box(g, q + 3, r + 3, q + 8, r + 8, 0, c); }
        }
        text(g, ui(BUTTONS[i]), x + 19, y + 4, ok ? WHITE : c); Component s = !ok ? ui("tier", i == 1 ? 6 : i == 2 ? 8 : 9) : ui(i == 0 ? "sort.on" : i == 1 ? off ? "off" : "on" : i == 2 ? menu.state.getBoolean("link") ? "chest" : "unlinked" : "always"); text(g, s, x + 88 - font.width(s), y + 4, c);
    }

    @Override protected void renderLabels(GuiGraphics g, int mx, int my) { }
    /** thousands of a thing fit in a slot, so the number is drawn small */
    @Override protected void renderSlotContents(GuiGraphics g, ItemStack s, Slot at, String count) {
        boolean core = at.index == menu.room + 5; var p = g.pose(); if (core) { p.pushPose(); p.translate(at.x + 8, at.y + 8, 0); p.scale(1.25f, 1.25f, 1); p.translate(-at.x - 8, -at.y - 8, 0); } g.renderItem(s, at.x, at.y, at.x + at.y * imageWidth); if (core) { p.popPose(); return; }
        g.renderItemDecorations(font, s, at.x, at.y, ""); if (count == null && s.getCount() > 1) count = String.valueOf(s.getCount()); if (count == null || s.isEmpty()) return;
        p.pushPose(); p.translate(at.x + 17, at.y + 17, 200); p.scale(2 / 3f, 2 / 3f, 1); g.drawString(font, count, -font.width(count), -8, WHITE); p.popPose();
    }

    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt); float age = (net.minecraft.Util.getMillis() - saidAt) / 1000f;
        if (!said.isEmpty() && age < 3) { Component s = PackMenu.said(said); int c = leftPos + GX + grid / 2, y = topPos + GY + tier.rows * 18 - 18, q = font.width(s) / 2 + 7; var p = g.pose(); p.pushPose(); p.translate(0, 0, 350); box(g, c - q, y, c + q, y + 15, mix(th.bg, 0xFF000000, .4f), th.acc); mid(g, s, c, y + 4, WHITE); p.popPose(); }
        renderTooltip(g, mx, my); if (hoveredSlot == null || !hoveredSlot.hasItem()) tips(g, mx, my);
    }
    @Override protected List<Component> getTooltipFromContainerItem(ItemStack s) {
        List<Component> l = new ArrayList<>(super.getTooltipFromContainerItem(s)); if (hoveredSlot == null) return l; if (s.getCount() > 999) l.add(1, ui("stacks", String.format("%,d", s.getCount())).withColor(th.acc & 0xFFFFFF));
        if (hoveredSlot.index == menu.room + 5) { Core c = core(); int n = 1; for (var q : boosts(c)) l.add(n++, q.withColor(c.color() & 0xFFFFFF)); } return l;
    }
    private static List<net.minecraft.network.chat.MutableComponent> boosts(Core c) {
        List<net.minecraft.network.chat.MutableComponent> l = new ArrayList<>(); if (c.matter()) l.add(Component.translatable("drifterpacks.core.matter", c.slots())); if (c.tidal()) l.add(Component.translatable("drifterpacks.core.tidal", String.format("%,d", c.buckets()))); if (c.light()) l.add(Component.translatable("drifterpacks.core.light", String.format("%,d", c.power())));
        if (c.living()) l.add(Component.translatable("drifterpacks.core.living", Math.round(c.meals() * 100))); if (c.soul()) l.add(Component.translatable("drifterpacks.core.soul", Math.round(c.souls() * 100))); return l;
    }
    private void tips(GuiGraphics g, int mx, int my) {
        if (!menu.getCarried().isEmpty() && hoveredSlot != null) return; List<Component> l = new ArrayList<>();
        for (int i = 0; i < 4; i++) if ((i == 0 || tier.pull()) && in(mx, my, place(i))) { l.add(ui(BUTTONS[i]).withColor(th.acc & 0xFFFFFF)); l.add(ui(BUTTONS[i] + ".tip")); if (i == 2) l.add(ui("beam.tip2").withStyle(net.minecraft.ChatFormatting.GRAY)); }
        if (menu.store.plug(PlugItem.Kind.XP) > 0) for (int i = 0; i < 2; i++) if (in(mx, my, xpButton(i))) { l.add(ui(i == 0 ? "take.tip" : "save.tip")); l.add(ui("all").withStyle(net.minecraft.ChatFormatting.GRAY)); }
        for (Tank t : tankList()) if (in(mx, my, new int[]{t.x, iy, t.x + t.w, iy + 60})) { Fluid f = fluid(t.of); int of = t.of.getInt("of") / 1000; l.add(t.of.getBoolean("e") ? ui("tank.endless") : f == Fluids.EMPTY ? ui("tank.none", String.format("%,d", of)) : ui("tank", f.getFluidType().getDescription(new FluidStack(f, 1000)), String.format("%,.1f", t.of.getInt("n") / 1000f), String.format("%,d", of))); l.add(ui("tank.how").withStyle(net.minecraft.ChatFormatting.GRAY)); }
        if (hoveredSlot != null && !hoveredSlot.hasItem()) { int i = hoveredSlot.index - menu.room; if (i >= 0 && i < 5) l.add(ui("rack")); else if (i == 5) l.add(ui("socket")); }
        double dx = mx - leftPos - CX, dy = my - topPos - CY; if (l.isEmpty() && dx * dx + dy * dy < 50 * 50 && tier.pull()) l.add(tier.power == 0 ? ui("nopower") : ui("power", String.format("%,d", menu.state.getInt("power")), String.format("%,d", tier.power))); if (!l.isEmpty()) g.renderComponentTooltip(font, l, mx, my);
    }

    // ---------- mouse and keys
    Rect2i rackAt() { return new Rect2i(leftPos + w - 2, topPos + 28, 28, tier.sockets * 22 + 14); }
    /** what sticks out of the window on the right */
    public Rect2i outside() { return rackAt(); }
    @Override protected boolean hasClickedOutside(double mx, double my, int x, int y, int b) { Rect2i r = rackAt(); return super.hasClickedOutside(mx, my, x, y, b) && !r.contains((int) mx, (int) my); }
    private boolean bar(double mx, double my) { return rows() > 0 && in(mx, my, new int[]{GX + grid + 1, GY, GX + grid + 9, GY + tier.rows * 18}); }
    private void drag(double my) { scroll(Math.round((float) (my - topPos - GY - 6) / (tier.rows * 18 - 12) * rows())); }
    @Override public boolean mouseClicked(double mx, double my, int b) {
        if (search.isFocused() && !search.isMouseOver(mx, my)) setFocused(null); if (b == 1 && tier.search() && search.isMouseOver(mx, my)) search.setValue("");
        if (b == 0) {
            if (bar(mx, my)) { dragging = true; drag(my); return true; }
            for (int i = 0; i < 3; i++) if (has(i) && in(mx, my, place(i))) { click(); act(BUTTONS[i], 0); return true; }
            if (menu.store.plug(PlugItem.Kind.XP) > 0) for (int i = 0; i < 2; i++) if (in(mx, my, xpButton(i))) { act(i == 0 ? "take" : "save", hasShiftDown() ? 1 : 0); return true; }
        }
        if (!menu.getCarried().isEmpty()) for (Tank t : tankList()) if (in(mx, my, new int[]{t.x, iy, t.x + t.w, iy + 60})) { act("tank", t.i); return true; }
        return super.mouseClicked(mx, my, b);
    }
    private void click() { minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1)); }
    @Override public boolean mouseDragged(double mx, double my, int b, double dx, double dy) { if (dragging) { drag(my); return true; } return super.mouseDragged(mx, my, b, dx, dy); }
    @Override public boolean mouseReleased(double mx, double my, int b) { if (dragging) { dragging = false; return true; } return super.mouseReleased(mx, my, b); }
    @Override public boolean mouseScrolled(double mx, double my, double sx, double sy) { if (rows() > 0 && mx >= leftPos + GX - 4 && mx <= leftPos + w && my >= topPos + GY - 4 && my <= topPos + GY + tier.rows * 18 + 4) { scroll(row - (int) Math.signum(sy)); return true; } return super.mouseScrolled(mx, my, sx, sy); }
    @Override public boolean keyPressed(int k, int s, int m) {
        if (search.isFocused()) { if (k == GLFW.GLFW_KEY_ESCAPE) { setFocused(null); return true; } if (search.keyPressed(k, s, m) || search.canConsumeInput()) return true; }
        if (ClientSetup.OPEN.matches(k, s)) { onClose(); return true; } return super.keyPressed(k, s, m);
    }
}
