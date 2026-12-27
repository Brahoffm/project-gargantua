package com.daworld.ironstar;

import com.daworld.ironstar.block.DeepBlocks;
import com.daworld.ironstar.block.DeepBlocks.*;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.*;

/** Stage 9: the Deep Fault, the world the Faultbreaker breaks into when it is told to dig deeper, and the way down there. */
public final class Reg9 {
    /** what the hole in the ground is closed with. It stays where it is for good */
    public static final DeferredBlock<Hatch> HATCH = Reg.BLOCKS.register("well_hatch", () -> new Hatch(Reg.metal().strength(-1f, 3_600_000f).noLootTable().lightLevel(s -> 9).pushReaction(PushReaction.BLOCK)));
    public static final DeferredBlock<Capsule> CAPSULE = Reg.block("descent_capsule", () -> new Capsule(Reg.open(Reg.metal()).lightLevel(s -> 9).pushReaction(PushReaction.BLOCK)));
    /** the same capsule at the other end of the cable */
    public static final DeferredBlock<Dock> DOCK = Reg.BLOCKS.register("deep_dock", () -> new Dock(Reg.open(Reg.metal()).strength(-1f, 3_600_000f).noLootTable().lightLevel(s -> 13).pushReaction(PushReaction.BLOCK)));
    public static final DeferredBlock<Block> VEIN = Reg.block("fault_vein", () -> new Block(Reg.stone().mapColor(MapColor.COLOR_LIGHT_GREEN).lightLevel(s -> 7)));
    public static final DeferredBlock<Block> RUBBLE = Reg.block("fault_rubble", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BLACK).strength(.5f).sound(SoundType.GRAVEL)));
    public static final DeferredBlock<Umbrite> UMBRITE = Reg.block("umbrite_ore", () -> new Umbrite(Reg.stone().strength(4f, 7f)));
    public static final DeferredBlock<Light> LIGHT = Reg.BLOCKS.register("lake_light", () -> new Light(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GREEN).strength(-1f, 3_600_000f).noCollission().noOcclusion().noLootTable().lightLevel(s -> 15).pushReaction(PushReaction.BLOCK).isValidSpawn((s, l, p, e) -> false)));
    public static final DeferredItem<Item> RAW = Reg.item("raw_umbrite");
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DeepBlocks.CapsuleBE>> CAPSULE_BE = Reg.be("descent_capsule", DeepBlocks.CapsuleBE::new, CAPSULE);
    /** a piece of the Goliath Suit that is covered in Umbrite */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> PLATED = Reg.DATA.registerComponentType("suit_umbrite", b -> b.persistent(com.mojang.serialization.Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));
    static void caps(RegisterCapabilitiesEvent e) { e.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CAPSULE_BE.get(), (b, side) -> b.tank); }
    /** the capsule down there gives air just as a Return Pad does */
    static void more(net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent e) { e.modify(Reg6.AIR_BE.get(), DOCK.get()); }
    static void load() { }
}
