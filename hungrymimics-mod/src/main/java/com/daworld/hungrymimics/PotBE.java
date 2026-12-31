package com.daworld.hungrymimics;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/** What the pot has in its belly, how the cooking is going, and, for whoever is looking, what it is doing right now. */
public final class PotBE extends BlockEntity {
    public static final int MOST = 9, BASE = 9, DISH = 10, MEAL = 11, SLOTS = 12, EAT_TICKS = 46;
    /** HAPPY: petted; LOVE: its favorite, or a good meal; HATE: a bad one; SPIT: everything out */
    public enum Act { NONE(0), EAT(EAT_TICKS), HAPPY(30), LOVE(50), HATE(40), SPIT(18); public final int ticks; Act(int t) { ticks = t; } }
    public final SimpleContainer box = new SimpleContainer(SLOTS) {
        @Override public void setChanged() { super.setChanged(); changed(); }
        @Override public boolean stillValid(Player p) { return !isRemoved(); }
    };
    private int done, total;
    final ContainerData data = new ContainerData() {
        @Override public int get(int i) { return i == 0 ? done : i == 1 ? total : hot() ? 1 : 0; }
        @Override public void set(int i, int v) { }
        @Override public int getCount() { return 3; }
    };
    /** only for the picture: never saved */
    public Act act = Act.NONE; public int actAge, actInfo; public ItemStack bite = ItemStack.EMPTY; public float awake, awakeBefore; private boolean known; private final ArrayDeque<ItemStack> next = new ArrayDeque<>(); public String lastBite = "";

    public PotBE(BlockPos p, BlockState s) { super(HungryMimics.POT_BE.get(), p, s); }
    public String kind() { return ((PotBlock) getBlockState().getBlock()).kind; }
    public Direction facing() { return getBlockState().getValue(PotBlock.FACING); }
    public List<ItemStack> food() { List<ItemStack> l = new ArrayList<>(); for (int i = 0; i < MOST; i++) if (!box.getItem(i).isEmpty()) l.add(box.getItem(i)); return l; }
    public boolean cooking() { return total > 0; }
    /** the ember pot is its own fire */
    public boolean hot() { return level != null && (kind().equals("ember") || Kitchen.hot(level.getBlockState(worldPosition.below()))); }
    public List<ItemStack> takeAll() { return box.removeAllItems(); }
    private void changed() { setChanged(); if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3); }
    public void show(Act a, int info) { if (level != null) level.blockEvent(worldPosition, getBlockState().getBlock(), a.ordinal(), info); }
    private void sound(SoundEvent s, float loud, float high) { level.playSound(null, worldPosition, s, SoundSource.BLOCKS, loud, high); }

    /** why it will not cook: the end of a line it says; null when it can start */
    public static String problem(PotBE b, List<ItemStack> all, boolean hot) {
        List<ItemStack> food = all.subList(0, MOST); if (food.stream().allMatch(ItemStack::isEmpty)) return "empty"; String base = Kitchen.base(all.get(BASE)); var r = Kitchen.judge(food, base, b.kind());
        if (!base.equals("cold") && !hot) return "cold"; String has = Kitchen.dish(all.get(DISH)), want = r.food() == null ? has : r.food().dish(); if (has.isEmpty() && r.food() == null) return "dish"; if (!has.equals(want)) return "need:" + want;
        ItemStack out = all.get(MEAL), meal = Kitchen.meal(r); return out.isEmpty() || ItemStack.isSameItemSameComponents(out, meal) && out.getCount() < out.getMaxStackSize() ? null : "take";
    }
    private List<ItemStack> all() { return box.getItems(); }
    /** starts, or stops when it is at it already; stopping loses nothing */
    public void cook() {
        if (cooking()) { total = done = 0; sound(SoundEvents.FIRE_EXTINGUISH, .4f, 1.3f); changed(); return; } if (problem(this, all(), hot()) != null) return;
        total = 80 + 20 * food().size(); done = 0; sound(SoundEvents.BUCKET_EMPTY, .5f, .8f); changed();
    }
    static void serverTick(Level l, BlockPos p, BlockState s, PotBE b) {
        if (!b.cooking()) return; if ((b.done % 10 == 0 || b.done == b.total - 1) && problem(b, b.all(), b.hot()) != null) { b.total = b.done = 0; b.changed(); return; }
        if (b.done % 25 == 5) b.sound(SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, .5f, .8f); if (++b.done < b.total) return; b.finish();
    }
    private void finish() {
        ItemStack base = box.getItem(BASE); var r = Kitchen.judge(all().subList(0, MOST), Kitchen.base(base), kind()); ItemStack meal = Kitchen.meal(r), out = box.getItem(MEAL), left = Kitchen.left(base); total = done = 0;
        for (int i = 0; i < MOST; i++) { ItemStack rest = all().get(i).getCraftingRemainingItem(); all().set(i, ItemStack.EMPTY); if (!rest.isEmpty()) Block.popResource(level, worldPosition.above(), rest); }
        base.shrink(1); if (!left.isEmpty()) { if (base.isEmpty()) all().set(BASE, left); else Block.popResource(level, worldPosition.above(), left); } box.getItem(DISH).shrink(1); if (out.isEmpty()) all().set(MEAL, meal); else out.grow(1);
        box.setChanged(); show(r.quality() >= Kitchen.GOOD ? Act.LOVE : r.quality() == Kitchen.NEUTRAL ? Act.HAPPY : Act.HATE, r.quality()); sound(r.quality() > Kitchen.POOR ? SoundEvents.NOTE_BLOCK_BELL.value() : SoundEvents.PLAYER_BURP, .7f, r.quality() > Kitchen.POOR ? .8f + .15f * r.quality() : .6f);
    }
    /** gives the ingredients back to whoever asked */
    public void spit(Player p) {
        if (cooking() || food().isEmpty()) return; for (int i = 0; i < MOST; i++) { ItemStack s = all().get(i); all().set(i, ItemStack.EMPTY); if (!s.isEmpty() && !p.getInventory().add(s)) p.drop(s, false); }
        box.setChanged(); show(Act.SPIT, 0); sound(SoundEvents.LLAMA_SPIT, 1, .8f);
    }

    // from here on: what is seen
    private void start(Act a, int info) { act = a; actAge = 0; actInfo = info; }
    private void eat(ItemStack s) { bite = s; lastBite = Kitchen.ingredient(s).map(Kitchen.Ingredient::name).orElse(""); start(Act.EAT, 0); }
    @Override public boolean triggerEvent(int id, int n) { if (id <= 0 || id >= Act.values().length) return false; if (level.isClientSide) { Act a = Act.values()[id]; if (a != Act.HAPPY || act != Act.EAT) { if (a != Act.HAPPY) next.clear(); start(a, n); } } return true; }
    static void clientTick(Level l, BlockPos p, BlockState s, PotBE b) {
        b.awakeBefore = b.awake; boolean near = b.act != Act.NONE || b.cooking() || l.hasNearbyAlivePlayer(p.getX() + .5, p.getY() + .5, p.getZ() + .5, 6); b.awake = Mth.clamp(b.awake + (near ? .12f : -.08f), 0, 1);
        Direction d = b.facing(); double x = p.getX() + .5 + d.getStepX() * .5, y = p.getY() + .62, z = p.getZ() + .5 + d.getStepZ() * .5; var r = l.random;
        if (b.cooking()) { b.done++; if (r.nextInt(3) == 0) l.addParticle(ParticleTypes.WHITE_SMOKE, p.getX() + .5 + r.nextGaussian() * .1, p.getY() + .95, p.getZ() + .5 + r.nextGaussian() * .1, 0, .04, 0); }
        if (b.act == Act.NONE) { if (!b.next.isEmpty()) b.eat(b.next.poll()); else if (b.awake == 0 && r.nextInt(50) == 0) l.addParticle(ParticleTypes.WHITE_SMOKE, p.getX() + .5, p.getY() + .95, p.getZ() + .5, 0, .02, 0); return; }
        int t = b.actAge += 1 + Math.min(3, b.next.size());   // it hurries when more is waiting
        if (b.act == Act.EAT) {
            boolean first = b.next.isEmpty(); if (t % 7 == 0 && t > 12 && t < 38 || !first && t % 12 < 3 && t > 12) { l.playLocalSound(p, SoundEvents.GENERIC_EAT, SoundSource.BLOCKS, .6f, .7f + r.nextFloat() * .2f, false); if (!b.bite.isEmpty()) for (int i = 0; i < 4; i++) l.addParticle(new ItemParticleOption(ParticleTypes.ITEM, b.bite), x, y, z, d.getStepX() * .08 + r.nextGaussian() * .05, .1 + r.nextFloat() * .1, d.getStepZ() * .08 + r.nextGaussian() * .05); }
            if (t >= EAT_TICKS) { if (Kitchen.FAVORITE.get(b.kind()).equals(b.lastBite) && b.next.isEmpty()) { b.start(Act.LOVE, -1); return; } if (b.next.isEmpty()) l.playLocalSound(p, SoundEvents.PLAYER_BURP, SoundSource.BLOCKS, .35f, .7f, false); }
        } else if (b.act == Act.HAPPY && t == 1) l.playLocalSound(p, SoundEvents.CAMEL_AMBIENT, SoundSource.BLOCKS, .6f, 1.5f, false);
        if (t >= b.act.ticks) b.start(Act.NONE, 0);
    }
    public float cooked(float part) { return total == 0 ? 0 : Math.min(1, (done + part) / total); }

    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) { super.saveAdditional(t, p); CompoundTag c = new CompoundTag(); ContainerHelper.saveAllItems(c, box.getItems(), p); t.put("box", c); t.putInt("done", done); t.putInt("total", total); }
    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.loadAdditional(t, p); NonNullList<ItemStack> now = NonNullList.withSize(SLOTS, ItemStack.EMPTY); ContainerHelper.loadAllItems(t.getCompound("box"), now, p); done = t.getInt("done"); total = t.getInt("total");
        for (int i = 0; i < SLOTS; i++) { ItemStack old = box.getItem(i), s = now.get(i); if (i < MOST && known && level != null && level.isClientSide && !s.isEmpty() && !ItemStack.isSameItem(old, s)) next.add(s.copy()); box.getItems().set(i, s); } known = true;
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider p) { return saveCustomOnly(p); }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
