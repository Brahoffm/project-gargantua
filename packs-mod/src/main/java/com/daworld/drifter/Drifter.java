package com.daworld.drifter;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.SoundType;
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
import net.neoforged.neoforge.energy.ComponentEnergyStorage;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Drifter Packs, an original mod of the Project Gargantua pack. All rights reserved.
 * <p>
 * Ten packs to carry on the back, from leather to a black hole, with plug-ins and a socket for a singularity.
 * <p>
 * The code, the pictures, the models and the recipes were made for this mod; none of it is taken from another mod.
 */
@Mod(Drifter.MODID)
public final class Drifter {
    @SuppressWarnings("unused") private static final String MARK = "Made for Project Gargantua and exclusive to it. (c) 2026 Project Gargantua. All rights reserved: not to be copied, reuploaded or put in other packs.";
    public static final String MODID = "drifterpacks";
    public static final Logger LOG = LogUtils.getLogger();
    public static ResourceLocation rl(String path) { return ResourceLocation.fromNamespaceAndPath(MODID, path); }

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister<BlockEntityType<?>> BES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPES = DeferredRegister.create(Registries.RECIPE_SERIALIZER, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final DeferredRegister.DataComponents DATA = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MODID);

    /** what the item itself says about its inside, for the tooltip: slots in use, slots, and the singularity */
    public record Note(int used, int slots, ResourceLocation core) {
        static final Codec<Note> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("used").forGetter(Note::used), Codec.INT.fieldOf("slots").forGetter(Note::slots), ResourceLocation.CODEC.fieldOf("core").forGetter(Note::core)).apply(i, Note::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Note> STREAM = StreamCodec.composite(ByteBufCodecs.VAR_INT, Note::used, ByteBufCodecs.VAR_INT, Note::slots, ResourceLocation.STREAM_CODEC, Note::core, Note::new);
    }
    /** which store belongs to a pack: what is in it lies in the world's own files, never on the item */
    public static final Supplier<DataComponentType<UUID>> ID = DATA.registerComponentType("id", b -> b.persistent(UUIDUtil.CODEC).networkSynchronized(UUIDUtil.STREAM_CODEC));
    public static final Supplier<DataComponentType<Integer>> POWER = DATA.registerComponentType("power", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
    public static final Supplier<DataComponentType<Note>> NOTE = DATA.registerComponentType("note", b -> b.persistent(Note.CODEC).networkSynchronized(Note.STREAM));
    public static final Supplier<DataComponentType<List<ResourceLocation>>> FILTER = DATA.registerComponentType("filter", b -> b.persistent(ResourceLocation.CODEC.listOf()).networkSynchronized(ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list())));

    public static final List<DeferredItem<PackItem>> PACKS = new ArrayList<>();
    public static final List<DeferredItem<PlugItem>> PLUGS = new ArrayList<>();
    static {
        for (Tier t : Tier.ALL) PACKS.add(ITEMS.registerItem(t.id + "_pack", p -> new PackItem(p, t), props(t)));
        for (var k : PlugItem.Kind.values()) for (int l = 1; l <= k.levels; l++) { int n = l; PLUGS.add(ITEMS.registerItem(k.id + "_plug" + (k.levels > 1 ? "_" + l : ""), p -> new PlugItem(p, k, n))); }
    }
    private static Item.Properties props(Tier t) {
        Item.Properties p = new Item.Properties().stacksTo(1).rarity(t.ordinal() < 4 ? Rarity.COMMON : t.ordinal() < 7 ? Rarity.UNCOMMON : t.ordinal() < 9 ? Rarity.RARE : Rarity.EPIC); return t.fireproof() ? p.fireResistant() : p;
    }
    public static PackItem pack(Tier t) { return PACKS.get(t.ordinal()).get(); }
    public static PlugItem plug(PlugItem.Kind k, int level) { return PLUGS.stream().map(DeferredItem::get).filter(p -> p.kind == k && p.level == level).findFirst().orElseThrow(); }

    /** a pack that was put down. It has no item of its own: the pack is the item */
    public static final DeferredBlock<PackBlock> PLACED = BLOCKS.registerBlock("placed_pack", PackBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(.8f, 1200).sound(SoundType.WOOL).noOcclusion().forceSolidOn().noLootTable().pushReaction(PushReaction.BLOCK));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PackBE>> PLACED_BE = BES.register("placed_pack", () -> BlockEntityType.Builder.of(PackBE::new, PLACED.get()).build(null));

    public static final DeferredHolder<MenuType<?>, MenuType<PackMenu>> MENU = MENUS.register("pack", () -> IMenuTypeExtension.create(PackMenu::new));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<UpgradeRecipe>> UPGRADE = RECIPES.register("upgrade", UpgradeRecipe.Serializer::new);
    static { TABS.register("packs", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.drifterpacks")).icon(() -> pack(Tier.BELTIUM).getDefaultInstance()).displayItems((p, out) -> {
        for (var i : PACKS) { out.accept(i.get()); if (i.get().tier.power > 0) { var s = i.get().getDefaultInstance(); s.set(POWER.get(), i.get().tier.power); out.accept(s); } } PLUGS.forEach(i -> out.accept(i.get())); }).build()); }

    public static boolean curios() { return ModList.get().isLoaded("curios"); }

    public Drifter(IEventBus bus) {
        BLOCKS.register(bus); BES.register(bus); ITEMS.register(bus); MENUS.register(bus); RECIPES.register(bus); TABS.register(bus); DATA.register(bus);
        bus.addListener(Net::register);
        bus.addListener((RegisterCapabilitiesEvent e) -> { for (var i : PACKS) if (i.get().tier.power > 0) e.registerItem(Capabilities.EnergyStorage.ITEM, (s, c) -> new ComponentEnergyStorage(s, POWER.get(), i.get().tier.power, i.get().tier.power, 0), i.get());
            e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, PLACED_BE.get(), (b, side) -> b.items()); e.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, PLACED_BE.get(), (b, side) -> b.power()); });
        NeoForge.EVENT_BUS.register(Powers.class);
        if (FMLEnvironment.dist.isClient()) com.daworld.drifter.client.ClientSetup.init(bus);
    }
}
