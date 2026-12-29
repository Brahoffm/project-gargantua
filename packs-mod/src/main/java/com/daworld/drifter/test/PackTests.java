package com.daworld.drifter.test;

import com.daworld.drifter.*;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/** Headless checks of the packs: nothing put in is ever lost or doubled, and every power does what its words say. */
@GameTestHolder(Drifter.MODID)
@PrefixGameTestTemplate(false)
public final class PackTests {
    /** the game's own stand-in for a player, but one that other mods may send anything to */
    static ServerPlayer mock(GameTestHelper h) {
        var k = net.minecraft.server.network.CommonListenerCookie.createInitial(new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "test-mock-player"), false);
        ServerPlayer p = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), k.gameProfile(), k.clientInformation()) { @Override public boolean isSpectator() { return false; } @Override public boolean isCreative() { return true; } };
        var c = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND); new io.netty.channel.embedded.EmbeddedChannel(c); net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(c); h.getLevel().getServer().getPlayerList().placeNewPlayer(c, p, k); return p;
    }
    static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p = mock(h); p.setGameMode(GameType.SURVIVAL); Vec3 at = h.absoluteVec(new Vec3(12.5, 2, 12.5)); p.moveTo(at.x, at.y, at.z, 0, 0); p.getInventory().clearContent(); return p;
    }
    static ItemStack pack(Tier t) { return new ItemStack(Drifter.pack(t)); }
    static ItemStack plug(PlugItem.Kind k, int l) { return new ItemStack(Drifter.plug(k, l)); }
    static ItemStack sing(String id) { Item i = BuiltInRegistries.ITEM.get(ResourceLocation.parse("starwrought:" + id)); if (i == Items.AIR) throw new IllegalStateException("no " + id); return new ItemStack(i); }
    static Store store(ServerPlayer p, ItemStack s) { return Store.of(p.server, s); }
    /** gives the pack to the player and opens it */
    static PackMenu open(ServerPlayer p, ItemStack s) { if (!p.getInventory().contains(s)) p.getInventory().setItem(35, s); PackMenu m = new PackMenu(7, p.getInventory(), store(p, s), ((PackItem) s.getItem()).tier, s.get(Drifter.ID.get()), p); p.containerMenu = m; return m; }
    static void check(GameTestHelper h, boolean ok, String what) { if (!ok) h.fail(what); }
    static void eq(GameTestHelper h, Object want, Object got, String what) { check(h, want.equals(got), what + ": wanted " + want + ", got " + got); }
    static int in(Store s, Item i) { int n = 0; for (int k = 0; k < s.getContainerSize(); k++) if (s.getItem(k).is(i)) n += s.getItem(k).getCount(); return n; }
    static int has(ServerPlayer p, Item i) { return p.getInventory().countItem(i); }
    /** lets this many ticks pass for the player alone */
    static void ticks(ServerPlayer p, int n) { for (int i = 0; i < n; i++) { p.tickCount++; NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(p)); } }

    @GameTest(template = "arena", timeoutTicks = 40) public static void sizes(GameTestHelper h) {
        int[] stacks = {1, 1, 1, 1, 1, 2, 4, 8, 16, 64}, sockets = {1, 1, 2, 2, 3, 3, 4, 4, 5, 5}; ServerPlayer p = player(h);
        for (Tier t : Tier.ALL) {
            int k = t.ordinal(); eq(h, 27 * (k + 1), t.slots(), t + " slots"); eq(h, stacks[k], t.stacks, t + " stacks"); eq(h, sockets[k], t.sockets, t + " sockets"); ItemStack s = pack(t); Store st = store(p, s);
            int all = t.slots() * 64 * t.stacks; ItemStack left = st.insert(new ItemStack(Items.STONE, all + 5)); eq(h, 5, left.getCount(), t + " full of stone, left over"); eq(h, all, in(st, Items.STONE), t + " stone inside"); eq(h, t.slots(), st.used(), t + " slots used"); eq(h, 1, st.most(new ItemStack(Items.DIAMOND_SWORD)), "swords in a slot");
        }
        h.succeed();
    }

    /** thousands of random clicks of every kind: the sum of all things stays the same, and no more than a stack gets out in one piece */
    @GameTest(template = "arena", timeoutTicks = 100) public static void randomClicks(GameTestHelper h) {
        Item[] kinds = {Items.STONE, Items.DIAMOND, Items.ENDER_PEARL, Items.IRON_SWORD}; Random r = new Random(4);
        for (Tier t : new Tier[]{Tier.LEATHER, Tier.NIGHTSTEEL, Tier.BLACK_HOLE}) {
            ServerPlayer p = player(h); ItemStack s = pack(t); PackMenu m = open(p, s); Store st = m.store; for (int i = 0; i < 12; i++) st.insert(new ItemStack(kinds[i % 3], 300)); for (int i = 0; i < 6; i++) st.insert(new ItemStack(Items.IRON_SWORD)); for (int i = 0; i < 9; i++) p.getInventory().setItem(i, new ItemStack(kinds[i % 4], i % 4 == 3 ? 1 : 1 + r.nextInt(16)));
            int[] want = new int[4]; for (int k = 0; k < 4; k++) want[k] = in(st, kinds[k]) + has(p, kinds[k]);
            for (int n = 0; n < 6000; n++) {
                ClickType c = ClickType.values()[r.nextInt(7)]; if (c == ClickType.THROW || c == ClickType.CLONE) continue; int at = r.nextInt(3) == 0 ? m.own() + r.nextInt(36) : r.nextInt(8) == 0 ? r.nextInt(m.own()) : r.nextInt(30);
                if (c == ClickType.QUICK_CRAFT) { int kind = r.nextInt(2); m.clicked(-999, net.minecraft.world.inventory.AbstractContainerMenu.getQuickcraftMask(0, kind), c, p); for (int q = 0; q < 1 + r.nextInt(5); q++) m.clicked(r.nextInt(30), net.minecraft.world.inventory.AbstractContainerMenu.getQuickcraftMask(1, kind), c, p); m.clicked(-999, net.minecraft.world.inventory.AbstractContainerMenu.getQuickcraftMask(2, kind), c, p); }
                else m.clicked(at, c == ClickType.SWAP ? r.nextInt(10) == 9 ? 40 : r.nextInt(9) : r.nextInt(2), c, p);
                if (r.nextInt(200) == 0) m.act("sort", 0);
                check(h, m.getCarried().getCount() <= m.getCarried().getMaxStackSize(), t + ": " + m.getCarried() + " on the pointer after " + c); for (int i = 0; i < 41; i++) { ItemStack q = p.getInventory().getItem(i); check(h, q.getCount() <= q.getMaxStackSize(), t + ": " + q + " in the inventory after " + c); }
                for (int k = 0; k < 4; k++) { int got = in(st, kinds[k]) + has(p, kinds[k]) + (m.getCarried().is(kinds[k]) ? m.getCarried().getCount() : 0); check(h, got == want[k], t + ": " + kinds[k] + " after " + c + " on " + at + ": wanted " + want[k] + ", got " + got); }
                check(h, m.stillValid(p), t + ": the pack was moved while open by " + c);
            }
            for (int i = 0; i < st.getContainerSize(); i++) check(h, st.getItem(i).getCount() <= Math.max(1, st.most(st.getItem(i))), t + ": too many in slot " + i); m.setCarried(ItemStack.EMPTY); m.removed(p);
        }
        h.succeed();
    }

    /** the client works out the same as the server from the same clicks */
    @GameTest(template = "arena", timeoutTicks = 40) public static void bigStacks(GameTestHelper h) {
        ServerPlayer p = player(h); PackMenu m = open(p, pack(Tier.BLACK_HOLE)); Store s = m.store; s.setItem(0, new ItemStack(Items.STONE, 4096));
        m.clicked(0, 0, ClickType.PICKUP, p); eq(h, 64, m.getCarried().getCount(), "taken with a click"); eq(h, 4032, s.getItem(0).getCount(), "left"); m.clicked(0, 0, ClickType.PICKUP, p); eq(h, 4096, s.getItem(0).getCount(), "put back"); m.clicked(0, 1, ClickType.PICKUP, p); eq(h, 32, m.getCarried().getCount(), "taken with a right-click"); m.clicked(0, 0, ClickType.PICKUP, p);
        m.setCarried(new ItemStack(Items.DIRT, 3)); m.clicked(0, 0, ClickType.PICKUP, p); eq(h, 3, m.getCarried().getCount(), "another thing on a big stack"); check(h, m.getCarried().is(Items.DIRT), "the big stack jumped onto the pointer"); m.setCarried(ItemStack.EMPTY);
        m.clicked(0, 0, ClickType.QUICK_MOVE, p); eq(h, 64, has(p, Items.STONE), "one shift-click"); m.clicked(0, 3, ClickType.SWAP, p); eq(h, 128, has(p, Items.STONE), "with a number key"); eq(h, 4096 - 128, in(s, Items.STONE), "left in the pack");
        m.clicked(0, 1, ClickType.THROW, p); eq(h, 4096 - 192, in(s, Items.STONE), "after throwing a stack"); int out = h.getLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(4)).stream().filter(i -> i.getItem().is(Items.STONE)).mapToInt(i -> i.getItem().getCount()).sum(); eq(h, 64, out, "on the ground");
        p.getInventory().setItem(20, new ItemStack(Items.EGG, 16)); m.clicked(m.own() + 11, 0, ClickType.QUICK_MOVE, p); eq(h, 16, in(s, Items.EGG), "eggs put in"); eq(h, 16 * 64, s.most(new ItemStack(Items.EGG)), "eggs in a slot"); h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40) public static void keptInTheWorld(GameTestHelper h) {
        ServerPlayer p = player(h); var reg = h.getLevel().registryAccess(); Store s = store(p, pack(Tier.BLACK_HOLE)); ItemStack named = new ItemStack(Items.DIAMOND_SWORD); named.set(DataComponents.CUSTOM_NAME, Component.literal("Mine")); named.setDamageValue(7);
        s.setItem(3, new ItemStack(Items.STONE, 4096)); s.setItem(269, named.copy()); s.plugs[1] = plug(PlugItem.Kind.TRASH, 1); PlugItem.toggle(s.plugs[1], new ItemStack(Items.DIRT)); s.core(sing("cosmic_black_hole")); s.setItem(539, new ItemStack(Items.EMERALD, 5)); s.handler(1).fill(new FluidStack(Fluids.LAVA, 4_096_000), FluidAction.EXECUTE); s.xp = 1234; s.pull = false; s.link = GlobalPos.of(h.getLevel().dimension(), new BlockPos(1, 2, 3)); s.side = Direction.EAST;
        CompoundTag t = s.save(new CompoundTag(), reg); CompoundTag odd = new CompoundTag(); odd.putInt("at", 9); odd.putInt("n", 77); CompoundTag what = new CompoundTag(); what.putString("id", "gone_mod:thing"); what.putInt("count", 1); odd.put("what", what); t.getList("items", Tag.TAG_COMPOUND).add(odd);
        Store b = Store.load(t, reg); eq(h, 4096, b.getItem(3).getCount(), "stone"); check(h, ItemStack.matches(named, b.getItem(269)), "the named sword: " + b.getItem(269)); eq(h, 5, b.getItem(539).getCount(), "emeralds in the last slot"); eq(h, 540, b.capacity(), "slots"); eq(h, 4_096_000, b.tank(1).getAmount(), "lava"); eq(h, 1234, b.xp, "xp"); check(h, !b.pull, "pull is on again"); eq(h, s.link, b.link, "link"); eq(h, Direction.EAST, b.side, "side"); eq(h, 1, PlugItem.filter(b.plugs[1]).size(), "filter");
        ListTag again = b.save(new CompoundTag(), reg).getList("items", Tag.TAG_COMPOUND); check(h, again.toString().contains("gone_mod:thing") && again.toString().contains("77"), "a thing of a mod that is gone was thrown away"); h.succeed();
    }

    /** every recipe is there and works, and an upgrade keeps all that is inside */
    @GameTest(template = "arena", timeoutTicks = 40) public static void recipes(GameTestHelper h) {
        ServerPlayer p = player(h); var l = h.getLevel(); List<String> want = new ArrayList<>(); Drifter.PACKS.forEach(i -> want.add(i.getId().getPath())); Drifter.PLUGS.forEach(i -> want.add(i.getId().getPath())); eq(h, 22, want.size(), "things to make"); ItemStack last = ItemStack.EMPTY; java.util.UUID id = null;
        for (String n : want) {
            var r = l.getRecipeManager().byKey(Drifter.rl(n)).orElse(null); check(h, r != null && r.value() instanceof ShapedRecipe, "no recipe for " + n); ShapedRecipe s = (ShapedRecipe) r.value(); List<ItemStack> in = new ArrayList<>();
            for (var g : s.getIngredients()) { if (g.isEmpty()) { in.add(ItemStack.EMPTY); continue; } check(h, g.getItems().length > 0 && !g.hasNoItems(), n + ": nothing fits one of its places"); ItemStack q = g.getItems()[0].copy(); if (q.getItem() instanceof PackItem) q = last.copy(); in.add(q); }
            CraftingInput c = CraftingInput.of(s.getWidth(), s.getHeight(), in); var found = l.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, c, l).orElse(null); check(h, found != null && found.id().equals(Drifter.rl(n)), n + " makes " + (found == null ? "nothing" : found.id())); ItemStack out = s.assemble(c, l.registryAccess()); eq(h, n, BuiltInRegistries.ITEM.getKey(out.getItem()).getPath(), "result");
            if (!(out.getItem() instanceof PackItem k)) continue; if (id == null) { store(p, out).setItem(26, new ItemStack(Items.DIAMOND, 12)); id = out.get(Drifter.ID.get()); out.set(DataComponents.CUSTOM_NAME, Component.literal("Bag")); }
            eq(h, id, out.get(Drifter.ID.get()), n + ": the inside"); eq(h, 12, in(store(p, out), Items.DIAMOND), n + ": diamonds"); eq(h, k.tier.slots(), store(p, out).capacity(), n + ": slots after the upgrade"); eq(h, "Bag", out.getHoverName().getString(), n + ": name"); last = out;
        }
        h.succeed();
    }

    // ---------- put down in the world
    private static final BlockPos DOWN = new BlockPos(6, 2, 6);
    /** sneaks and uses what is in the hand on the top of the block below */
    static void useOn(GameTestHelper h, ServerPlayer p, BlockPos under) {
        BlockPos q = h.absolutePos(under); p.setShiftKeyDown(true); p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(q).add(0, .5, 0), Direction.UP, q, false)); p.setShiftKeyDown(false);
    }
    static void click(GameTestHelper h, ServerPlayer p, BlockPos at) { BlockPos q = h.absolutePos(at); p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(q), Direction.UP, q, false)); }
    static com.daworld.drifter.PackBE down(GameTestHelper h, ServerPlayer p, ItemStack s) {
        h.setBlock(DOWN, net.minecraft.world.level.block.Blocks.AIR); h.setBlock(DOWN.below(), net.minecraft.world.level.block.Blocks.STONE); Vec3 at = h.absoluteVec(new Vec3(6.5, 2, 8.5)); p.moveTo(at.x, at.y, at.z, 180, 0); p.getInventory().selected = 0; p.getInventory().setItem(0, s); useOn(h, p, DOWN.below());
        check(h, p.getMainHandItem().isEmpty(), "still in the hand: " + p.getMainHandItem()); check(h, h.getLevel().getBlockEntity(h.absolutePos(DOWN)) instanceof com.daworld.drifter.PackBE, "nothing was put down"); return (com.daworld.drifter.PackBE) h.getLevel().getBlockEntity(h.absolutePos(DOWN));
    }
    private static List<ItemEntity> packsLying(GameTestHelper h) { return h.getLevel().getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(h.absolutePos(DOWN)).inflate(4), i -> i.getItem().getItem() instanceof PackItem); }

    /** every tier: put down, used as a chest, saved, picked up, put down again and broken; it stays the same pack */
    @GameTest(template = "arena", timeoutTicks = 60) public static void putDown(GameTestHelper h) {
        for (Tier t : Tier.ALL) {
            ServerPlayer p = player(h); ItemStack s = pack(t); s.set(DataComponents.CUSTOM_NAME, Component.literal("Mine")); if (t.power > 0) s.set(Drifter.POWER.get(), 777); store(p, s).setItem(2, new ItemStack(Items.DIAMOND, 7)); store(p, s).pull = false; var id = s.get(Drifter.ID.get()); var be = down(h, p, s);
            click(h, p, DOWN); check(h, p.containerMenu instanceof PackMenu, t + ": didn't open"); PackMenu m = (PackMenu) p.containerMenu; eq(h, 7, in(m.store, Items.DIAMOND), t + ": diamonds in the window"); check(h, m.stillValid(p), t + ": the window closes at once");
            m.setCarried(new ItemStack(Items.EMERALD, 5)); m.clicked(5, 0, ClickType.PICKUP, p); m.act("sort", 0); Vec3 at = p.position(); p.moveTo(at.x + 30, at.y, at.z); check(h, !m.stillValid(p), t + ": open from far away"); p.moveTo(at.x, at.y, at.z); p.closeContainer(); eq(h, 5, in(be.store(), Items.EMERALD), t + ": emeralds put in");
            var reg = h.getLevel().registryAccess(); var again = new com.daworld.drifter.PackBE(be.getBlockPos(), be.getBlockState()); again.loadWithComponents(be.saveWithoutMetadata(reg), reg); check(h, ItemStack.matches(be.pack(), again.pack()), t + ": saved as " + again.pack());
            click(h, p, DOWN); m = (PackMenu) p.containerMenu; p.setShiftKeyDown(true); click(h, p, DOWN); p.setShiftKeyDown(false); ItemStack back = p.getMainHandItem(); eq(h, id, back.get(Drifter.ID.get()), t + ": picked up"); check(h, h.getBlockState(DOWN).isAir(), t + ": still there"); check(h, !m.stillValid(p), t + ": the window outlives the block"); p.closeContainer(); check(h, packsLying(h).isEmpty(), t + ": picked up and dropped too");
            eq(h, "Mine", back.getHoverName().getString(), t + ": name"); eq(h, t.power > 0 ? 777 : 0, PackItem.power(back), t + ": power"); eq(h, 2, back.get(Drifter.NOTE.get()).used(), t + ": slots in use on the tip");
            down(h, p, back); p.gameMode.destroyBlock(h.absolutePos(DOWN)); var out = packsLying(h); eq(h, 1, out.size(), t + ": packs on the ground after breaking it"); eq(h, id, out.get(0).getItem().get(Drifter.ID.get()), t + ": the broken one"); eq(h, 7, in(store(p, out.get(0).getItem()), Items.DIAMOND), t + ": diamonds after all that"); out.forEach(net.minecraft.world.entity.Entity::discard);
        }
        h.succeed();
    }
    /** in creative the game gives back what was used, but a pack is there only once */
    @GameTest(template = "arena", timeoutTicks = 60) public static void putDownInCreative(GameTestHelper h) {
        ServerPlayer p = player(h); p.setGameMode(GameType.CREATIVE); ItemStack s = pack(Tier.IRON); h.setBlock(DOWN, net.minecraft.world.level.block.Blocks.AIR); h.setBlock(DOWN.below(), net.minecraft.world.level.block.Blocks.STONE); Vec3 at = h.absoluteVec(new Vec3(6.5, 2, 8.5)); p.moveTo(at.x, at.y, at.z, 180, 0); p.getInventory().selected = 0; p.getInventory().setItem(0, s); useOn(h, p, DOWN.below());
        h.runAfterDelay(5, () -> { check(h, p.getMainHandItem().isEmpty(), "the same pack twice"); p.gameMode.destroyBlock(h.absolutePos(DOWN)); var out = packsLying(h); eq(h, 1, out.size(), "packs after breaking it in creative"); out.forEach(net.minecraft.world.entity.Entity::discard); h.succeed(); });
    }
    /** another mod says no (a claim): the pack is back in the hand and nowhere else */
    @GameTest(template = "arena", timeoutTicks = 60) public static void putDownForbidden(GameTestHelper h) {
        ServerPlayer p = player(h); ItemStack s = pack(Tier.IRON); store(p, s).setItem(0, new ItemStack(Items.DIAMOND, 3)); BlockPos q = h.absolutePos(DOWN); java.util.function.Consumer<net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent> no = e -> { if (e.getPos().equals(q)) e.setCanceled(true); }; NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent.class, no);
        try { h.setBlock(DOWN, net.minecraft.world.level.block.Blocks.AIR); h.setBlock(DOWN.below(), net.minecraft.world.level.block.Blocks.STONE); Vec3 at = h.absoluteVec(new Vec3(6.5, 2, 8.5)); p.moveTo(at.x, at.y, at.z, 180, 0); p.getInventory().selected = 0; p.getInventory().setItem(0, s); useOn(h, p, DOWN.below()); } finally { NeoForge.EVENT_BUS.unregister(no); }
        check(h, h.getBlockState(DOWN).isAir(), "it was put down all the same"); check(h, p.getMainHandItem().getItem() instanceof PackItem, "the pack is gone"); check(h, packsLying(h).isEmpty(), "it lies on the ground too"); eq(h, 3, in(store(p, p.getMainHandItem()), Items.DIAMOND), "diamonds"); h.succeed();
    }
    /** a hopper above fills it and one below empties it; power goes in; what lies near flies in; Beam works, but never into itself */
    @GameTest(template = "arena", timeoutTicks = 200) public static void standsAsAChest(GameTestHelper h) {
        ServerPlayer p = player(h); ItemStack s = pack(Tier.BELTIUM); Store st = store(p, s); var be = down(h, p, s); var l = h.getLevel(); BlockPos q = h.absolutePos(DOWN); var i = l.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, q, Direction.UP); check(h, i != null, "pipes don't see it");
        check(h, i.insertItem(0, pack(Tier.LEATHER), false).getItem() instanceof PackItem, "a pipe put a pack in a pack"); eq(h, 88, i.insertItem(0, new ItemStack(Items.STONE, 600), false).getCount(), "left over from 600 into a slot of 8 stacks"); eq(h, 64, i.extractItem(0, 999, true).getCount(), "at once out of it"); eq(h, 512, in(st, Items.STONE), "stone after a dry run");
        var e = l.getCapability(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK, q, Direction.NORTH); check(h, e != null && e.receiveEnergy(50_000, false) == 50_000, "a cable can't charge it"); eq(h, 50_000, PackItem.power(be.pack()), "power");
        PackMenu m = new PackMenu(9, p.getInventory(), st, Tier.BELTIUM, be.pack().get(Drifter.ID.get()), p); click(h, p, DOWN); m = (PackMenu) p.containerMenu; st.link = GlobalPos.of(l.dimension(), q); m.act("beam", 0); eq(h, 512, in(st, Items.STONE), "beamed into itself"); BlockPos box = DOWN.east(3); h.setBlock(box, net.minecraft.world.level.block.Blocks.BARREL); st.link = GlobalPos.of(l.dimension(), h.absolutePos(box)); m.act("beam", 0); check(h, st.isEmpty(), "not everything was beamed"); eq(h, 512, l.getBlockEntity(h.absolutePos(box)) instanceof net.minecraft.world.Container c ? c.countItem(Items.STONE) : -1, "stone in the barrel"); check(h, PackItem.power(be.pack()) < 50_000, "beaming was free"); p.closeContainer(); p.moveTo(p.getX(), p.getY(), p.getZ() + 5);
        h.setBlock(DOWN.above(), net.minecraft.world.level.block.Blocks.HOPPER); ((net.minecraft.world.Container) l.getBlockEntity(q.above())).setItem(0, new ItemStack(Items.GOLD_INGOT, 6)); ItemEntity loose = new ItemEntity(l, q.getX() - 2.5, q.getY() + .3, q.getZ() + .5, new ItemStack(Items.COAL, 9)); loose.setNoPickUpDelay(); l.addFreshEntity(loose);
        h.runAfterDelay(80, () -> { eq(h, 6, in(st, Items.GOLD_INGOT), "gold from the hopper"); eq(h, 9, in(st, Items.COAL), "coal that lay near"); h.setBlock(DOWN.above(), net.minecraft.world.level.block.Blocks.AIR); h.setBlock(DOWN.below(), net.minecraft.world.level.block.Blocks.HOPPER); });
        h.runAfterDelay(120, () -> { int out = ((net.minecraft.world.Container) l.getBlockEntity(q.below())).countItem(Items.GOLD_INGOT) + ((net.minecraft.world.Container) l.getBlockEntity(q.below())).countItem(Items.COAL); check(h, out > 0, "the hopper below took nothing"); eq(h, 15, out + in(st, Items.GOLD_INGOT) + in(st, Items.COAL), "all together"); h.succeed(); });
    }

    @GameTest(template = "arena", timeoutTicks = 40) public static void noPackInAPack(GameTestHelper h) {
        ServerPlayer p = player(h); ItemStack s = pack(Tier.IRON), other = pack(Tier.LEATHER); PackMenu m = open(p, s); p.getInventory().setItem(0, other); m.clicked(m.own() + 27, 0, ClickType.QUICK_MOVE, p); m.clicked(0, 0, ClickType.SWAP, p); m.setCarried(pack(Tier.GOLD)); m.clicked(0, 0, ClickType.PICKUP, p); m.setCarried(ItemStack.EMPTY); check(h, m.store.isEmpty(), "a pack went into a pack");
        m.clicked(m.own() + 26, 0, ClickType.PICKUP, p); check(h, m.getCarried().isEmpty(), "the open pack was picked up"); m.clicked(0, 0, ClickType.THROW, p); check(h, !s.canFitInsideContainerItems(), "fits in a shulker box");
        p.getInventory().setItem(35, ItemStack.EMPTY); check(h, !m.stillValid(p), "the window stays open without the pack"); h.succeed();
    }

    /** two people looking into the same pack can't both take the same thing */
    @GameTest(template = "arena", timeoutTicks = 40) public static void twoLookers(GameTestHelper h) {
        ServerPlayer a = player(h), b = player(h); ItemStack s = pack(Tier.IRON); store(a, s).setItem(0, new ItemStack(Items.DIAMOND, 9)); PackMenu x = open(a, s), y = open(b, s.copy()); x.clicked(0, 0, ClickType.PICKUP, a); y.clicked(0, 0, ClickType.PICKUP, b); eq(h, 9, x.getCarried().getCount(), "first"); check(h, y.getCarried().isEmpty(), "both have it"); h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40) public static void matter(GameTestHelper h) {
        ServerPlayer p = player(h); PackMenu m = open(p, pack(Tier.NIGHTSTEEL)); Store s = m.store; int[] more = {14, 27, 54, 81, 108, 135};
        for (int k = 0; k < 6; k++) { s.core(sing("matter_singularity" + (k == 0 ? "" : "_" + k))); eq(h, 162 + more[k], s.capacity(), "slots with step " + k); } s.core(sing("cosmic_black_hole")); eq(h, 162 + 270, s.capacity(), "slots with the Cosmic Black Hole");
        s.setItem(400, new ItemStack(Items.DIAMOND, 7)); m.clicked(m.room + 5, 0, ClickType.QUICK_MOVE, p); check(h, s.core().isEmpty() && s.boost() == Core.NONE, "still in the socket"); eq(h, 162, s.capacity(), "slots after it was taken out"); eq(h, 401, s.reach(), "the diamonds can still be reached");
        m.setCarried(new ItemStack(Items.DIAMOND, 1)); check(h, !m.slots.get(400).mayPlace(m.getCarried()), "something can be put past the end"); m.setCarried(ItemStack.EMPTY); m.clicked(400, 0, ClickType.PICKUP, p); eq(h, 7, m.getCarried().getCount(), "diamonds taken out"); s.setItem(0, m.getCarried()); m.setCarried(ItemStack.EMPTY); s.setItem(300, new ItemStack(Items.DIAMOND, 3)); s.sort(); eq(h, 10, s.getItem(0).getCount(), "sorted together"); eq(h, 162, s.reach(), "reach after sorting");
        check(h, open(p, pack(Tier.LEATHER)).store.takes(sing("matter_singularity")) == false, "a singularity fits the leather pack"); h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40) public static void tanks(GameTestHelper h) {
        ServerPlayer p = player(h); eq(h, 0, store(p, pack(Tier.NIGHTSTEEL)).tankCount(), "tanks of the sixth pack"); PackMenu m = open(p, pack(Tier.TIDESTEEL)); Store s = m.store; eq(h, 2, s.tankCount(), "tanks"); eq(h, 32_000, s.tankSize(0), "a plain tank"); int[] size = {64, 128, 256, 512}; for (int l = 1; l <= 4; l++) { s.plugs[0] = plug(PlugItem.Kind.TANK, l); eq(h, size[l - 1] * 1000, s.tankSize(1), "tank with plug-in " + l); } s.plugs[0] = ItemStack.EMPTY;
        m.setCarried(new ItemStack(Items.WATER_BUCKET)); m.act("tank", 0); check(h, m.getCarried().is(Items.BUCKET), "the bucket is still full: " + m.getCarried()); eq(h, 1000, s.tank(0).getAmount(), "water in the tank"); m.setCarried(new ItemStack(Items.LAVA_BUCKET)); m.act("tank", 0); check(h, m.getCarried().is(Items.LAVA_BUCKET), "lava went into the water"); m.act("tank", 1); eq(h, 1000, s.tank(1).getAmount(), "lava in the other");
        m.setCarried(new ItemStack(Items.BUCKET, 5)); m.act("tank", 0); eq(h, 1, has(p, Items.WATER_BUCKET), "one of five buckets filled"); eq(h, 4, m.getCarried().getCount(), "empty buckets left"); check(h, s.tank(0).isEmpty(), "water left"); m.setCarried(ItemStack.EMPTY);
        eq(h, 31_000, s.handler(1).fill(new FluidStack(Fluids.LAVA, 99_000), FluidAction.EXECUTE), "lava until it is full"); h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40) public static void tidal(GameTestHelper h) {
        ServerPlayer p = player(h); PackMenu m = open(p, pack(Tier.TIDESTEEL)); Store s = m.store; var milk = net.neoforged.neoforge.common.NeoForgeMod.MILK; boolean dairy = milk.isBound(); FluidStack other = new FluidStack(dairy ? milk.get() : BuiltInRegistries.FLUID.get(ResourceLocation.parse("ironstar:crude_oil")), 5000); check(h, !other.isEmpty(), "no third liquid to test with");
        s.handler(0).fill(new FluidStack(Fluids.LAVA, 3000), FluidAction.EXECUTE); s.handler(1).fill(other, FluidAction.EXECUTE); int[] size = {512, 768, 1024, 1280, 1536, 2048}; for (int k = 0; k < 6; k++) { s.core(sing("tidal_singularity" + (k == 0 ? "" : "_" + k))); eq(h, size[k] * 1000, s.tankSize(1), "lava tank at step " + k); eq(h, size[k] * 1000, s.tankSize(2), "other tank at step " + k); }
        eq(h, 3, s.tankCount(), "tanks"); check(h, s.tank(1).is(Fluids.LAVA) && s.tank(1).getAmount() == 3000, "lava: " + s.tank(1)); check(h, FluidStack.matches(other, s.tank(2)), "the other: " + s.tank(2));
        for (int i = 0; i < 5; i++) { m.setCarried(new ItemStack(Items.BUCKET)); m.act("tank", 0); check(h, m.getCarried().is(Items.WATER_BUCKET), "no water"); } check(h, s.tank(0).is(Fluids.WATER), "the water ran out"); eq(h, 0, s.handler(1).fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE), "water in the lava tank"); eq(h, 0, s.handler(2).fill(new FluidStack(Fluids.LAVA, 1000), FluidAction.EXECUTE), "lava in the other tank");
        s.handler(1).fill(new FluidStack(Fluids.LAVA, 9_000_000), FluidAction.EXECUTE); eq(h, 2_048_000, s.tank(1).getAmount(), "lava when full"); s.core(ItemStack.EMPTY); eq(h, 2, s.tankCount(), "tanks without it"); eq(h, 2_048_000, s.tank(1).getAmount(), "lava kept"); eq(h, 0, s.handler(1).fill(new FluidStack(Fluids.LAVA, 1000), FluidAction.EXECUTE), "more lava past the size");
        s.handler(1).drain(Integer.MAX_VALUE, FluidAction.EXECUTE); check(h, s.takes(sing("tidal_singularity")), "one other liquid is in the way"); s.handler(1).fill(new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse("ironstar:brine")), 1000), FluidAction.EXECUTE); check(h, !s.tank(1).isEmpty(), "no brine to test with"); check(h, !s.takes(sing("tidal_singularity")), "two other liquids and only one tank for them"); check(h, s.takes(sing("matter_singularity")), "Matter needs no tank");
        Store six = store(p, pack(Tier.NIGHTSTEEL)); six.core(sing("tidal_singularity")); eq(h, 3, six.tankCount(), "tanks of the sixth pack with Tidal"); six.core(sing("cosmic_black_hole")); eq(h, 4_096_000, six.tankSize(1), "lava with the Cosmic Black Hole"); h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40) public static void experience(GameTestHelper h) {
        for (int l = 0; l < 300; l++) { eq(h, l, Powers.level(Powers.points(l)), "level"); if (l > 0) eq(h, l - 1, Powers.level(Powers.points(l) - 1), "just below"); }
        ServerPlayer p = player(h); PackMenu m = open(p, pack(Tier.IRON)); Store s = m.store; p.setExperienceLevels(40); p.setExperiencePoints(10); int all = Powers.points(40) + 10; m.act("save", 1); eq(h, 0, s.xp, "saved without a plug-in"); s.plugs[0] = plug(PlugItem.Kind.XP, 1); m.act("save", 0); eq(h, 35, p.experienceLevel, "level after putting in five"); eq(h, all - Powers.points(35), s.xp, "in the pack"); m.act("save", 1); eq(h, 1395, s.xp, "the small tank is full");
        s.plugs[0] = plug(PlugItem.Kind.XP, 2); m.act("save", 1); eq(h, all, s.xp, "all of it"); eq(h, 0, p.experienceLevel, "level when all is saved"); m.act("take", 0); eq(h, 5, p.experienceLevel, "level after taking five"); m.act("take", 1); eq(h, 0, s.xp, "left"); eq(h, 40, p.experienceLevel, "level again"); eq(h, 10, Math.round(p.experienceProgress * p.getXpNeededForNextLevel()), "points again"); h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40) public static void eating(GameTestHelper h) {
        for (int l = 1; l <= 3; l++) { ServerPlayer p = player(h); ItemStack s = pack(Tier.IRON); p.getInventory().setItem(35, s); Store st = store(p, s); st.setItem(0, new ItemStack(Items.ROTTEN_FLESH, 5)); st.setItem(1, new ItemStack(Items.GOLDEN_APPLE, 5)); st.setItem(2, new ItemStack(Items.BREAD, 5)); st.setItem(3, new ItemStack(Items.COOKED_BEEF, 5)); p.getFoodData().setFoodLevel(8); ticks(p, 200); eq(h, 8, p.getFoodData().getFoodLevel(), "eaten without a plug-in"); st.plugs[0] = plug(PlugItem.Kind.FEED, l); ticks(p, 200); check(h, p.getFoodData().getFoodLevel() > 8, "still hungry with " + l); eq(h, 5, in(st, Items.ROTTEN_FLESH), "rotten flesh"); eq(h, 5, in(st, Items.GOLDEN_APPLE), "golden apples"); check(h, in(st, Items.BREAD) + in(st, Items.COOKED_BEEF) < 10, "nothing eaten"); }
        ServerPlayer p = player(h); ItemStack s = pack(Tier.IRON); p.getInventory().setItem(35, s); Store st = store(p, s); st.plugs[0] = plug(PlugItem.Kind.FEED, 3); st.setItem(0, new ItemStack(Items.MUSHROOM_STEW)); p.getFoodData().setFoodLevel(10); ticks(p, 40); eq(h, 1, in(st, Items.BOWL), "the bowl comes back"); h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40) public static void refilling(GameTestHelper h) {
        ServerPlayer p = player(h); ItemStack s = pack(Tier.IRON); p.getInventory().setItem(35, s); p.getInventory().selected = 0; Store st = store(p, s); st.setItem(0, new ItemStack(Items.TORCH, 60)); p.getInventory().setItem(0, new ItemStack(Items.TORCH, 10)); ticks(p, 3); eq(h, 10, p.getMainHandItem().getCount(), "topped up without a plug-in"); st.plugs[0] = plug(PlugItem.Kind.REFILL, 1); ticks(p, 3); eq(h, 10, p.getMainHandItem().getCount(), "topped up without using any");
        p.getMainHandItem().shrink(1); ticks(p, 1); eq(h, 64, p.getMainHandItem().getCount(), "topped up"); eq(h, 5, in(st, Items.TORCH), "left in the pack"); p.getInventory().setItem(0, new ItemStack(Items.DIRT)); ticks(p, 1); p.getInventory().setItem(0, new ItemStack(Items.TORCH, 1)); ticks(p, 1); p.getInventory().setItem(0, ItemStack.EMPTY); ticks(p, 1); eq(h, 5, p.getMainHandItem().getCount(), "the last one used up");
        st.setItem(0, new ItemStack(Items.TORCH, 60)); ticks(p, 1); p.drop(false); ticks(p, 2); eq(h, 4, p.getMainHandItem().getCount(), "after dropping one"); h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60) public static void pulling(GameTestHelper h) {
        ServerPlayer p = player(h); ItemStack s = pack(Tier.NIGHTSTEEL); s.set(Drifter.POWER.get(), 1000); p.getInventory().setItem(35, s); Store st = store(p, s); st.plugs[0] = plug(PlugItem.Kind.TRASH, 1); PlugItem.toggle(st.plugs[0], new ItemStack(Items.DIRT)); Vec3 at = p.position().add(0, 1, 0);
        ItemEntity near = new ItemEntity(h.getLevel(), at.x, at.y, at.z, new ItemStack(Items.DIAMOND, 7)), junk = new ItemEntity(h.getLevel(), at.x, at.y, at.z, new ItemStack(Items.DIRT, 9)), far = new ItemEntity(h.getLevel(), at.x + 5, at.y, at.z, new ItemStack(Items.EMERALD)), fresh = new ItemEntity(h.getLevel(), at.x, at.y, at.z, new ItemStack(Items.COAL)); fresh.setPickUpDelay(40); for (ItemEntity i : List.of(near, junk, far, fresh)) { if (i != fresh) i.setNoPickUpDelay(); h.getLevel().addFreshEntity(i); }
        st.pull = false; ticks(p, 2); check(h, near.isAlive(), "pulled while it is off"); st.pull = true; ticks(p, 2); check(h, !near.isAlive() && in(st, Items.DIAMOND) == 7, "the diamonds are not in"); check(h, !junk.isAlive() && in(st, Items.DIRT) == 0, "the dirt was kept"); check(h, far.isAlive() && far.getDeltaMovement().x < -.1, "the emerald doesn't fly in: " + far.getDeltaMovement()); check(h, fresh.isAlive() && in(st, Items.COAL) == 0, "something just dropped was taken"); check(h, PackItem.power(s) < 1000, "it cost nothing");
        s.set(Drifter.POWER.get(), 0); ItemEntity next = new ItemEntity(h.getLevel(), at.x, at.y, at.z, new ItemStack(Items.GOLD_INGOT)); next.setNoPickUpDelay(); h.getLevel().addFreshEntity(next); ticks(p, 4); check(h, next.isAlive(), "pulled without power"); for (ItemEntity i : List.of(far, fresh, next)) i.discard(); h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60) public static void beaming(GameTestHelper h) {
        ServerPlayer p = player(h); ItemStack s = pack(Tier.BLACK_HOLE); Store st = store(p, s); PackMenu m = open(p, s); BlockPos at = new BlockPos(3, 2, 3); h.setBlock(at, Blocks.CHEST); ChestBlockEntity c = h.getBlockEntity(at); st.setItem(0, new ItemStack(Items.STONE, 300)); st.setItem(1, new ItemStack(Items.BREAD, 4)); m.act("beam", 0); eq(h, 300, in(st, Items.STONE), "sent without a chest");
        st.link = GlobalPos.of(h.getLevel().dimension(), h.absolutePos(at)); st.plugs[0] = plug(PlugItem.Kind.FEED, 1); m.act("beam", 0); eq(h, 0, in(st, Items.STONE), "stone left"); eq(h, 4, in(st, Items.BREAD), "bread for Auto Feed"); int n = 0; for (int i = 0; i < 27; i++) { n += c.getItem(i).getCount(); check(h, c.getItem(i).getCount() <= 64, "too many in the chest's slot"); } eq(h, 300, n, "stone in the chest");
        st.setItem(0, new ItemStack(Items.STONE, 4096)); m.act("beam", 0); n = 0; for (int i = 0; i < 27; i++) n += c.getItem(i).getCount(); eq(h, 27 * 64, n, "a full chest"); eq(h, 4096 + 300 - 27 * 64, in(st, Items.STONE), "what didn't fit"); h.setBlock(at, Blocks.AIR); m.act("beam", 0); eq(h, 4096 + 300 - 27 * 64, in(st, Items.STONE), "sent into nothing");
        ItemStack weak = pack(Tier.BELTIUM); ServerPlayer q = player(h); PackMenu w = open(q, weak); h.setBlock(at, Blocks.CHEST); w.store.link = st.link; w.store.setItem(0, new ItemStack(Items.STONE, 128)); w.act("beam", 0); eq(h, 128, in(w.store, Items.STONE), "sent without power"); weak.set(Drifter.POWER.get(), Powers.BEAM); w.act("beam", 0); eq(h, 64, in(w.store, Items.STONE), "sent with power for one stack"); h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60) public static void death(GameTestHelper h) {
        ServerPlayer p = player(h); ItemStack keep = pack(Tier.FAULTSTEEL), drop = pack(Tier.BELTIUM); store(p, keep).setItem(0, new ItemStack(Items.DIAMOND, 3)); store(p, drop); var id = keep.get(Drifter.ID.get()); p.getInventory().setItem(4, keep); p.getInventory().setItem(5, drop); p.getInventory().setItem(6, new ItemStack(Items.STICK)); p.hurt(p.damageSources().genericKill(), Float.MAX_VALUE); check(h, p.isDeadOrDying(), "alive");
        var out = h.getLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(6)); check(h, out.stream().noneMatch(i -> i.getItem().is(Drifter.pack(Tier.FAULTSTEEL))), "the bound pack was dropped"); if (!net.neoforged.fml.ModList.get().isLoaded("tombstone")) { check(h, out.stream().anyMatch(i -> i.getItem().is(Drifter.pack(Tier.BELTIUM))), "the eighth pack is gone"); check(h, out.stream().anyMatch(i -> i.getItem().is(Items.STICK)), "the stick is gone"); }
        ServerPlayer q = p.server.getPlayerList().respawn(p, false, Entity.RemovalReason.KILLED); int n = 0; for (int i = 0; i < 41; i++) if (q.getInventory().getItem(i).getItem() instanceof PackItem k) { n++; eq(h, id, q.getInventory().getItem(i).get(Drifter.ID.get()), "which pack"); } if (Drifter.curios() && n == 0) n = com.daworld.drifter.compat.Curios.find(q, s -> id.equals(s.get(Drifter.ID.get()))).isEmpty() ? 0 : 1; eq(h, 1, n, "packs after coming back"); eq(h, 3, in(store(q, Powers.find(q, id)), Items.DIAMOND), "diamonds in it"); out.forEach(Entity::discard); h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40) public static void singularities(GameTestHelper h) {
        ServerPlayer p = player(h); ItemStack s = pack(Tier.NIGHTSTEEL); p.getInventory().setItem(35, s); Store st = store(p, s); st.core(sing("light_singularity")); ticks(p, 20); eq(h, 1000, PackItem.power(s), "power after a second with a plain one"); ItemStack second = pack(Tier.TIDESTEEL); p.getInventory().setItem(3, second); p.getInventory().setItem(3, ItemStack.EMPTY);
        s.set(Drifter.POWER.get(), Tier.NIGHTSTEEL.power); ItemStack low = pack(Tier.BELTIUM); p.getInventory().setItem(36, low); p.getInventory().setItem(36, ItemStack.EMPTY); var cap = s.getCapability(Capabilities.EnergyStorage.ITEM); check(h, cap != null && cap.receiveEnergy(10, false) == 0 && cap.extractEnergy(10, false) == 0, "takes more than fits, or gives power away");
        st.core(sing("living_singularity_5")); p.setHealth(5); ticks(p, 240); check(h, p.getHealth() >= 6, "not healed: " + p.getHealth()); p.getFoodData().setFoodLevel(2); ItemStack beef = new ItemStack(Items.COOKED_BEEF); net.neoforged.neoforge.event.EventHooks.onItemUseFinish(p, beef, 0, ItemStack.EMPTY); eq(h, 6, p.getFoodData().getFoodLevel(), "half a meal more");
        st.core(sing("soul_singularity_5")); LivingExperienceDropEvent e = new LivingExperienceDropEvent(h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.ZOMBIE, 5, 2, 5), p, 10); NeoForge.EVENT_BUS.post(e); eq(h, 20, e.getDroppedExperience(), "twice the experience"); st.plugs[0] = plug(PlugItem.Kind.XP, 1); e.setDroppedExperience(10); NeoForge.EVENT_BUS.post(e); eq(h, 0, e.getDroppedExperience(), "straight to the tank"); eq(h, 20, st.xp, "in the tank");
        Core c = Core.of(sing("cosmic_black_hole")), f = Core.of(sing("matter_singularity_5")), b = Core.of(sing("black_hole_singularity")); eq(h, 2 * f.slots(), c.slots(), "Cosmic is twice as strong"); eq(h, f.slots(), b.slots(), "Black Hole"); check(h, b.tidal() && b.light() && b.living() && b.soul(), "Black Hole does all five"); check(h, !Core.of(sing("iron_singularity")).any(), "one of the old singularities works"); h.succeed();
    }

    /** the rack takes one of a kind, and only as many as the tier has room for */
    @GameTest(template = "arena", timeoutTicks = 40) public static void rack(GameTestHelper h) {
        ServerPlayer p = player(h); PackMenu m = open(p, pack(Tier.GOLD)); p.getInventory().setItem(9, plug(PlugItem.Kind.XP, 1).copyWithCount(3)); p.getInventory().setItem(10, plug(PlugItem.Kind.XP, 2)); p.getInventory().setItem(11, plug(PlugItem.Kind.FEED, 1)); p.getInventory().setItem(12, plug(PlugItem.Kind.TRASH, 1)); for (int i = 0; i < 4; i++) m.clicked(m.own() + i, 0, ClickType.QUICK_MOVE, p);
        eq(h, 1, m.store.plug(PlugItem.Kind.XP), "XP Tank"); eq(h, 1, m.store.plug(PlugItem.Kind.FEED), "Auto Feed"); eq(h, 0, m.store.plug(PlugItem.Kind.TRASH), "a third in two sockets"); eq(h, 2, has(p, Drifter.plug(PlugItem.Kind.XP, 1)), "left of the first"); eq(h, 1, in(m.store, Drifter.plug(PlugItem.Kind.XP, 2)), "the second kind goes in with the rest");
        m.store.plugs[1] = plug(PlugItem.Kind.TRASH, 1); m.setCarried(new ItemStack(Items.DIRT, 4)); m.clicked(m.room + 1, 1, ClickType.PICKUP, p); eq(h, 1, PlugItem.filter(m.store.plugs[1]).size(), "on the list"); eq(h, 4, m.getCarried().getCount(), "dirt on the pointer"); m.clicked(m.room + 1, 1, ClickType.PICKUP, p); eq(h, 0, PlugItem.filter(m.store.plugs[1]).size(), "off the list"); h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40) public static void lavaAndWearing(GameTestHelper h) {
        ServerPlayer p = player(h); var lava = p.damageSources().lava(); for (Tier t : Tier.ALL) eq(h, t.compareTo(Tier.NETHERITE) < 0, pack(t).getItem().canBeHurtBy(pack(t), lava), t + " burns"); ItemStack s = pack(Tier.IRON); Store st = store(p, s); st.setItem(0, new ItemStack(Items.DIAMOND, 70)); ItemEntity e = new ItemEntity(h.getLevel(), p.getX(), p.getY(), p.getZ(), s); h.getLevel().addFreshEntity(e); e.hurt(lava, 100); check(h, !e.isAlive(), "the iron pack doesn't burn"); check(h, st.isEmpty(), "what was in it is still in there"); var out = h.getLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(3)); eq(h, 70, out.stream().mapToInt(i -> i.getItem().is(Items.DIAMOND) ? i.getItem().getCount() : 0).sum(), "diamonds spilled"); out.forEach(Entity::discard);
        ItemStack w = pack(Tier.IRON); store(p, w); p.setItemInHand(InteractionHand.MAIN_HAND, w); p.setShiftKeyDown(true); w.use(h.getLevel(), p, InteractionHand.MAIN_HAND); check(h, p.getMainHandItem().isEmpty(), "still in the hand"); ItemStack on = Powers.find(p, null); check(h, !on.isEmpty(), "not worn"); check(h, Drifter.curios() ? !com.daworld.drifter.compat.Curios.shown(p).isEmpty() : p.getItemBySlot(EquipmentSlot.CHEST) == on, "worn in the wrong place"); p.setShiftKeyDown(false); h.succeed();
    }

    /** all words that are shown are written down */
    @GameTest(template = "arena", timeoutTicks = 40) public static void words(GameTestHelper h) throws Exception { if (net.neoforged.fml.ModList.get().isLoaded("nitrogen_internals")) { h.succeed(); return; }   // it asks for client things when a tooltip is made on a server
        try (var in = new InputStreamReader(Objects.requireNonNull(PackTests.class.getResourceAsStream("/assets/drifterpacks/lang/en_us.json")), java.nio.charset.StandardCharsets.UTF_8)) {
            var l = JsonParser.parseReader(in).getAsJsonObject(); List<Item> all = new ArrayList<>(); Drifter.PACKS.forEach(i -> all.add(i.get())); Drifter.PLUGS.forEach(i -> all.add(i.get()));
            for (Item i : all) { check(h, l.has(i.getDescriptionId()), "no name for " + i); ItemStack s = i.getDefaultInstance(); s.set(Drifter.NOTE.get(), new Drifter.Note(1, 2, ResourceLocation.parse("minecraft:air"))); for (Component c : s.getTooltipLines(Item.TooltipContext.EMPTY, null, net.minecraft.world.item.TooltipFlag.NORMAL)) if (c.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t && t.getKey().startsWith("drifterpacks")) check(h, l.has(t.getKey()), "no words for " + t.getKey()); }
            for (String s : "back_full linked no_link link_gone link_full no_power sent nothing xp_full xp_none tank_no".split(" ")) check(h, l.has("drifterpacks.say." + s), "no words for " + s);
            try (var book = new InputStreamReader(Objects.requireNonNull(PackTests.class.getResourceAsStream("/assets/drifterpacks/guide.json")), java.nio.charset.StandardCharsets.UTF_8)) {
                var g = JsonParser.parseReader(book).getAsJsonObject(); check(h, l.has(g.get("name").getAsString()), "guide: no name"); int n = 0;
                for (var c : g.getAsJsonArray("chapters")) { var o = c.getAsJsonObject(); check(h, l.has(o.get("name").getAsString()), "guide: no name for " + o.get("id")); List<String> ids = new ArrayList<>(List.of(o.get("icon").getAsString())); o.getAsJsonArray("make").forEach(i -> ids.add(i.getAsString()));
                    for (var q : o.getAsJsonArray("pages")) { n++; var pg = q.getAsJsonObject(); check(h, l.has(pg.get("text").getAsString()), "guide: no words for " + pg.get("text")); if (pg.has("items")) pg.getAsJsonArray("items").forEach(i -> ids.add(i.getAsString())); }
                    for (String i : ids) check(h, BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(i)), "guide: no item " + i); }
                eq(h, 12, n, "pages in the guide");
            }
        }
        h.succeed();
    }
}
