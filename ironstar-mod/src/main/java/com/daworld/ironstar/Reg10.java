package com.daworld.ironstar;

import com.daworld.ironstar.block.HeatBlock;
import com.daworld.ironstar.block.RuinBlocks;
import com.daworld.ironstar.block.RuinBlocks.*;
import com.daworld.ironstar.block.SmallBlock;
import com.daworld.ironstar.world.Ruin;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Stage 10: weight and pressure, and the ruins in our three worlds. */
public final class Reg10 {
    static final DeferredRegister<StructureType<?>> STRUCTURES = DeferredRegister.create(Registries.STRUCTURE_TYPE, IronStar.MODID);
    static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, IronStar.MODID);
    public static final DeferredHolder<StructureType<?>, StructureType<Ruin>> RUIN = STRUCTURES.register("ruin", () -> () -> Ruin.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> RUIN_PIECE = PIECES.register("ruin", () -> (StructurePieceType.StructureTemplateType) Ruin.Piece::new);

    /** a suit that had a Pressure Core put in */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> BRACED = Reg.DATA.registerComponentType("suit_braced", b -> b.persistent(com.mojang.serialization.Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));

    // ---- what a player makes or carries home
    public static final DeferredBlock<Core> CORE = Reg.block("gravity_core", () -> new Core(Reg.open(Reg.metal()).lightLevel(s -> 10), false));
    public static final DeferredBlock<SmallBlock> ANCHOR = Reg.block("gravity_anchor", () -> new SmallBlock(Reg.open(Reg.metal()).strength(4f, 20f).lightLevel(s -> s.getValue(HeatBlock.LIT) ? 11 : 2), AnchorBE::new, Shapes.block()));
    public static final DeferredBlock<SmallBlock> PUMP = Reg.block("pressure_pump", () -> new SmallBlock(Reg.open(Reg.metal()).strength(4f, 20f).lightLevel(s -> s.getValue(HeatBlock.LIT) ? 8 : 0), PumpBE::new, Shapes.block()));
    public static final DeferredItem<Item> PRESSURE_CORE = Reg.ITEMS.registerItem("pressure_core", p -> new RuinBlocks.PressureCore(p.stacksTo(16).rarity(Rarity.RARE).fireResistant()));

    // ---- what stays in the ruins
    private static BlockBehaviour.Properties fixed(MapColor c) { return BlockBehaviour.Properties.of().mapColor(c).strength(-1f, 3_600_000f).noLootTable().sound(SoundType.DEEPSLATE_TILES).pushReaction(PushReaction.BLOCK).isValidSpawn((s, l, p, e) -> false); }
    public static final DeferredBlock<Core> HEART = Reg.BLOCKS.register("hollow_heart", () -> new Core(fixed(MapColor.COLOR_PURPLE).lightLevel(s -> 12), true));
    public static final DeferredBlock<Clapper> CLAPPER = Reg.BLOCKS.register("bell_clapper", () -> new Clapper(fixed(MapColor.GOLD).noOcclusion().sound(SoundType.ANVIL)));
    public static final DeferredBlock<Loose> LOOSE = Reg.block("loose_hushstone", () -> new Loose(Reg.stone()));
    public static final DeferredBlock<Shelf> SHELF = Reg.BLOCKS.register("archive_shelf", () -> new Shelf(fixed(MapColor.COLOR_PURPLE).lightLevel(s -> s.getValue(HeatBlock.LIT) ? 12 : 4)));
    public static final DeferredBlock<Block> SEAL = Reg.BLOCKS.register("archive_seal", () -> new Block(fixed(MapColor.COLOR_PURPLE).lightLevel(s -> 6)));
    public static final DeferredBlock<Door> DOOR = Reg.BLOCKS.register("hollow_door", () -> new Door(fixed(MapColor.COLOR_PURPLE).noOcclusion().lightLevel(s -> 13)));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CoreBE>> CORE_BE = Reg.be("gravity_core", CoreBE::new, CORE, HEART);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AnchorBE>> ANCHOR_BE = Reg.be("gravity_anchor", AnchorBE::new, ANCHOR);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PumpBE>> PUMP_BE = Reg.be("pressure_pump", PumpBE::new, PUMP);
    static void caps(RegisterCapabilitiesEvent e) { e.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ANCHOR_BE.get(), (b, side) -> b.cell); e.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, PUMP_BE.get(), (b, side) -> b.cell); }
    static void load() { }
}
