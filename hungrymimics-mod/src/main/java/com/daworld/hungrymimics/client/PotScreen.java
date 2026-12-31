package com.daworld.hungrymimics.client;

import com.daworld.hungrymimics.*;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The inside of the mouth: ingredients on the left, the pot itself in the middle, the meal on the right. */
public final class PotScreen extends AbstractContainerScreen<PotMenu> {
    /** labels, name, strip and trim of each pot */
    private static final Map<String, int[]> COLORS = Map.of("copper", new int[]{0xebd293, 0xf3d88d, 0x220c10, 0xffbe46}, "ember", new int[]{0xebbe7d, 0xf3c072, 0x15060c, 0xff701c}, "frost", new int[]{0xbce2de, 0xbaece8, 0x07122d, 0xc8f0ff}, "moon", new int[]{0xebd99c, 0xf3e198, 0x0d0725, 0xa0aafa}, "honey", new int[]{0xebd893, 0xf3df8d, 0x221006, 0xffde6e}, "cloud", new int[]{0xebc7d0, 0xf3cbd8, 0x192143, 0x5a96f0});
    private static final float[] FROM_SLOTS = {-1.95f, .55f, 1.2f}; private static final int ACROSS = 13;
    /** the dish picked in the book; it stays picked when the menu is closed */
    private static Kitchen.Food wish;
    private final String kind; private final int[] color; private final ResourceLocation back, bits; private boolean book; private String line; private long lineUntil; private String ate = "";

    public PotScreen(PotMenu m, Inventory inv, Component title) { super(m, inv, title); imageWidth = 256; imageHeight = 236; kind = m.pot == null ? "copper" : m.pot.kind(); color = COLORS.get(kind); back = HungryMimics.rl("textures/gui/" + kind + ".png"); bits = HungryMimics.rl("textures/gui/" + kind + "_bits.png"); }
    @Override protected void init() { super.init(); addRenderableWidget(new Plate(6, 156, PotMenu.COOK)); addRenderableWidget(new Plate(6, 188, PotMenu.SPIT)); addRenderableWidget(new Plate(216, 156, 3)); addRenderableWidget(new Plate(216, 188, PotMenu.PET)); }
    private static net.minecraft.network.chat.MutableComponent t(String k, Object... a) { return Component.translatable("gui.hungrymimics." + k, a); }
    private void say(String k) { line = k; lineUntil = System.currentTimeMillis() + 3500; }

    /** a forged button */
    private final class Plate extends AbstractButton {
        final int what; Plate(int x, int y, int what) { super(leftPos + x, topPos + y, 34, 28, Component.empty()); this.what = what; }
        private String word() { return what == PotMenu.COOK ? menu.busy() ? "stop" : "cook" : what == PotMenu.SPIT ? "spit" : what == PotMenu.PET ? "pet" : book ? "back" : "book"; }
        @Override public Component getMessage() { return t(word()); }
        @Override protected void renderWidget(GuiGraphics g, int mx, int my, float part) { int i = what == PotMenu.COOK ? menu.busy() ? 1 : 0 : what == PotMenu.SPIT ? 2 : what == 3 ? 3 : 4; g.blit(bits, getX(), getY(), i * 36, isHoveredOrFocused() ? 54 : 24, 34, 28, 256, 128); middle(g, getMessage(), getX() + 17, getY() + 16, what == PotMenu.COOK ? 0xffce82 : 0xcec2b8); }
        @Override public void onPress() {
            setFocused(false); PotScreen.this.setFocused(null); if (what == 3) { book = !book; menu.covered = book; return; } if (menu.pot == null) return; book = false; menu.covered = false;
            if (what == PotMenu.COOK) { if (menu.busy()) say("stopped"); else { String p = PotBE.problem(menu.pot, parts(), menu.hot()); if (p != null) { say(p); return; } line = null; } }
            if (what == PotMenu.SPIT) { say(menu.busy() ? "busy" : parts().subList(0, PotBE.MOST).stream().allMatch(ItemStack::isEmpty) ? "nothing" : "spit"); ate = ""; } if (what == PotMenu.PET) say("pet"); PacketDistributor.sendToServer(new PotMenu.Press(menu.containerId, what));
        }
        @Override protected void updateWidgetNarration(NarrationElementOutput o) { defaultButtonNarrationText(o); }
    }
    private List<ItemStack> parts() { List<ItemStack> l = new ArrayList<>(); for (int i = 0; i < PotBE.SLOTS; i++) l.add(menu.getSlot(i).getItem()); return l; }
    private void middle(GuiGraphics g, Component c, int x, int y, int col) { FormattedCharSequence s = c.getVisualOrderText(); g.drawString(font, s, x - font.width(s) / 2, y, col, true); }

    @Override protected void renderBg(GuiGraphics g, float part, int mx, int my) {
        int x = leftPos, y = topPos; g.blit(back, x, y, 0, 0, 256, 236); if (menu.pot == null) return;
        if (book) page(g, x, y, mx, my);
        else { if (menu.hot()) { var fire = minecraft.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ResourceLocation.withDefaultNamespace("block/campfire_fire")); for (int i = 0; i < 5; i++) g.blit(x + 86 + i * 16, y + 107, 0, 16, 16, fire); } g.enableScissor(x + 10, y + 21, x + 246, y + 122); living(g, x + 126, y + 122, part); g.disableScissor(); g.pose().pushPose(); g.pose().translate(0, 0, 250); g.blit(bits, x, y + 20, 0, 0, 256, 22, 256, 128); g.pose().popPose(); hints(g, x, y); }
        // the strip with its words and the five fangs
        ItemStack meal = menu.getSlot(PotBE.MEAL).getItem(); int q = MealItem.quality(meal); middle(g, words(q), x + 128, y + 128, 0xe2d6c8); Component name = q < 0 ? Component.empty() : Component.translatable("quality.hungrymimics." + q); int fx = x + 128 - (60 + (q < 0 ? 0 : font.width(name) + 5)) / 2;
        for (int i = 0; i < 5; i++) g.blit(bits, fx + i * 12, y + 139, (q < 0 || i > q ? 0 : q == 4 ? 2 : q == 0 ? 3 : 1) * 12, 84, 12, 10, 256, 128); if (q >= 0) g.drawString(font, name, fx + 64, y + 140, q == 4 ? 0xffd86e : q == 0 ? 0xc48a64 : 0xeedec4, true);
        if (!book) { if (menu.busy()) { g.blit(bits, x + 176, y + 109, 60, 84, 51, 6, 256, 128); g.blit(bits, x + 177, y + 110, 61, 92, Math.min(49, Math.round(49 * (menu.done() + part) / menu.total())), 4, 256, 128); } if (!meal.isEmpty()) g.blit(bits, x + 187, y + 75, 120, 84, 30, 30, 256, 128); }
    }
    private void living(GuiGraphics g, int x, int y, float part) {
        PotBE b = menu.pot; Pose p = Pose.of(b, minecraft.level.getGameTime() % 100000 + part, part, FROM_SLOTS); g.flush(); var pose = g.pose(); pose.pushPose(); pose.translate(x, y, 120); pose.scale(61, -61, 61); pose.mulPose(Axis.XP.rotation(.13f)); var up = new org.joml.Vector3f(0, -1, 0); com.mojang.blaze3d.systems.RenderSystem.setShaderLights(up, up);
        var out = g.bufferSource(); PotRenderer.draw(kind, p, false, pose, out, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1); PotRenderer.shapes(p, pose, out, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1); out.endBatch(); Lighting.setupForFlatItems(); PotRenderer.bites(p, b.bite, b.getLevel(), pose, out, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY); out.endBatch(); pose.popPose(); Lighting.setupFor3DItems();
    }
    private Component words(int q) {
        if (menu.busy()) return t("cooking", (menu.total() - menu.done() + 19) / 20); PotBE b = menu.pot; List<ItemStack> in = parts(); long n = in.subList(0, PotBE.MOST).stream().filter(s -> !s.isEmpty()).count();
        if (line != null && System.currentTimeMillis() < lineUntil) return line.startsWith("need:") ? Component.translatable("say.hungrymimics.need", Component.translatable("dish.hungrymimics." + line.substring(5)).withStyle(s -> s).getString().toLowerCase(java.util.Locale.ROOT)) : Component.translatable("say.hungrymimics." + line);
        if (b.act == PotBE.Act.LOVE && b.actInfo < 0) return Component.translatable("say.hungrymimics.favorite"); if (b.act == PotBE.Act.EAT) ate = b.lastBite; if (n == 0) { ate = ""; return Component.translatable("say.hungrymimics." + (q >= 0 ? "done" + q : "hungry")); }
        if (n == PotBE.MOST && b.act == PotBE.Act.NONE) return Component.translatable("say.hungrymimics.full"); if (!ate.isEmpty()) return Component.translatable("say.hungrymimics.eat." + ate); return Component.translatable("say.hungrymimics.more");
    }

    // the book
    private int at(double mx, double my) { int c = (int) Math.floor((mx - leftPos - 11) / 18), r = (int) Math.floor((my - topPos - 23) / 16.4); int i = r * ACROSS + c; return c >= 0 && c < ACROSS && r >= 0 && i < Kitchen.FOODS.size() ? i : -1; }
    private void page(GuiGraphics g, int x, int y, int mx, int my) {
        g.fill(x + 9, y + 20, x + 247, y + 123, 0xFF000000 | color[2]); int i = 0, on = at(mx, my);
        for (Kitchen.Food f : Kitchen.FOODS.values()) { int fx = x + 12 + i % ACROSS * 18, fy = y + 23 + Math.round(i / ACROSS * 16.4f); if (f == wish) g.fill(fx - 1, fy, fx + 17, fy + 16, 0xFF000000 | color[3]); else if (i == on) g.fill(fx - 1, fy, fx + 17, fy + 16, 0x50FFFFFF); g.renderFakeItem(new ItemStack(HungryMimics.item(f.name())), fx, fy); i++; }
    }
    private static Kitchen.Food food(int i) { return Kitchen.FOODS.values().stream().skip(i).findFirst().orElseThrow(); }
    private List<Component> recipe(Kitchen.Food f) {
        List<Component> l = new ArrayList<>(); l.add(new ItemStack(HungryMimics.item(f.name())).getHoverName().copy().withStyle(ChatFormatting.GOLD)); f.parts().forEach((k, n) -> l.add(Component.literal(n + " ").append(Component.translatable("ingredient.hungrymimics." + k)).withStyle(ChatFormatting.WHITE)));
        l.add(t("recipe_base", Component.translatable("base.hungrymimics." + f.base())).withStyle(ChatFormatting.GRAY)); l.add(t("recipe_dish", Component.translatable("dish.hungrymimics." + f.dish())).withStyle(ChatFormatting.GRAY)); if (f.cold()) l.add(t("recipe_cold").withStyle(ChatFormatting.AQUA)); l.add(t(f == wish ? "clear" : "click").withStyle(ChatFormatting.DARK_GRAY)); return l;
    }
    /** what the picked dish still needs, faintly in the free slots */
    private List<ItemStack> ghosts() {
        List<ItemStack> l = new ArrayList<>(java.util.Collections.nCopies(PotBE.DISH + 1, ItemStack.EMPTY)); if (wish == null || menu.busy()) return l; List<ItemStack> in = parts(); List<String> need = new ArrayList<>(); wish.parts().forEach((k, n) -> { for (int i = 0; i < n; i++) need.add(k); });
        for (int i = 0; i < PotBE.MOST; i++) Kitchen.ingredient(in.get(i)).ifPresent(g -> need.remove(g.name())); for (int i = 0; i < PotBE.MOST && !need.isEmpty(); i++) if (in.get(i).isEmpty()) l.set(i, Kitchen.icon(Kitchen.INGREDIENTS.get(need.removeFirst())));
        if (in.get(PotBE.BASE).isEmpty()) l.set(PotBE.BASE, Kitchen.icon(wish.base())); if (in.get(PotBE.DISH).isEmpty()) l.set(PotBE.DISH, new ItemStack(Kitchen.dish(wish.dish()))); return l;
    }
    private void hints(GuiGraphics g, int x, int y) { List<ItemStack> l = ghosts(); for (int i = 0; i < l.size(); i++) if (!l.get(i).isEmpty()) { var s = menu.getSlot(i); g.renderFakeItem(l.get(i), x + s.x, y + s.y); g.pose().pushPose(); g.pose().translate(0, 0, 200); g.fill(x + s.x, y + s.y, x + s.x + 16, y + s.y + 16, 0xA8000000 | color[2]); g.pose().popPose(); } }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (book) { int i = at(mx, my); if (i >= 0) { wish = food(i) == wish ? null : food(i); book = wish == null; menu.covered = book; minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN, 1)); return true; } }
        return super.mouseClicked(mx, my, button);
    }
    @Override public boolean keyPressed(int key, int scan, int mods) { if (book && key == GLFW.GLFW_KEY_ESCAPE) { book = menu.covered = false; return true; } return super.keyPressed(key, scan, mods); }
    @Override public void render(GuiGraphics g, int mx, int my, float part) {
        super.render(g, mx, my, part); renderTooltip(g, mx, my); if (!menu.getCarried().isEmpty()) return;
        if (book) { int i = at(mx, my); if (i >= 0) g.renderComponentTooltip(font, recipe(food(i)), mx, my); }
        else if (hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot.index <= PotBE.DISH) { ItemStack s = ghosts().get(hoveredSlot.index); List<Component> l = new ArrayList<>(); if (!s.isEmpty()) l.add(t("missing", s.getHoverName())); else if (hoveredSlot.index >= PotBE.BASE) l.add(t(hoveredSlot.index == PotBE.BASE ? "base_hint" : "dish_hint")); if (!l.isEmpty()) g.renderTooltip(font, l.stream().flatMap(c -> font.split(c, 170).stream()).toList(), mx, my); }
    }
    @Override protected void renderLabels(GuiGraphics g, int mx, int my) { middle(g, title, 128, 5, color[1]); if (book) return; g.drawString(font, t("ingredients"), 17, 34, color[0], true); middle(g, t("base"), 186, 34, color[0]); middle(g, t("dish"), 218, 34, color[0]); middle(g, t("meal"), 202, 67, color[0]); }
}
