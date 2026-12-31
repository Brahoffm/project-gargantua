package com.daworld.hungrymimics.test;

import com.daworld.hungrymimics.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.*;

/** Headless checks: a survival player cooks through the real menu, grows and crafts every ingredient, and nothing is lost or doubled. */
@GameTestHolder(HungryMimics.MODID)
@PrefixGameTestTemplate(false)
public final class PotTests {
    static final BlockPos AT = new BlockPos(2, 2, 2);
    static ServerPlayer player(GameTestHelper h) {
        var k = net.minecraft.server.network.CommonListenerCookie.createInitial(new com.mojang.authlib.GameProfile(UUID.randomUUID(), "test-mock-player"), false); ServerPlayer p = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), k.gameProfile(), k.clientInformation());
        var c = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND); new io.netty.channel.embedded.EmbeddedChannel(c); net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(c); h.getLevel().getServer().getPlayerList().placeNewPlayer(c, p, k);
        p.setGameMode(GameType.SURVIVAL); Vec3 at = h.absoluteVec(new Vec3(2.5, 2, 4.5)); p.moveTo(at.x, at.y, at.z, 180, 0); p.getInventory().clearContent(); return p;
    }
    static InteractionResult use(GameTestHelper h, ServerPlayer p, BlockPos rel, ItemStack held) { BlockPos at = h.absolutePos(rel); p.setItemInHand(InteractionHand.MAIN_HAND, held); return p.gameMode.useItemOn(p, h.getLevel(), held, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)); }
    static void yes(GameTestHelper h, boolean b, String what) { if (!b) h.fail(what); }
    static PotBE pot(GameTestHelper h) { return (PotBE) h.getLevel().getBlockEntity(h.absolutePos(AT)); }
    static List<ItemEntity> lying(GameTestHelper h) { return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(AT)).inflate(4)); }
    static int lying(GameTestHelper h, Item i) { return lying(h).stream().filter(e -> e.getItem().is(i)).mapToInt(e -> e.getItem().getCount()).sum(); }
    static void sweep(GameTestHelper h) { lying(h).forEach(ItemEntity::discard); }
    static void done(GameTestHelper h, ServerPlayer p) { h.getLevel().getServer().getPlayerList().remove(p); h.succeed(); }
    static PotMenu open(GameTestHelper h, ServerPlayer p, int kind, Block under) { h.setBlock(AT.below(), under); h.setBlock(AT, HungryMimics.blocks().get(kind)); return reopen(h, p); }
    static PotMenu reopen(GameTestHelper h, ServerPlayer p) { use(h, p, AT, ItemStack.EMPTY); if (p.containerMenu instanceof PotMenu m) return m; h.fail("no menu opened"); return null; }
    static List<ItemStack> belly(Kitchen.Food f) { List<ItemStack> l = new ArrayList<>(); f.parts().forEach((k, n) -> { for (int i = 0; i < n; i++) l.add(Kitchen.icon(Kitchen.INGREDIENTS.get(k))); }); return l; }
    /** through the hands of the player: into the bag, then with shift into the pot */
    static void fill(GameTestHelper h, ServerPlayer p, PotMenu m, List<ItemStack> l) { for (ItemStack s : l) { p.getInventory().setItem(0, s.copy()); m.clicked(PotBE.SLOTS + 27, 0, ClickType.QUICK_MOVE, p); yes(h, p.getInventory().getItem(0).isEmpty(), "would not take " + s); } }
    static void cook(PotBE b) { for (int i = 0; i < 400 && b.cooking(); i++) b.getBlockState().getTicker(b.getLevel(), HungryMimics.POT_BE.get()).tick(b.getLevel(), b.getBlockPos(), b.getBlockState(), b); }
    static List<ItemStack> ready(Kitchen.Food f) { List<ItemStack> l = belly(f); ItemStack b = Kitchen.icon(f.base()); if (!b.isEmpty()) l.add(b); l.add(new ItemStack(Kitchen.dish(f.dish()))); return l; }

    @GameTest(template = "arena") public static void placedByHandFacingThePlayer(GameTestHelper h) {
        ServerPlayer p = player(h); h.setBlock(AT.below(), Blocks.STONE);
        for (PotBlock b : HungryMimics.blocks()) { h.setBlock(AT, Blocks.AIR); ItemStack s = new ItemStack(b); use(h, p, AT.below(), s); yes(h, h.getBlockState(AT).is(b), b.kind + " was not placed"); yes(h, h.getBlockState(AT).getValue(PotBlock.FACING) == Direction.SOUTH, b.kind + " looks away from the player"); yes(h, s.isEmpty(), b.kind + " was not used up"); yes(h, pot(h) != null, b.kind + " is not alive"); }
        done(h, p);
    }
    /** all 75, each through the menu with survival clicks */
    @GameTest(template = "arena", timeoutTicks = 400) public static void everyFoodCooksPerfectly(GameTestHelper h) {
        ServerPlayer p = player(h); yes(h, Kitchen.FOODS.size() == 75 && Kitchen.INGREDIENTS.size() == 71, "foods " + Kitchen.FOODS.size() + ", ingredients " + Kitchen.INGREDIENTS.size());
        for (Kitchen.Food f : Kitchen.FOODS.values()) {
            PotMenu m = open(h, p, 0, f.cold() ? Blocks.STONE : Blocks.MAGMA_BLOCK); fill(h, p, m, ready(f)); m.press(PotMenu.COOK, p); yes(h, pot(h).cooking(), f.name() + " did not start"); cook(pot(h)); ItemStack out = m.getSlot(PotBE.MEAL).getItem();
            yes(h, out.is(HungryMimics.item(f.name())) && MealItem.quality(out) == Kitchen.PERFECT && out.getCount() == 1, f.name() + " became " + out + " " + MealItem.quality(out)); yes(h, pot(h).food().isEmpty() && m.getSlot(PotBE.DISH).getItem().isEmpty(), f.name() + ": something was left"); ItemStack b = m.getSlot(PotBE.BASE).getItem(); boolean bucket = f.base().matches("water|milk"); yes(h, bucket ? b.is(Items.BUCKET) : b.isEmpty(), f.name() + ": base left " + b);
            m.clicked(PotBE.MEAL, 0, ClickType.QUICK_MOVE, p); yes(h, p.getInventory().countItem(HungryMimics.item(f.name())) == 1, f.name() + " did not come out"); p.closeContainer(); p.getInventory().clearContent(); h.setBlock(AT, Blocks.AIR); sweep(h);
        }
        done(h, p);
    }
    @GameTest(template = "arena") public static void mistakesCostQuality(GameTestHelper h) {
        for (Kitchen.Food f : Kitchen.FOODS.values()) {
            List<ItemStack> l = belly(f); int[] want = {4, 3, 2, 1, 1}; ItemStack more = l.getFirst();
            for (int extra = 0; extra < 5; extra++) { List<ItemStack> x = new ArrayList<>(l); for (int i = 0; i < extra; i++) x.add(more); var r = Kitchen.judge(x, f.base(), "none"); yes(h, r.quality() >= want[extra] && (r.food() != f || r.quality() == want[extra]), f.name() + " with " + extra + " too many: " + r); if (extra < 2) yes(h, r.food() == f, f.name() + " turned into " + r.food()); }
            var wrong = Kitchen.judge(l, f.base().equals("oil") ? "milk" : "oil", "none"); yes(h, wrong.quality() <= (wrong.food() == f ? 2 : 4), f.name() + " with the wrong base: " + wrong);
        }
        yes(h, Kitchen.judge(List.of(new ItemStack(Items.ROTTEN_FLESH), new ItemStack(Items.BEEF)), "water", "none").food() == null, "slop had a name");
        Kitchen.Food e = Kitchen.FOODS.get("ember_stew"); List<ItemStack> l = belly(e); l.removeLast(); yes(h, Kitchen.judge(l, e.base(), "none").quality() == 3 && Kitchen.judge(l, e.base(), "ember").quality() == 4, "a favorite gave nothing"); h.succeed();
    }
    @GameTest(template = "arena") public static void refusesWithReason(GameTestHelper h) {
        ServerPlayer p = player(h); PotMenu m = open(h, p, 0, Blocks.STONE); Kitchen.Food f = Kitchen.FOODS.get("beef_stew"); PotBE b = pot(h);
        yes(h, "empty".equals(PotBE.problem(b, slots(m), true)), "empty"); fill(h, p, m, belly(f)); fill(h, p, m, List.of(new ItemStack(HungryMimics.item("broth")))); yes(h, "cold".equals(PotBE.problem(b, slots(m), false)), "cold"); m.press(PotMenu.COOK, p); yes(h, !b.cooking(), "cooked without a fire"); yes(h, "need:bowl".equals(PotBE.problem(b, slots(m), true)), "bowl: " + PotBE.problem(b, slots(m), true));
        fill(h, p, m, List.of(new ItemStack(HungryMimics.item("plate")))); yes(h, "need:bowl".equals(PotBE.problem(b, slots(m), true)), "took a plate"); m.getSlot(PotBE.DISH).set(new ItemStack(Items.BOWL, 4)); h.setBlock(AT.below(), Blocks.CAMPFIRE); yes(h, b.hot(), "a campfire is not hot"); h.setBlock(AT.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false)); yes(h, !b.hot(), "a dead campfire is hot"); h.setBlock(AT.below(), Blocks.MAGMA_BLOCK);
        m.press(PotMenu.COOK, p); yes(h, b.cooking(), "did not start"); m.clicked(0, 0, ClickType.PICKUP, p); yes(h, m.getCarried().isEmpty(), "a bite was taken out while cooking"); m.press(PotMenu.SPIT, p); yes(h, b.food().size() == 9, "spat while cooking"); m.press(PotMenu.COOK, p); yes(h, !b.cooking() && b.food().size() == 9, "stopping lost something");
        m.press(PotMenu.COOK, p); h.setBlock(AT.below(), Blocks.STONE); cook(b); yes(h, b.food().size() == 9 && m.getSlot(PotBE.MEAL).getItem().isEmpty(), "went on without a fire");
        for (ItemStack bad : List.of(new ItemStack(Items.IRON_INGOT), new ItemStack(Items.STONE), Kitchen.meal(f, 4))) for (int i = 0; i < 12; i++) yes(h, !m.getSlot(i).mayPlace(bad), "takes " + bad + " in " + i);
        PotMenu w = open(h, p, 1, Blocks.STONE); yes(h, pot(h).hot(), "the ember pot has no fire of its own"); done(h, p);
    }
    static List<ItemStack> slots(PotMenu m) { List<ItemStack> l = new ArrayList<>(); for (int i = 0; i < PotBE.SLOTS; i++) l.add(m.getSlot(i).getItem()); return l; }
    @GameTest(template = "arena") public static void shiftPutsInOneBiteAtATime(GameTestHelper h) {
        ServerPlayer p = player(h); PotMenu m = open(h, p, 0, Blocks.STONE); p.getInventory().setItem(0, new ItemStack(Items.BEEF, 12)); int from = PotBE.SLOTS + 27; m.clicked(from, 0, ClickType.QUICK_MOVE, p); yes(h, pot(h).food().size() == 1 && p.getInventory().getItem(0).getCount() == 11, "first: " + pot(h).food()); for (int i = 0; i < 12; i++) m.clicked(from, 0, ClickType.QUICK_MOVE, p); yes(h, pot(h).food().size() == 9 && p.getInventory().getItem(0).getCount() == 3, "nine: " + p.getInventory().getItem(0));
        m.press(PotMenu.SPIT, p); yes(h, pot(h).food().isEmpty() && p.getInventory().countItem(Items.BEEF) == 12, "spat " + p.getInventory().countItem(Items.BEEF)); m.press(PotMenu.SPIT, p); m.press(PotMenu.PET, p); yes(h, p.getInventory().countItem(Items.BEEF) == 12 && lying(h, Items.BEEF) == 0, "doubled"); done(h, p);
    }
    @GameTest(template = "arena") public static void brokenGivesEverythingBack(GameTestHelper h) {
        ServerPlayer p = player(h);
        for (int k = 0; k < 6; k++) { PotMenu m = open(h, p, k, Blocks.STONE); PotBlock b = HungryMimics.blocks().get(k); m.getSlot(0).set(new ItemStack(Items.BREAD)); m.getSlot(PotBE.BASE).set(new ItemStack(Items.MILK_BUCKET)); m.getSlot(PotBE.DISH).set(new ItemStack(Items.BOWL, 5)); m.getSlot(PotBE.MEAL).set(Kitchen.meal(Kitchen.FOODS.get("beef_stew"), 3)); p.closeContainer(); p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE)); p.gameMode.destroyBlock(h.absolutePos(AT)); yes(h, lying(h, b.asItem()) == 1 && lying(h, Items.BREAD) == 1 && lying(h, Items.MILK_BUCKET) == 1 && lying(h, Items.BOWL) == 5 && lying(h, HungryMimics.item("beef_stew")) == 1, b.kind + " kept something"); sweep(h); }
        done(h, p);
    }
    @GameTest(template = "arena") public static void remembersAndGoesOnCooking(GameTestHelper h) {
        ServerPlayer p = player(h); PotMenu m = open(h, p, 0, Blocks.MAGMA_BLOCK); Kitchen.Food f = Kitchen.FOODS.get("hot_chocolate"); fill(h, p, m, ready(f)); m.press(PotMenu.COOK, p); var t = pot(h).saveWithFullMetadata(h.getLevel().registryAccess()); h.setBlock(AT, Blocks.AIR); sweep(h); h.setBlock(AT, HungryMimics.blocks().getFirst()); pot(h).loadWithComponents(t, h.getLevel().registryAccess());
        yes(h, pot(h).cooking() && pot(h).food().size() == 6, "forgot: " + pot(h).food()); cook(pot(h)); ItemStack a = pot(h).box.getItem(PotBE.MEAL); yes(h, MealItem.quality(a) == 4, "made " + a); ItemStack again = ItemStack.parse(h.getLevel().registryAccess(), a.save(h.getLevel().registryAccess())).orElseThrow(); yes(h, ItemStack.isSameItemSameComponents(again, Kitchen.meal(f, 4)) && !ItemStack.isSameItemSameComponents(again, Kitchen.meal(f, 3)), "equal meals do not stack"); done(h, p);
    }
    @GameTest(template = "arena") public static void mealsFillGiveEffectsAndReturnTheDish(GameTestHelper h) {
        ServerPlayer p = player(h); int last = -1;
        for (int q = 0; q <= 4; q++) { p.removeAllEffects(); p.getFoodData().setFoodLevel(0); p.setItemInHand(InteractionHand.MAIN_HAND, Kitchen.meal(Kitchen.FOODS.get("ember_stew"), q)); ItemStack left = p.getMainHandItem().finishUsingItem(h.getLevel(), p); int n = p.getFoodData().getFoodLevel(); yes(h, n > last, "quality " + q + " fills " + n); last = n; yes(h, left.is(Items.BOWL), "left " + left); yes(h, p.hasEffect(MobEffects.FIRE_RESISTANCE) == q > 0 && p.hasEffect(MobEffects.HUNGER) == (q == 0), "effects at " + q + ": " + p.getActiveEffects()); }
        for (Kitchen.Food f : Kitchen.FOODS.values()) for (int q = 0; q < 5; q++) { var e = Kitchen.meal(f, q).getFoodProperties(p); yes(h, e != null && e.nutrition() >= 1 && e.nutrition() <= 14 && e.usingConvertsTo().orElseThrow().is(Kitchen.dish(f.dish())), f.name() + " " + e); }
        done(h, p);
    }

    // ---- ingredients
    static CraftingInput grid(Recipe<?> r) { List<ItemStack> l = new ArrayList<>(); for (Ingredient i : r.getIngredients()) l.add(i.isEmpty() ? ItemStack.EMPTY : i.getItems()[0].copy()); int w = r instanceof ShapedRecipe s ? s.getWidth() : Math.min(3, l.size()), t = r instanceof ShapedRecipe s ? s.getHeight() : (l.size() + w - 1) / w; while (l.size() < w * t) l.add(ItemStack.EMPTY); return CraftingInput.of(w, t, l); }
    @GameTest(template = "arena") public static void everyRecipeWorksAndOnlyThatOne(GameTestHelper h) {
        var m = h.getLevel().getRecipeManager(); int n = 0; var ra = h.getLevel().registryAccess();
        for (RecipeHolder<CraftingRecipe> r : m.getAllRecipesFor(RecipeType.CRAFTING)) {
            if (!r.id().getNamespace().equals(HungryMimics.MODID)) continue; n++; for (Ingredient i : r.value().getIngredients()) yes(h, i.isEmpty() || i.getItems().length > 0 && !i.getItems()[0].is(Items.BARRIER), r.id() + " needs something that is not there"); CraftingInput in = grid(r.value()); var found = m.getRecipesFor(RecipeType.CRAFTING, in, h.getLevel()); yes(h, found.size() == 1 && found.getFirst().id().equals(r.id()), r.id() + " gives " + found.stream().map(RecipeHolder::id).toList()); yes(h, !r.value().assemble(in, ra).isEmpty(), r.id() + " is empty");
            var rest = r.value().getRemainingItems(in); for (int i = 0; i < in.size(); i++) if (in.getItem(i).is(HungryMimics.item("kitchen_knife")) || in.getItem(i).is(HungryMimics.item("mixing_bowl"))) yes(h, rest.get(i).getDamageValue() == 1, r.id() + " used the tool up"); else if (in.getItem(i).is(Items.MILK_BUCKET)) yes(h, rest.get(i).is(Items.BUCKET), r.id() + " kept a bucket");
        }
        yes(h, n == 34, "recipes " + n); ItemStack old = new ItemStack(HungryMimics.item("kitchen_knife")); old.setDamageValue(249); yes(h, old.getCraftingRemainingItem().isEmpty(), "the knife never breaks"); h.succeed();
    }
    /** starting with vanilla things, the pouch and the hook, everything can be had */
    @GameTest(template = "arena") public static void everyIngredientCanBeHad(GameTestHelper h) {
        var m = h.getLevel().getRecipeManager(); var ra = h.getLevel().registryAccess(); Set<Item> have = new HashSet<>(); BuiltInRegistries.ITEM.forEach(i -> { if (BuiltInRegistries.ITEM.getKey(i).getNamespace().equals("minecraft")) have.add(i); }); have.add(HungryMimics.item("shrimp")); Kitchen.INGREDIENTS.values().forEach(i -> { if ((i.source() == 'c' || i.source() == 't') && !Kitchen.FAVORITE.containsValue(i.name())) have.add(HungryMimics.item(i.name())); });
        for (int round = 0; round < 8; round++) for (var r : m.getAllRecipesFor(RecipeType.CRAFTING)) if (r.value().getIngredients().stream().allMatch(i -> i.isEmpty() || Arrays.stream(i.getItems()).anyMatch(s -> have.contains(s.getItem())))) have.add(r.value().getResultItem(ra).getItem());
        for (var i : Kitchen.INGREDIENTS.values()) yes(h, have.contains(Kitchen.icon(i).getItem()) && !Kitchen.icon(i).isEmpty(), "no way to get " + i.name()); for (String s : List.of("broth", "tomato_sauce", "oil", "plate", "mug", "jar")) yes(h, have.contains(HungryMimics.item(s)), "no way to get " + s); HungryMimics.blocks().forEach(b -> yes(h, have.contains(b.asItem()), "no way to get " + b.kind)); h.succeed();
    }
    @GameTest(template = "arena") public static void cropsArePlantedPickedAndBroken(GameTestHelper h) {
        ServerPlayer p = player(h); int n = 0;
        for (var i : Kitchen.INGREDIENTS.values()) {
            if (i.source() != 'c') continue; n++; Item it = HungryMimics.item(i.name()); h.setBlock(AT.below(), Blocks.FARMLAND); h.setBlock(AT, Blocks.AIR); ItemStack s = new ItemStack(it, 2); use(h, p, AT.below(), s); yes(h, h.getBlockState(AT).getBlock() instanceof Plants.Crop && s.getCount() == 1, i.name() + " was not planted: " + h.getBlockState(AT)); CropBlock c = (CropBlock) h.getBlockState(AT).getBlock();
            use(h, p, AT, ItemStack.EMPTY); yes(h, lying(h, it) == 0, i.name() + " was picked unripe"); h.setBlock(AT, c.getStateForAge(7)); use(h, p, AT, ItemStack.EMPTY); int got = lying(h, it); yes(h, got >= 1 && got <= 3 && c.getAge(h.getBlockState(AT)) == i.back(), i.name() + " gave " + got + ", now " + h.getBlockState(AT)); sweep(h);
            h.setBlock(AT, c.getStateForAge(7)); p.gameMode.destroyBlock(h.absolutePos(AT)); got = lying(h, it); yes(h, got >= 2 && got <= 4, i.name() + " broke into " + got); sweep(h); h.setBlock(AT, c.getStateForAge(3)); p.gameMode.destroyBlock(h.absolutePos(AT)); yes(h, lying(h, it) == 1, i.name() + " young broke into " + lying(h, it)); sweep(h);
        }
        yes(h, n >= 30, "crops " + n); done(h, p);
    }
    static void ripen(GameTestHelper h, ServerPlayer p) { for (int k = 0; k < 90 && h.getBlockState(AT).getValue(Plants.Tree.AGE) < 3; k++) use(h, p, AT, new ItemStack(Items.BONE_MEAL)); }
    @GameTest(template = "arena") public static void treesGrowBearAndFall(GameTestHelper h) {
        ServerPlayer p = player(h); BlockPos up = AT.above(); int n = 0;
        for (var i : Kitchen.INGREDIENTS.values()) {
            if (i.source() != 't') continue; n++; Item it = HungryMimics.item(i.name()); h.setBlock(up, Blocks.AIR); h.setBlock(AT, Blocks.AIR); h.setBlock(AT.below(), Blocks.GRASS_BLOCK); ItemStack s = new ItemStack(it); use(h, p, AT.below(), s); yes(h, h.getBlockState(AT).getBlock() instanceof Plants.Tree && s.isEmpty(), i.name() + " was not planted"); ripen(h, p);
            yes(h, h.getBlockState(AT).getValue(Plants.Tree.AGE) == 3 && h.getBlockState(up).getValue(Plants.Tree.AGE) == 3, i.name() + " did not ripen: " + h.getBlockState(AT)); use(h, p, up, ItemStack.EMPTY); int got = lying(h, it); yes(h, got >= 2 && got <= 4 && h.getBlockState(AT).getValue(Plants.Tree.AGE) == 2 && h.getBlockState(up).getValue(Plants.Tree.AGE) == 2, i.name() + " gave " + got); use(h, p, AT, ItemStack.EMPTY); yes(h, lying(h, it) == got, i.name() + " gave twice"); sweep(h);
            ripen(h, p); sweep(h); p.gameMode.destroyBlock(h.absolutePos(up)); got = lying(h, it); yes(h, got >= 2 && got <= 4 && h.getBlockState(AT).getValue(Plants.Tree.AGE) == 1, i.name() + " crown: " + got + " " + h.getBlockState(AT)); sweep(h);
            ripen(h, p); sweep(h); p.gameMode.destroyBlock(h.absolutePos(AT)); got = lying(h, it); yes(h, got >= 3 && got <= 5 && h.getBlockState(up).isAir(), i.name() + " felled: " + got + " above " + h.getBlockState(up)); sweep(h);
        }
        yes(h, n == 8, "trees " + n); done(h, p);
    }
    @GameTest(template = "arena") public static void pouchesGiveEveryPlantBeforeAnyTwice(GameTestHelper h) {
        ServerPlayer p = player(h); int plants = (int) Kitchen.INGREDIENTS.values().stream().filter(i -> (i.source() == 'c' || i.source() == 't') && !Kitchen.FAVORITE.containsValue(i.name())).count(); ItemStack s = new ItemStack(HungryMimics.item("garden_pouch"), 64); int used = (plants + 2) / 3; for (int i = 0; i < used; i++) { p.setItemInHand(InteractionHand.MAIN_HAND, s); s.use(h.getLevel(), p, InteractionHand.MAIN_HAND); }
        yes(h, s.getCount() == 64 - used, "pouches left " + s.getCount()); for (var i : Kitchen.INGREDIENTS.values()) if ((i.source() == 'c' || i.source() == 't') && !Kitchen.FAVORITE.containsValue(i.name())) { int n = p.getInventory().countItem(HungryMimics.item(i.name())) + lying(h, HungryMimics.item(i.name())); yes(h, n >= 2 && n <= 4, i.name() + " came " + n + " times in " + used + " pouches"); } sweep(h); done(h, p);
    }
    @GameTest(template = "arena") public static void grassHidesPouchesAndHooksCatchShrimp(GameTestHelper h) {
        ServerPlayer p = player(h); int pouches = 0, shrimp = 0; var l = h.getLevel(); for (int i = 0; i < 3000; i++) for (ItemStack s : Block.getDrops(Blocks.SHORT_GRASS.defaultBlockState(), l, h.absolutePos(AT), null)) if (s.is(HungryMimics.item("garden_pouch"))) pouches += s.getCount(); yes(h, pouches > 110 && pouches < 260, "pouches in 3000 grass: " + pouches);
        for (int i = 0; i < 1000; i++) for (ItemStack s : Block.getDrops(Blocks.STONE.defaultBlockState(), l, h.absolutePos(AT), null)) yes(h, !s.is(HungryMimics.item("garden_pouch")), "pouch in stone");
        var t = l.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.withDefaultNamespace("gameplay/fishing"))); var in = new LootParams.Builder(l).withParameter(LootContextParams.ORIGIN, p.position()).withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD)).withLuck(0).create(LootContextParamSets.FISHING);
        int casts = 0; for (int i = 0; i < 1000; i++) for (ItemStack s : t.getRandomItems(in)) if (s.is(HungryMimics.item("shrimp"))) casts++; yes(h, casts > 320 && casts < 480, "shrimp in 1000 casts: " + casts); done(h, p);
    }
    @GameTest(template = "arena") public static void vanillaFoodStandsInAndPotsCanBeMade(GameTestHelper h) {
        for (Item i : List.of(Items.BEEF, Items.COOKED_CHICKEN, Items.PORKCHOP, Items.COD, Items.EGG, Items.POTATO, Items.CARROT, Items.BROWN_MUSHROOM, Items.PUMPKIN, Items.BREAD, Items.APPLE, Items.SUGAR)) yes(h, Kitchen.ingredient(new ItemStack(i)).isPresent(), "does not know " + i); for (var i : Kitchen.INGREDIENTS.values()) yes(h, Kitchen.ingredient(Kitchen.icon(i)).map(x -> x == i).orElse(false), i.name() + " is taken for " + Kitchen.ingredient(Kitchen.icon(i)));
        var m = h.getLevel().getRecipeManager(); for (PotBlock p : HungryMimics.blocks()) yes(h, m.getRecipes().stream().anyMatch(r -> r.value().getResultItem(h.getLevel().registryAccess()).is(p.asItem())), "no way to make " + p.kind); h.succeed();
    }
}
