package com.daworld.ironstar.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import java.util.function.BiConsumer;

/** Development only: what the tours ask of the guide. */
final class DevGuide {
    static String about(String block) { int c = GuideScreen.chapter, p = GuideScreen.page; String is = GuideScreen.open(ResourceLocation.parse(block)) ? GuideScreen.chapters().get(GuideScreen.chapter).id() : "none"; GuideScreen.chapter = c; GuideScreen.page = p; return is; }
    static int book(int c) { return GuideScreen.chapters().get(c).book(); } static void layer(GuideScreen s, int n) { s.layers = n; }
    static int count(int c) { return GuideScreen.pages(GuideScreen.chapters().get(c)).size(); }
    /** pages that don't fit and recipes that are missing */
    static void check(BiConsumer<String, Object[]> log) {
        GuideScreen s = new GuideScreen(); s.init(Minecraft.getInstance(), 640, 360); int bad = 0, n = 0; GuiGraphics g = new GuiGraphics(Minecraft.getInstance(), Minecraft.getInstance().renderBuffers().bufferSource());
        for (int c = 0; c < GuideScreen.chapters().size(); c++) { s.go(c, 0, false); for (String m : s.now().make()) if (GuideScreen.tall(m) == 0) { bad++; log.accept("GUIDE no recipe {} in {}", new Object[]{m, s.now().id()}); }
            for (int p = 0; p < s.pages.size(); p++) { GuideScreen.page = p; s.spots.clear(); n++; int h = s.draw(g, s.pages.get(p), 0, 0), wide = s.spots.stream().mapToInt(q -> q.x() + 16).max().orElse(0); if (h > GuideScreen.ROOM || wide > GuideScreen.CW + 1) { bad++; log.accept("GUIDE too big: {} page {}: {} tall, {} wide", new Object[]{s.now().id(), p + 1, h, wide}); } } }
        log.accept("GUIDE {} books, {} chapters, {} pages, {} problems", new Object[]{GuideScreen.books.size(), GuideScreen.chapters().size(), n, bad}); GuideScreen.chapter = GuideScreen.page = GuideScreen.scroll = 0;
    }
}
