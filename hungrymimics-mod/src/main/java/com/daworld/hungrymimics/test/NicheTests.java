package com.daworld.hungrymimics.test;

import com.daworld.hungrymimics.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.*;

import static com.daworld.hungrymimics.test.MimicTests.*;
import static com.daworld.hungrymimics.test.PotTests.*;

/** Headless checks of what only these two can do: honey, the slow burn, the flask, special mixtures, level 12, odd couples, curses and living gear. */
@GameTestHolder(HungryMimics.MODID)
@PrefixGameTestTemplate(false)
public final class NicheTests {
    static ItemStack perfect(String n) { return Brews.make(new Brews.Result(Brews.ALL.get(n), Kitchen.PERFECT), ItemStack.EMPTY); }
    static MobEffectInstance first(ItemStack s) { return Brews.inside(s).getAllEffects().iterator().next(); }
    static MobEffectInstance of(ItemStack s, Holder<net.minecraft.world.effect.MobEffect> h) { for (var e : Brews.inside(s).getAllEffects()) if (e.is(h)) return e; return null; }
    static ItemStack brew(BrewerBE b, ServerPlayer p, BrewerMenu m, int pushes, ItemStack... in) { b.box.clearContent(); for (int i = 0; i < in.length; i++) b.box.setItem(i, in[i].copy()); b.box.setItem(BrewerBE.BOTTLE, new ItemStack(Items.GLASS_BOTTLE)); press(p, m, BrewerMenu.BREW); if (!b.busy()) return ItemStack.EMPTY; run(b, BrewerBE.REACH - 10); for (int i = 0; i < pushes; i++) press(p, m, BrewerMenu.BREW); run(b, 400); return out(b, 0).copy(); }
    static ServerPlayer fighter(GameTestHelper h) { ServerPlayer p = player(h); p.setGameMode(GameType.SURVIVAL); try { var f = ServerPlayer.class.getDeclaredField("spawnInvulnerableTime"); f.setAccessible(true); f.setInt(p, 0); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); } p.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(AT.getX() + .5, AT.getY(), AT.getZ() + 1.5))); return p; }
    static Zombie zombie(GameTestHelper h) { Zombie z = h.spawnWithNoFreeWill(EntityType.ZOMBIE, AT); z.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY); return z; }

    @GameTest(template = "arena") public static void honeyAndTheFireMakeItLast(GameTestHelper h) {
        ServerPlayer p = player(h); BrewerMenu m = openBrewer(h, p); BrewerBE b = brewer(h); ItemStack one = perfect("swiftness"), honey = new ItemStack(Items.HONEY_BOTTLE); int d = first(one).getDuration(); yes(h, shift(p, m, BrewerBE.SLOTS, honey), "no honey"); ItemStack s = brew(b, p, m, 0, one, honey);
        yes(h, first(s).getDuration() == 2 * d && first(s).getAmplifier() == first(one).getAmplifier() && quality(s) == Kitchen.PERFECT && s.getHoverName().equals(one.getHoverName()), "honey " + s.getComponents()); yes(h, lying(h, Items.GLASS_BOTTLE) == 2, "bottles " + lying(h, Items.GLASS_BOTTLE)); sweep(h);
        yes(h, first(brew(b, p, m, 0, s, honey, honey, honey)).getDuration() == 72000, "an hour is the most"); ItemStack v = brew(b, p, m, 0, potion(Potions.LONG_SWIFTNESS), honey); yes(h, first(v).getDuration() == 19200 && !v.getHoverName().getString().contains("Uncraft"), "bought potion " + v.getHoverName().getString());
        for (Object[] a : new Object[][]{{"honey", honey, ItemStack.EMPTY}, {"honey_none", honey, perfect("healing")}, {"one", one, ItemStack.EMPTY}}) { b.box.clearContent(); b.box.setItem(0, (ItemStack) a[1]); b.box.setItem(1, (ItemStack) a[2]); b.box.setItem(BrewerBE.BOTTLE, new ItemStack(Items.GLASS_BOTTLE)); yes(h, a[0].equals(BrewerBE.problem(b.all())), a[0] + " but " + BrewerBE.problem(b.all())); }
        ItemStack[] raw = parts(Brews.ALL.get("swiftness")).toArray(ItemStack[]::new); ItemStack plain = brew(b, p, m, 0, raw), slow = brew(b, p, m, 3, raw), hot = brew(b, p, m, 12, raw); yes(h, first(plain).getDuration() == d && first(slow).getDuration() == d * 3 / 2 && first(slow).getAmplifier() == 1, "slow burn " + first(slow)); yes(h, first(hot).getDuration() == d && first(hot).getAmplifier() == 2, "roaring " + first(hot)); sweep(h); done(h, p);
    }
    @GameTest(template = "arena") public static void theBigFlaskHoldsEight(GameTestHelper h) {
        ServerPlayer p = fighter(h); ItemStack f = new ItemStack(HungryMimics.FLASK.get()), sw = perfect("swiftness"); for (int i = 0; i < 8; i++) yes(h, BigFlask.pour(f, sw), "pour " + i); yes(h, !BigFlask.pour(f, sw) && BigFlask.left(f) == 8, "a ninth"); ItemStack t = f.finishUsingItem(h.getLevel(), p); yes(h, BigFlask.left(t) == 7 && p.hasEffect(MobEffects.MOVEMENT_SPEED), "drink"); yes(h, !BigFlask.pour(t, perfect("haste")), "two kinds"); for (int i = 0; i < 7; i++) t.finishUsingItem(h.getLevel(), p); yes(h, BigFlask.left(t) == 0 && ItemStack.isSameItemSameComponents(t, new ItemStack(HungryMimics.FLASK.get())), "empty again " + t.getComponents());
        BrewerMenu m = openBrewer(h, p); BrewerBE b = brewer(h); List<ItemStack> l = parts(Brews.ALL.get("haste")); for (int i = 0; i < l.size(); i++) b.box.setItem(i, l.get(i)); yes(h, shift(p, m, BrewerBE.SLOTS, new ItemStack(HungryMimics.FLASK.get())), "flask under the brewer"); b.box.setItem(BrewerBE.BOOST, new ItemStack(Items.GUNPOWDER)); yes(h, "flask_throw".equals(BrewerBE.problem(b.all())), "thrown flask"); b.box.setItem(BrewerBE.BOOST, ItemStack.EMPTY); press(p, m, BrewerMenu.BREW); run(b, 400); yes(h, BigFlask.left(out(b, 0)) == 3, "brewed in " + out(b, 0).getComponents());
        p.getInventory().setItem(0, out(b, 0).copy()); int own = BrewerBE.SLOTS + 27; m.setCarried(perfect("haste")); m.clicked(own, 1, net.minecraft.world.inventory.ClickType.PICKUP, p); yes(h, BigFlask.left(p.getInventory().getItem(0)) == 4 && m.getCarried().is(Items.GLASS_BOTTLE), "right click " + BigFlask.left(p.getInventory().getItem(0)) + " " + m.getCarried()); ItemStack last = p.getInventory().getItem(0).copy(); p.getInventory().setItem(0, ItemStack.EMPTY); p.getInventory().setItem(1, perfect("haste")); m.setCarried(last); m.clicked(own + 1, 1, net.minecraft.world.inventory.ClickType.PICKUP, p); yes(h, BigFlask.left(m.getCarried()) == 5 && p.getInventory().getItem(1).is(Items.GLASS_BOTTLE), "flask on a potion"); m.setCarried(ItemStack.EMPTY); done(h, p);
    }
    @GameTest(template = "arena") public static void perfectPairsMakeSomethingNew(GameTestHelper h) {
        ServerPlayer p = player(h); BrewerMenu m = openBrewer(h, p); BrewerBE b = brewer(h); yes(h, Mixtures.ALL.size() == 8, "mixtures");
        for (var x : Mixtures.ALL.values()) { ItemStack s = brew(b, p, m, 0, perfect(x.two()), perfect(x.one())); yes(h, of(s, x.effect()) != null && of(s, x.effect()).getDuration() == Mixtures.STEP && of(s, Brews.ALL.get(x.one()).effect()) != null && of(s, Brews.ALL.get(x.two()).effect()) != null && !s.getHoverName().getString().contains("."), x.name() + " " + s.getComponents()); ItemStack t = brew(b, p, m, 0, s, new ItemStack(Items.HONEY_BOTTLE)); yes(h, of(t, x.effect()).getDuration() == 2 * Mixtures.STEP, x.name() + " with honey"); }
        ItemStack good = Brews.make(new Brews.Result(Brews.ALL.get("haste"), Kitchen.EXCELLENT), ItemStack.EMPTY); yes(h, of(brew(b, p, m, 0, good, perfect("night_vision")), Mixtures.SIGHT) == null, "not perfect, still special"); yes(h, of(brew(b, p, m, 0, perfect("haste"), perfect("night_vision"), perfect("luck")), Mixtures.SIGHT) == null, "three"); sweep(h); done(h, p);
    }
    @GameTest(template = "arena") public static void theMixturesWork(GameTestHelper h) {
        ServerPlayer p = fighter(h); Zombie z = zombie(h); p.addEffect(new MobEffectInstance(Mixtures.BLAZE, 200)); z.hurt(p.damageSources().playerAttack(p), 2); yes(h, z.isOnFire(), "not burning");
        p.addEffect(new MobEffectInstance(Mixtures.HUNGER, 200)); p.setHealth(10); p.getFoodData().setFoodLevel(10); z.invulnerableTime = 0; z.hurt(p.damageSources().playerAttack(p), 500); yes(h, p.getHealth() == 13 && p.getFoodData().getFoodLevel() == 13, "ate " + p.getHealth() + " " + p.getFoodData().getFoodLevel());
        p.addEffect(new MobEffectInstance(Mixtures.WIND, 200)); p.invulnerableTime = 0; p.hurt(p.damageSources().magic(), 500); yes(h, p.isAlive() && p.getHealth() >= p.getMaxHealth() / 2 && !p.hasEffect(Mixtures.WIND), "second wind " + p.getHealth());
        Zombie g = zombie(h); p.addEffect(new MobEffectInstance(Mixtures.GHOST, 200)); g.setTarget(p); yes(h, g.getTarget() == null, "seen"); p.removeEffect(Mixtures.GHOST); g.setTarget(p); yes(h, g.getTarget() == p, "never seen"); g.discard();
        p.addEffect(new MobEffectInstance(Mixtures.FEATHER, 200)); float was = p.getHealth(); p.invulnerableTime = 0; p.causeFallDamage(30, 1, p.damageSources().fall()); yes(h, p.getHealth() == was, "fell"); p.addEffect(new MobEffectInstance(Mixtures.GUTS, 200)); yes(h, p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE) == 1, "knocked");
        ItemEntity i = new ItemEntity(h.getLevel(), p.getX() + 5, p.getY(), p.getZ(), new ItemStack(Items.STICK)); i.setNoPickUpDelay(); h.getLevel().addFreshEntity(i); MobEffectInstance e = new MobEffectInstance(Mixtures.MAGNET, 200); e.tick(p, () -> { }); yes(h, i.getDeltaMovement().x < -.2, "not pulled " + i.getDeltaMovement()); i.discard(); sweep(h); done(h, p);
    }

    static void fed(GameTestHelper h, BookBE b, int n) { var t = b.saveWithFullMetadata(h.getLevel().registryAccess()); t.putInt("fed", n); b.loadWithComponents(t, h.getLevel().registryAccess()); }
    @GameTest(template = "arena") public static void pagesFuseUpToTwelve(GameTestHelper h) {
        ServerPlayer p = fighter(h); BookMenu m = openBook(h, p); BookBE b = book(h); var ra = h.getLevel().registryAccess(); p.giveExperienceLevels(1000); b.box.setItem(BookBE.LAPIS, new ItemStack(Items.LAPIS_LAZULI, 64)); int xp = p.experienceLevel, u = Pages.usual(ench(h, Enchantments.SHARPNESS)); HungryMimics.LOG.info("usual limits: sharpness {} fortune {} mending {}", u, Pages.usual(ench(h, Enchantments.FORTUNE)), Pages.usual(ench(h, Enchantments.MENDING))); for (int i = 0; i < 2; i++) b.pages.add(new BookBE.Page(ench(h, Enchantments.SHARPNESS), u));
        fed(h, b, 70); yes(h, "fuse_stuffed".equals(b.fusing(0, 1, p)), "past the limit while " + b.mood()); press(p, m, BookMenu.FUSE + 1); yes(h, b.pages.size() == 2, "fused hungry"); fed(h, b, 100); press(p, m, BookMenu.FUSE + 1); yes(h, b.pages.size() == 1 && b.pages.get(0).level() == u + 1 && p.experienceLevel == xp - u - 1 && b.box.getItem(BookBE.LAPIS).getCount() == 63 - u, "one more " + b.pages + " " + p.experienceLevel);
        for (int l = u + 1; l < 12; l++) { fed(h, b, 100); b.box.setItem(BookBE.LAPIS, new ItemStack(Items.LAPIS_LAZULI, 64)); b.pages.add(new BookBE.Page(ench(h, Enchantments.SHARPNESS), l)); press(p, m, BookMenu.FUSE + BookBE.PAGES); yes(h, b.pages.size() == 1 && b.pages.get(0).level() == l + 1, "level " + l + ": " + b.pages); }
        b.pages.add(b.pages.get(0)); yes(h, "fuse_top".equals(b.fusing(0, 1, p)), "thirteen"); b.pages.remove(1); b.box.setItem(BookBE.GEAR, new ItemStack(Items.DIAMOND_SWORD)); fed(h, b, 100); press(p, m, BookMenu.PAGE); ItemStack s = b.box.getItem(BookBE.GEAR); yes(h, level(h, s, Enchantments.SHARPNESS) == 12 && Pages.living(s), "sword " + s.getComponents()); yes(h, Enchantment.getFullname(ench(h, Enchantments.SHARPNESS), 12).getString().endsWith("XII"), "no name for 12");
        for (Object[] a : new Object[][]{{"fuse_match", Enchantments.SHARPNESS, 5, Enchantments.POWER, 5}, {"fuse_one", Enchantments.MENDING, 1, Enchantments.MENDING, 1}, {"fuse_twins", Enchantments.POWER, 4, Enchantments.POWER, 5}, {"fuse_top", Enchantments.LURE, 5, Enchantments.LURE, 5}}) { b.pages.clear(); for (int i = 1; i < 5; i += 2) { @SuppressWarnings("unchecked") var k = (net.minecraft.resources.ResourceKey<Enchantment>) a[i]; b.pages.add(new BookBE.Page(ench(h, k), (Integer) a[i + 1])); } yes(h, a[0].equals(b.fusing(0, 1, p)), a[0] + " but " + b.fusing(0, 1, p)); press(p, m, BookMenu.FUSE + 1); yes(h, b.pages.size() == 2, "pages lost"); }
        press(p, m, BookMenu.FUSE); press(p, m, BookMenu.FUSE + 99); press(p, m, BookMenu.FUSE + 4); yes(h, b.pages.size() == 2, "odd buttons"); done(h, p);
    }
    @GameTest(template = "arena") public static void oddCouplesAndCurses(GameTestHelper h) {
        ServerPlayer p = fighter(h); BookMenu m = openBook(h, p); BookBE b = book(h); p.giveExperienceLevels(200); for (var c : Pages.COUPLES) { b.pages.clear(); fed(h, b, 100); b.box.setItem(BookBE.LAPIS, new ItemStack(Items.LAPIS_LAZULI, 64)); b.pages.add(new BookBE.Page(ench(h, c.two()), 1)); b.pages.add(new BookBE.Page(ench(h, c.one()), 2)); press(p, m, BookMenu.FUSE + 1); yes(h, b.pages.size() == 1 && b.pages.get(0).what().is(c.gives()) && b.pages.get(0).level() == 2, c + " gave " + b.pages); b.box.setItem(BookBE.GEAR, new ItemStack(c.gives() == Pages.MENDING_BITE ? Items.IRON_PICKAXE : Items.IRON_SWORD)); fed(h, b, 100); press(p, m, BookMenu.PAGE); yes(h, level(h, b.box.getItem(BookBE.GEAR), c.gives()) == 2, "not on gear " + c.gives()); }
        fed(h, b, 0); ItemStack s = with(h, Items.IRON_HELMET, Enchantments.BINDING_CURSE, 1, Enchantments.VANISHING_CURSE, 1, Enchantments.PROTECTION, 3); s.setDamageValue(7); b.box.setItem(BookBE.GEAR, s); press(p, m, BookMenu.BITE); ItemStack o = b.box.getItem(BookBE.GEAR); yes(h, o.is(Items.IRON_HELMET) && !Pages.cursed(o) && level(h, o, Enchantments.PROTECTION) == 3 && o.getDamageValue() == 7 && b.mood() == 2, "clean " + o.getComponents() + b.mood()); press(p, m, BookMenu.BITE); yes(h, b.mood() == 2, "ate nothing"); b.box.setItem(BookBE.GEAR, with(h, Items.ENCHANTED_BOOK, Enchantments.BINDING_CURSE, 1)); press(p, m, BookMenu.BITE); yes(h, b.box.getItem(BookBE.GEAR).is(Items.BOOK), "book"); done(h, p);
    }
    @GameTest(template = "arena") public static void theNewEnchantmentsWork(GameTestHelper h) {
        ServerPlayer p = fighter(h); Zombie z = zombie(h); p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, with(h, Items.IRON_SWORD, Pages.LEECH, 4)); p.setHealth(10); z.hurt(p.damageSources().playerAttack(p), 5); yes(h, p.getHealth() == 11.5f, "leech " + p.getHealth()); z.discard();
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, with(h, Items.IRON_SWORD, Pages.WELL_DONE, 5)); int got = 0; for (int i = 0; i < 12; i++) { var c = h.spawnWithNoFreeWill(EntityType.COW, AT); c.hurt(p.damageSources().playerAttack(p), 500); yes(h, lying(h, Items.BEEF) == 0, "raw beef"); got += lying(h, Items.COOKED_BEEF); sweep(h); } yes(h, got > 24, "beef " + got);
        ItemStack k = with(h, Items.IRON_PICKAXE, Pages.MENDING_BITE, 12); k.setDamageValue(100); p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, k); BlockPos at = h.absolutePos(AT); for (int i = 0; i < 20; i++) { h.setBlock(AT, Blocks.STONE); p.gameMode.destroyBlock(at); } yes(h, p.getMainHandItem().getDamageValue() < 95, "pickaxe " + p.getMainHandItem().getDamageValue()); sweep(h);
        float base = 0; int more = 0, back = 0; ItemStack alive = with(h, Items.IRON_SWORD, Enchantments.KNOCKBACK, 12); for (int i = 0; i < 200; i++) { Zombie q = zombie(h); p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, alive); q.hurt(p.damageSources().playerAttack(p), 4); if (q.getMaxHealth() - q.getHealth() > 5) more++; q.discard(); Zombie r = zombie(h); p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY); p.setItemSlot(EquipmentSlot.CHEST, with(h, Items.IRON_CHESTPLATE, Enchantments.PROTECTION, 12)); p.setHealth(20); p.invulnerableTime = 0; p.hurt(p.damageSources().mobAttack(r), 2); if (r.getHealth() < r.getMaxHealth()) back++; r.discard(); } yes(h, more > 8 && more < 65 && back > 8 && back < 65, "bites " + more + " and back " + back); done(h, p);
    }
}
