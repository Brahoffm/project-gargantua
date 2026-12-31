package com.daworld.woodworkershaven;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** How a part looks: the id of a block of planks, or paint, cloth, metal, top or enamel with a colour, such as cloth:pink. */
public final class Finish {
    private static final List<String> OURS = List.of("paint", "cloth", "metal", "top", "enamel");
    public static final List<String> METALS = List.of("gold", "silver", "black", "rose", "white"), TOPS = List.of("marble", "blackmarble", "pinkmarble", "stone");
    private Finish() { }

    public static boolean wood(String f) { return !OURS.contains(kind(f)); }
    public static String kind(String f) { int i = f.indexOf(':'); return i < 0 ? "" : f.substring(0, i); }
    public static String color(String f) { return f.substring(f.indexOf(':') + 1); }
    public static Block planks(String f) { ResourceLocation id = ResourceLocation.tryParse(f); return id == null ? net.minecraft.world.level.block.Blocks.OAK_PLANKS : BuiltInRegistries.BLOCK.getOptional(id).filter(b -> b != net.minecraft.world.level.block.Blocks.AIR).orElse(net.minecraft.world.level.block.Blocks.OAK_PLANKS); }
    /** the first finish of a part */
    public static String of(ItemStack s) { List<String> l = s.get(WoodworkersHaven.FINISH.get()); return l != null && !l.isEmpty() ? l.getFirst() : s.getItem() instanceof PartItem p ? p.plain : ""; }

    /** "Oak", "Pink", "White Marble" */
    public static Component name(String f) {
        if (!wood(f)) return Component.translatable("finish.woodworkershaven." + color(f));
        String n = planks(f).getName().getString(); for (String cut : new String[]{" Planks", " planks", " Plank"}) if (n.endsWith(cut)) return Component.literal(n.substring(0, n.length() - cut.length())); return Component.literal(n);
    }
    /** what this item turns a slot of that kind into on a finished piece, or null */
    public static String swap(ItemStack s, String kind) {
        if (!(s.getItem() instanceof PartItem p)) return null; String f = of(s);
        return switch (p.kind) {
            case "paint" -> kind.equals("wood") ? f : kind.equals("enamel") ? "enamel:" + color(f) : null;
            case "board" -> kind.equals("wood") || kind.equals("top") ? f : null;
            case "cloth" -> kind.equals("cloth") ? f : null; case "fitting" -> kind.equals("metal") ? f : null;
            case "top" -> kind.equals("top") ? f : null; case "enamel" -> kind.equals("enamel") ? f : null; default -> null; };
    }
}
