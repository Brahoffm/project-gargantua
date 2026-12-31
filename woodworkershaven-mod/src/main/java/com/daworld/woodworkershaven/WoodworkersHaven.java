package com.daworld.woodworkershaven;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * WoodworkersHaven, an original mod of the Project Gargantua pack. All rights reserved.
 * <p>
 * Logs are sawn into single planks, planks are shaped into parts, and parts are put together by hand into 142 pieces of furniture, in any wood there is.
 * <p>
 * The code, the pictures, the models and the recipes were made for this mod; none of it is taken from another mod.
 */
@Mod(WoodworkersHaven.MODID)
public final class WoodworkersHaven {
    @SuppressWarnings("unused") private static final String MARK = "Made for Project Gargantua and exclusive to it. (c) 2026 Project Gargantua. All rights reserved: not to be copied, reuploaded or put in other packs.";
    public static final String MODID = "woodworkershaven";
    public static final Logger LOG = LogUtils.getLogger();
    public static ResourceLocation rl(String path) { return ResourceLocation.fromNamespaceAndPath(MODID, path); }

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister<BlockEntityType<?>> BES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final DeferredRegister.DataComponents DATA = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MODID);
    public static final TagKey<Item> PANES = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "glass_panes"));

    /** what a part or a piece is made of, one entry for each slot */
    public static final Supplier<DataComponentType<List<String>>> FINISH = DATA.registerComponentType("finish", b -> b.persistent(Codec.STRING.listOf(0, 16)).networkSynchronized(ByteBufCodecs.stringUtf8(256).apply(ByteBufCodecs.list(16))));
    /** the drawing a pattern book is open at */
    public static final Supplier<DataComponentType<String>> PATTERN = DATA.registerComponentType("pattern", b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.stringUtf8(64)));

    private static final Map<String, DeferredBlock<? extends PieceBlock>> PIECES = new LinkedHashMap<>(); private static final Map<String, DeferredItem<PartItem>> PARTS = new LinkedHashMap<>();
    static {
        for (Piece p : Piece.WORK) add(p, () -> new WorkBlock(p, props(MapColor.WOOD, SoundType.WOOD)));
        for (Piece p : Piece.ALL) add(p, () -> new PieceBlock(p, props(MapColor.COLOR_PINK, SoundType.WOOD)));
    }
    private static void add(Piece p, Supplier<PieceBlock> b) { var h = BLOCKS.register(p.id, b); PIECES.put(p.id, h); ITEMS.register(p.id, () -> new PieceItem(h.get(), new Item.Properties().stacksTo(p.count() > 1 ? 16 : 64))); }
    private static BlockBehaviour.Properties props(MapColor c, SoundType s) { return BlockBehaviour.Properties.of().mapColor(c).strength(1, 3).sound(s).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK).isSuffocating((a, l, at) -> false).isViewBlocking((a, l, at) -> false).isValidSpawn((a, l, at, t) -> false).isRedstoneConductor((a, l, at) -> false); }
    static {
        for (String[] p : new String[][]{{"plank", "minecraft:oak_planks"}, {"board", "minecraft:oak_planks"}, {"leg", "minecraft:oak_planks"}, {"front", "minecraft:oak_planks"}, {"cloth", "cloth:white"}, {"paint", "paint:white"}, {"fitting", "metal:gold"}, {"top", "top:marble"}, {"enamel", "enamel:white"}, {"works", ""}, {"bulb", ""}, {"trim", ""}})
            PARTS.put(p[0], ITEMS.register(p[0], () -> new PartItem(new Item.Properties(), p[0], p[1])));
    }
    public static final DeferredItem<Item> SAW = tool("hand_saw"), PLANE = tool("hand_plane"), CHISEL = tool("chisel"), MALLET = tool("mallet");
    public static final DeferredItem<PatternBookItem> BOOK = ITEMS.register("pattern_book", () -> new PatternBookItem(new Item.Properties().stacksTo(1)));
    private static DeferredItem<Item> tool(String n) { return ITEMS.register(n, () -> new ToolItem(new Item.Properties().durability(500), n)); }

    public static PieceBlock block(String id) { var b = PIECES.get(id); return b == null || b.get() instanceof WorkBlock ? null : b.get(); }
    public static List<PieceBlock> blocks() { List<PieceBlock> l = new ArrayList<>(); PIECES.values().forEach(b -> l.add(b.get())); return l; }
    public static WorkBlock work(String id) { return (WorkBlock) PIECES.get(id).get(); }
    public static PartItem part(String kind) { return PARTS.get(kind).get(); }

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PieceBE>> PIECE_BE = BES.register("piece", () -> BlockEntityType.Builder.of(PieceBE::new, blocks().toArray(PieceBlock[]::new)).build(null));
    public static final DeferredHolder<EntityType<?>, EntityType<SeatEntity>> SEAT = ENTITIES.register("seat", () -> EntityType.Builder.<SeatEntity>of(SeatEntity::new, MobCategory.MISC).sized(.01f, .01f).noSummon().clientTrackingRange(8).updateInterval(20).build("seat"));
    public static final DeferredHolder<MenuType<?>, MenuType<StoreMenu>> STORE = MENUS.register("store", () -> IMenuTypeExtension.create(StoreMenu::read));

    /** every wood there is, as the ids of the blocks of planks; ours come first */
    public static List<String> woods() { return BuiltInRegistries.ITEM.getTag(ItemTags.PLANKS).stream().flatMap(t -> t.stream()).filter(h -> h.value() instanceof net.minecraft.world.item.BlockItem).map(h -> BuiltInRegistries.ITEM.getKey(h.value()).toString()).toList(); }
    static {
        TABS.register("furniture", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.woodworkershaven")).icon(() -> new ItemStack(block("vanity_table_with_mirror"))).displayItems((p, out) -> { for (PieceBlock b : blocks()) if (!(b instanceof WorkBlock)) out.accept(b); }).build());
        TABS.register("workshop", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.woodworkershaven.parts")).icon(() -> SAW.get().getDefaultInstance()).displayItems((p, out) -> {
            out.accept(BOOK.get()); for (var t : List.of(SAW, PLANE, CHISEL, MALLET)) out.accept(t.get()); for (Piece w : Piece.WORK) out.accept(work(w.id));
            for (String k : List.of("works", "bulb", "trim")) out.accept(part(k)); for (String k : List.of("cloth", "paint", "enamel")) for (String c : Piece.COLORS.keySet()) out.accept(part(k).of(k + ":" + c, 1));
            for (String m : Finish.METALS) out.accept(part("fitting").of("metal:" + m, 1)); for (String m : Finish.TOPS) out.accept(part("top").of("top:" + m, 1));
            for (String k : List.of("plank", "board", "leg", "front")) for (String w : k.equals("plank") ? woods() : List.of("minecraft:oak_planks")) out.accept(part(k).of(w, 1));
        }).build());
    }

    public WoodworkersHaven(IEventBus bus) {
        BLOCKS.register(bus); BES.register(bus); ITEMS.register(bus); ENTITIES.register(bus); MENUS.register(bus); TABS.register(bus); DATA.register(bus); bus.addListener(Net::register);
        bus.addListener((RegisterCapabilitiesEvent e) -> e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, PIECE_BE.get(), (b, side) -> b.handler()));
        if (FMLEnvironment.dist.isClient()) com.daworld.woodworkershaven.client.ClientSetup.init(bus);
    }
}
