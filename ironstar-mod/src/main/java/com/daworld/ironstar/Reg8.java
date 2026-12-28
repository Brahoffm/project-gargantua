package com.daworld.ironstar;

import com.daworld.ironstar.item.Goliath;
import com.daworld.ironstar.machine.OxygenBE;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.Unbreakable;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.ComponentEnergyStorage;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.*;

/** Stage 8: the Goliath Suit, our own mech suit, in six tiers. Each piece is made again out of the one before it. */
public final class Reg8 {
    public static final ArmorItem.Type[] TYPES = {ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS};
    private static final String[] PIECE = {"helm", "core", "legs", "boots"};
    /** how many ticks of the reserve are used up, and what the wearer switched over, and how many ticks of oxygen are gone */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SPENT = number("suit_reserve_spent"), SWITCHES = number("suit_switches"), BREATHED = number("suit_oxygen_used");
    public static final net.neoforged.neoforge.registries.DeferredBlock<com.daworld.ironstar.block.SmallBlock> OXYGEN = Reg.block("oxygen_station", () -> new com.daworld.ironstar.block.SmallBlock(Reg.open(Reg.metal()).strength(4f, 20f).lightLevel(s -> s.getValue(com.daworld.ironstar.block.HeatBlock.LIT) ? 9 : 0), OxygenBE::new, net.minecraft.world.phys.shapes.Shapes.block()));
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>, net.minecraft.world.level.block.entity.BlockEntityType<OxygenBE>> OXYGEN_BE = Reg.be("oxygen_station", OxygenBE::new, OXYGEN);
    private static DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> number(String id) { return Reg.DATA.registerComponentType(id, b -> b.persistent(com.mojang.serialization.Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT)); }
    private static net.minecraft.world.level.block.state.BlockBehaviour.Properties light() { return net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().replaceable().noCollission().noOcclusion().noLootTable().lightLevel(s -> 15).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY); }
    /** the light of the headlamp, in air and in water */
    public static final net.neoforged.neoforge.registries.DeferredBlock<com.daworld.ironstar.block.BeamBlock> BEAM = Reg.BLOCKS.register("suit_beam", () -> new com.daworld.ironstar.block.BeamBlock(false, light().air())), WET_BEAM = Reg.BLOCKS.register("suit_beam_water", () -> new com.daworld.ironstar.block.BeamBlock(true, light()));
    public static final TagKey<Item> GOLIATH = TagKey.create(Registries.ITEM, IronStar.rl("goliath_suit"));
    /** by tier, then helmet to boots */
    public static final Map<Goliath.Tier, List<DeferredItem<Goliath>>> SUIT = new EnumMap<>(Goliath.Tier.class);
    static {
        for (Goliath.Tier t : Goliath.Tier.values()) {
            DeferredHolder<ArmorMaterial, ArmorMaterial> m = Reg.ARMOR.register(t.id, t::material); List<DeferredItem<Goliath>> all = new ArrayList<>();
            for (int k = 0; k < 4; k++) { ArmorItem.Type y = TYPES[k]; all.add(Reg.ITEMS.registerItem(t.id + "_" + PIECE[k], p -> new Goliath(t, m, y, p.stacksTo(1).fireResistant().rarity(t == Goliath.Tier.HOLE ? Rarity.EPIC : t == Goliath.Tier.SEALED ? Rarity.UNCOMMON : Rarity.RARE).component(DataComponents.UNBREAKABLE, new Unbreakable(false))))); }
            SUIT.put(t, all);
        }
    }
    /** the three suits from before the Goliath Suit are its first three tiers now; pieces that players still own turn into those */
    static { String[] was = {"hood", "jacket", "trousers", "boots"}, tier = {"sealed", "ember", "dive"}; for (int t = 0; t < 3; t++) for (int k = 0; k < 4; k++) Reg.ITEMS.addAlias(IronStar.rl(tier[t] + "_" + was[k]), IronStar.rl(Goliath.Tier.values()[t].id + "_" + PIECE[k])); }
    public static Goliath piece(Goliath.Tier t, int k) { return SUIT.get(t).get(k).get(); }
    static void caps(RegisterCapabilitiesEvent e) { e.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, OXYGEN_BE.get(), (b, side) -> b.cell); for (Goliath.Tier t : Goliath.Tier.values()) if (t != Goliath.Tier.HOLE) e.registerItem(Capabilities.EnergyStorage.ITEM, (s, c) -> new ComponentEnergyStorage(s, Reg.CHARGE.get(), t.room, t.room / 200, 0), piece(t, 1)); }
    static void load() { }
}
