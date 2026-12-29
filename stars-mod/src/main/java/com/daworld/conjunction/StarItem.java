package com.daworld.conjunction;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public final class StarItem extends Item {
    public StarItem(Properties p) { super(p); }
    @Override public Component getName(ItemStack s) { Star q = Star.of(s); return q == null ? super.getName(s) : q.name(); }
    /** 25, 3.7, 0.25 */
    public static String num(double d) { return d >= 100 || d == Math.rint(d) ? String.format(java.util.Locale.ROOT, "%,d", Math.round(d)) : d >= 1 ? String.format(java.util.Locale.ROOT, "%.1f", d) : String.format(java.util.Locale.ROOT, "%.2f", d); }
    @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> t, TooltipFlag f) {
        Star q = Star.of(s); if (q == null) return; t.add(Component.translatable("conjunction.tip.rank", q.rankName(), q.rank()).withStyle(x -> x.withColor(0xFFCF7A)));
        about(q, t);
    }
    /** what it does, line by line */
    public static void about(Star q, List<Component> t) {
        if (q.binary()) { gives(q, q.a(), t); gives(q, q.b(), t); }
        else if (q.a().type() == Kinds.Type.WONDER) { t.add(Component.translatable("conjunction.does." + q.kind(), q.is("wanderer") ? Math.round(Config.WANDERER.getDefault() * 100 * q.rank()) : q.rank()).withStyle(ChatFormatting.LIGHT_PURPLE)); if (q.is("eclipse")) gives(q, q.a(), t); }
        else { gives(q, q.a(), t); if (q.a().drops().size() > 1) t.add(Component.translatable("conjunction.tip.pick", q.a().drops().size()).withStyle(ChatFormatting.DARK_GRAY)); }
    }
    private static void gives(Star q, Kinds.Kind k, List<Component> t) { var d = k.drop(q.pick()); t.add(Component.translatable("conjunction.tip.gives", num(d.hourly() * q.times()), d.item().getDescription()).withStyle(ChatFormatting.GRAY)); }
}
