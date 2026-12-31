package com.daworld.hungrymimics.client;

import com.daworld.hungrymimics.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Ingredients on the left, the brewer in the middle, bottles and the fire on the right. */
public final class BrewerScreen extends MimicScreen<BrewerMenu> {
    private static final int ACROSS = 10;
    /** the potion picked in the book; it stays picked when the menu is closed */
    private static Brews.Brew wish; private final List<ItemStack> icons = new ArrayList<>();
    public BrewerScreen(BrewerMenu m, Inventory inv, Component title) { super(m, inv, title, "blaze", "brewer", PotRenderer.BREWER, 68, 0xebca9c, 0xf3ce98, 0x120b0f, 0xd69240); Brews.ALL.values().forEach(b -> icons.add(Brews.make(new Brews.Result(b, Kitchen.GOOD), ItemStack.EMPTY))); Mixtures.ALL.values().forEach(x -> icons.add(Brews.show(x))); }
    private List<ItemStack> all() { List<ItemStack> l = new ArrayList<>(); for (int i = 0; i < BrewerBE.SLOTS; i++) l.add(menu.getSlot(i).getItem()); return l; }
    @Override String word(int b) { return b == 0 ? menu.busy() ? "push" : "brew" : menu.busy() ? "stop" : "spit"; }
    @Override int icon(int b) { return b == 0 ? menu.busy() ? 1 : 0 : b == 1 ? menu.busy() ? 2 : 3 : b + 2; }
    @Override void click(int b) {
        if (b == 0) { if (menu.busy()) { if (!menu.grunting()) say(menu.done() < BrewerBE.GRUNT ? "push_early" : "push_late"); else if (menu.roar()) say("roaring"); } else { String p = BrewerBE.problem(all()); if (p != null) { say(p); return; } quiet(); } send(BrewerMenu.BREW); }
        else if (b == 1) { say(menu.busy() ? "brew_stopped" : all().subList(0, BrewerBE.PARTS).stream().allMatch(ItemStack::isEmpty) ? "nothing" : "spit"); send(BrewerMenu.SPIT); } else { say("pet"); send(BrewerMenu.PET); }
    }
    @Override Pose pose(float time, float part) { return BrewerRenderer.pose(menu.mimic, time, part, false); }
    @Override ItemStack bite() { return menu.mimic.drop; }
    @Override int fangs() { for (int i = BrewerBE.BOTTLE; i < BrewerBE.SLOTS; i++) { Integer q = menu.getSlot(i).getItem().get(HungryMimics.QUALITY.get()); if (q != null) return q; } return -1; }
    @Override Component fangsName(int n) { return Component.translatable("quality.hungrymimics." + n); }
    @Override Component words() {
        if (menu.busy()) { int d = menu.done(); if (d >= BrewerBE.REACH && d < BrewerBE.CHOMP && menu.burn() == Brews.SLOW) return said("slow"); return said(d < BrewerBE.GRUNT ? "brew_start" : d < BrewerBE.REACH ? menu.roar() ? "roaring" : "grunt" : d < BrewerBE.CHOMP ? "drink" : d < BrewerBE.CHEEKS ? "chomp" : d < BrewerBE.SPIT ? "cheeks" : "spit"); }
        List<ItemStack> in = all().subList(0, BrewerBE.PARTS); int q = fangs(); if (in.stream().allMatch(ItemStack::isEmpty)) return said(q >= 0 ? "brewed" + q : "thirsty"); List<ItemStack> p = in.stream().filter(Brews::potion).toList(); return said(Brews.special(p) != null ? "special" : Brews.pair(p) != null ? "almost" : p.size() == 1 && in.stream().anyMatch(Brews::honey) ? "honeyed" : in.stream().anyMatch(Brews::potion) ? "mixing" : "more_brew");
    }
    @Override void upper(GuiGraphics g, int x, int y, int mx, int my, float part) {
        g.pose().pushPose(); g.pose().translate(0, 0, 230); g.fill(x + 178, y + 84, x + 237, y + 94, 0xFF000000 | 0x5f411c); g.fill(x + 179, y + 85, x + 236, y + 93, 0xFF0e090c); g.blit(bits, x + 179, y + 85, 60, 84, Math.round(57 * menu.heat() / 100f), 8, 256, 128); int lo = x + 179 + 57 * BrewerBE.LOW / 100, hi = x + 179 + 57 * BrewerBE.HIGH / 100; g.fill(lo, y + 92, hi, y + 93, 0xFF7ACBE8); g.fill(lo, y + 85, lo + 1, y + 93, 0xFF7ACBE8); g.fill(hi, y + 85, hi + 1, y + 93, 0xFF7ACBE8); g.pose().popPose();
        List<ItemStack> l = ghosts(); for (int i = 0; i < l.size(); i++) if (!l.get(i).isEmpty()) { var s = menu.getSlot(i); g.renderFakeItem(l.get(i), x + s.x, y + s.y); g.pose().pushPose(); g.pose().translate(0, 0, 200); g.fill(x + s.x, y + s.y, x + s.x + 16, y + s.y + 16, 0xA8000000 | deep); g.pose().popPose(); }
    }
    @Override void labels(GuiGraphics g) { g.pose().pushPose(); g.pose().translate(0, 0, 240); g.drawString(font, t("ingredients"), 17, 34, label, true); g.drawString(font, t("boost"), 17, 88, label, true); middle(g, t("bottles"), 207, 34, label); middle(g, t("fire"), 207, 73, label); if (menu.roar()) middle(g, t("roaring"), 207, 97, 0xffce6e); else if (menu.burn() == Brews.SLOW) middle(g, t("slow"), 207, 97, 0x9adcf0); g.pose().popPose(); }

    // the book
    private int at(double mx, double my) { int c = (int) Math.floor((mx - leftPos - 18) / 22), r = (int) Math.floor((my - topPos - 24) / 20); int i = r * ACROSS + c; return c >= 0 && c < ACROSS && r >= 0 && i < icons.size() ? i : -1; }
    private static Brews.Brew brew(int i) { return Brews.ALL.values().stream().skip(i).findFirst().orElse(null); }
    @Override void page(GuiGraphics g, int x, int y, int mx, int my) {
        int on = at(mx, my); for (int i = 0; i < icons.size(); i++) { int fx = x + 21 + i % ACROSS * 22, fy = y + 26 + i / ACROSS * 20; if (wish != null && brew(i) == wish) g.fill(fx - 1, fy - 1, fx + 17, fy + 17, 0xFF000000 | trim); else if (i == on) g.fill(fx - 1, fy - 1, fx + 17, fy + 17, 0x50FFFFFF); g.renderFakeItem(icons.get(i), fx, fy); }
        int l = y + 88; for (int i = 1; i <= 3; i++) l = text(g, t("brew_help" + i), x + 15, l, 228, 0xd8ccc0) + 2;
    }
    private List<Component> recipe(int i) {
        if (i >= Brews.ALL.size()) { Mixtures.Mixture m = Mixtures.ALL.values().stream().skip(i - Brews.ALL.size()).findFirst().orElseThrow(); return List.of(icons.get(i).getHoverName().copy().withStyle(ChatFormatting.GOLD), Component.translatable("mixture.hungrymimics." + m.name()).withStyle(ChatFormatting.BLUE), t("perfect_one", Component.translatable("brew.hungrymimics." + m.one())), t("perfect_one", Component.translatable("brew.hungrymimics." + m.two()))); }
        Brews.Brew b = brew(i); List<Component> l = new ArrayList<>(); l.add(icons.get(i).getHoverName().copy().withStyle(ChatFormatting.GOLD)); b.parts().forEach((k, n) -> l.add(Component.literal(n + " ").append(Kitchen.INGREDIENTS.containsKey(k) ? Component.translatable("ingredient.hungrymimics." + k) : Brews.icon(k).getHoverName()).withStyle(ChatFormatting.WHITE)));
        Brews.inside(icons.get(i)).getAllEffects().forEach(e -> { var c = Component.translatable(e.getDescriptionId()); l.add((b.seconds() == 0 ? c : Component.translatable("potion.withDuration", c, MobEffectUtil.formatDuration(e, 1, 20))).withStyle(ChatFormatting.BLUE)); }); l.add(t(b == wish ? "clear" : "click_brew").withStyle(ChatFormatting.DARK_GRAY)); return l;
    }
    private List<ItemStack> ghosts() {
        List<ItemStack> l = new ArrayList<>(Collections.nCopies(BrewerBE.SLOTS, ItemStack.EMPTY)); if (wish == null || menu.busy()) return l; List<ItemStack> in = all(); List<String> need = new ArrayList<>(); wish.parts().forEach((k, n) -> { for (int i = 0; i < n; i++) need.add(k); });
        for (int i = 0; i < BrewerBE.PARTS; i++) need.remove(Brews.part(in.get(i))); for (int i = 0; i < BrewerBE.PARTS && !need.isEmpty(); i++) if (in.get(i).isEmpty()) l.set(i, Brews.icon(need.removeFirst())); for (int i = BrewerBE.BOTTLE; i < BrewerBE.SLOTS; i++) if (in.get(i).isEmpty()) l.set(i, new ItemStack(Items.GLASS_BOTTLE)); return l;
    }
    @Override public boolean mouseClicked(double mx, double my, int button) { if (book) { int i = at(mx, my); if (i >= Brews.ALL.size()) return true; if (i >= 0) { boolean same = brew(i) == wish; wish = same ? null : brew(i); if (!same) shut(); tick(minecraft); return true; } } return super.mouseClicked(mx, my, button); }
    @Override void tips(GuiGraphics g, int mx, int my) {
        if (book) { int i = at(mx, my); if (i >= 0) g.renderComponentTooltip(font, recipe(i), mx, my); return; }
        if (hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot.index < BrewerBE.SLOTS) { ItemStack s = ghosts().get(hoveredSlot.index); tip(g, !s.isEmpty() ? t("missing", s.getHoverName()) : t(hoveredSlot.index < BrewerBE.PARTS ? "part_hint" : hoveredSlot.index == BrewerBE.BOOST ? "boost_hint" : "bottle_hint"), mx, my); } else if (isHovering(178, 84, 59, 10, mx, my)) tip(g, t("fire_hint"), mx, my);
    }
}
