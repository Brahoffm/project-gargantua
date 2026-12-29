package com.daworld.drifter;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.ArrayList;
import java.util.List;

/** A cartridge for the rack on the side of a pack. One of each kind works at a time. */
public final class PlugItem extends Item {
    public enum Kind {
        TANK("tank", 4, 0x59B8FF), XP("xp", 3, 0x9DFF4A), FEED("feed", 3, 0xFF9F5A), REFILL("refill", 1, 0xFFE06A), TRASH("trash", 1, 0xFF6B7A);
        public final String id; public final int levels, color;
        Kind(String id, int levels, int color) { this.id = id; this.levels = levels; this.color = color; }
    }
    public static final int FILTER = 18;
    private static final int[] XP = {1395, 30_970, 1_000_000};      // 30 levels, 100 levels, and more than anyone needs
    public final Kind kind; public final int level;
    public PlugItem(Properties p, Kind kind, int level) { super(p.stacksTo(16)); this.kind = kind; this.level = level; }

    /** buckets in a tank with this plug-in; 32 without one */
    public static int buckets(int level) { return 32 << level; }
    public static int xp(int level) { return level < 1 ? 0 : XP[level - 1]; }

    public static List<ResourceLocation> filter(ItemStack s) { return s.getOrDefault(Drifter.FILTER.get(), List.of()); }
    /** puts an item on the list of the Trash Filter, or takes it off */
    public static void toggle(ItemStack plug, ItemStack what) {
        List<ResourceLocation> l = new ArrayList<>(filter(plug)); var id = BuiltInRegistries.ITEM.getKey(what.getItem());
        if (!l.remove(id)) { if (l.size() >= FILTER) return; l.add(id); }
        plug.set(Drifter.FILTER.get(), List.copyOf(l));
    }

    @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
        Object n = switch (kind) { case TANK -> buckets(level); case XP -> level == 1 ? "30" : level == 2 ? "100" : "490"; default -> level; };
        out.add(Component.translatable("drifterpacks.plug." + kind.id + (kind == Kind.FEED ? "." + level : ""), n).withStyle(ChatFormatting.GRAY));
        if (kind == Kind.TRASH) {
            out.add(Component.translatable("drifterpacks.plug.trash.how").withStyle(ChatFormatting.DARK_GRAY));
            for (var id : filter(s)) out.add(Component.literal(" - ").append(BuiltInRegistries.ITEM.get(id).getDescription()).withColor(kind.color));
        }
        out.add(Component.translatable("drifterpacks.plug.where").withStyle(ChatFormatting.DARK_GRAY));
    }
}
