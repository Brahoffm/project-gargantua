package com.daworld.ironstar.client;

import com.daworld.ironstar.net.Net;
import com.daworld.ironstar.ship.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

/** The ship's window: its hold, its cabin, and where the Star Drive can take it. */
public class ShipScreen extends Screen {
    private static final int W = 300, H = 196, ROWS = 7; private final Net.ShipInfo info; private int left, top, from; private EditBox name; private record Btn(int what, Component text, Component tip, int x, int y, int w) { } private final List<Btn> all = new ArrayList<>();
    ShipScreen(Net.ShipInfo i) { super(Ui.tr("ship.window")); info = i; }
    public static void open(Net.ShipInfo i) { Minecraft mc = Minecraft.getInstance(); if (mc.level != null && mc.level.getEntity(i.ship()) instanceof Ship) mc.setScreen(new ShipScreen(i)); }
    private Ship ship() { return minecraft.level != null && minecraft.level.getEntity(info.ship()) instanceof Ship s ? s : null; }
    @Override public boolean isPauseScreen() { return false; }
    private void add(int what, String k, Object... a) { int n = all.size(); all.add(new Btn(what, Ui.tr("ship.b." + k, a), I18n.exists("ironstar.ship.t." + k) ? Ui.tr("ship.t." + k) : null, left + 8, top + 52 + n * 17, 112)); }
    @Override protected void init() {
        left = (width - W) / 2; top = (height - H) / 2; all.clear(); Ship s = ship(); if (s == null) return; for (int k = 0; k < s.pages(); k++) add(k, "hold", s.pages() == 1 ? "" : " " + (k + 1)); add(Dock.CABIN, "cabin"); if (s.has(Part.WORKSHOP)) { add(Dock.CRAFT, "craft"); if (minecraft.player.getVehicle() == s) add(Dock.BENCH, "bench"); } add(Dock.LOCK, s.is(Ship.OPEN) ? "open" : "team"); if (minecraft.player.getVehicle() == s) add(Dock.OUT, "out");
        String was = name == null ? "" : name.getValue(); name = new EditBox(font, left + 132, top + H - 22, 104, 14, Ui.tr("ship.place")); name.setMaxLength(24); name.setHint(Ui.tr("ship.place").withColor(0x6A7680)); name.setValue(was); addRenderableWidget(name);
    }
    private boolean canLeap(Ship s) { return s.drive() && s.sockets() >= Ship.FULL && s.getFirstPassenger() == minecraft.player && s.power() >= Ship.JUMP && !s.is(Ship.LEAPS); }
    private void send(int what, String t) { Ui.click(1); PacketDistributor.sendToServer(new Net.ShipDo(info.ship(), what, t)); }
    private Component place(Net.Place p) { return I18n.exists(p.name()) ? Component.translatable(p.name()) : Component.literal(p.name()); }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { super.renderBackground(g, mx, my, pt); Ui.window(g, left, top, W, H); }
    private static void button(GuiGraphics g, net.minecraft.client.gui.Font f, int x, int y, int w, int h, Component t, boolean can, boolean over) { Ui.box(g, x, y, w, h, over && can ? 0xFF38444E : Ui.PLATE, over && can ? Ui.AMBER : 0xFF3E4A54); var c = f.width(t) > w - 6 ? Component.literal(f.substrByWidth(t, w - 10).getString() + "..") : t; g.drawCenteredString(f, c, x + w / 2, y + (h - 8) / 2, can ? Ui.TEXT : 0xFF5E6A74); }
    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt); Ship s = ship(); if (s == null || s.isRemoved()) { onClose(); return; } g.drawString(font, s.hasCustomName() ? s.getCustomName() : title, left + 8, top + 5, Ui.AMBER, false); Component tip = null;
        float p = s.power() / (float) s.room(); Ui.box(g, left + 8, top + 23, 112, 9, Ui.DARK, Ui.EDGE); g.fill(left + 9, top + 24, left + 9 + Mth.ceil(110 * p), top + 31, 0xFF8CE6EE); g.drawString(font, Ui.tr("ship.power", String.format("%,d", s.power() / 1000), String.format("%,d", s.room() / 1000)), left + 8, top + 37, Ui.DIM, false);
        for (Btn b : all) { boolean o = Ui.in(mx, my, b.x, b.y, b.w, 15); button(g, font, b.x, b.y, b.w, 15, b.text, true, o); if (o) tip = b.tip; }
        boolean drive = s.drive() && s.sockets() >= Ship.FULL, can = canLeap(s); g.drawString(font, Ui.tr("ship.places"), left + 132, top + 23, Ui.TEXT, false); String why = !s.drive() ? "ship.needs_drive" : !drive ? "ship.needs_stars" : s.power() < Ship.JUMP ? "ship.needs_power" : s.getFirstPassenger() != minecraft.player ? "ship.needs_pilot" : null;
        List<Net.Place> l = info.places(); from = Mth.clamp(from, 0, Math.max(0, l.size() - ROWS)); if (l.isEmpty()) g.drawWordWrap(font, Ui.tr("ship.no_places"), left + 132, top + 40, 158, Ui.DIM);
        for (int k = 0; k < ROWS && k + from < l.size(); k++) { Net.Place q = l.get(k + from); int y = top + 35 + k * 17; boolean o = Ui.in(mx, my, left + 132, y, 142, 15), f = Ui.in(mx, my, left + 276, y, 15, 15); int d = (int) Math.sqrt(q.at().distToCenterSqr(s.position())); Ui.box(g, left + 132, y, 142, 15, o && can ? 0xFF3A3458 : Ui.PLATE, o && can ? Ui.VIOLET : 0xFF3E4A54); String far = d + " m"; g.drawString(font, font.substrByWidth(place(q), 132 - font.width(far)).getString(), left + 136, y + 4, can ? Ui.TEXT : Ui.DIM, false); g.drawString(font, far, left + 270 - font.width(far), y + 4, Ui.DIM, false); button(g, font, left + 276, y, 15, 15, Component.literal("x"), true, f); if (f) tip = Ui.tr("ship.forget"); else if (o) tip = why == null ? Ui.tr("ship.leap", String.format("%,d", Ship.JUMP)) : Ui.tr(why); }
        if (l.size() > ROWS) g.drawString(font, (from + 1) + "-" + Math.min(l.size(), from + ROWS) + " / " + l.size(), left + 132, top + 156, Ui.DIM, false); boolean keep = Ui.in(mx, my, left + 240, top + H - 23, 51, 16); button(g, font, left + 240, top + H - 23, 51, 16, Ui.tr("ship.keep"), true, keep); if (keep) tip = Ui.tr("ship.keep.tip"); if (tip != null) g.renderTooltip(font, font.split(tip, 190), mx, my);
    }
    @Override public boolean mouseScrolled(double mx, double my, double dx, double dy) { from -= (int) Math.signum(dy); return true; }
    @Override public boolean mouseClicked(double mx, double my, int b) {
        Ship s = ship(); if (b != 0 || s == null) return super.mouseClicked(mx, my, b); for (Btn q : all) if (Ui.in(mx, my, q.x, q.y, q.w, 15)) { send(q.what, ""); if (q.what == Dock.OUT || q.what == Dock.CABIN || q.what == Dock.LOCK) onClose(); return true; }
        for (int k = 0; k < ROWS && k + from < info.places().size(); k++) { int y = top + 35 + k * 17; if (Ui.in(mx, my, left + 276, y, 15, 15)) { send(Dock.FORGET + k + from, ""); return true; } if (canLeap(s) && Ui.in(mx, my, left + 132, y, 142, 15)) { send(Dock.LEAP + k + from, ""); onClose(); return true; } }
        if (Ui.in(mx, my, left + 240, top + H - 23, 51, 16)) { send(Dock.KEEP, name.getValue()); return true; } return super.mouseClicked(mx, my, b);
    }
    @Override public boolean keyPressed(int k, int sc, int mod) { if (!name.isFocused() && minecraft.options.keyInventory.matches(k, sc)) { onClose(); return true; } return super.keyPressed(k, sc, mod); }
}
