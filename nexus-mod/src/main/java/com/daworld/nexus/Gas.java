package com.daworld.nexus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.*;
import net.neoforged.neoforge.registries.*;

/**
 * The gases of Mekanism, and everything else it calls a chemical. To the game they are neither things nor liquids, so in a Nexus each is this one liquid with the name of the gas on it.
 * It can't be poured out, and never leaves the Nexus as a liquid: pipes for liquids don't see it, those for gases do. See compat.Chemicals.
 */
public final class Gas {
    private Gas() { }
    private static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, Nexus.MODID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, Nexus.MODID);
    private static final DeferredRegister.DataComponents DATA = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Nexus.MODID);
    /** which gas it is */ public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResourceLocation>> WHAT = DATA.registerComponentType("gas", b -> b.persistent(ResourceLocation.CODEC).networkSynchronized(ResourceLocation.STREAM_CODEC));
    /** what is drawn in a flask */ public static final DeferredHolder<DataComponentType<?>, DataComponentType<SimpleFluidContent>> INSIDE = DATA.registerComponentType("inside", b -> b.persistent(SimpleFluidContent.CODEC).networkSynchronized(SimpleFluidContent.STREAM_CODEC));
    public static final DeferredHolder<FluidType, FluidType> TYPE = TYPES.register("gas", () -> new FluidType(FluidType.Properties.create().descriptionId("starnexus.gas").canDrown(false).canSwim(false)) {
        @Override public Component getDescription(FluidStack s) { ResourceLocation id = id(s); return id == null ? super.getDescription(s) : Component.translatable(id.toLanguageKey("chemical")); }
    });
    public static final DeferredHolder<Fluid, Fluid> FLUID = FLUIDS.register("gas", None::new);
    /** a picture of a gas, or of a liquid that has no bucket. Nobody ever holds one */ public static final DeferredItem<Item> FLASK = Nexus.ITEMS.register("flask", () -> new Item(new Item.Properties().stacksTo(1)) {
        @Override public Component getName(ItemStack s) { SimpleFluidContent f = s.get(INSIDE.get()); return f == null || f.isEmpty() ? super.getName(s) : f.copy().getHoverName(); }
    });
    static void register(IEventBus bus) { TYPES.register(bus); FLUIDS.register(bus); DATA.register(bus); }

    public static boolean is(Key k) { return k != null && k.fluid != null && k.fluid == FLUID.get(); }
    public static boolean is(FluidStack f) { return f.getFluid() == FLUID.get(); }
    public static ResourceLocation id(FluidStack f) { return f.get(WHAT.get()); }
    public static ResourceLocation id(Key k) { return is(k) ? id(k.fluid(1)) : null; }
    public static FluidStack stack(ResourceLocation id, int n) { if (n <= 0) return FluidStack.EMPTY; FluidStack f = new FluidStack(FLUID.get(), n); f.set(WHAT.get(), id); return f; }
    public static Key key(ResourceLocation id) { return Key.of(stack(id, 1)); }
    public static ItemStack flask(FluidStack f) { ItemStack s = new ItemStack(FLASK.get()); s.set(INSIDE.get(), SimpleFluidContent.copyOf(f.copyWithAmount(1000))); return s; }

    /** a liquid without any place in the world */
    private static final class None extends Fluid {
        @Override public FluidType getFluidType() { return TYPE.get(); }
        @Override public Item getBucket() { return Items.AIR; }
        @Override protected boolean canBeReplacedWith(FluidState s, BlockGetter l, BlockPos p, Fluid f, Direction d) { return true; }
        @Override protected Vec3 getFlow(BlockGetter l, BlockPos p, FluidState s) { return Vec3.ZERO; }
        @Override public int getTickDelay(LevelReader l) { return 0; }
        @Override protected float getExplosionResistance() { return 0; }
        @Override public float getHeight(FluidState s, BlockGetter l, BlockPos p) { return 0; }
        @Override public float getOwnHeight(FluidState s) { return 0; }
        @Override protected BlockState createLegacyBlock(FluidState s) { return Blocks.AIR.defaultBlockState(); }
        @Override public boolean isSource(FluidState s) { return false; }
        @Override public int getAmount(FluidState s) { return 0; }
        @Override public VoxelShape getShape(FluidState s, BlockGetter l, BlockPos p) { return Shapes.empty(); }
    }
}
