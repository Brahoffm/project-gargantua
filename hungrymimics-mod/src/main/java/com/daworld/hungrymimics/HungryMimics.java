package com.daworld.hungrymimics;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * An original mod of the Project Gargantua pack: cooking pots, a brewing stand and a spellbook that are alive and eat what goes into them. All rights reserved.
 * <p>
 * The code, the pictures and the models were made for this mod; none of it is taken from another mod.
 */
@Mod(HungryMimics.MODID)
public final class HungryMimics {
    @SuppressWarnings("unused") private static final String MARK = "Made for Project Gargantua and exclusive to it. (c) 2026 Project Gargantua. All rights reserved: not to be copied, reuploaded or put in other packs.";
    public static final String MODID = "hungrymimics";
    public static final Logger LOG = LogUtils.getLogger();
    public static ResourceLocation rl(String path) { return ResourceLocation.fromNamespaceAndPath(MODID, path); }

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister<BlockEntityType<?>> BES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final Map<String, DeferredBlock<PotBlock>> POTS = new LinkedHashMap<>();
    static {
        pot("copper", MapColor.COLOR_ORANGE, 7); pot("ember", MapColor.COLOR_BLACK, 12); pot("frost", MapColor.COLOR_LIGHT_BLUE, 9);
        pot("moon", MapColor.COLOR_PURPLE, 9); pot("honey", MapColor.COLOR_YELLOW, 9); pot("cloud", MapColor.SNOW, 8);
    }
    private static void pot(String kind, MapColor color, int light) {
        var b = BLOCKS.register(kind + "_pot", () -> new PotBlock(BlockBehaviour.Properties.of().mapColor(color).strength(2, 6).sound(SoundType.COPPER).noOcclusion().lightLevel(s -> light).pushReaction(PushReaction.BLOCK).isValidSpawn((a, l, at, t) -> false).isRedstoneConductor((a, l, at) -> false), kind));
        POTS.put(kind, b); ITEMS.registerSimpleBlockItem(b);
    }
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PotBE>> POT_BE = BES.register("pot", () -> BlockEntityType.Builder.of(PotBE::new, blocks().toArray(PotBlock[]::new)).build(null));
    public static final DeferredBlock<BrewerBlock> BREWER = BLOCKS.register("blaze_brewer", () -> new BrewerBlock(living(MapColor.COLOR_GRAY, SoundType.STONE, 11)));
    public static final DeferredBlock<BookBlock> SPELLBOOK = BLOCKS.register("spellbook", () -> new BookBlock(living(MapColor.COLOR_RED, SoundType.WOOD, 7)));
    static { ITEMS.registerSimpleBlockItem(BREWER); ITEMS.registerSimpleBlockItem(SPELLBOOK); }
    private static BlockBehaviour.Properties living(MapColor color, SoundType sound, int light) { return BlockBehaviour.Properties.of().mapColor(color).strength(2, 6).sound(sound).noOcclusion().lightLevel(s -> light).pushReaction(PushReaction.BLOCK).isValidSpawn((a, l, at, t) -> false).isRedstoneConductor((a, l, at) -> false); }
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BrewerBE>> BREWER_BE = BES.register("blaze_brewer", () -> BlockEntityType.Builder.of(BrewerBE::new, BREWER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BookBE>> BOOK_BE = BES.register("spellbook", () -> BlockEntityType.Builder.of(BookBE::new, SPELLBOOK.get()).build(null));
    public static final DeferredRegister.DataComponents PARTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MODID);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> QUALITY = PARTS.registerComponentType("quality", b -> b.persistent(Codec.intRange(0, 4)).networkSynchronized(ByteBufCodecs.VAR_INT));
    /** which brew of ours a potion is */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> BREW = PARTS.registerComponentType("brew", b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));
    /** what is in a Big Flask, and how many drinks of it */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.world.item.component.ItemContainerContents>> FILLING = PARTS.registerComponentType("filling", b -> b.persistent(net.minecraft.world.item.component.ItemContainerContents.CODEC).networkSynchronized(net.minecraft.world.item.component.ItemContainerContents.STREAM_CODEC).cacheEncoding());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> DRINKS = PARTS.registerComponentType("drinks", b -> b.persistent(Codec.intRange(1, BigFlask.MOST)).networkSynchronized(ByteBufCodecs.VAR_INT));
    public static final DeferredItem<BigFlask> FLASK = ITEMS.register("big_flask", BigFlask::new);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MODID);
    public static final DeferredHolder<MenuType<?>, MenuType<PotMenu>> MENU = MENUS.register("pot", () -> IMenuTypeExtension.create(PotMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<BrewerMenu>> BREWER_MENU = MENUS.register("blaze_brewer", () -> IMenuTypeExtension.create(BrewerMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<BookMenu>> BOOK_MENU = MENUS.register("spellbook", () -> IMenuTypeExtension.create(BookMenu::new));
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> FINDS = DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, MODID);

    /** everything but the pots, by name */
    private static final Map<String, DeferredItem<? extends Item>> THINGS = new LinkedHashMap<>(); public static final Map<String, DeferredBlock<? extends Block>> PLANTS = new LinkedHashMap<>();
    static {
        for (var i : Kitchen.INGREDIENTS.values()) {
            String n = i.name(); if (i.source() == 'v') continue; Item.Properties p = new Item.Properties(); if (i.hunger() > 0) p.food(new FoodProperties.Builder().nutrition(i.hunger()).saturationModifier(.3f).build());
            if (i.source() == 'm') { THINGS.put(n, ITEMS.register(n, () -> new Things.Plain(n, p))); continue; }
            DeferredBlock<? extends Block> b = i.source() == 'c' ? BLOCKS.register(n + "_crop", () -> new Plants.Crop(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().randomTicks().instabreak().sound(SoundType.CROP).pushReaction(PushReaction.DESTROY), n, i.back()))
                    : BLOCKS.register(n + "_tree", () -> new Plants.Tree(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).randomTicks().strength(.4f).sound(SoundType.CHERRY_WOOD).noOcclusion().isRedstoneConductor((a, l, at) -> false).isSuffocating((a, l, at) -> false).isViewBlocking((a, l, at) -> false).pushReaction(PushReaction.DESTROY), n));
            PLANTS.put(n, b); THINGS.put(n, ITEMS.register(n, () -> new Things.Seed(n, b.get(), p)));
        }
        for (String n : List.of("broth", "tomato_sauce", "oil", "plate", "mug", "jar")) THINGS.put(n, ITEMS.registerSimpleItem(n));
        THINGS.put("kitchen_knife", ITEMS.register("kitchen_knife", () -> new Things.Tool(250))); THINGS.put("mixing_bowl", ITEMS.register("mixing_bowl", () -> new Things.Tool(250))); THINGS.put("garden_pouch", ITEMS.register("garden_pouch", Things.Pouch::new));
        for (var f : Kitchen.FOODS.values()) THINGS.put(f.name(), ITEMS.register(f.name(), () -> new MealItem(f))); THINGS.put("mystery_slop", ITEMS.register("mystery_slop", () -> new MealItem(null)));
        FINDS.register("add", () -> Things.Find.CODEC);
        TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.hungrymimics")).icon(() -> POTS.get("copper").toStack()).displayItems((p, out) -> {
            blocks().forEach(out::accept); out.accept(BREWER); out.accept(SPELLBOOK); out.accept(FLASK); for (String n : List.of("garden_pouch", "kitchen_knife", "mixing_bowl", "plate", "mug", "jar", "broth", "tomato_sauce", "oil")) out.accept(item(n));
            Kitchen.INGREDIENTS.values().forEach(i -> { if (i.source() != 'v') out.accept(item(i.name())); }); Kitchen.FOODS.values().forEach(f -> out.accept(Kitchen.meal(f, Kitchen.PERFECT)));
        }).build());
    }
    public static Item item(String name) { return THINGS.get(name).get(); }
    public static List<PotBlock> blocks() { return POTS.values().stream().map(DeferredBlock::get).toList(); }

    public HungryMimics(IEventBus bus) {
        BLOCKS.register(bus); ITEMS.register(bus); BES.register(bus); TABS.register(bus); PARTS.register(bus); MENUS.register(bus); FINDS.register(bus); Mixtures.init(bus); Pages.init();
        bus.addListener((net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent e) -> e.registrar("1").playToServer(PotMenu.Press.TYPE, PotMenu.Press.CODEC, PotMenu.Press::handle).playToServer(Mixtures.Jump.TYPE, Mixtures.Jump.CODEC, Mixtures.Jump::handle));
        // nor may its sort key shuffle what lies in a mimic
        bus.addListener((net.neoforged.fml.event.lifecycle.InterModEnqueueEvent e) -> { for (Class<?> c : List.of(PotMenu.class, BrewerMenu.class, BookMenu.class)) for (String n : List.of(c.getName(), "com.daworld.hungrymimics.client." + c.getSimpleName().replace("Menu", "Screen"))) net.neoforged.fml.InterModComms.sendTo("invtweaks", "blacklist-screen", () -> n); });
        if (FMLEnvironment.dist.isClient()) com.daworld.hungrymimics.client.ClientSetup.init(bus);
    }
}
