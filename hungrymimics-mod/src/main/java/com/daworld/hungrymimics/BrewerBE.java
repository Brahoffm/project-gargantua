package com.daworld.hungrymimics;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** The Blaze Brewer at work: it grunts up its fire, drinks, chomps, and spits the brew into the bottles. */
public final class BrewerBE extends MimicBE {
    public static final int PARTS = 6, BOOST = 6, BOTTLE = 7, SLOTS = 10;
    /** when each part of the show starts; pushing helps between GRUNT and REACH */
    public static final int GRUNT = 14, REACH = 118, POUR = 150, CHOMP = 196, CHEEKS = 232, SPIT = 245, TOTAL = 284;
    public static final int PET = 1, PUSH = 2, DONE = 3, FULL = 100; private static final int HELP = 12;
    private int done, total, heat, burn;
    /** where the fire has to be when the grunting ends, for a slow burn */
    public static final int LOW = 20, HIGH = 50;
    public final ContainerData data = new ContainerData() {
        @Override public int get(int i) { return switch (i) { case 0 -> done; case 1 -> total; case 2 -> heat; default -> burn; }; }
        @Override public void set(int i, int v) { }
        @Override public int getCount() { return 4; }
    };
    /** only for the picture: what falls into a bottle, the color it will spit, how hot it looks */
    public ItemStack drop = ItemStack.EMPTY; public int dropAge = 99, dropSlot; public float fire, fireBefore; public int mix = 0xE07A28; public final int[] flask = new int[3], filled = new int[3];

    public BrewerBE(BlockPos p, BlockState s) { super(HungryMimics.BREWER_BE.get(), p, s, SLOTS); }
    public boolean busy() { return total > 0; }
    public float at(float part) { return total == 0 ? -1 : Math.min(total, done + part); }
    public List<ItemStack> parts() { return all().subList(0, PARTS); }

    /** why it will not brew: the end of a line it says; null when it can start */
    public static String problem(List<ItemStack> all) {
        List<ItemStack> in = all.subList(0, PARTS); long potions = in.stream().filter(Brews::potion).count(), honey = in.stream().filter(Brews::honey).count(), other = in.stream().filter(s -> !s.isEmpty()).count() - potions - honey; if (potions + other + honey == 0) return "brew_empty"; if (potions > 0 && other > 0) return "both"; if (honey > 0 && potions == 0) return "honey"; if (potions == 1 && honey == 0) return "one"; if (honey > 0 && !Brews.stretches(in)) return "honey_none";
        List<ItemStack> b = all.subList(BOTTLE, SLOTS); if (b.stream().noneMatch(BrewerBE::empty)) return b.stream().allMatch(ItemStack::isEmpty) ? "bottle" : "brew_take"; ItemStack boost = all.get(BOOST); return potions > 0 && (boost.is(Items.REDSTONE) || boost.is(Items.GLOWSTONE_DUST)) ? "mixboost" : (boost.is(Items.GUNPOWDER) || boost.is(Items.DRAGON_BREATH)) && b.stream().noneMatch(s -> s.is(Items.GLASS_BOTTLE)) ? "flask_throw" : null;
    }
    /** a bottle he can spit into */
    public static boolean empty(ItemStack s) { return s.is(Items.GLASS_BOTTLE) || s.is(HungryMimics.FLASK) && BigFlask.left(s) == 0; }
    public void press(int button, Player p) {
        switch (button) {
            case BrewerMenu.BREW -> { if (busy()) push(); else if (problem(all()) == null) { total = TOTAL; done = heat = burn = 0; sound(SoundEvents.FIRECHARGE_USE, .5f, .7f); changed(); } }
            case BrewerMenu.SPIT -> { if (busy()) { total = done = heat = burn = 0; sound(SoundEvents.FIRE_EXTINGUISH, .5f, 1); changed(); } else if (parts().stream().anyMatch(s -> !s.isEmpty())) { for (int i = 0; i < PARTS; i++) { ItemStack s = all().get(i); all().set(i, ItemStack.EMPTY); give(p, s); } box.setChanged(); sound(SoundEvents.LLAMA_SPIT, 1, .8f); } }
            case BrewerMenu.PET -> show(PET, 0); default -> { }
        }
    }
    private void push() { if (done < GRUNT || done >= REACH) return; heat = Math.min(FULL, heat + HELP); if (heat == FULL && burn != Brews.ROAR) { burn = Brews.ROAR; sound(SoundEvents.BLAZE_SHOOT, .7f, .6f); } show(PUSH, heat); }
    static void serverTick(Level l, BlockPos p, BlockState s, BrewerBE b) {
        if (!b.busy()) return; if (b.done % 10 == 0 && problem(b.all()) != null) { b.total = b.done = b.heat = b.burn = 0; b.changed(); return; } if (b.burn == Brews.PLAIN && b.heat > 0 && b.done % 2 == 0) b.heat--; if (b.done == REACH && b.burn == Brews.PLAIN && b.heat >= LOW && b.heat <= HIGH) b.burn = Brews.SLOW; if (++b.done >= b.total) b.finish();
    }
    private void finish() {
        List<ItemStack> in = parts(); ItemStack boost = box.getItem(BOOST), out; int fill = SLOTS - BOTTLE, back = 0; if (in.stream().anyMatch(Brews::potion)) { out = Brews.mix(in, boost, burn); fill = 1; back = (int) in.stream().filter(s -> !s.isEmpty()).count(); } else out = Brews.make(Brews.judge(in, burn), boost);
        for (int i = 0; i < PARTS; i++) all().set(i, ItemStack.EMPTY); if (back > 0) Block.popResource(level, worldPosition.above(), new ItemStack(Items.GLASS_BOTTLE, back)); boost.shrink(1); for (int i = BOTTLE; i < SLOTS && fill > 0; i++) if (all().get(i).is(Items.GLASS_BOTTLE)) { all().set(i, out.copy()); fill--; }
        // what the bottles leave goes into a flask; thrown potions do not fit in there
        for (int i = BOTTLE; i < SLOTS && fill > 0; i++) if (all().get(i).is(HungryMimics.FLASK)) while (fill > 0 && BigFlask.pour(all().get(i), out)) fill--;
        int q = out.getOrDefault(HungryMimics.QUALITY.get(), 0); total = done = heat = burn = 0; box.setChanged(); show(DONE, q); sound(q > Kitchen.POOR ? SoundEvents.NOTE_BLOCK_BELL.value() : SoundEvents.PLAYER_BURP, .7f, q > Kitchen.POOR ? .8f + .15f * q : .6f);
    }

    // from here on: what is seen
    @Override protected void arrived(int slot, ItemStack s) { if (slot < PARTS) { drop = s; dropAge = 0; dropSlot = slot / 2; } }
    @Override protected void start(int id, int n) { if (id == PUSH) { heat = n; actInfo = n; hear(SoundEvents.HOGLIN_ANGRY, .5f, .7f + n / 250f); hear(SoundEvents.FIRECHARGE_USE, .35f, .7f + n / 200f); } super.start(id, n); }
    /** the color of what is brewing: that of the finished potion */
    public int color() { List<ItemStack> in = parts(); if (in.stream().allMatch(ItemStack::isEmpty)) { ItemStack o = box.getItem(BOTTLE); return o.has(net.minecraft.core.component.DataComponents.POTION_CONTENTS) ? Brews.inside(o).getColor() & 0xFFFFFF : 0xE07A28; } return Brews.inside(in.stream().anyMatch(Brews::potion) ? Brews.mix(in, ItemStack.EMPTY, 0) : Brews.make(Brews.judge(in, 0), ItemStack.EMPTY)).getColor() & 0xFFFFFF; }
    /** each flask that floats over it holds two of the six parts; its color leans to that of the potion */
    private void look() { mix = color(); for (int i = 0; i < 3; i++) { ItemStack a = box.getItem(i * 2), b = box.getItem(i * 2 + 1); filled[i] = (a.isEmpty() ? 0 : 1) + (b.isEmpty() ? 0 : 1); if (filled[i] > 0) { int c = Brews.color(a.isEmpty() ? b : a), d = Brews.color(b.isEmpty() ? a : b); int f = 0; for (int k = 0; k <= 16; k += 8) f |= (c >> k & 255) + (d >> k & 255) + 2 * (mix >> k & 255) >> 2 << k; flask[i] = f; } }}
    static void clientTick(Level l, BlockPos p, BlockState s, BrewerBE b) {
        b.wake(l, p, b.busy()); if (b.dropAge < 99 && ++b.dropAge == 10) b.hear(SoundEvents.BOTTLE_FILL, .5f, 1.1f + l.random.nextFloat() * .2f); if (b.act != 0 && ++b.actAge > (b.act == PUSH ? 12 : 30)) b.act = 0; if (b.act == PET && b.actAge == 1) b.hear(SoundEvents.CAMEL_AMBIENT, .6f, 1.2f);
        if (l.getGameTime() % 4 == 0) b.look(); b.fireBefore = b.fire; float want = b.busy() ? b.heat / (float) FULL : 0; b.fire += (want - b.fire) * .25f; var r = l.random; Direction d = b.facing(); double x = p.getX() + .5, y = p.getY() + 1, z = p.getZ() + .5;
        if (r.nextInt(b.busy() ? 3 : 14) == 0) l.addParticle(ParticleTypes.SMOKE, x + r.nextGaussian() * .08, y + .35, z + r.nextGaussian() * .08, 0, .02, 0); if (!b.busy()) return; int t = ++b.done; if (b.heat > 0 && b.heat < FULL && t % 2 == 0) b.heat--;
        if (t >= GRUNT && t < REACH) { if ((t - GRUNT) % 26 == 4) { b.hear(SoundEvents.HOGLIN_AMBIENT, .7f, .55f); b.hear(SoundEvents.FIRE_AMBIENT, .8f, .9f); } if (r.nextInt(6) == 0) l.addParticle(ParticleTypes.FLAME, x + r.nextGaussian() * .12, y + .2, z + r.nextGaussian() * .12, 0, .03 + .05 * b.fire, 0); }
        if (t >= POUR && t < POUR + 34 && t % 5 == 0) b.hear(SoundEvents.GENERIC_DRINK, .5f, .8f + r.nextFloat() * .2f); if (t >= CHOMP && t < CHEEKS && t % 7 == 0) b.hear(SoundEvents.GENERIC_EAT, .6f, .7f + r.nextFloat() * .2f); if (t == SPIT) { b.hear(SoundEvents.LLAMA_SPIT, 1, .9f); for (int i = 0; i < 6; i++) l.addParticle(ParticleTypes.SPLASH, x + d.getStepX() * .5, p.getY() + .5, z + d.getStepZ() * .5, d.getStepX() * .1, .1, d.getStepZ() * .1); } if (t == SPIT + 14) b.hear(SoundEvents.ITEM_PICKUP, .6f, .8f);
    }
    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) { super.saveAdditional(t, p); t.putInt("done", done); t.putInt("total", total); t.putInt("heat", heat); t.putInt("burn", burn); }
    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) { super.loadAdditional(t, p); done = t.getInt("done"); total = t.getInt("total"); heat = t.getInt("heat"); burn = t.getInt("burn"); }
}
