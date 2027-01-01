package com.daworld.nexus;

import com.daworld.ironstar.machine.Works;
import net.minecraft.ChatFormatting;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;
import java.util.regex.Pattern;

/** Machine chips: a blank pattern learns what a standing machine or multiblock is made of, and the Assembly Hall builds a chip out of just those parts. The chip then stands for the machine. */
public final class Chips {
    private Chips() { }
    /** the machine a pattern or a chip stands for, or null */
    public static Item machine(ItemStack s) { if (!s.is(Nexus.CHIP.get()) && !s.is(Nexus.PATTERN.get())) return null; String id = Tools.data(s).getString("machine"); return id.isEmpty() ? null : BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).orElse(null); }
    public static ItemStack chip(Item m) { ItemStack s = new ItemStack(Nexus.CHIP.get()); CompoundTag t = new CompoundTag(); t.putString("machine", BuiltInRegistries.ITEM.getKey(m).toString()); Tools.data(s, t); return s; }
    public static ItemStack pattern(Item m, Map<Item, Integer> parts) { ItemStack s = new ItemStack(Nexus.PATTERN.get()); CompoundTag t = new CompoundTag(); t.putString("machine", BuiltInRegistries.ITEM.getKey(m).toString()); t.put("parts", save(parts)); Tools.data(s, t); return s; }
    public static Map<Item, Integer> parts(ItemStack s) { return load(Tools.data(s).getCompound("parts")); }
    static CompoundTag save(Map<Item, Integer> m) { CompoundTag t = new CompoundTag(); m.forEach((i, n) -> t.putInt(BuiltInRegistries.ITEM.getKey(i).toString(), n)); return t; }
    /** empty when a part is not in the game any more: a chip never gets cheaper */
    static Map<Item, Integer> load(CompoundTag t) { Map<Item, Integer> m = new LinkedHashMap<>(); for (String k : t.getAllKeys().stream().sorted().toList()) { Item i = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(k)).orElse(null); if (i == null || t.getInt(k) <= 0) return Map.of(); m.put(i, t.getInt(k)); } return m; }

    // ---------- our own big machines, which have no item: a controller raises them
    private static final Map<Works, net.neoforged.neoforge.registries.DeferredItem<Item>> WORKS = new EnumMap<>(Works.class);
    static void items() { for (Works w : Works.values()) if (w.kinds.length > 0) WORKS.put(w, Nexus.ITEMS.register(w.id(), () -> new Item(new Item.Properties()) { @Override public Component getName(ItemStack s) { return Component.translatable("block.ironstar." + w.id()); } })); }
    static Item works(com.daworld.ironstar.machine.Making.Kind k) { for (var e : WORKS.entrySet()) if (e.getKey().kinds[0] == k) return e.getValue().get(); return null; }

    // ---------- what a machine is made of
    public record Scan(Item machine, Map<Item, Integer> parts, Component no) { }
    /** what has to stand around a machine before it does anything, and goes into its chip. A star stands for anything */
    private static final Map<Pattern, String> WITH = new LinkedHashMap<>();
    private static void with(String machine, String parts) { WITH.put(like(machine), parts); }
    private static Pattern like(String s) { return Pattern.compile(s.replace("*", "[a-z0-9_/]*")); }
    static {
        with("mysticalagriculture:infusion_altar", "mysticalagriculture:infusion_pedestal 8"); with("powah:energizing_orb", "powah:energizing_rod_* 1"); with("pneumaticcraft:pressure_chamber_valve", "pneumaticcraft:pressure_chamber_* 25"); with("pneumaticcraft:refinery", "pneumaticcraft:refinery_output 2");
        with("pneumaticcraft:assembly_(laser|drill)", "pneumaticcraft:assembly_controller 1, pneumaticcraft:assembly_platform 1, pneumaticcraft:assembly_io_unit_import 1, pneumaticcraft:assembly_io_unit_export 1"); with("create:crushing_wheel", "create:crushing_wheel 1"); with("create:mechanical_mixer", "create:basin 1"); with("draconicevolution:crafting_core", "draconicevolution:*_crafting_injector 8");
        with("railcraft:crusher", "railcraft:crusher 11"); with("railcraft:blast_furnace_bricks", "railcraft:blast_furnace_bricks 33"); with("railcraft:coke_oven_bricks", "railcraft:coke_oven_bricks 25"); with("productivemetalworks:*_foundry_controller", "productivemetalworks:*_fire_bricks 16, productivemetalworks:*_foundry_tank 1"); with("actuallyadditions:empowerer", "actuallyadditions:display_stand 4");
        with("mekanism:thermal_evaporation_controller", "mekanism:thermal_evaporation_block 30, mekanism:thermal_evaporation_valve 2"); with("mekanism:sps_port", "mekanism:sps_casing 90, mekanism:supercharged_coil 1"); with("mekanismgenerators:fission_reactor_port", "mekanismgenerators:fission_reactor_casing 24, mekanismgenerators:fission_fuel_assembly 1, mekanismgenerators:control_rod_assembly 1");
        with("bigreactors:fluidizercontroller", "bigreactors:fluidizercasing 20, bigreactors:fluidizerfluidinjector 1, bigreactors:fluidizersolidinjector 1, bigreactors:fluidizeroutputport 1, bigreactors:fluidizerpowerport 1"); with("bigreactors:reprocessorcontroller", "bigreactors:reprocessorcasing 30, bigreactors:reprocessorcollector 1, bigreactors:reprocessorfluidinjector 1, bigreactors:reprocessorwasteinjector 1, bigreactors:reprocessoroutputport 1, bigreactors:reprocessorpowerport 1");
        with("create:mechanical_crafter", "create:mechanical_crafter 24"); with("oritech:accelerator_controller", "oritech:accelerator_ring 8, oritech:accelerator_motor 4, oritech:accelerator_sensor 1, oritech:particle_collector_block 1"); with("mysticalagriculture:awakening_altar", "mysticalagriculture:awakening_pedestal 4, mysticalagriculture:essence_vessel 4");
    }
    private static final Map<String, String> IE = Map.of("arc_furnace", "arcfurnace", "advanced_blast_furnace", "improved_blast_furnace");
    private static Item item(ResourceLocation id) { return BuiltInRegistries.ITEM.getOptional(id).orElse(Items.AIR); }
    private static void put(Map<Item, Integer> m, BlockState s, int n) { Item i = s.getBlock().asItem(); if (!s.isAir() && i != Items.AIR) m.merge(i, n, Integer::sum); }

    /** looks at the machine that stands there; no says why it can't be learned */
    public static Scan scan(ServerLevel l, BlockPos at) {
        BlockState s = l.getBlockState(at); ResourceLocation id = BuiltInRegistries.BLOCK.getKey(s.getBlock()); Item m = s.getBlock().asItem(); if (s.getBlock() instanceof com.daworld.ironstar.block.WorksCore c && WORKS.containsKey(c.works)) { Map<Item, Integer> q = new LinkedHashMap<>(Map.of(c.works.base().asItem(), 1)); for (ItemStack x : c.works.parts()) q.merge(x.getItem(), x.getCount(), Integer::sum); return q.containsKey(Items.AIR) ? no("chip.unknown", s.getBlock().getName()) : new Scan(WORKS.get(c.works).get(), q, null); } if (m == Items.AIR) m = item(id); Map<Item, Integer> p = new LinkedHashMap<>(); BlockEntity b = l.getBlockEntity(at);
        if (m == Items.AIR || !Crafts.machine(l.getServer(), m)) return no("chip.unknown", s.getBlock().getName());
        if (id.getNamespace().equals("immersiveengineering")) { CompoundTag t = plan(l, id.getPath()); if (t != null) { ListTag kinds = t.getList("palette", 10); for (Tag x : t.getList("blocks", 10)) put(p, NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), kinds.getCompound(((CompoundTag) x).getInt("state"))), 1); return p.isEmpty() ? no("chip.unknown", s.getBlock().getName()) : new Scan(m, p, null); } }
        p.put(m, 1); if (b instanceof com.daworld.starwrought.machine.MultiBE q) { for (var x : q.parts()) { if (x.what() != '.' && !x.fits(l.getBlockState(x.pos()))) return no("chip.open", s.getBlock().getName()); if (x.what() != '.') put(p, x.block().defaultBlockState(), 1); } return new Scan(m, p, null); }
        try {
            if (b != null && id.getNamespace().endsWith("industrialization") && has(b, "getActiveShape")) { // it knows its own plan
                if (!(boolean) call(b, "isShapeValid")) return no("chip.open", s.getBlock().getName()); Object plan = call(b, "getActiveShape"); Map<?, ?> all = (Map<?, ?>) plan.getClass().getField("simpleMembers").get(plan); for (var e : all.entrySet()) if (!BlockPos.ZERO.equals(e.getKey())) put(p, (BlockState) call(e.getValue(), "getPreviewState"), 1); if (p.size() < 2) return no("chip.unknown", s.getBlock().getName());
            } else if (b != null && id.getNamespace().equals("oritech") && has(b, "getCorePositions")) {
                int n = ((List<?>) call(b, "getCorePositions")).size(); if (((List<?>) call(b, "getConnectedCores")).size() < n) return no("chip.open", s.getBlock().getName()); Item core = item(ResourceLocation.parse("oritech:machine_core_1")); if (n > 0 && core == Items.AIR) return no("chip.unknown", s.getBlock().getName()); if (n > 0) p.merge(core, n, Integer::sum);
            }
        } catch (ReflectiveOperationException | RuntimeException e) { Nexus.LOG.warn("Can't read how {} is built", id, e); return no("chip.unknown", s.getBlock().getName()); }
        for (var w : WITH.entrySet()) if (w.getKey().matcher(id.toString()).matches()) for (String x : w.getValue().split(", ")) {
            Pattern q = like(x.substring(0, x.indexOf(' '))); int need = Integer.parseInt(x.substring(x.indexOf(' ') + 1)); List<BlockPos> near = new ArrayList<>(); for (BlockPos c : BlockPos.betweenClosed(at.offset(-8, -8, -8), at.offset(8, 8, 8))) if (!c.equals(at) && l.isLoaded(c) && !l.getBlockState(c).isAir() && q.matcher(BuiltInRegistries.BLOCK.getKey(l.getBlockState(c).getBlock()).toString()).matches()) near.add(c.immutable());
            if (near.size() < need) return no("chip.near", s.getBlock().getName(), need, near.size()); near.sort(Comparator.comparingDouble(c -> c.distSqr(at))); for (BlockPos c : near.subList(0, need)) put(p, l.getBlockState(c), 1);
        }
        return new Scan(m, p, null);
    }
    private static Scan no(String why, Object... a) { return new Scan(null, Map.of(), Nexus.tr(why, a)); }
    /** the building plan that comes with the mod */
    private static CompoundTag plan(ServerLevel l, String name) { return l.getStructureManager().get(ResourceLocation.fromNamespaceAndPath("immersiveengineering", "multiblocks/" + IE.getOrDefault(name, name))).map(t -> t.save(new CompoundTag())).orElse(null); }
    private static boolean has(Object o, String m) { return Arrays.stream(o.getClass().getMethods()).anyMatch(x -> x.getName().equals(m) && x.getParameterCount() == 0); }
    /** by the public class or interface it comes from, as the class itself may be hidden */
    private static Object call(Object o, String m) throws ReflectiveOperationException {
        Deque<Class<?>> todo = new ArrayDeque<>(List.of(o.getClass())); while (!todo.isEmpty()) { Class<?> c = todo.poll(); if (java.lang.reflect.Modifier.isPublic(c.getModifiers())) try { return c.getMethod(m).invoke(o); } catch (NoSuchMethodException e) { /* further up */ } if (c.getSuperclass() != null) todo.add(c.getSuperclass()); todo.addAll(List.of(c.getInterfaces())); } throw new NoSuchMethodException(m);
    }

    // ---------- the things in the hand
    /** the name of the machine in the name of its pattern or chip */
    private static Component named(ItemStack s, Component plain, String key) { Item m = machine(s); return m == null ? plain : Component.translatable(key, new ItemStack(m).getHoverName()); }
    public static final class PatternItem extends Item {
        public PatternItem(Properties p) { super(p); }
        @Override public Component getName(ItemStack s) { return named(s, super.getName(s), "item.starnexus.pattern.of"); }
        @Override public boolean isFoil(ItemStack s) { return false; }
        /** before the machine opens its own window */
        @Override public InteractionResult onItemUseFirst(ItemStack s, UseOnContext c) {
            Player p = c.getPlayer(); if (p == null || c.getLevel().getBlockState(c.getClickedPos()).is(Nexus.HALL.get())) return InteractionResult.PASS; if (!(c.getLevel() instanceof ServerLevel l)) return InteractionResult.SUCCESS; if (!p.mayInteract(l, c.getClickedPos())) return InteractionResult.FAIL;
            Scan q = scan(l, c.getClickedPos()); if (q.no != null) { p.displayClientMessage(q.no.copy().withStyle(ChatFormatting.GOLD), false); return InteractionResult.CONSUME; }
            ItemStack got = pattern(q.machine, q.parts); if (s.getCount() == 1) p.setItemInHand(c.getHand(), got); else { s.shrink(1); if (!p.getInventory().add(got)) p.drop(got, false); }
            l.playSound(null, c.getClickedPos(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, .8f, 1.3f); p.displayClientMessage(Nexus.tr("chip.learned", new ItemStack(q.machine).getHoverName()).withStyle(ChatFormatting.GREEN), true); return InteractionResult.CONSUME;
        }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) { if (machine(s) == null) { l.add(Nexus.tr("pattern.tip").withStyle(ChatFormatting.GRAY)); return; } l.add(Nexus.tr("pattern.tip2").withStyle(ChatFormatting.GRAY)); parts(s).forEach((i, n) -> l.add(Component.literal(" " + n + " ").append(new ItemStack(i).getHoverName()).withStyle(ChatFormatting.DARK_AQUA))); }
    }
    public static final class ChipItem extends Item {
        public ChipItem(Properties p) { super(p); }
        @Override public Component getName(ItemStack s) { return named(s, super.getName(s), "item.starnexus.chip.of"); }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) { l.add(Nexus.tr("chip.tip").withStyle(ChatFormatting.GRAY)); }
    }
}
