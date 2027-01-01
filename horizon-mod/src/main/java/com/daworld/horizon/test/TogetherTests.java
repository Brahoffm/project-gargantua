package com.daworld.horizon.test;

import com.daworld.conjunction.*;
import com.daworld.drifter.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.*;
import java.util.function.Supplier;

/** Star farm and packs next to the mods of the whole pack (-PdwGame). A check whose mod isn't there passes and says so. */
@GameTestHolder("conjunction")
@PrefixGameTestTemplate(false)
public final class TogetherTests {
    private static final BlockPos AT = new BlockPos(6, 2, 6), OUT = new BlockPos(9, 2, 6);
    static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    static void eq(Object want, Object got, String what) { if (!want.equals(got)) throw new IllegalStateException(what + ": wanted " + want + ", got " + got); }
    static void say(String s) { com.mojang.logging.LogUtils.getLogger().info("TOGETHER {}", s); }
    static boolean without(GameTestHelper h, String mod) { if (ModList.get().isLoaded(mod)) return false; say("skipped, no " + mod); h.succeed(); return true; }
    static Item item(String id) { return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).orElseThrow(() -> new IllegalStateException("no item " + id)); }
    static Block block(String id) { return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id)).orElseThrow(() -> new IllegalStateException("no block " + id)); }
    /** the game's own stand-in for a player, but one that other mods may send anything to */
    static ServerPlayer mock(GameTestHelper h) {
        var k = net.minecraft.server.network.CommonListenerCookie.createInitial(new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "test-mock-player"), false);
        ServerPlayer p = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), k.gameProfile(), k.clientInformation()) { @Override public boolean isSpectator() { return false; } @Override public boolean isCreative() { return true; } };
        var c = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND); new io.netty.channel.embedded.EmbeddedChannel(c); net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(c); h.getLevel().getServer().getPlayerList().placeNewPlayer(c, p, k); return p;
    }
    static ServerPlayer player(GameTestHelper h) { ServerPlayer p = mock(h); p.setGameMode(GameType.SURVIVAL); Vec3 at = h.absoluteVec(new Vec3(6.5, 3, 11.5)); p.moveTo(at.x, at.y, at.z, 0, 0); p.getInventory().clearContent(); return p; }
    static HeartBE heart(GameTestHelper h) { for (BlockPos q : BlockPos.betweenClosed(AT.offset(-2, 0, -2), AT.offset(2, 4, 2))) h.setBlock(q, Blocks.AIR); for (int n = 0; n < 24; n++) h.setBlock(HeartBE.tile(AT, n), Conjunction.TILE.get()); h.setBlock(AT, Conjunction.HEART.get()); HeartBE b = h.getBlockEntity(AT); b.orbits = 3; b.missing = 0; b.formed = true; return b; }
    static void hours(HeartBE b, double n) { for (int t = 0; t < n * 72000; t += 200) b.grow(200); }
    /** a heart with plenty of iron in it */
    static HeartBE rich(GameTestHelper h) { HeartBE b = heart(h); b.stars.setItem(0, Star.stack("iron", 6)); hours(b, .3); b.stars.clearContent(); check(b.count(Items.IRON_INGOT) > 200, "iron to begin with"); return b; }
    static void place(GameTestHelper h, ServerPlayer p, String id, BlockPos at, Direction face) { ItemStack s = new ItemStack(item(id)); p.setItemInHand(InteractionHand.MAIN_HAND, s); BlockPos q = h.absolutePos(at); var r = s.useOn(new UseOnContext(p.level(), p, InteractionHand.MAIN_HAND, s, new BlockHitResult(Vec3.atCenterOf(q), face, q, false))); check(!h.getBlockState(at).isAir(), "couldn't place " + id + ": " + r); p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); }
    @SuppressWarnings({"unchecked", "rawtypes"}) static BlockState facing(String id, Direction d) { BlockState s = block(id).defaultBlockState(); for (var q : s.getProperties()) if ((q.getName().equals("direction") || q.getName().equals("facing"))) for (Object v : q.getPossibleValues()) if (v.toString().equalsIgnoreCase(d.getName()) || v instanceof net.minecraft.util.StringRepresentable n && n.getSerializedName().equals(d.getName())) return s.setValue((net.minecraft.world.level.block.state.properties.Property) q, (Comparable) v); throw new IllegalStateException(id + " has no facing: " + s); }
    static int sum(IItemHandler i, Item what) { int n = 0; if (i != null) for (int k = 0; k < i.getSlots(); k++) if (i.getStackInSlot(k).is(what)) n += i.getStackInSlot(k).getCount(); return n; }
    static IItemHandler items(GameTestHelper h, BlockPos at, Direction d) { return h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(at), d); }
    /** done once some iron has left the heart and exactly that much is on the other side */
    static void arrives(GameTestHelper h, HeartBE b, long before, Supplier<Integer> there, String who) { h.succeedWhen(() -> { long left = before - b.count(Items.IRON_INGOT); h.assertTrue(left > 0, who + " took nothing"); int n = there.get(); h.assertTrue(n == left, who + ": " + left + " left the heart, " + n + " arrived"); say(who + " took " + left + " iron"); }); }

    // ---------- the star farm and what empties it
    @GameTest(template = "arena", timeoutTicks = 300) public static void hopperUnderATile(GameTestHelper h) { HeartBE b = rich(h); long n = b.count(Items.IRON_INGOT); BlockPos q = AT.offset(-2, -1, -2); h.setBlock(q, Blocks.HOPPER); arrives(h, b, n, () -> sum(items(h, q, null), Items.IRON_INGOT), "a hopper"); }
    @GameTest(template = "arena", timeoutTicks = 300) public static void pipezItems(GameTestHelper h) {
        if (without(h, "pipez")) return; HeartBE b = rich(h); long n = b.count(Items.IRON_INGOT); ServerPlayer p = player(h); h.setBlock(OUT.east(), Blocks.BARREL); place(h, p, "pipez:item_pipe", OUT, Direction.UP); extract(h, OUT, Direction.WEST);
        arrives(h, b, n, () -> sum(items(h, OUT.east(), null), Items.IRON_INGOT), "Pipez");
    }
    static void extract(GameTestHelper h, BlockPos at, Direction d) { try { Block k = h.getBlockState(at).getBlock(); k.getClass().getMethod("setExtracting", Level.class, BlockPos.class, Direction.class, boolean.class).invoke(k, h.getLevel(), h.absolutePos(at), d, true); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); } }
    @GameTest(template = "arena", timeoutTicks = 300) public static void pipezWater(GameTestHelper h) {
        if (without(h, "pipez") || without(h, "mekanism")) return; HeartBE b = heart(h); b.water.fill(new FluidStack(Fluids.WATER, 40_000), IFluidHandler.FluidAction.EXECUTE); ServerPlayer p = player(h); h.setBlock(OUT.east(), block("mekanism:ultimate_fluid_tank")); place(h, p, "pipez:fluid_pipe", OUT, Direction.UP); extract(h, OUT, Direction.WEST);
        h.succeedWhen(() -> { int left = 40_000 - b.water.getFluidAmount(); h.assertTrue(left > 0, "no water taken"); var t = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, h.absolutePos(OUT.east()), Direction.UP); h.assertTrue(t != null && t.getFluidInTank(0).getAmount() == left, "water lost: " + left + " / " + (t == null ? null : t.getFluidInTank(0))); say("Pipez took " + left + " mB of water into a Mekanism tank"); });
    }
    @GameTest(template = "arena", timeoutTicks = 400) public static void refinedStorage(GameTestHelper h) {
        if (without(h, "refinedstorage")) return; HeartBE b = rich(h); long n = b.count(Items.IRON_INGOT); h.setBlock(OUT.east(), block("refinedstorage:creative_storage_block")); h.setBlock(OUT.east().south(), block("refinedstorage:creative_controller")); h.setBlock(OUT, facing("refinedstorage:importer", Direction.WEST));
        h.succeedWhen(() -> { long left = n - b.count(Items.IRON_INGOT); h.assertTrue(left > 0, "Refined Storage took nothing"); say("Refined Storage took " + left + " iron"); });
    }
    @GameTest(template = "arena", timeoutTicks = 500) public static void appliedEnergistics(GameTestHelper h) throws Exception {
        if (without(h, "ae2")) return; HeartBE b = rich(h); long n = b.count(Items.IRON_INGOT); ServerPlayer p = player(h); h.setBlock(OUT.east().south(), block("ae2:creative_energy_cell")); h.setBlock(OUT.east(), block("ae2:drive"));
        IItemHandler cells = items(h, OUT.east(), Direction.UP); check(cells != null && ItemHandlerHelper.insertItem(cells, new ItemStack(item("ae2:item_storage_cell_64k")), false).isEmpty(), "a cell in the drive");
        Class<?> part = Class.forName("appeng.api.parts.IPartItem"); var set = Class.forName("appeng.api.parts.PartHelper").getMethod("setPart", net.minecraft.server.level.ServerLevel.class, BlockPos.class, Direction.class, Player.class, part); BlockPos q = h.absolutePos(OUT);
        check(set.invoke(null, h.getLevel(), q, null, p, item("ae2:fluix_glass_cable")) != null, "cable"); check(set.invoke(null, h.getLevel(), q, Direction.WEST, p, item("ae2:import_bus")) != null, "import bus");
        h.succeedWhen(() -> { long left = n - b.count(Items.IRON_INGOT); h.assertTrue(left > 0, "AE2 took nothing"); say("AE2 took " + left + " iron"); });
    }
    @GameTest(template = "arena", timeoutTicks = 300) public static void createChute(GameTestHelper h) { if (without(h, "create")) return; HeartBE b = rich(h); long n = b.count(Items.IRON_INGOT); BlockPos q = AT.offset(-2, -1, -2); h.setBlock(q.below(), Blocks.BARREL); h.setBlock(q, block("create:chute")); arrives(h, b, n, () -> sum(items(h, q.below(), null), Items.IRON_INGOT), "a Create chute"); }
    /** the whole way: two altars, one star, one flare, by the game's own ticks */
    @GameTest(template = "arena", timeoutTicks = 900) public static void fromIronToAFlare(GameTestHelper h) {
        ServerPlayer p = player(h); BlockPos c = new BlockPos(1, 2, 1); h.setBlock(c, Conjunction.COLLIDER.get()); ColliderBE k = h.getBlockEntity(c); k.c.setItem(0, new ItemStack(Items.IRON_INGOT, 64)); k.c.setItem(1, new ItemStack(Conjunction.CATALYSTS.get(0).get())); HeartBE b = heart(h);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(k.c.getItem(2).getCount() == 2, "two stars collided")).thenExecute(() -> { ItemStack two = k.c.removeItem(2, 2); check(two.getCount() == 2, "taken"); k.c.setItem(1, ItemStack.EMPTY); k.c.setItem(0, two); }).thenWaitUntil(() -> h.assertTrue(Star.of(k.c.getItem(2)) != null, "two stars made one"))
            .thenExecute(() -> { ItemStack s = k.c.removeItem(2, 1); eq(2, Star.of(s).rank(), "rank"); p.setItemInHand(InteractionHand.MAIN_HAND, s); BlockPos q = h.absolutePos(AT); p.gameMode.useItemOn(p, p.level(), s, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(q), Direction.UP, q, false)); check(s.isEmpty() && b.star(0) != null, "it is on the first orbit"); b.grown[0] = .97; })
            .thenWaitUntil(() -> h.assertTrue(b.count(Items.IRON_INGOT) > 0, "it flared")).thenExecute(() -> say("a White star of iron flared: " + b.count(Items.IRON_INGOT) + " iron")).thenSucceed();
    }
    /** whether everything we make still has a recipe of its own among all those of the pack */
    @GameTest(template = "arena", timeoutTicks = 400) public static void noRecipeIsShared(GameTestHelper h) {
        var m = h.getLevel().getRecipeManager(); var reg = h.getLevel().registryAccess(); int n = 0; List<String> bad = new ArrayList<>(); Set<String> ours = Set.of("conjunction", "drifterpacks", "starhewn");
        for (var r : m.getAllRecipesFor(RecipeType.CRAFTING)) { if (!ours.contains(r.id().getNamespace())) continue; n++; CraftingInput in;
            List<ItemStack> l = new ArrayList<>(); for (Ingredient i : r.value().getIngredients()) l.add(i.isEmpty() ? ItemStack.EMPTY : i.getItems().length == 0 ? new ItemStack(Items.BARRIER) : i.getItems()[0].copyWithCount(1));
            if (r.value() instanceof ShapedRecipe s) in = CraftingInput.of(s.getWidth(), s.getHeight(), l); else { while (l.size() < 9) l.add(ItemStack.EMPTY); in = CraftingInput.of(3, 3, l); }
            var all = m.getRecipesFor(RecipeType.CRAFTING, in, h.getLevel()); if (all.size() != 1) bad.add(r.id() + " -> " + all.stream().map(x -> x.id() + "=" + x.value().getResultItem(reg)).toList()); else if (!ours.contains(BuiltInRegistries.ITEM.getKey(all.getFirst().value().assemble(in, reg).getItem()).getNamespace())) bad.add(r.id() + " makes " + all.getFirst().value().assemble(in, reg)); }
        say(n + " recipes checked"); check(bad.isEmpty(), "" + bad); h.succeed();
    }

    // ---------- the packs
    static ItemStack pack(Tier t) { ItemStack s = new ItemStack(Drifter.pack(t)); if (t.power > 0) s.set(Drifter.POWER.get(), t.power); return s; }
    static PackMenu open(ServerPlayer p, ItemStack s) { if (!p.getInventory().contains(s)) p.getInventory().setItem(35, s); Store st = Store.of(p.server, s); PackMenu m = new PackMenu(7, p.getInventory(), st, ((PackItem) s.getItem()).tier, s.get(Drifter.ID.get()), p); p.containerMenu = m; return m; }
    static Map<String, Long> all(Store s) { Map<String, Long> m = new TreeMap<>(); for (int i = 0; i < s.getContainerSize(); i++) if (!s.getItem(i).isEmpty()) m.merge(s.getItem(i).getItemHolder().getRegisteredName() + s.getItem(i).getComponentsPatch(), (long) s.getItem(i).getCount(), Long::sum); return m; }

    /** every item of every mod goes in, is written to the disk, comes back and comes out the same; and none of them upsets feeding or charging */
    @GameTest(template = "arena", timeoutTicks = 2000) public static void everyItemThereIs(GameTestHelper h) {
        ServerPlayer p = player(h); var reg = h.getLevel().registryAccess(); List<String> bad = new ArrayList<>(); List<ItemStack> batch = new ArrayList<>(); int n = 0, food = 0, power = 0;
        for (Item i : BuiltInRegistries.ITEM) {
            ItemStack s = i.getDefaultInstance(); if (s.isEmpty() || !Store.fits(s)) continue; n++; String id = String.valueOf(BuiltInRegistries.ITEM.getKey(i)); s = s.copyWithCount(s.getMaxStackSize() == 1 ? 1 : s.getMaxStackSize() * 64);
            try { if (s.getFoodProperties(p) != null) food++; } catch (Throwable t) { bad.add(id + " food: " + t); }
            try { var e = s.copyWithCount(1).getCapability(Capabilities.EnergyStorage.ITEM); if (e != null && e.canReceive()) { power++; e.receiveEnergy(1000, false); } } catch (Throwable t) { bad.add(id + " power: " + t); }
            batch.add(s); if (batch.size() == 250) { round(batch, reg, bad); batch.clear(); }
        }
        round(batch, reg, bad); say(n + " items put in, saved and read again; " + food + " are food, " + power + " take power; wrong: " + bad.size() + " " + bad.stream().limit(25).toList()); check(bad.isEmpty(), bad.size() + " items: " + bad.stream().limit(12).toList()); h.succeed();
    }
    private static void round(List<ItemStack> in, net.minecraft.core.HolderLookup.Provider reg, List<String> bad) {
        Store s = new Store(Tier.BLACK_HOLE); for (ItemStack i : in) if (Store.fits(i) && !s.insert(i).isEmpty()) bad.add(i + " doesn't fit"); CompoundTag t = new CompoundTag(); try { t = s.save(t, reg); } catch (Throwable e) { for (ItemStack i : in) try { i.copyWithCount(1).save(reg); } catch (Throwable x) { bad.add(i + " save: " + x); } return; }
        Store r = Store.load(t, reg); for (int k = 0; k < s.getContainerSize(); k++) if (!ItemStack.matches(s.getItem(k), r.getItem(k))) bad.add(s.getItem(k) + " came back as " + r.getItem(k));
    }
    /** every liquid goes into a tank by bucket and out again */
    @GameTest(template = "arena", timeoutTicks = 600) public static void everyLiquidThereIs(GameTestHelper h) {
        ServerPlayer p = player(h); var reg = h.getLevel().registryAccess(); int n = 0, b = 0; List<String> bad = new ArrayList<>(); ItemStack s = pack(Tier.BLACK_HOLE); PackMenu m = open(p, s); Store st = m.store;
        for (Fluid f : BuiltInRegistries.FLUID) { if (f == Fluids.EMPTY || !f.isSource(f.defaultFluidState())) continue; n++; String id = String.valueOf(BuiltInRegistries.FLUID.getKey(f)); if (id.equals("immersiveengineering:potion") || id.equals("ironstar:coremelt") || id.equals("ironstar:sunmelt")) continue; var k = st.handler(0);   // potion without a potion is water; those melts take a Melt Bucket only
            FluidStack q = new FluidStack(f, 7000); if (k.fill(q, IFluidHandler.FluidAction.EXECUTE) != 7000) { bad.add(id + " doesn't go in"); continue; } Store r = Store.load(st.save(new CompoundTag(), reg), reg); if (!FluidStack.matches(r.tank(0), q)) bad.add(id + " came back as " + r.tank(0));
            if (f.getBucket() != Items.AIR && f.getBucket() != null) { b++; m.setCarried(new ItemStack(Items.BUCKET)); m.act("tank", 0); ItemStack full = m.getCarried(); if (!full.is(f.getBucket()) || st.tank(0).getAmount() != 6000) bad.add(id + " by bucket gave " + full + ", left " + st.tank(0).getAmount()); else { m.act("tank", 0); if (!m.getCarried().is(Items.BUCKET) || st.tank(0).getAmount() != 7000) bad.add(id + " back from " + full + " left " + m.getCarried() + ", " + st.tank(0).getAmount()); } m.setCarried(ItemStack.EMPTY); }
            k.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE); if (!st.tank(0).isEmpty()) bad.add(id + " stays"); }
        say(n + " liquids, " + b + " with a bucket; wrong: " + bad.size() + " " + bad.stream().limit(25).toList()); check(bad.isEmpty(), bad.size() + ": " + bad.stream().limit(12).toList()); h.succeed();
    }
    /** Inventory Tweaks can't sort more than a stack in a slot (its keys use our own sort, see ClientSetup), but should it try nothing may be lost */
    @GameTest(template = "arena") public static void inventoryTweaksSorts(GameTestHelper h) throws Exception {
        if (without(h, "invtweaks")) return; ServerPlayer p = player(h); ItemStack s = pack(Tier.BLACK_HOLE); PackMenu m = open(p, s); Store st = m.store; Random r = new Random(4); Item[] some = {Items.DIRT, Items.COBBLESTONE, Items.IRON_INGOT, Items.EGG, Items.DIAMOND_PICKAXE, Items.ENDER_PEARL, Items.OAK_LOG};
        for (int i = 0; i < 60; i++) { Item w = some[r.nextInt(some.length)]; st.setItem(r.nextInt(270), new ItemStack(w, w.getDefaultMaxStackSize() == 1 ? 1 : 1 + r.nextInt(w.getDefaultMaxStackSize() * 64))); } st.plugs[0] = new ItemStack(Drifter.plug(PlugItem.Kind.TANK, 2)); st.core(new ItemStack(item("starwrought:black_hole_singularity"))); var before = all(st);
        Comparator<ItemStack> by = Comparator.comparingInt(x -> Item.getId(x.getItem())); try { Class.forName("invtweaks.util.Sorting").getMethod("executeSort", Player.class, boolean.class, String.class, Comparator.class).invoke(null, p, false, "com.daworld.drifter.client.PackScreen", by); } catch (java.lang.reflect.InvocationTargetException x) { say("Inventory Tweaks gives up by itself: " + x.getCause()); }
        List<String> loose = p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(6)).stream().map(x -> x.getItem().toString()).toList(); say("after Inventory Tweaks: " + all(st) + " plug " + st.plugs[0] + " core " + st.core() + " carried " + m.getCarried() + " on the floor " + loose);
        eq(before, all(st), "what is in the pack"); check(!st.plugs[0].isEmpty() && !st.core().isEmpty(), "plug-in and singularity"); h.succeed();
    }
    /** a pack in another mod's bag, and that bag in the pack: both would be gone */
    @GameTest(template = "arena") public static void neverInsideItself(GameTestHelper h) {
        List<String> bad = new ArrayList<>(); int n = 0; for (Item i : BuiltInRegistries.ITEM) { if (i instanceof PackItem || i.getDescriptionId().endsWith("trash_can")) continue; ItemStack s = i.getDefaultInstance(); if (s.isEmpty()) continue; IItemHandler c; try { c = s.getCapability(Capabilities.ItemHandler.ITEM); if (c == null || c.getSlots() == 0) continue; n++; ItemStack p = pack(Tier.DIAMOND); Store.of(h.getLevel().getServer(), p); if (!ItemHandlerHelper.insertItem(c, p, false).isEmpty()) continue; if (Store.fits(s)) bad.add(String.valueOf(BuiltInRegistries.ITEM.getKey(i))); } catch (Throwable t) { say(i + " can't be asked: " + t); } }
        say(n + " bags of other mods; these take a pack and still fit in one: " + bad); check(bad.isEmpty(), "a pack can end up inside itself through " + bad); h.succeed();
    }
    /** beaming to the chests of other mods loses and doubles nothing */
    @GameTest(template = "arena", timeoutTicks = 200) public static void beamToOthers(GameTestHelper h) {
        ServerPlayer p = player(h); List<String> bad = new ArrayList<>(); int at = 0; String[] to = {"minecraft:barrel", "sophisticatedstorage:barrel", "functionalstorage:oak_1", "mekanism:basic_bin", "mekanism:personal_chest", "enderstorage:ender_chest", "refinedstorage:interface", "ae2:interface", "industrialforegoing:common_black_hole_unit", "dimstorage:dimensional_chest"};
        for (String id : to) { if (BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id)).isEmpty()) { say("no " + id); continue; } BlockPos q = new BlockPos(1 + at % 6 * 2, 2, 1 + at / 6 * 2); at++; h.setBlock(q, block(id)); IItemHandler c = items(h, q, Direction.UP); if (c == null) { say(id + " has no way in from above"); continue; }
            ItemStack s = pack(Tier.BLACK_HOLE); p.getInventory().clearContent(); PackMenu m = open(p, s); m.store.insert(new ItemStack(Items.COBBLESTONE, 3000)); m.store.link = GlobalPos.of(p.level().dimension(), h.absolutePos(q)); m.store.side = Direction.UP; int was = sum(c, Items.COBBLESTONE); m.act("beam", 0); int in = sum(items(h, q, Direction.UP), Items.COBBLESTONE) - was, left = 0; for (int i = 0; i < m.store.getContainerSize(); i++) left += m.store.getItem(i).getCount();
            say(id + ": " + in + " in, " + left + " left"); if (in + left != 3000 || in == 0 && was == 0) bad.add(id + " got " + in + ", left " + left); }
        check(bad.isEmpty(), "" + bad); h.succeed();
    }
    /** the pack linked by hand to an ME Interface, as a block and as a part on a cable, on a network with power and a drive: it all lands in the drive */
    @GameTest(template = "arena", timeoutTicks = 600) public static void beamToAppliedEnergistics(GameTestHelper h) throws Exception { if (without(h, "ae2")) return; toNetwork(h, false, false); }
    @GameTest(template = "arena", timeoutTicks = 600) public static void beamToAnInterfaceOnACable(GameTestHelper h) throws Exception { if (without(h, "ae2")) return; toNetwork(h, true, false); }
    /** and the same while the pack stands on the ground */
    @GameTest(template = "arena", timeoutTicks = 600) public static void beamFromTheGround(GameTestHelper h) throws Exception { if (without(h, "ae2")) return; toNetwork(h, false, true); }
    private static void toNetwork(GameTestHelper h, boolean part, boolean ground) throws Exception {
        ServerPlayer p = player(h); BlockPos at = new BlockPos(5, 2, 5), drive = at.east(); h.setBlock(drive, block("ae2:drive")); h.setBlock(drive.south(), block("ae2:creative_energy_cell")); check(ItemHandlerHelper.insertItem(items(h, drive, Direction.UP), new ItemStack(item("ae2:item_storage_cell_64k")), false).isEmpty(), "a cell in the drive");
        if (!part) h.setBlock(at, block("ae2:interface")); else { Class<?> c = Class.forName("appeng.api.parts.IPartItem"); var set = Class.forName("appeng.api.parts.PartHelper").getMethod("setPart", net.minecraft.server.level.ServerLevel.class, BlockPos.class, Direction.class, Player.class, c); BlockPos q = h.absolutePos(at); check(set.invoke(null, h.getLevel(), q, null, p, item("ae2:fluix_glass_cable")) != null, "cable"); check(set.invoke(null, h.getLevel(), q, Direction.WEST, p, item("ae2:cable_interface")) != null, "interface"); }
        ItemStack s = pack(Tier.BLACK_HOLE); Store st = Store.of(p.server, s); st.insert(new ItemStack(Items.COBBLESTONE, 3000)); st.insert(new ItemStack(Items.DIAMOND, 200)); Direction face = part ? Direction.WEST : Direction.UP; String who = ground ? "From the ground" : part ? "Interface on a cable" : "Interface block"; int[] n = {0}; PackMenu[] w = {null};
        h.runAfterDelay(40, () -> {
            p.setItemInHand(InteractionHand.MAIN_HAND, s); p.setShiftKeyDown(true); BlockPos q = h.absolutePos(at); Vec3 hit = Vec3.atCenterOf(q).add(face.getStepX() * .45, face.getStepY() * .45, 0); p.gameMode.useItemOn(p, p.level(), s, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, q, false)); p.setShiftKeyDown(false);
            check(st.link != null, who + ": not linked"); w[0] = ground ? standing(h, p, s, new BlockPos(5, 2, 8)) : open(p, s);
        });
        h.onEachTick(() -> { if (w[0] == null || h.getTick() % 20 != 0 || st.isEmpty()) return; w[0].act("beam", 0); n[0]++; int left = 0; for (int i = 0; i < st.getContainerSize(); i++) left += st.getItem(i).getCount(); say(who + ", beam " + n[0] + ": " + left + " left in the pack, " + stored(h, drive)); });
        h.succeedWhen(() -> { h.assertTrue(n[0] > 0 && st.isEmpty(), who + ": the pack isn't empty"); String in = stored(h, drive); h.assertTrue(in.contains("cobblestone x3000") && in.contains("diamond x200"), who + ": the drive holds " + in); });
    }
    /** puts the pack in the hand on the floor there and opens it by a click */
    static PackMenu standing(GameTestHelper h, ServerPlayer p, ItemStack s, BlockPos at) {
        h.setBlock(at, Blocks.AIR); h.setBlock(at.below(), Blocks.STONE); Vec3 by = h.absoluteVec(new Vec3(at.getX() + .5, at.getY(), at.getZ() + 2.5)); p.moveTo(by.x, by.y, by.z, 180, 0); p.setItemInHand(InteractionHand.MAIN_HAND, s); BlockPos q = h.absolutePos(at); p.setShiftKeyDown(true); p.gameMode.useItemOn(p, p.level(), s, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(q.below()).add(0, .5, 0), Direction.UP, q.below(), false)); p.setShiftKeyDown(false); check(h.getLevel().getBlockEntity(q) instanceof com.daworld.drifter.PackBE, "not put down");
        p.gameMode.useItemOn(p, p.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(q), Direction.UP, q, false)); check(p.containerMenu instanceof PackMenu, "didn't open"); return (PackMenu) p.containerMenu;
    }
    /** a pipe takes from one pack on the ground and puts it in another */
    @GameTest(template = "arena", timeoutTicks = 300) public static void pipezBetweenPacks(GameTestHelper h) {
        if (without(h, "pipez")) return; ServerPlayer p = player(h); ItemStack a = pack(Tier.IRON), z = pack(Tier.BLACK_HOLE); Store from = Store.of(p.server, a), to = Store.of(p.server, z); to.pull = false; from.insert(new ItemStack(Items.IRON_INGOT, 40)); BlockPos q = new BlockPos(4, 2, 5); standing(h, p, a, q); p.closeContainer(); standing(h, p, z, q.east(2)); p.closeContainer();
        place(h, p, "pipez:item_pipe", q.east(), Direction.UP); extract(h, q.east(), Direction.WEST);
        h.succeedWhen(() -> { int n = to.countItem(Items.IRON_INGOT); h.assertTrue(n + from.countItem(Items.IRON_INGOT) == 40, "iron lost or doubled: " + n + " there, " + from.countItem(Items.IRON_INGOT) + " here"); h.assertTrue(n == 40, "Pipez moved " + n + " of 40"); say("Pipez moved 40 iron from pack to pack"); });
    }
    /** what the network that this block is on has stored */
    private static String stored(GameTestHelper h, BlockPos at) {
        try { Object be = h.getBlockEntity(at), node = Class.forName("appeng.me.helpers.IGridConnectedBlockEntity").getMethod("getMainNode").invoke(be), grid = Class.forName("appeng.api.networking.IManagedGridNode").getMethod("getGrid").invoke(node); if (grid == null) return "no network";
            Object ss = Class.forName("appeng.api.networking.IGrid").getMethod("getStorageService").invoke(grid), inv = Class.forName("appeng.api.networking.storage.IStorageService").getMethod("getInventory").invoke(ss), all = Class.forName("appeng.api.storage.MEStorage").getMethod("getAvailableStacks").invoke(inv); StringBuilder o = new StringBuilder();
            for (Object e : (Iterable<?>) all) { var k = e.getClass().getMethod("getKey"); var v = e.getClass().getMethod("getLongValue"); k.setAccessible(true); v.setAccessible(true); Object key = k.invoke(e); o.append(Class.forName("appeng.api.stacks.AEKey").getMethod("getId").invoke(key)).append(" x").append(v.invoke(e)).append(' '); } return o.isEmpty() ? "nothing in the network" : o.toString();
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }
    /** a Black Hole Singularity charges what other mods make, and the other mods' player ticks run with a pack on */
    @GameTest(template = "arena") public static void chargesOthers(GameTestHelper h) {
        if (without(h, "mekanism")) return; ServerPlayer p = player(h); ItemStack s = pack(Tier.BLACK_HOLE); Store st = Store.of(p.server, s); st.core(new ItemStack(item("starwrought:black_hole_singularity"))); p.getInventory().setItem(9, s); int at = 10; List<ItemStack> l = new ArrayList<>();
        for (String id : new String[]{"mekanism:energy_tablet", "powah:battery_basic", "fluxnetworks:flux_dust", "enderio:energized_alloy_ingot", "industrialforegoing:infinity_drill", "ae2:portable_item_cell_1k"}) { Item i = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).orElse(null); if (i == null) continue; ItemStack q = new ItemStack(i); p.getInventory().setItem(at++, q); l.add(q); }
        for (int t = 0; t < 200; t++) { p.tickCount++; NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(p)); } int any = 0; for (ItemStack q : l) { var e = q.getCapability(Capabilities.EnergyStorage.ITEM); if (e != null) { say(q + " holds " + e.getEnergyStored()); if (e.getEnergyStored() > 0) any++; } } check(any > 0, "nothing was charged"); h.succeed();
    }
    /** Auto Feed with the food of the whole pack: nothing breaks and hunger goes up */
    @GameTest(template = "arena", timeoutTicks = 400) public static void eatsEverything(GameTestHelper h) {
        ServerPlayer p = player(h); ItemStack s = pack(Tier.BLACK_HOLE); Store st = Store.of(p.server, s); st.plugs[0] = new ItemStack(Drifter.plug(PlugItem.Kind.FEED, 3)); p.getInventory().setItem(9, s); int n = 0, ate = 0; List<String> bad = new ArrayList<>(), odd = new ArrayList<>();
        for (Item i : BuiltInRegistries.ITEM) { ItemStack f = i.getDefaultInstance(); if (f.isEmpty() || f.getFoodProperties(p) == null || !Store.fits(f)) continue; n++; for (int k = 0; k < st.getContainerSize(); k++) st.setItem(k, ItemStack.EMPTY); st.setItem(0, f); p.getFoodData().setFoodLevel(4); p.setHealth(10);
            try { while (++p.tickCount % 20 != 0) { } NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(p)); if (p.getFoodData().getFoodLevel() > 4) { ate++; if (st.getItem(0).is(i) && st.getItem(0).getCount() >= f.getCount() && !st.getItem(0).isEmpty() && f.getMaxStackSize() > 1) odd.add(BuiltInRegistries.ITEM.getKey(i) + " isn't used up"); } } catch (Throwable t) { bad.add(BuiltInRegistries.ITEM.getKey(i) + ": " + t); } p.removeAllEffects(); }
        say(n + " foods, " + ate + " eaten by themselves; errors " + bad.stream().limit(12).toList() + " odd " + odd.stream().limit(20).toList()); check(bad.isEmpty(), "" + bad.stream().limit(8).toList()); check(ate > n / 2, "only " + ate + " of " + n); h.succeed();
    }
}
