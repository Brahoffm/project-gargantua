package com.daworld.starhewn;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.*;

import java.util.*;
import java.util.function.Supplier;

/** Our stones, metals and gems as blocks to build with. gen.py reads the three lists below, draws the blocks and writes their files. */
@Mod(Hewn.MODID)
public final class Hewn {
    @SuppressWarnings("unused") private static final String MARK = "Made for Project Gargantua and exclusive to it. (c) 2026 Project Gargantua. All rights reserved: not to be copied, reuploaded or put in other packs.";
    public static final String MODID = "starhewn";
    public static final String[] STONES = {"meteorite", "beltrock", "hushstone", "faultrock", "corestone", "twinstone", "tarstone", "tarcrete", "husk_concrete", "husk", "bog", "cinder"};
    public static final String[] METALS = {"steel", "aluminum", "tin", "zinc", "lead", "silver", "nickel", "osmium", "platinum", "iridium", "uranium", "brass", "bronze", "electrum", "constantan", "invar", "lumium", "signalum", "enderium", "silicon", "charcoal"};
    public static final String[] GEMS = {"ruby", "sapphire", "peridot", "fluorite", "cinnabar", "sulfur", "salt"};

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    /** by name, in the order they are shown */
    public static final Map<String, DeferredBlock<? extends Block>> B = new LinkedHashMap<>();

    private static void block(String id, Supplier<? extends Block> b) { var r = BLOCKS.register(id, b); B.put(id, r); ITEMS.registerSimpleBlockItem(r); }
    private static void shapes(String id, Supplier<Properties> p) { block(id + "_stairs", () -> new StairBlock(Blocks.STONE.defaultBlockState(), p.get())); block(id + "_slab", () -> new SlabBlock(p.get())); block(id + "_wall", () -> new WallBlock(p.get().forceSolidOn())); }

    /** each as hard, and with the same sound, as the block it is cut from */
    private static Properties stone(String s) {
        var p = Properties.of().requiresCorrectToolForDrops().mapColor(MapColor.TERRACOTTA_BLACK).strength(1.8f, 7f).sound(SoundType.DEEPSLATE);
        return switch (s) {
            case "meteorite" -> p.mapColor(MapColor.COLOR_BLACK).strength(3, 9).sound(SoundType.NETHERITE_BLOCK);
            case "hushstone" -> p.sound(SoundType.WOOL).mapColor(MapColor.COLOR_CYAN);
            case "tarcrete" -> p.speedFactor(1.2f);
            case "husk_concrete" -> p.strength(6f, 1200f).sound(SoundType.STONE).mapColor(MapColor.COLOR_LIGHT_GRAY);
            case "twinstone" -> p.strength(3f, 1200f);
            default -> p;
        };
    }
    static {
        for (String s : STONES) {
            Supplier<Properties> p = () -> stone(s); boolean brick = s.equals("husk") || s.equals("bog") || s.equals("cinder"); String root = brick ? s + "_brick" : s;
            if (s.equals("meteorite")) { shapes(s, p); block("polished_" + s, () -> new Block(p.get())); }
            shapes("polished_" + root, p);
            if (!brick) { block(s + "_bricks", () -> new Block(p.get())); shapes(s + "_brick", p); }
            block("smooth_" + s + "_bricks", () -> new Block(p.get())); shapes("smooth_" + s + "_brick", p);
            block(s + "_tiles", () -> new Block(p.get())); block(s + "_pillar", () -> new RotatedPillarBlock(p.get())); block("chiseled_" + (brick ? root + "s" : s), () -> new Block(p.get()));
            block("starlit_" + s + "_bricks", () -> new Block(p.get().lightLevel(q -> 7)));
        }
        for (String m : METALS) solid(m, () -> Properties.of().mapColor(MapColor.METAL).strength(5, 6).requiresCorrectToolForDrops().sound(m.equals("charcoal") ? SoundType.STONE : SoundType.METAL));
        for (String g : GEMS) solid(g, () -> Properties.of().mapColor(MapColor.QUARTZ).strength(2, 3).requiresCorrectToolForDrops().sound(SoundType.CALCITE));
        TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.starhewn")).icon(() -> new net.minecraft.world.item.ItemStack(B.get("chiseled_meteorite"))).displayItems((q, out) -> B.forEach((n, b) -> { if (com.daworld.starlinks.StarLinks.on() || !n.contains("silicon") && !n.contains("charcoal")) out.accept(b); })).build());
    }
    private static void solid(String m, Supplier<Properties> p) {
        block(m + "_bricks", () -> new Block(p.get())); block("smooth_" + m + "_bricks", () -> new Block(p.get())); block(m + "_tiles", () -> new Block(p.get()));
        block(m + "_pillar", () -> new RotatedPillarBlock(p.get())); block("chiseled_" + m, () -> new Block(p.get()));
    }

    public Hewn(IEventBus bus) { BLOCKS.register(bus); ITEMS.register(bus); TABS.register(bus); }
}
