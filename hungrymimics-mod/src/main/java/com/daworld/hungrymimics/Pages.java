package com.daworld.hungrymimics;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

/** What the Spellbook does with two pages, the enchantments only it knows, and what gear does once an enchantment on it reaches level 12. */
public final class Pages {
    public static final int TOP = 12;
    public static final ResourceKey<Enchantment> WELL_DONE = key("well_done"), MENDING_BITE = key("self_mending_bite"), LEECH = key("leech");
    private static ResourceKey<Enchantment> key(String n) { return ResourceKey.create(Registries.ENCHANTMENT, HungryMimics.rl(n)); }
    public record Couple(ResourceKey<Enchantment> one, ResourceKey<Enchantment> two, ResourceKey<Enchantment> gives) { }
    public static final List<Couple> COUPLES = List.of(new Couple(Enchantments.FIRE_ASPECT, Enchantments.LOOTING, WELL_DONE), new Couple(Enchantments.EFFICIENCY, Enchantments.UNBREAKING, MENDING_BITE), new Couple(Enchantments.SHARPNESS, Enchantments.MENDING, LEECH));
    /** past these levels the game itself breaks or nothing changes any more: with Lure VI no fish would ever bite */
    private static final Map<ResourceKey<Enchantment>, Integer> EARLY = Map.of(Enchantments.LURE, 5, Enchantments.QUICK_CHARGE, 5, Enchantments.SWIFT_SNEAK, 5, Enchantments.DEPTH_STRIDER, 3, Enchantments.RIPTIDE, 9, Enchantments.WIND_BURST, 9);
    public static int top(Holder<Enchantment> e) { return e.unwrapKey().map(k -> EARLY.getOrDefault(k, TOP)).orElse(TOP); }

    private static Method info, most; private static boolean looked;
    /** how far this goes without the book: what Apothic Enchanting allows when it is there, else what the game does */
    public static int usual(Holder<Enchantment> e) {
        int own = e.value().getMaxLevel(); if (!looked) { looked = true; if (ModList.get().isLoaded("apothic_enchanting")) try { info = Class.forName("dev.shadowsoffire.apothic_enchanting.ApothicEnchanting").getMethod("getEnchInfo", Holder.class); most = info.getReturnType().getMethod("getMaxLevel"); } catch (ReflectiveOperationException x) { info = null; HungryMimics.LOG.warn("Apothic Enchanting's levels can not be read, using the game's own", x); } }
        if (info == null) return own; try { return Math.max(own, (Integer) most.invoke(info.invoke(null, e))); } catch (ReflectiveOperationException x) { info = null; HungryMimics.LOG.warn("Apothic Enchanting's levels can not be read, using the game's own", x); return own; }
    }
    /** what two pages become, or null and then why() says what is wrong */
    public static BookBE.Page fuse(BookBE.Page a, BookBE.Page b, HolderLookup.Provider p) {
        if (why(a, b) != null) return null; if (a.what().equals(b.what())) return new BookBE.Page(a.what(), a.level() + 1);
        Couple c = couple(a, b); return p.lookupOrThrow(Registries.ENCHANTMENT).get(c.gives).map(h -> new BookBE.Page(h, Math.min(TOP, Math.max(a.level(), b.level())))).orElse(null);
    }
    public static Couple couple(BookBE.Page a, BookBE.Page b) { for (Couple c : COUPLES) if (a.what().is(c.one) && b.what().is(c.two) || a.what().is(c.two) && b.what().is(c.one)) return c; return null; }
    public static String why(BookBE.Page a, BookBE.Page b) { if (!a.what().equals(b.what())) return couple(a, b) == null ? "fuse_match" : null; return usual(a.what()) <= 1 ? "fuse_one" : a.level() != b.level() ? "fuse_twins" : a.level() >= top(a.what()) ? "fuse_top" : null; }

    /** gear with something of level 12 on it is alive */
    public static boolean living(ItemStack s) { if (s.isEmpty() || s.is(Items.ENCHANTED_BOOK)) return false; ItemEnchantments e = s.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY); if (e.isEmpty()) return false; for (var x : e.entrySet()) if (x.getIntValue() >= TOP) return true; return false; }
    public static boolean cursed(ItemStack s) { return EnchantmentHelper.getEnchantmentsForCrafting(s).keySet().stream().anyMatch(e -> e.is(EnchantmentTags.CURSE)); }
    static int level(Level l, ItemStack s, ResourceKey<Enchantment> k) { return s.isEmpty() ? 0 : l.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(k).map(s::getEnchantmentLevel).orElse(0); }

    private static ItemStack cooked(Level l, ItemStack s) { return s.has(DataComponents.FOOD) ? l.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(s), l).map(r -> r.value().assemble(new SingleRecipeInput(s), l.registryAccess())).filter(r -> r.has(DataComponents.FOOD)).orElse(ItemStack.EMPTY) : ItemStack.EMPTY; }
    private static boolean bites(LivingEntity e) { return e.getRandom().nextInt(100) < 15; }
    private static void snap(LivingEntity e) { e.level().playSound(null, e.blockPosition(), SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.PLAYERS, .5f, 1.5f); }

    static void init() {
        var game = NeoForge.EVENT_BUS;
        game.addListener((LivingDropsEvent e) -> {
            if (!(e.getSource().getEntity() instanceof LivingEntity who)) return; Level l = who.level(); int n = level(l, who.getMainHandItem(), WELL_DONE); if (n == 0) return;
            for (ItemEntity i : e.getDrops()) { ItemStack s = i.getItem(), c = cooked(l, s); if (c.isEmpty() && !s.is(Tags.Items.FOODS_COOKED_MEAT)) continue; ItemStack out = c.isEmpty() ? s.copy() : c.copyWithCount(s.getCount() * c.getCount()); out.setCount(Math.min(out.getMaxStackSize(), out.getCount() + who.getRandom().nextInt(2 + n / 2))); i.setItem(out); }
        });
        game.addListener((BlockEvent.BreakEvent e) -> { Player p = e.getPlayer(); ItemStack s = p.getMainHandItem(); if (e.isCanceled() || !(e.getLevel() instanceof Level l) || l.isClientSide || !s.isDamaged() || e.getState().getDestroySpeed(l, e.getPos()) == 0) return; int n = level(l, s, MENDING_BITE); if (n > 0 && p.getRandom().nextInt(100) < 20 + 7 * n) s.setDamageValue(s.getDamageValue() - 2); });
        game.addListener((LivingDamageEvent.Post e) -> { if (e.getSource().getEntity() instanceof LivingEntity a && e.getSource().getDirectEntity() == a && a != e.getEntity() && a.isAlive()) { int n = level(a.level(), a.getMainHandItem(), LEECH); if (n > 0 && e.getNewDamage() > 0) a.heal(Math.min(e.getNewDamage(), .5f + .25f * n)); } });
        // living gear: the weapon bites along, the armor bites back
        game.addListener((LivingIncomingDamageEvent e) -> {
            if (e.getEntity().level().isClientSide || e.getSource().is(DamageTypes.THORNS) || !(e.getSource().getEntity() instanceof LivingEntity a) || e.getSource().getDirectEntity() != a || a == e.getEntity()) return; LivingEntity v = e.getEntity();
            if (living(a.getMainHandItem()) && bites(a)) { e.setAmount(e.getAmount() * 1.25f + 4); snap(v); }
            for (EquipmentSlot s : EquipmentSlot.values()) if (s.isArmor() && living(v.getItemBySlot(s)) && bites(v)) { snap(a); a.hurt(v.damageSources().thorns(v), 4); break; }
        });
    }
    private Pages() { }
}
