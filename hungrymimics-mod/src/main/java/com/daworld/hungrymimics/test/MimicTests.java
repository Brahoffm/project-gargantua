package com.daworld.hungrymimics.test;

import com.daworld.hungrymimics.*;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.*;

import static com.daworld.hungrymimics.test.PotTests.*;

/** Headless checks of the Blaze Brewer and the Spellbook: through the real menus, and nothing is lost or doubled. */
@GameTestHolder(HungryMimics.MODID)
@PrefixGameTestTemplate(false)
public final class MimicTests {
    static BrewerBE brewer(GameTestHelper h) { return (BrewerBE) h.getLevel().getBlockEntity(h.absolutePos(AT)); }
    static BookBE book(GameTestHelper h) { return (BookBE) h.getLevel().getBlockEntity(h.absolutePos(AT)); }
    static BrewerMenu openBrewer(GameTestHelper h, ServerPlayer p) { h.setBlock(AT, HungryMimics.BREWER.get()); use(h, p, AT, ItemStack.EMPTY); if (p.containerMenu instanceof BrewerMenu m) return m; h.fail("no menu opened"); return null; }
    static BookMenu openBook(GameTestHelper h, ServerPlayer p) { h.setBlock(AT, HungryMimics.SPELLBOOK.get()); use(h, p, AT, ItemStack.EMPTY); if (p.containerMenu instanceof BookMenu m) return m; h.fail("no menu opened"); return null; }
    /** with shift out of the first hotbar slot */
    static boolean shift(ServerPlayer p, net.minecraft.world.inventory.AbstractContainerMenu m, int own, ItemStack s) { p.getInventory().setItem(0, s.copy()); m.clicked(own + 27, 0, ClickType.QUICK_MOVE, p); return p.getInventory().getItem(0).isEmpty(); }
    static void press(ServerPlayer p, net.minecraft.world.inventory.AbstractContainerMenu m, int b) { try { var f = m.getClass().getDeclaredMethod("press", int.class, net.minecraft.world.entity.player.Player.class); f.setAccessible(true); f.invoke(m, b, p); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); } }
    static void run(BrewerBE b, int ticks) { for (int i = 0; i < ticks && b.busy(); i++) b.getBlockState().getTicker(b.getLevel(), HungryMimics.BREWER_BE.get()).tick(b.getLevel(), b.getBlockPos(), b.getBlockState(), b); }
    static List<ItemStack> parts(Brews.Brew b) { List<ItemStack> l = new ArrayList<>(); b.parts().forEach((k, n) -> { for (int i = 0; i < n; i++) l.add(Brews.icon(k)); }); return l; }
    static ItemStack potion(Holder<net.minecraft.world.item.alchemy.Potion> p) { return PotionContents.createItemStack(Items.POTION, p); }
    static int quality(ItemStack s) { return s.getOrDefault(HungryMimics.QUALITY.get(), -1); }
    static ItemStack out(BrewerBE b, int i) { return b.box.getItem(BrewerBE.BOTTLE + i); }

    @GameTest(template = "arena") public static void everyBrewComesOutPerfect(GameTestHelper h) {
        ServerPlayer p = player(h); BrewerMenu m = openBrewer(h, p); BrewerBE b = brewer(h); yes(h, Brews.ALL.size() == 20, "brews " + Brews.ALL.size());
        for (Brews.Brew r : Brews.ALL.values()) {
            for (ItemStack s : parts(r)) yes(h, shift(p, m, BrewerBE.SLOTS, s), r.name() + ": would not take " + s); for (int i = 0; i < 3; i++) yes(h, shift(p, m, BrewerBE.SLOTS, new ItemStack(Items.GLASS_BOTTLE)), "no bottle"); press(p, m, BrewerMenu.BREW); yes(h, b.busy(), r.name() + " did not start"); run(b, 400); yes(h, !b.busy(), "never done");
            for (int i = 0; i < 3; i++) { ItemStack s = out(b, i); yes(h, s.is(Items.POTION) && quality(s) == Kitchen.PERFECT && Brews.inside(s).getAllEffects().iterator().next().is(r.effect()), r.name() + " came out as " + s + " " + s.getComponents()); } for (int i = 0; i <= BrewerBE.BOOST; i++) yes(h, b.box.getItem(i).isEmpty(), "left over"); b.box.clearContent();
        }
        done(h, p);
    }
    @GameTest(template = "arena") public static void mistakesAndTheFireChangeTheQuality(GameTestHelper h) {
        ServerPlayer p = player(h); BrewerMenu m = openBrewer(h, p); BrewerBE b = brewer(h); Brews.Brew r = Brews.ALL.get("swiftness"); int[] want = {Kitchen.PERFECT, Kitchen.GOOD, Kitchen.NEUTRAL}, last = {0}; int before = Integer.MAX_VALUE;
        for (int bad = 0; bad < 3; bad++) for (boolean push : new boolean[]{false, true}) {
            List<ItemStack> l = parts(r); for (int i = 0; i < bad; i++) l.add(new ItemStack(Items.FEATHER)); for (int i = 0; i < l.size(); i++) b.box.setItem(i, l.get(i)); b.box.setItem(BrewerBE.BOTTLE, new ItemStack(Items.GLASS_BOTTLE)); press(p, m, BrewerMenu.BREW); press(p, m, BrewerMenu.BREW); yes(h, b.data.get(2) == 0, "pushed too early");
            run(b, BrewerBE.GRUNT); if (push) for (int i = 0; i < 14; i++) { press(p, m, BrewerMenu.BREW); run(b, 5); } run(b, 400); int w = Math.min(Kitchen.PERFECT, want[bad] + (push ? 1 : 0)); yes(h, quality(out(b, 0)) == w, bad + " wrong, pushed " + push + ": " + quality(out(b, 0)) + " not " + w); if (!push) { int d = Brews.inside(out(b, 0)).getAllEffects().iterator().next().getDuration(); yes(h, d < before, "lasts " + d + " after " + before); before = d; } b.box.clearContent();
        }
        for (int i = 0; i < 6; i++) b.box.setItem(i, new ItemStack(Items.FEATHER)); b.box.setItem(BrewerBE.BOTTLE, new ItemStack(Items.GLASS_BOTTLE)); press(p, m, BrewerMenu.BREW); run(b, 400); yes(h, quality(out(b, 0)) == Kitchen.POOR && Brews.inside(out(b, 0)).getAllEffects().iterator().next().is(MobEffects.CONFUSION), "feathers gave " + out(b, 0)); done(h, p);
    }
    @GameTest(template = "arena") public static void boostsWork(GameTestHelper h) {
        ServerPlayer p = player(h); BrewerMenu m = openBrewer(h, p); BrewerBE b = brewer(h); Map<Item, ItemStack> got = new HashMap<>();
        for (Item i : List.of(Items.AIR, Items.REDSTONE, Items.GLOWSTONE_DUST, Items.GUNPOWDER, Items.DRAGON_BREATH)) { List<ItemStack> l = parts(Brews.ALL.get("strength")); for (int k = 0; k < l.size(); k++) b.box.setItem(k, l.get(k)); if (i != Items.AIR) yes(h, shift(p, m, BrewerBE.SLOTS, new ItemStack(i, 3)), "no boost " + i); b.box.setItem(BrewerBE.BOTTLE, new ItemStack(Items.GLASS_BOTTLE)); press(p, m, BrewerMenu.BREW); run(b, 400); got.put(i, out(b, 0).copy()); yes(h, i == Items.AIR || b.box.getItem(BrewerBE.BOOST).getCount() == 2, "boost used " + b.box.getItem(BrewerBE.BOOST)); b.box.clearContent(); }
        var e = new HashMap<Item, net.minecraft.world.effect.MobEffectInstance>(); got.forEach((k, s) -> e.put(k, Brews.inside(s).getAllEffects().iterator().next())); int d = e.get(Items.AIR).getDuration();
        yes(h, d == 7200 && e.get(Items.AIR).getAmplifier() == 1, "plain " + e.get(Items.AIR)); yes(h, e.get(Items.REDSTONE).getDuration() == 2 * d, "redstone " + e); yes(h, e.get(Items.GLOWSTONE_DUST).getAmplifier() == 2, "glowstone " + e); yes(h, got.get(Items.GUNPOWDER).is(Items.SPLASH_POTION) && got.get(Items.DRAGON_BREATH).is(Items.LINGERING_POTION), "throwing " + got); done(h, p);
    }
    @GameTest(template = "arena") public static void potionsMixIntoOneBottle(GameTestHelper h) {
        ServerPlayer p = player(h); BrewerMenu m = openBrewer(h, p); BrewerBE b = brewer(h); for (var q : List.of(Potions.SWIFTNESS, Potions.STRONG_SWIFTNESS, Potions.STRENGTH, Potions.STRENGTH)) yes(h, shift(p, m, BrewerBE.SLOTS, potion(q)), "would not take a potion"); for (int i = 0; i < 2; i++) shift(p, m, BrewerBE.SLOTS, new ItemStack(Items.GLASS_BOTTLE)); yes(h, !Brews.takes(potion(Potions.WATER)), "takes water");
        b.box.setItem(BrewerBE.BOOST, new ItemStack(Items.REDSTONE)); press(p, m, BrewerMenu.BREW); yes(h, !b.busy(), "redstone for a mix"); b.box.setItem(BrewerBE.BOOST, ItemStack.EMPTY); press(p, m, BrewerMenu.BREW); run(b, 400); Map<Holder<net.minecraft.world.effect.MobEffect>, net.minecraft.world.effect.MobEffectInstance> e = new HashMap<>(); Brews.inside(out(b, 0)).getAllEffects().forEach(x -> e.put(x.getEffect(), x));
        yes(h, e.size() == 2 && e.get(MobEffects.MOVEMENT_SPEED).getAmplifier() == 1 && e.get(MobEffects.MOVEMENT_SPEED).getDuration() == 1800 && e.get(MobEffects.DAMAGE_BOOST).getDuration() == 7200, "mixed " + e); yes(h, out(b, 1).is(Items.GLASS_BOTTLE) && lying(h, Items.GLASS_BOTTLE) == 4, "bottles back " + lying(h, Items.GLASS_BOTTLE)); sweep(h);
        b.box.clearContent(); b.box.setItem(0, potion(Potions.SWIFTNESS)); b.box.setItem(BrewerBE.BOTTLE, new ItemStack(Items.GLASS_BOTTLE)); yes(h, "one".equals(BrewerBE.problem(b.all())), "one potion"); b.box.setItem(1, new ItemStack(Items.SUGAR)); yes(h, "both".equals(BrewerBE.problem(b.all())), "both kinds"); done(h, p);
    }
    @GameTest(template = "arena") public static void theBrewerLosesNothing(GameTestHelper h) {
        ServerPlayer p = player(h); BrewerMenu m = openBrewer(h, p); BrewerBE b = brewer(h); List<ItemStack> l = parts(Brews.ALL.get("haste")); for (ItemStack s : l) shift(p, m, BrewerBE.SLOTS, s); shift(p, m, BrewerBE.SLOTS, new ItemStack(Items.GLASS_BOTTLE)); press(p, m, BrewerMenu.BREW); run(b, 60);
        m.clicked(0, 0, ClickType.QUICK_MOVE, p); m.clicked(BrewerBE.BOTTLE, 0, ClickType.PICKUP, p); yes(h, m.getCarried().isEmpty() && !b.box.getItem(0).isEmpty(), "taken while brewing"); var tag = b.saveWithFullMetadata(h.getLevel().registryAccess()); BrewerBE c = new BrewerBE(b.getBlockPos(), b.getBlockState()); c.loadWithComponents(tag, h.getLevel().registryAccess()); yes(h, c.busy() && c.data.get(0) == 60, "forgot its brew");
        press(p, m, BrewerMenu.SPIT); yes(h, !b.busy() && !b.box.getItem(0).isEmpty(), "stop"); press(p, m, BrewerMenu.SPIT); yes(h, b.parts().stream().allMatch(ItemStack::isEmpty) && p.getInventory().countItem(Items.COCOA_BEANS) == 2 && p.getInventory().countItem(Items.GOLD_INGOT) == 1, "spat out"); b.box.setItem(0, new ItemStack(Items.NETHER_WART)); p.closeContainer(); h.setBlock(AT, Blocks.AIR); yes(h, lying(h, Items.NETHER_WART) == 1 && lying(h, Items.GLASS_BOTTLE) == 1, "broken"); sweep(h); done(h, p);
    }

    static Holder<Enchantment> ench(GameTestHelper h, ResourceKey<Enchantment> k) { return h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(k); }
    static ItemStack with(GameTestHelper h, Item i, Object... a) { ItemStack s = new ItemStack(i); for (int k = 0; k < a.length; k += 2) { @SuppressWarnings("unchecked") var e = ench(h, (ResourceKey<Enchantment>) a[k]); int l = (Integer) a[k + 1]; EnchantmentHelper.updateEnchantments(s, x -> x.set(e, l)); } return s; }
    static int level(GameTestHelper h, ItemStack s, ResourceKey<Enchantment> k) { return EnchantmentHelper.getEnchantmentsForCrafting(s).getLevel(ench(h, k)); }
    static void eat(GameTestHelper h, ServerPlayer p, BookMenu m, ItemStack s) { yes(h, shift(p, m, BookBE.SLOTS, s), "would not take " + s); press(p, m, BookMenu.CHEW); }

    @GameTest(template = "arena") public static void theBookEatsAndSpits(GameTestHelper h) {
        ServerPlayer p = player(h); BookMenu m = openBook(h, p); BookBE b = book(h); p.giveExperienceLevels(20); eat(h, p, m, with(h, Items.GOLDEN_SWORD, Enchantments.SHARPNESS, 5, Enchantments.LOOTING, 3, Enchantments.VANISHING_CURSE, 1)); yes(h, b.box.getItem(0).isEmpty() && b.pages.size() == 2 && b.mood() == 4, "pages " + b.pages + " mood " + b.mood());
        int sharp = b.pages.get(0).what().is(Enchantments.SHARPNESS) ? 0 : 1; b.box.setItem(BookBE.GEAR, new ItemStack(Items.DIAMOND_SWORD)); yes(h, "lapis".equals(b.spitting(sharp, p)), "without lapis"); press(p, m, BookMenu.PAGE + sharp); yes(h, b.pages.size() == 2, "gave it for free"); b.box.setItem(BookBE.LAPIS, new ItemStack(Items.LAPIS_LAZULI, 9)); press(p, m, BookMenu.PAGE + sharp);
        yes(h, level(h, b.box.getItem(BookBE.GEAR), Enchantments.SHARPNESS) == 5 && b.pages.size() == 1 && b.box.getItem(BookBE.LAPIS).getCount() == 4 && p.experienceLevel == 15, "spat " + b.box.getItem(BookBE.GEAR).getComponents() + " lapis " + b.box.getItem(BookBE.LAPIS) + " levels " + p.experienceLevel);
        yes(h, "page".equals(b.spitting(4, p)), "no such page"); press(p, m, BookMenu.PAGE + 4); press(p, m, BookMenu.PAGE - 3); b.box.setItem(BookBE.GEAR, new ItemStack(Items.IRON_BOOTS)); yes(h, "wont".equals(b.spitting(0, p)), "looting on boots"); b.box.setItem(BookBE.GEAR, new ItemStack(Items.BOOK)); press(p, m, BookMenu.PAGE); ItemStack s = b.box.getItem(BookBE.GEAR); yes(h, s.is(Items.ENCHANTED_BOOK) && level(h, s, Enchantments.LOOTING) == 3 && b.pages.isEmpty(), "book " + s); yes(h, "no_pages".equals(b.spitting(0, p)), "no pages"); done(h, p);
    }
    @GameTest(template = "arena") public static void aHungryBookGivesLess(GameTestHelper h) {
        ServerPlayer p = player(h); p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); BookMenu m = openBook(h, p); BookBE b = book(h); p.giveExperienceLevels(60); b.box.setItem(BookBE.LAPIS, new ItemStack(Items.LAPIS_LAZULI, 64)); eat(h, p, m, with(h, Items.ENCHANTED_BOOK, Enchantments.EFFICIENCY, 5)); eat(h, p, m, with(h, Items.ENCHANTED_BOOK, Enchantments.PROTECTION, 4)); eat(h, p, m, with(h, Items.ENCHANTED_BOOK, Enchantments.SHARPNESS, 1)); int[] seen = new int[5]; Item[] on = {Items.DIAMOND_PICKAXE};
        yes(h, b.mood() == 4 && b.strength(b.pages.get(0)) == 5, "stuffed"); var full = b.pages.get(0); for (int want : new int[]{100, 85, 70, 55, 40, 25, 10}) { var t = b.saveWithFullMetadata(h.getLevel().registryAccess()); t.putInt("fed", want); b.loadWithComponents(t, h.getLevel().registryAccess()); seen[b.mood()] = b.strength(full); } yes(h, seen[4] == 5 && seen[3] == 5 && seen[2] == 5 && seen[1] == 4 && seen[0] == 3, "strengths " + Arrays.toString(seen));
        b.box.setItem(BookBE.GEAR, new ItemStack(on[0])); int xp = p.experienceLevel; press(p, m, BookMenu.PAGE); yes(h, level(h, b.box.getItem(BookBE.GEAR), Enchantments.EFFICIENCY) == 3 && p.experienceLevel == xp - 3 && b.box.getItem(BookBE.LAPIS).getCount() == 61, "starving gave " + b.box.getItem(BookBE.GEAR).getComponents()); int was = b.mood(); eat(h, p, m, new ItemStack(Items.BOOK)); eat(h, p, m, new ItemStack(Items.BOOK)); eat(h, p, m, new ItemStack(Items.BOOK)); yes(h, b.mood() > was && b.pages.size() == 2, "plain books feed: " + b.mood()); done(h, p);
    }
    @GameTest(template = "arena") public static void theBookRefusesAndLosesNothing(GameTestHelper h) {
        ServerPlayer p = player(h); BookMenu m = openBook(h, p); BookBE b = book(h); eat(h, p, m, with(h, Items.IRON_BOOTS, Enchantments.PROTECTION, 2, Enchantments.UNBREAKING, 1, Enchantments.MENDING, 1, Enchantments.DEPTH_STRIDER, 1)); yes(h, b.pages.size() == 4, "pages " + b.pages.size()); ItemStack two = with(h, Items.BOW, Enchantments.POWER, 1, Enchantments.PUNCH, 1); eat(h, p, m, two); yes(h, b.pages.size() == 4 && ItemStack.isSameItemSameComponents(b.box.getItem(0), two), "ate more than fits"); m.clicked(0, 0, ClickType.QUICK_MOVE, p); yes(h, b.box.getItem(0).isEmpty(), "bow stuck");
        yes(h, !shift(p, m, BookBE.SLOTS, new ItemStack(Items.DIRT)), "eats dirt"); p.getInventory().clearContent(); int prot = -1; for (int i = 0; i < 4; i++) if (b.pages.get(i).what().is(Enchantments.PROTECTION)) prot = i; b.box.setItem(BookBE.LAPIS, new ItemStack(Items.LAPIS_LAZULI, 9)); b.box.setItem(BookBE.GEAR, with(h, Items.IRON_BOOTS, Enchantments.FIRE_PROTECTION, 1)); yes(h, Enchantment.areCompatible(ench(h, Enchantments.PROTECTION), ench(h, Enchantments.FIRE_PROTECTION)) || "clash".equals(b.spitting(prot, p)), "clash"); b.box.setItem(BookBE.GEAR, with(h, Items.IRON_BOOTS, Enchantments.PROTECTION, 4)); yes(h, "already".equals(b.spitting(prot, p)), "already"); b.box.setItem(BookBE.GEAR, new ItemStack(Items.IRON_BOOTS)); yes(h, "levels".equals(b.spitting(prot, p)), "levels");
        var t = b.saveWithFullMetadata(h.getLevel().registryAccess()); BookBE c = new BookBE(b.getBlockPos(), b.getBlockState()); c.loadWithComponents(t, h.getLevel().registryAccess()); yes(h, c.pages.equals(b.pages) && c.mood() == b.mood(), "forgot its pages"); p.closeContainer(); h.setBlock(AT, Blocks.AIR); yes(h, lying(h, Items.ENCHANTED_BOOK) == 4 && lying(h, Items.LAPIS_LAZULI) == 9 && lying(h, Items.IRON_BOOTS) == 1, "broken: books " + lying(h, Items.ENCHANTED_BOOK)); sweep(h); done(h, p);
    }
    @GameTest(template = "arena") public static void bothCanBeMadeAndPickedUp(GameTestHelper h) {
        ServerPlayer p = player(h); var ra = h.getLevel().registryAccess(); for (var b : List.of(HungryMimics.BREWER.get(), HungryMimics.SPELLBOOK.get())) { yes(h, h.getLevel().getRecipeManager().getRecipes().stream().anyMatch(r -> r.value().getResultItem(ra).is(b.asItem())), "no way to make " + b); h.setBlock(AT, b); p.gameMode.destroyBlock(h.absolutePos(AT)); yes(h, lying(h, b.asItem()) == 1, b + " did not drop"); sweep(h); yes(h, !new ItemStack(b).getHoverName().getString().contains("."), "no name"); } done(h, p);
    }
}
