package com.daworld.ironstar;

import com.daworld.ironstar.block.Doors.*;
import com.daworld.ironstar.block.HeatBlock;
import com.daworld.ironstar.block.SmallBlock;
import com.daworld.ironstar.ship.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.*;
import java.util.stream.Stream;

/** Stage 11: airtight doors, the ship that sails the Sundered Belt, and what it leads to. */
public final class Reg11 {
    static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, IronStar.MODID);

    private static BlockBehaviour.Properties door(float hard, float blast) { return Reg.open(Reg.metal()).strength(hard, blast).mapColor(MapColor.METAL).lightLevel(s -> 5).pushReaction(PushReaction.BLOCK); }
    public static final DeferredBlock<SlideDoor> BULKHEAD = Reg.block("bulkhead_door", () -> new SlideDoor(door(4f, 30f), 1, 2, false)), STAR_DOOR = Reg.block("star_door", () -> new SlideDoor(door(20f, 1200f), 2, 2, true)), GREAT_DOOR = Reg.block("great_star_door", () -> new SlideDoor(door(20f, 1200f), 3, 3, true));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DoorBE>> DOOR_BE = Reg.be("slide_door", DoorBE::new, BULKHEAD, STAR_DOOR, GREAT_DOOR);


    // ---- the ship
    public static final DeferredHolder<EntityType<?>, EntityType<Ship>> SHIP_ENTITY = ENTITIES.register("ship", () -> EntityType.Builder.<Ship>of(Ship::new, MobCategory.MISC).sized(5.2f, 5f).eyeHeight(4.4f).fireImmune().clientTrackingRange(16).updateInterval(1).build("ironstar:ship"));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<UUID>> SHIP = Reg.DATA.registerComponentType("ship", b -> b.persistent(UUIDUtil.CODEC).networkSynchronized(UUIDUtil.STREAM_CODEC));
    private static final Map<Part, DeferredItem<Item>> MADE = new EnumMap<>(Part.class); public static final Map<Part, DeferredItem<Item>> PARTS = MADE;
    static { String[] n = {"moon_prow", "lantern_prow", "horned_prow", "star_heart", "three_moons", "little_black_hole", "sky_rings", "sails_of_light", "standing_stones", "ship_storage", "ship_oxygen", "ship_workshop", "ship_bunks", "ship_battery"}; for (Part p : Part.values()) MADE.put(p, Reg.ITEMS.registerItem(n[p.ordinal()], q -> new Item(q.stacksTo(1).rarity(p.kind < 3 ? Rarity.RARE : Rarity.COMMON).fireResistant()))); }
    public static Part partOf(Item i) { for (var e : PARTS.entrySet()) if (e.getValue().get() == i) return e.getKey(); return null; }
    public static final DeferredItem<Item> BEACON = Reg.ITEMS.registerItem("ship_beacon", p -> new ShipItems.Beacon(p.stacksTo(1).rarity(Rarity.UNCOMMON))), DRIVE = Reg.ITEMS.registerItem("star_drive", p -> new Item(p.stacksTo(1).rarity(Rarity.EPIC).fireResistant())), BOUND_STAR = Reg.ITEMS.registerItem("bound_star", p -> new Item(p.stacksTo(16).rarity(Rarity.RARE).fireResistant())), DARK_STAR = Reg.ITEMS.registerItem("lightless_star", p -> new Item(p.stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    /** five pieces of one thing: from the Belt, the Deep Fault, the Hollow, the ship of the Sereth, and a Cosmic Black Hole */
    public static final List<DeferredItem<Item>> KEYS = Stream.of("belt", "fault", "hollow", "sereth", "hole").map(k -> Reg.ITEMS.registerItem("dark_piece_" + k, p -> new Item(p.stacksTo(1).rarity(Rarity.EPIC).fireResistant()))).toList();

    public static final DeferredBlock<SmallBlock> DOCK = Reg.block("ship_dock", () -> new SmallBlock(Reg.open(Reg.metal()).strength(5f, 30f).lightLevel(s -> s.getValue(HeatBlock.LIT) ? 13 : 4), Dock.DockBE::new, Shapes.block()));
    private static BlockBehaviour.Properties fixed() { return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(-1f, 3_600_000f).noLootTable().sound(SoundType.DEEPSLATE_TILES).pushReaction(PushReaction.BLOCK).isValidSpawn((s, l, p, e) -> false); }
    /** what the wreck is made of; it goes into the ship */
    public static final DeferredBlock<Block> WRECK_HULL = Reg.BLOCKS.register("wreck_hull", () -> new Block(fixed())), WRECK_GOLD = Reg.BLOCKS.register("wreck_gold", () -> new Block(fixed().sound(SoundType.NETHERITE_BLOCK))), WRECK_LAMP = Reg.BLOCKS.register("wreck_lamp", () -> new Block(fixed().lightLevel(s -> 8)));
    public static final DeferredBlock<SmallBlock> WRECK = Reg.BLOCKS.register("wreck_heart", () -> new SmallBlock(fixed().noOcclusion().lightLevel(s -> 14), Dock.WreckBE::new, Shapes.block()));
    /** the walls of the cabin */
    public static final DeferredBlock<Block> WALL = Reg.BLOCKS.register("cabin_wall", () -> new Block(fixed())), TRIM = Reg.BLOCKS.register("cabin_trim", () -> new Block(fixed())), FLOOR = Reg.BLOCKS.register("cabin_floor", () -> new Block(fixed().sound(SoundType.WOOD))), LIGHT = Reg.BLOCKS.register("cabin_light", () -> new Block(fixed().lightLevel(s -> 15)));
    public static final DeferredBlock<TransparentBlock> GLASS = Reg.BLOCKS.register("cabin_glass", () -> new TransparentBlock(Reg.open(fixed().sound(SoundType.GLASS))));
    public static final DeferredBlock<Dock.Hatch> HATCH = Reg.BLOCKS.register("cabin_hatch", () -> new Dock.Hatch(fixed().lightLevel(s -> 12)));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<Dock.DockBE>> DOCK_BE = Reg.be("ship_dock", Dock.DockBE::new, DOCK);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<Dock.WreckBE>> WRECK_BE = Reg.be("wreck_heart", Dock.WreckBE::new, WRECK);
    public static final DeferredHolder<MenuType<?>, MenuType<Dock.DockMenu>> DOCK_MENU = Reg.MENUS.register("ship_dock", () -> IMenuTypeExtension.create((id, inv, buf) -> { BlockPos at = buf.readBlockPos(); if (inv.player.level().getBlockEntity(at) instanceof Dock.DockBE d) return new Dock.DockMenu(id, inv, d); throw new IllegalStateException("no dock at " + at); }));

    static void caps(RegisterCapabilitiesEvent e) { e.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, DOCK_BE.get(), (b, side) -> b.cell); e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, DOCK_BE.get(), (b, side) -> new InvWrapper(b.stock)); }
    static void load() { }
}
