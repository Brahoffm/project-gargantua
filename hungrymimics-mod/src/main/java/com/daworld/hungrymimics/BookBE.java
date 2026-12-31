package com.daworld.hungrymimics;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** The Spellbook: it eats enchanted things, keeps what it tasted on its pages, and spits a page onto other gear. */
public final class BookBE extends MimicBE {
    public static final int EAT = 0, GEAR = 1, LAPIS = 2, SLOTS = 3, PAGES = 5, STUFFED = 100;
    public static final int CHEW = 1, SPIT = 2, PET = 3, FUSE = 4, BITE = 5; private static final int[] TICKS = {0, 44, 30, 24, 44, 44}; private static final int HUNGER = 10;
    /** one enchantment at one level */
    public record Page(Holder<Enchantment> what, int level) { }
    public final List<Page> pages = new ArrayList<>(); private int fed;
    /** only for the picture: what it is chewing */
    public ItemStack bite = ItemStack.EMPTY;

    public BookBE(BlockPos p, BlockState s) { super(HungryMimics.BOOK_BE.get(), p, s, SLOTS); }
    /** 0 starving to 4 stuffed */
    public int mood() { return Math.min(4, fed / 20); }
    public static int ticks(int act) { return TICKS[act]; }
    /** how strong a page comes out: a starving book keeps two levels for itself, a hungry one a single level */
    public int strength(Page p) { return Math.max(1, p.level - Math.max(0, 2 - mood())); }
    public static boolean food(ItemStack s) { return s.is(Items.BOOK) || !EnchantmentHelper.getEnchantmentsForCrafting(s).isEmpty(); }
    public static boolean gear(ItemStack s) { return s.is(Items.BOOK) || s.is(Items.ENCHANTED_BOOK) || s.isDamageableItem() || s.isEnchantable() || s.isEnchanted(); }
    private static List<Page> taste(ItemStack s) { List<Page> l = new ArrayList<>(); EnchantmentHelper.getEnchantmentsForCrafting(s).entrySet().forEach(e -> { if (!e.getKey().is(EnchantmentTags.CURSE)) l.add(new Page(e.getKey(), e.getIntValue())); }); return l; }

    /** why it will not chew, or null */
    public String chewing() { ItemStack s = box.getItem(EAT); return s.isEmpty() ? "book_empty" : taste(s).size() > PAGES - pages.size() ? "book_full" : null; }
    /** why it will not spit this page, or null */
    public String spitting(int page, Player p) {
        if (page < 0 || page >= pages.size()) return pages.isEmpty() ? "no_pages" : "page"; Page e = pages.get(page); ItemStack s = box.getItem(GEAR); if (s.isEmpty()) return "gear"; boolean book = s.is(Items.BOOK) || s.is(Items.ENCHANTED_BOOK); if (!book && !s.supportsEnchantment(e.what)) return "wont";
        var on = EnchantmentHelper.getEnchantmentsForCrafting(s); if (on.getLevel(e.what) >= strength(e)) return "already"; for (Holder<Enchantment> o : on.keySet()) if (!o.equals(e.what) && !Enchantment.areCompatible(o, e.what)) return "clash";
        if (p.hasInfiniteMaterials()) return null; int cost = strength(e); return box.getItem(LAPIS).getCount() < cost ? "lapis" : p.experienceLevel < cost ? "levels" : null;
    }
    void chew() {
        if (chewing() != null) return; ItemStack s = box.getItem(EAT); List<Page> l = taste(s); fed = Math.min(STUFFED, fed + HUNGER * Math.max(1, l.stream().mapToInt(Page::level).sum())); pages.addAll(l); show(CHEW, l.size()); s.shrink(1); box.setChanged();
    }
    void spit(int page, Player p) {
        if (spitting(page, p) != null) return; Page e = pages.remove(page); int to = strength(e); ItemStack s = box.getItem(GEAR); if (s.is(Items.BOOK)) s = s.transmuteCopy(Items.ENCHANTED_BOOK, 1); EnchantmentHelper.updateEnchantments(s, m -> m.set(e.what, to)); box.setItem(GEAR, s);
        if (!p.hasInfiniteMaterials()) { box.getItem(LAPIS).shrink(to); p.giveExperienceLevels(-to); } fed = Math.max(0, fed - HUNGER * 3 / 2); show(SPIT, 0); box.setChanged();
    }
    /** why these two pages will not become one, or null */
    public String fusing(int a, int b, Player p) {
        if (a == b || a < 0 || b < 0 || a >= pages.size() || b >= pages.size()) return "fuse_two"; String why = Pages.why(pages.get(a), pages.get(b)); if (why != null) return why; Page to = Pages.fuse(pages.get(a), pages.get(b), p.registryAccess()); if (to == null) return "fuse_match";
        if (to.level > Pages.usual(to.what) && mood() < 4) return "fuse_stuffed"; if (p.hasInfiniteMaterials()) return null; return box.getItem(LAPIS).getCount() < to.level ? "lapis" : p.experienceLevel < to.level ? "levels" : null;
    }
    void fuse(int a, int b, Player p) {
        if (fusing(a, b, p) != null) return; Page to = Pages.fuse(pages.get(a), pages.get(b), p.registryAccess()); pages.remove(Math.max(a, b)); pages.set(Math.min(a, b), to); if (!p.hasInfiniteMaterials()) { box.getItem(LAPIS).shrink(to.level); p.giveExperienceLevels(-to.level); } fed = Math.max(0, fed - HUNGER * 3 / 2); show(FUSE, 0); box.setChanged();
    }
    /** eats the curses off the gear and leaves the rest */
    void bite() {
        ItemStack s = box.getItem(GEAR); if (!Pages.cursed(s)) return; int[] n = {0}; EnchantmentHelper.updateEnchantments(s, m -> m.removeIf(e -> { boolean c = e.is(EnchantmentTags.CURSE); if (c) n[0]++; return c; })); if (s.is(Items.ENCHANTED_BOOK) && EnchantmentHelper.getEnchantmentsForCrafting(s).isEmpty()) box.setItem(GEAR, s.transmuteCopy(Items.BOOK, 1)); fed = Math.min(STUFFED, fed + 2 * HUNGER * n[0]); show(BITE, 0); box.setChanged();
    }
    void pet() { show(PET, 0); }
    /** what falls out when it is broken: its pages come back as enchanted books */
    List<ItemStack> loose() { return pages.stream().map(p -> EnchantedBookItem.createForEnchantment(new EnchantmentInstance(p.what, p.level))).toList(); }

    @Override protected void arrived(int slot, ItemStack s) { if (slot == EAT) bite = s; }
    @Override protected void start(int id, int n) { if (id == FUSE) bite = new ItemStack(Items.ENCHANTED_BOOK); if (id == BITE) bite = box.getItem(GEAR).copy(); super.start(id, n); }
    static void clientTick(Level l, BlockPos p, BlockState s, BookBE b) {
        b.wake(l, p, false); if (b.act == 0) return; int t = ++b.actAge; Direction d = b.facing(); double x = p.getX() + .5 + d.getStepX() * .4, y = p.getY() + .5, z = p.getZ() + .5 + d.getStepZ() * .4; var r = l.random;
        if (b.act == CHEW || b.act >= FUSE) { if (b.act == FUSE && t == 40) b.hear(SoundEvents.ENCHANTMENT_TABLE_USE, 1, .7f); if (t == 8) b.hear(SoundEvents.EVOKER_FANGS_ATTACK, .6f, 1.3f); if (t > 10 && t < 38 && t % 6 == 0) b.hear(SoundEvents.GENERIC_EAT, .7f, .6f + r.nextFloat() * .2f); if (t == 40) b.hear(SoundEvents.PLAYER_BURP, .5f, .7f); if (t > 8) l.addParticle(ParticleTypes.ENCHANT, x + r.nextGaussian() * .3, y + 1, z + r.nextGaussian() * .3, r.nextGaussian() * .3, -.6, r.nextGaussian() * .3); }
        if (b.act == SPIT) { if (t == 6) { b.hear(SoundEvents.LLAMA_SPIT, 1, .8f); b.hear(SoundEvents.ENCHANTMENT_TABLE_USE, 1, 1); } if (t > 5 && t < 20) l.addParticle(ParticleTypes.ENCHANT, x + d.getStepX() * .7, y + .5, z + d.getStepZ() * .7, -d.getStepX() * .6, -.3, -d.getStepZ() * .6); }
        if (b.act == PET && t == 1) b.hear(SoundEvents.CAMEL_AMBIENT, .6f, 1.1f); if (t >= TICKS[b.act]) b.act = 0;
    }
    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) { super.saveAdditional(t, p); t.putInt("fed", fed); ListTag l = new ListTag(); for (Page e : pages) e.what.unwrapKey().ifPresent(k -> { CompoundTag c = new CompoundTag(); c.putString("id", k.location().toString()); c.putInt("level", e.level); l.add(c); }); t.put("pages", l); }
    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.loadAdditional(t, p); fed = t.getInt("fed"); pages.clear(); var all = p.lookupOrThrow(Registries.ENCHANTMENT);
        for (Tag e : t.getList("pages", Tag.TAG_COMPOUND)) { CompoundTag c = (CompoundTag) e; ResourceLocation id = ResourceLocation.tryParse(c.getString("id")); if (id != null) all.get(ResourceKey.create(Registries.ENCHANTMENT, id)).ifPresent(h -> pages.add(new Page(h, c.getInt("level")))); }
    }
}
