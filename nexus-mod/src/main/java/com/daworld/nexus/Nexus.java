package com.daworld.nexus;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.*;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.*;
import org.slf4j.Logger;

import java.util.*;
import java.util.function.Supplier;

/**
 * The Nexus, an original mod of the Project Gargantua pack. All rights reserved.
 * <p>
 * One tower that every storage is linked to: it holds billions, makes what is ordered at once, and sends drones to carry, to scout and to build.
 * <p>
 * The code, the pictures, the models and the recipes were made for this mod; none of it is taken from another mod.
 */
@Mod(Nexus.MODID)
public final class Nexus {
    @SuppressWarnings("unused") private static final String MARK = "Made for Project Gargantua and exclusive to it. (c) 2026 Project Gargantua. All rights reserved: not to be copied, reuploaded or put in other packs.";
    public static final String MODID = "starnexus";
    public static final Logger LOG = LogUtils.getLogger();
    public static ResourceLocation rl(String path) { return ResourceLocation.fromNamespaceAndPath(MODID, path); }
    public static MutableComponent tr(String k, Object... a) { return Component.translatable("starnexus." + k, a); }

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredBlock<ControllerBlock> CONTROLLER = BLOCKS.register("controller", () -> new ControllerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3, 1200).sound(SoundType.NETHERITE_BLOCK).noOcclusion().lightLevel(s -> 8).pushReaction(PushReaction.BLOCK)));
    public static final DeferredBlock<ShellBlock> SHELL = BLOCKS.register("tower", () -> new ShellBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(-1, 3_600_000).sound(SoundType.NETHERITE_BLOCK).noOcclusion().noLootTable().dynamicShape().lightLevel(s -> s.getValue(ShellBlock.GLOW) ? 10 : 0).pushReaction(PushReaction.BLOCK).isValidSpawn((a, b, c, d) -> false).isSuffocating((a, b, c) -> false).isViewBlocking((a, b, c) -> false).isRedstoneConductor((a, b, c) -> false)));
    public static final DeferredItem<ControllerBlock.AsItem> CONTROLLER_ITEM = ITEMS.register("controller", () -> new ControllerBlock.AsItem(CONTROLLER.get(), new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.RARE)));
    public static final DeferredBlock<Dock> DOCK = BLOCKS.register("dock", () -> new Dock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(.5f, 1200).sound(SoundType.NETHERITE_BLOCK).noOcclusion().lightLevel(s -> s.getValue(Dock.MODE) > 0 ? 5 : 0).pushReaction(PushReaction.BLOCK)));
    public static final DeferredItem<Dock.AsItem> DOCK_ITEM = ITEMS.register("dock", () -> new Dock.AsItem(DOCK.get(), new Item.Properties()));
    public static final DeferredBlock<HallBlock> HALL = BLOCKS.register("hall", () -> new HallBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3, 1200).sound(SoundType.NETHERITE_BLOCK).noOcclusion().lightLevel(s -> 8).pushReaction(PushReaction.BLOCK)));
    public static final DeferredBlock<HallShell> HALL_SHELL = BLOCKS.register("hall_part", () -> new HallShell(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(-1, 3_600_000).sound(SoundType.NETHERITE_BLOCK).noOcclusion().noLootTable().dynamicShape().lightLevel(s -> s.getValue(ShellBlock.GLOW) ? 11 : 0).pushReaction(PushReaction.BLOCK).isValidSpawn((a, b, c, d) -> false).isSuffocating((a, b, c) -> false).isViewBlocking((a, b, c) -> false).isRedstoneConductor((a, b, c) -> false)));
    public static final DeferredItem<HallBlock.AsItem> HALL_ITEM = ITEMS.register("hall", () -> new HallBlock.AsItem(HALL.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final Supplier<BlockEntityType<HallBE>> HALL_BE = ENTITIES.register("hall", () -> BlockEntityType.Builder.of(HallBE::new, HALL.get()).build(null));
    public static final DeferredHolder<MenuType<?>, MenuType<HallMenu>> HALL_MENU = MENUS.register("hall", () -> IMenuTypeExtension.create(HallMenu::new));
    public static final DeferredItem<Item> BLANK_CHIP = ITEMS.register("blank_chip", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> BLANK_RUNE = ITEMS.register("blank_rune", () -> new Item(new Item.Properties()));
    public static final Map<Rune, DeferredItem<Rune.AsItem>> RUNES = new EnumMap<>(Rune.class);
    static { for (Rune r : Rune.values()) RUNES.put(r, ITEMS.register("rune_" + r.id(), () -> new Rune.AsItem(r, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)))); }
    public static final DeferredItem<Chips.PatternItem> PATTERN = ITEMS.register("pattern", () -> new Chips.PatternItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Chips.ChipItem> CHIP = ITEMS.register("chip", () -> new Chips.ChipItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Tools.Scanner> SCANNER = ITEMS.register("scanner", () -> new Tools.Scanner(new Item.Properties().stacksTo(1)));
    public static final Supplier<BlockEntityType<ControllerBE>> CONTROLLER_BE = ENTITIES.register("controller", () -> BlockEntityType.Builder.of(ControllerBE::new, CONTROLLER.get()).build(null));
    public static final DeferredHolder<MenuType<?>, MenuType<NexusMenu>> MENU = MENUS.register("nexus", () -> IMenuTypeExtension.create(NexusMenu::new));
    static { TABS.register("nexus", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.starnexus")).icon(() -> new ItemStack(CONTROLLER_ITEM.get())).displayItems((p, out) -> { out.accept(CONTROLLER_ITEM); out.accept(HALL_ITEM); out.accept(PATTERN); out.accept(BLANK_CHIP); out.accept(BLANK_RUNE); for (Rune r : Rune.values()) if (!r.fuels().isEmpty() && (r != Rune.AURA || net.neoforged.fml.ModList.get().isLoaded("naturesaura") || net.neoforged.fml.ModList.get().isLoaded("rootsclassic"))) out.accept(RUNES.get(r)); out.accept(DOCK_ITEM); out.accept(SCANNER); }).build()); }

    /** whether Mekanism is there */ public static final boolean GASES = ModList.get().isLoaded("mekanism");

    public Nexus(IEventBus bus) {
        Chips.items(); Gas.register(bus);
        BLOCKS.register(bus); ITEMS.register(bus); ENTITIES.register(bus); MENUS.register(bus); TABS.register(bus); bus.addListener(Net::register);
        bus.addListener((RegisterCapabilitiesEvent e) -> {
            Block[] all = {SHELL.get(), CONTROLLER.get()};
            e.registerBlock(Capabilities.ItemHandler.BLOCK, (l, p, s, b, d) -> { Hub h = Hubs.at(l, p); return h == null || h.level == 0 ? null : new Pipes(h); }, all);
            e.registerBlock(Capabilities.FluidHandler.BLOCK, (l, p, s, b, d) -> { Hub h = Hubs.at(l, p); return h == null || h.level < 2 ? null : new Pipes(h); }, all);
            e.registerBlock(Capabilities.EnergyStorage.BLOCK, (l, p, s, b, d) -> { Hub h = Hubs.at(l, p); return h == null || h.level == 0 ? null : new Pipes(h); }, all);
            if (GASES) com.daworld.nexus.compat.Chemicals.register(e, all);
            if (ModList.get().isLoaded("ae2")) com.daworld.nexus.compat.AppliedEnergistics.register(e, all);
        });
        var game = NeoForge.EVENT_BUS;
        game.addListener((ServerStartingEvent e) -> Hubs.load(e.getServer())); game.addListener((net.neoforged.neoforge.event.server.ServerStoppingEvent e) -> com.daworld.nexus.scout.Scouts.closing(e.getServer())); game.addListener((net.neoforged.neoforge.event.server.ServerStartedEvent e) -> Crafts.warm(e.getServer())); game.addListener((ServerStoppedEvent e) -> Hubs.stop(e.getServer())); game.addListener((ServerTickEvent.Post e) -> { Hubs.tick(e.getServer()); Net.sites(e.getServer()); });
        game.addListener((LevelEvent.Save e) -> { if (e.getLevel() instanceof net.minecraft.server.level.ServerLevel l && l.dimension() == Level.OVERWORLD) Hubs.save(l.getServer()); });
        game.addListener((BlockEvent.BreakEvent e) -> { if ((e.getState().is(CONTROLLER.get()) || e.getState().is(DOCK.get()) || e.getState().is(HALL.get())) && e.getLevel() instanceof Level l) { Hub h = e.getState().is(DOCK.get()) ? Dock.hub(l, e.getPos()) : e.getState().is(HALL.get()) ? Hall.at(l, e.getPos()) : Hubs.at(l, e.getPos()); if (h != null && !h.may(e.getPlayer())) { e.setCanceled(true); e.getPlayer().displayClientMessage(tr("not_yours", h.ownerName), true); } } });
        if (FMLEnvironment.dist.isClient()) com.daworld.nexus.client.ClientSetup.init(bus);
    }
}
