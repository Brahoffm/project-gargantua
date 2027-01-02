package com.daworld.ironstar.client;

import com.daworld.ironstar.machine.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.*;
import java.util.stream.Stream;

/** The small list in the window of every machine of ours that makes something: it opens all that the machine can make. The other mods are built without this one, so their machines are asked for by name. */
final class RecipeButton extends AbstractWidget {
    private record Machine(ItemStack stack, List<String> pages, long makes) { }
    private static final Map<String, Long> COUNT = new HashMap<>();
    static void init() {
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Init.Post e) -> { if (!(e.getScreen() instanceof AbstractContainerScreen<?> s) || !s.getClass().getName().startsWith("com.daworld.")) return; Machine m = of(s.getMenu()); if (m == null || m.makes == 0) return; e.addListener(new RecipeButton(s, m)); });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RecipesUpdatedEvent e) -> COUNT.clear());
    }
    private static List<String> pages(Making.Kind... k) { return Stream.of(k).map(q -> "ironstar:" + q.id).toList(); }
    private static Machine of(AbstractContainerMenu m) {
        List<String> only = null; ItemStack s;
        if (m instanceof BenchMenu) s = new ItemStack(com.daworld.ironstar.Reg.BENCH.get());
        else {
            BlockEntity be = m instanceof HeatMenu h ? h.machine : m instanceof WorksMenu w ? w.be : other(m); if (be == null) return null; s = new ItemStack(be.getBlockState().getBlock());
            if (be instanceof HeatBE h) only = pages(h.kinds); else if (be instanceof PlantBE p) { only = pages(p.works.kinds); if (s.isEmpty()) s = new ItemStack(com.daworld.ironstar.Reg3.CONTROLLER.get()); }
        }
        if (s.isEmpty() || only != null && only.isEmpty()) return null; String key = only == null ? s.getDescriptionId() : only.toString(); long n = COUNT.getOrDefault(key, 0L); if (n == 0 && (n = Recipes.count(Recipes.source.find(s, Recipes.Ask.HERE, only))) > 0) COUNT.put(key, n); return new Machine(s, only, n);
    }
    /** the menus of our other mods keep their block in "machine" or "be", or give it with forge() */
    private static BlockEntity other(AbstractContainerMenu m) {
        for (String f : new String[]{"machine", "be"}) try { if (m.getClass().getField(f).get(m) instanceof BlockEntity b) return b; } catch (ReflectiveOperationException e) { /* the next one */ }
        try { return m.getClass().getMethod("forge").invoke(m) instanceof BlockEntity b ? b : null; } catch (ReflectiveOperationException e) { return null; }
    }

    private final AbstractContainerScreen<?> on; private final Machine machine; private final int dx, dy; private final boolean steel;
    private RecipeButton(AbstractContainerScreen<?> s, Machine m) {
        super(0, 0, 18, 14, Ui.tr("recipes")); on = s; machine = m; steel = s.getMenu() instanceof HeatMenu || s.getMenu() instanceof WorksMenu || s.getMenu() instanceof BenchMenu; var font = Minecraft.getInstance().font;
        if (s.getMenu() instanceof HeatMenu h) { dx = h.machine.outs > 2 ? 107 : 128; dy = 67; } else if (steel) { dx = 13 + font.width(s.getTitle()); dy = 2; height = 12; } else { dx = s.getXSize() - 25; dy = 3; }
        setTooltip(Tooltip.create(Ui.tr("recipes").withColor(Ui.AMBER).append("\n").append((m.makes == 1 ? Ui.tr("recipes.one") : Ui.tr("recipes.all", m.makes)).withColor(Ui.TEXT)))); place();
    }
    /** some windows move while they are open */
    private void place() { setX(on.getGuiLeft() + dx); setY(on.getGuiTop() + dy); }
    @Override public boolean isMouseOver(double mx, double my) { place(); return super.isMouseOver(mx, my); }
    @Override protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
        place(); int x = getX(), y = getY(); boolean hot = Ui.in(mx, my, x, y, width, height); int c = hot ? 0xFFFFD27A : Ui.AMBER; if (hot) g.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0x60F2A33A); Ui.box(g, x, y, width, height, hot ? 0xFF4A3A20 : steel ? 0xFF33291A : 0xD01A1426, c);
        for (int k = 0; k < 3; k++) { int ly = y + (height - 8) / 2 + k * 3; g.fill(x + 4, ly, x + 6, ly + 2, c); g.fill(x + 7, ly, x + 14, ly + 2, c); }
    }
    @Override public void onClick(double mx, double my) { ItemScreen.machine(machine.stack, machine.pages != null ? on.getTitle() : null, machine.pages); }
    @Override public void playDownSound(net.minecraft.client.sounds.SoundManager m) { }
    @Override protected void updateWidgetNarration(NarrationElementOutput o) { defaultButtonNarrationText(o); }
}
