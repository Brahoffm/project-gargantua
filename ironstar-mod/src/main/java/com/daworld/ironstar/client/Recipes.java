package com.daworld.ironstar.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;
import java.util.function.Supplier;

/** What ItemScreen shows, without saying where it comes from: JeiRows fills it from JEI, PlainRows from the game itself where there is no JEI. */
public final class Recipes {
    /** how something is made, what it makes as a machine, and what it goes into */
    public enum Ask { MAKE, HERE, USED }
    /** one place for an item or a liquid; several items take turns. "mark" stands in its corner, like a chance */
    public record Cell(List<ItemStack> items, FluidStack fluid, int x, int y, String mark, Supplier<List<Component>> tip) { }
    public sealed interface Line permits Head, Note, Row, Native, Later { }
    /** the machine that the lines below it are for */
    public record Head(Component name, ItemStack icon) implements Line { }
    public record Note(Component text) implements Line { }
    /** a recipe in our own look. "grid" keeps the places the cells have, otherwise they stand in a row */
    public record Row(List<Cell> in, List<Cell> out, boolean grid, List<Component> how) implements Line { }
    /** a recipe of a mod that has its own way to draw it */
    public non-sealed interface Native extends Line { int wide(); int high(); void draw(GuiGraphics g, double mx, double my); ItemStack at(double mx, double my); List<Component> tip(double mx, double my); }
    /** a recipe that is only put together once it is in sight; its height is known before */
    public record Later(int high, Supplier<Line> line) implements Line { }

    public interface Source {
        /** pages: the only kinds of recipe to look at, as ids, or null for all */
        List<Line> find(ItemStack s, Ask ask, List<String> pages);
        /** where it is made, or null */
        Component madeIn(ItemStack s);
        /** opens the big recipe book, when there is one */
        default boolean book(ItemStack s, Ask ask, List<String> pages) { return false; }
    }
    public static Source source = plain();
    public static Source plain() { return new PlainRows(); }
    static long count(List<Line> l) { return l.stream().filter(k -> !(k instanceof Head) && !(k instanceof Note)).count(); }
}
