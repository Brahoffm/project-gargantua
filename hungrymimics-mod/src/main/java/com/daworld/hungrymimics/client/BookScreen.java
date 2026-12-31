package com.daworld.hungrymimics.client;

import com.daworld.hungrymimics.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.ArrayList;
import java.util.List;

/** What to eat, what to enchant and lapis on the left, the book in the middle, its pages on the right. */
public final class BookScreen extends MimicScreen<BookMenu> {
    private static final float[] FROM_EAT = {-1.9f, 1.3f, 1.4f}; private int page = -1, other = -1;
    public BookScreen(BookMenu m, Inventory inv, Component title) { super(m, inv, title, "book", "spellbook", PotRenderer.BOOK, 72, 0xebd29c, 0xf3d898, 0x1e0910, 0xffc450); }
    private List<BookBE.Page> pages() { return menu.mimic == null ? List.of() : menu.mimic.pages; }
    /** the picked page; with a single page that one */
    private int picked() { return pages().size() == 1 ? 0 : page < pages().size() ? page : -1; }
    private boolean two() { return page >= 0 && other >= 0 && Math.max(page, other) < pages().size(); }
    private boolean curse() { return !two() && Pages.cursed(menu.getSlot(BookBE.GEAR).getItem()); }
    private void drop() { page = other = -1; }
    @Override String word(int b) { return b == 0 ? "chew" : two() ? "fuse" : curse() ? "bite" : "spit"; }
    @Override int icon(int b) { return b == 1 ? two() ? 4 : curse() ? 5 : 1 : b; }
    @Override void click(int b) {
        if (b == 0) { String p = menu.mimic.chewing(); say(p != null ? p : "crunch"); if (p == null) send(BookMenu.CHEW); }
        else if (b == 1 && two()) { String p = menu.mimic.fusing(page, other, minecraft.player); say(p != null ? p : "fused"); if (p == null) { send(BookMenu.FUSE + page * BookBE.PAGES + other); drop(); } }
        else if (b == 1 && curse()) { say("curse"); send(BookMenu.BITE); }
        else if (b == 1) { int i = picked(); String p = menu.mimic.spitting(i, minecraft.player); say(p != null ? p : "book_spit"); if (p == null) { send(BookMenu.PAGE + i); drop(); } } else { say("pet"); send(BookMenu.PET); }
    }
    @Override Pose pose(float time, float part) { return BookRenderer.pose(menu.mimic, time, part, FROM_EAT); }
    @Override ItemStack bite() { return menu.mimic.bite; }
    @Override int fangs() { return menu.mimic.mood(); }
    @Override Component fangsName(int n) { return t("mood" + n); }
    @Override Component words() { return two() ? said("fuse_ready") : curse() ? said("smells_curse") : !menu.getSlot(BookBE.EAT).getItem().isEmpty() ? said("smells") : pages().isEmpty() ? said("book_hungry") : picked() < 0 ? said("page") : menu.getSlot(BookBE.GEAR).getItem().isEmpty() ? said("gear") : said("ready"); }
    private int at(double mx, double my) { int r = (int) Math.floor((my - topPos - 44) / 13); return !book && mx >= leftPos + 172 && mx < leftPos + 242 && r >= 0 && r < pages().size() && my < topPos + 44 + r * 13 + 12 ? r : -1; }
    @Override void upper(GuiGraphics g, int x, int y, int mx, int my, float part) {
        g.pose().pushPose(); g.pose().translate(0, 0, 230); int on = at(mx, my), sel = picked(); for (int i = 0; i < BookBE.PAGES; i++) { g.blit(bits, x + 172, y + 44 + i * 13, 120, i == sel || i == other ? 98 : 84, 70, 12, 256, 128); if (i == on && i != sel && i != other) g.fill(x + 173, y + 45 + i * 13, x + 241, y + 55 + i * 13, 0x30FFFFFF); if (i < pages().size()) { var p = pages().get(i); int col = i == sel || i == other ? 0xffe8aa : 0xcec2c4; String n = p.what().value().description().getString(), lv = Pages.usual(p.what()) == 1 && p.level() == 1 ? "" : Component.translatable("enchantment.level." + p.level()).getString(); int room = lv.isEmpty() ? 65 : 62 - font.width(lv); if (font.width(n) > room) n = font.plainSubstrByWidth(n, room - 3).strip() + "."; g.drawString(font, n, x + 175, y + 46 + i * 13, col, true); g.drawString(font, lv, x + 240 - font.width(lv), y + 46 + i * 13, col, true); } } g.pose().popPose();
    }
    @Override void labels(GuiGraphics g) { g.pose().pushPose(); g.pose().translate(0, 0, 240); g.drawString(font, t("eat"), 39, 39, label, true); g.drawString(font, t("gear"), 39, 67, label, true); g.drawString(font, t("lapis"), 39, 95, label, true); middle(g, t("pages"), 207, 34, label); g.pose().popPose(); }
    @Override void page(GuiGraphics g, int x, int y, int mx, int my) { int l = y + 26; for (int i = 1; i <= 5; i++) l = text(g, t("book_help" + i), x + 15, l, 228, 0xe0d2c4) + 3; }
    @Override public boolean mouseClicked(double mx, double my, int button) { int i = at(mx, my); if (i >= 0) { if (i == page) { page = other; other = -1; } else if (i == other) other = -1; else if (page < 0 || page >= pages().size()) page = i; else other = i; quiet(); tick(minecraft); return true; } return super.mouseClicked(mx, my, button); }
    @Override void tips(GuiGraphics g, int mx, int my) {
        int i = at(mx, my); if (i >= 0) { int with = two() && (i == page || i == other) ? i == page ? other : page : -1; var p = pages().get(i); if (with >= 0) { var to = Pages.fuse(p, pages().get(with), minecraft.level.registryAccess()); String no = Pages.why(p, pages().get(with)); g.renderComponentTooltip(font, to == null ? List.of(said(no == null ? "fuse_match" : no)) : List.of(t("becomes", Enchantment.getFullname(to.what(), to.level()).getString()), t("cost", to.level(), to.level()).withStyle(ChatFormatting.GRAY)), mx, my); return; } int s = menu.mimic.strength(p); List<Component> l = new ArrayList<>(); l.add(Enchantment.getFullname(p.what(), p.level())); if (s < p.level()) l.add(t("weaker", Enchantment.getFullname(p.what(), s).getString()).withStyle(ChatFormatting.RED)); l.add(t("cost", s, s).withStyle(ChatFormatting.GRAY)); g.renderComponentTooltip(font, l, mx, my); }
        else if (!book && hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot.index < BookBE.SLOTS) tip(g, t(hoveredSlot.index == BookBE.EAT ? "eat_hint" : hoveredSlot.index == BookBE.GEAR ? "gear_hint" : "lapis_hint"), mx, my);
    }
}
