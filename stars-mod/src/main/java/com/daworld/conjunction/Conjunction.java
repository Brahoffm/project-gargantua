package com.daworld.conjunction;

import com.mojang.logging.LogUtils;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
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
import java.util.List;
import java.util.function.Supplier;

/**
 * Conjunction, an original mod of the Project Gargantua pack. All rights reserved.
 * <p>
 * Things are thrown at a catalyst and become tiny stars, which circle a heart in five by five by five blocks, grow, flare and shed what they are made of.
 * <p>
 * The code, the pictures, the models and the recipes were made for this mod; none of it is taken from another mod.
 */
@Mod(Conjunction.MODID)
public final class Conjunction {
    @SuppressWarnings("unused") private static final String MARK = "Made for Project Gargantua and exclusive to it. (c) 2026 Project Gargantua. All rights reserved: not to be copied, reuploaded or put in other packs.";
    public static final String MODID = "conjunction";
    public static final Logger LOG = LogUtils.getLogger();
    public static ResourceLocation rl(String path) { return ResourceLocation.fromNamespaceAndPath(MODID, path); }

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final DeferredRegister.DataComponents DATA = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MODID);

    public static final Supplier<DataComponentType<Star>> STAR = DATA.registerComponentType("star", b -> b.persistent(Star.CODEC).networkSynchronized(Star.STREAM));

    private static BlockBehaviour.Properties stone() { return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(2.5f, 9).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE_TILES); }
    public static final DeferredBlock<TileBlock> TILE = BLOCKS.register("star_tile", () -> new TileBlock(stone()));
    public static final DeferredBlock<HeartBlock> HEART = BLOCKS.register("galaxy_heart", () -> new HeartBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(2.5f, 1200).sound(SoundType.DEEPSLATE_TILES).noOcclusion().lightLevel(s -> 13)));
    public static final DeferredBlock<ColliderBlock> COLLIDER = BLOCKS.register("collider", () -> new ColliderBlock(stone().noOcclusion().lightLevel(s -> 7)));
    public static final DeferredItem<BlockItem> TILE_ITEM = ITEMS.registerSimpleBlockItem(TILE), COLLIDER_ITEM = ITEMS.registerSimpleBlockItem(COLLIDER);
    public static final DeferredItem<BlockItem> HEART_ITEM = ITEMS.register("galaxy_heart", () -> new HeartBlock.AsItem(HEART.get(), new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.RARE)));
    public static final DeferredItem<StarItem> STAR_ITEM = ITEMS.registerItem("star", StarItem::new, new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final List<DeferredItem<Catalyst>> CATALYSTS = new ArrayList<>();
    static { for (int t = 1; t <= 6; t++) { int n = t; CATALYSTS.add(ITEMS.registerItem("catalyst_" + t, p -> new Catalyst(p, n), new Item.Properties().durability(Catalyst.USES).rarity(t < 3 ? Rarity.COMMON : t < 5 ? Rarity.UNCOMMON : Rarity.RARE))); } }
    /** the second and the third orbit */
    public static final DeferredItem<Item> ORBIT_2 = ITEMS.registerSimpleItem("orbit_2", new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)), ORBIT_3 = ITEMS.registerSimpleItem("orbit_3", new Item.Properties().stacksTo(16).rarity(Rarity.RARE));

    public static final Supplier<BlockEntityType<HeartBE>> HEART_BE = ENTITIES.register("galaxy_heart", () -> BlockEntityType.Builder.of(HeartBE::new, HEART.get()).build(null));
    public static final Supplier<BlockEntityType<ColliderBE>> COLLIDER_BE = ENTITIES.register("collider", () -> BlockEntityType.Builder.of(ColliderBE::new, COLLIDER.get()).build(null));
    public static final DeferredHolder<MenuType<?>, MenuType<HeartMenu>> HEART_MENU = MENUS.register("galaxy_heart", () -> IMenuTypeExtension.create(HeartMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<ColliderMenu>> COLLIDER_MENU = MENUS.register("collider", () -> IMenuTypeExtension.create(ColliderMenu::new));
    static { TABS.register("stars", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.conjunction")).icon(() -> Star.stack("iron", 6)).displayItems((p, out) -> {
        out.accept(COLLIDER_ITEM); out.accept(HEART_ITEM); out.accept(TILE_ITEM); out.accept(ORBIT_2); out.accept(ORBIT_3); CATALYSTS.forEach(out::accept);
        for (var k : Kinds.all().values()) out.accept(Star.stack(k.id(), 1)); for (int r = 2; r <= Star.TOP; r++) out.accept(Star.stack("iron", r)); out.accept(Star.stack(new Star("diamond", 1, 0, "gold"))); }).build()); }

    public Conjunction(IEventBus bus, ModContainer me) {
        BLOCKS.register(bus); ITEMS.register(bus); ENTITIES.register(bus); MENUS.register(bus); TABS.register(bus); DATA.register(bus);
        me.registerConfig(ModConfig.Type.SERVER, Config.SPEC); bus.addListener((ModConfigEvent e) -> Config.changed()); bus.addListener(Net::register);
        bus.addListener((RegisterCapabilitiesEvent e) -> {
            e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, HEART_BE.get(), (h, d) -> h.items); e.registerBlockEntity(Capabilities.FluidHandler.BLOCK, HEART_BE.get(), (h, d) -> h.liquids); e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, COLLIDER_BE.get(), (h, d) -> h.pipes);
            // a pipe may end at any tile of the floor
            Block[] t = {TILE.get()}; e.registerBlock(Capabilities.ItemHandler.BLOCK, (l, p, s, b, d) -> { HeartBE h = TileBlock.heart(l, p); return h == null ? null : h.items; }, t); e.registerBlock(Capabilities.FluidHandler.BLOCK, (l, p, s, b, d) -> { HeartBE h = TileBlock.heart(l, p); return h == null ? null : h.liquids; }, t);
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof net.minecraft.server.level.ServerPlayer p && p.tickCount % 100 == 41) Deeds.look(p); });
        if (FMLEnvironment.dist.isClient()) com.daworld.conjunction.client.ClientSetup.init(bus);
    }
}
