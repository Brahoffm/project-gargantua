package com.daworld.nexus;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.*;

/** Machines that a Nexus keeps filled: so many of this, or of everything like it, are always in there, and what comes out is brought back. */
public final class Supply {
    public static final int MOST = 6;
    /** all: not only this very thing, but its whole group, such as every raw ore. have and out are only for the desk */
    public static final class Rule { public final Key key; public long n; public boolean all; public long have; public boolean out; public Rule(Key k, long n, boolean all) { key = k; this.n = n; this.all = all && group(k) != null; } boolean fits(Key k) { String g = all ? group(key) : null; return g != null ? k.isItem() && k.data.isEmpty() && in(k, g) : k.equals(key); } }
    private static final String[] GROUPS = {"c:raw_materials", "c:ores", "c:ingots", "c:dusts", "c:gems", "c:nuggets", "minecraft:logs", "minecraft:planks", "c:crops", "c:seeds", "c:foods", "c:cobblestones", "c:sands"};
    private static final Map<String, TagKey<Item>> TAGS = new LinkedHashMap<>(); static { for (String s : GROUPS) TAGS.put(s, TagKey.create(Registries.ITEM, ResourceLocation.parse(s))); }
    @SuppressWarnings("deprecation") private static boolean in(Key k, String g) { return k.item.builtInRegistryHolder().is(TAGS.get(g)); }
    /** the group a thing belongs to, or null */
    public static String group(Key k) { if (k.isItem()) for (String s : GROUPS) if (in(k, s)) return s; return null; }

    private static List<IItemHandler> sides(ServerLevel l, Link x, BlockEntity be) {
        IItemHandler one = big(be); if (one != null) return List.of(one); List<IItemHandler> all = new ArrayList<>(); List<Direction> d = new ArrayList<>(); if (x.side != null) d.add(x.side); for (Direction q : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.UP, Direction.DOWN}) if (q != x.side) d.add(q);
        for (Direction q : d) { IItemHandler h = l.getCapability(Capabilities.ItemHandler.BLOCK, x.at.pos(), null, be, q); if (h != null) all.add(h); } if (all.isEmpty()) { IItemHandler h = l.getCapability(Capabilities.ItemHandler.BLOCK, x.at.pos(), null, be, null); if (h != null) all.add(h); } return all;
    }
    /** our own great machines have hatches for pipes, but a carrier flies right to them */
    static IItemHandler big(BlockEntity be) { return be instanceof com.daworld.starwrought.machine.MultiBE m && m.built() ? m.automation : null; }
    static boolean machine(ServerLevel l, net.minecraft.core.BlockPos p) { BlockEntity b = l.getBlockEntity(p); return b instanceof AbstractFurnaceBlockEntity || b instanceof com.daworld.starwrought.machine.MachineBE; }
    /** what this machine usually wants, for the button that fills it in */
    static List<Rule> usual(BlockEntity b) { if (b instanceof com.daworld.starwrought.machine.OrreryBE) return List.of(new Rule(Key.of(net.minecraft.world.item.Items.RAW_IRON), 256, true), new Rule(Key.of(com.daworld.starwrought.Reg.STARDUST.get().asItem()), 16, false), new Rule(Key.of(com.daworld.starwrought.Reg.MATTER_ITEM.get().asItem()), 4, false)); return b instanceof AbstractFurnaceBlockEntity && !(b instanceof net.minecraft.world.level.block.entity.SmokerBlockEntity) ? List.of(new Rule(Key.of(net.minecraft.world.item.Items.RAW_IRON), 64, true), new Rule(Key.of(net.minecraft.world.item.Items.COAL), 16, false)) : List.of(); }
    /** a plain chest would be emptied, so there it is off at first */
    static boolean gives(ServerLevel l, Link x) { return l == null || !(l.getBlockEntity(x.at.pos()) instanceof Container c) || c instanceof WorldlyContainer; }

    /** one visit, once a second; returns how much looking it took */
    static int run(Hub hub, Link x, MinecraftServer s) {
        x.next = s.getTickCount() + 20; ServerLevel l = x.level(s); if (l == null) { x.state = Link.State.FAR; x.next += 20; return 1; } BlockEntity be = l.getBlockEntity(x.at.pos()); List<IItemHandler> all = sides(l, x, be); if (all.isEmpty()) { x.state = Link.State.GONE; x.next += 80; return 2; }
        if (!hub.running() || !hub.on[0]) { x.state = Link.State.STOPPED; return 1; } x.state = Link.State.OK; x.slots = all.getFirst().getSlots(); int used = 0; Key seen = null; boolean home = false;
        // what is done comes out first, so that there is room for more. From furnaces and their like only below, as hoppers do it, or the fuel would come along
        if (x.back) { List<IItemHandler> from = all; if (be instanceof WorldlyContainer) { IItemHandler h = l.getCapability(Capabilities.ItemHandler.BLOCK, x.at.pos(), null, be, Direction.DOWN); from = h == null ? List.of() : List.of(h); }
            for (IItemHandler h : from) for (int i = 0; i < h.getSlots(); i++) { used++; ItemStack st = h.getStackInSlot(i); if (st.isEmpty()) continue; Key k = Key.of(st); if (x.rules.stream().anyMatch(r -> r.fits(k))) continue; int can = (int) Math.min(st.getCount(), hub.wants(k, st.getCount())); if (can <= 0) continue; ItemStack out = h.extractItem(i, can, false); if (out.isEmpty()) continue; hub.put(Key.of(out), out.getCount()); if (seen == null) { seen = Key.of(out); home = true; } } }
        double least = 1; for (Rule r : List.copyOf(x.rules)) {
            long have = 0; for (IItemHandler h : all) { long c = 0; for (int i = 0; i < h.getSlots(); i++) { used++; ItemStack st = h.getStackInSlot(i); if (!st.isEmpty() && r.fits(Key.of(st))) c += st.getCount(); } have = Math.max(have, c); }
            long need = r.n - have, got = 0; r.out = false; if (need > 0) {
                // smelted things go in from above, fuel from the side. Coal is fuel even where a mod can smelt it, but logs become charcoal
                List<IItemHandler> to = all; if (be instanceof AbstractFurnaceBlockEntity) { Key k = r.key; boolean melts = l.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING, new net.minecraft.world.item.crafting.SingleRecipeInput(k.isItem() ? k.one() : ItemStack.EMPTY), l).isPresent(); IItemHandler h = l.getCapability(Capabilities.ItemHandler.BLOCK, x.at.pos(), null, be, melts && (k.one().getBurnTime(net.minecraft.world.item.crafting.RecipeType.SMELTING) <= 0 || k.one().is(net.minecraft.tags.ItemTags.LOGS)) ? Direction.UP : Direction.NORTH); if (h != null) to = List.of(h); }
                if (!r.all) { got = give(hub, to, r.key, need); r.out = got < need && hub.count(r.key) <= 0; if (got > 0) seen = seen == null ? r.key : seen; }
                else { String g0 = group(r.key); List<Key> like = g0 == null ? List.of(r.key) : hub.like(TAGS.get(g0), s); r.out = like.stream().noneMatch(k -> hub.count(k) > 0); int tries = Math.min(24, like.size()); for (int i = 0; i < tries && got < need; i++) { Key k = like.get(Math.floorMod(x.turn++, like.size())); used += 4; long g = give(hub, to, k, Math.min(need - got, k.stackSize())); if (g > 0 && seen == null) seen = k; got += g; } }
            }
            r.have = have + got; least = Math.min(least, r.n <= 0 ? 1 : r.have / (double) r.n);
        }
        x.full = x.rules.isEmpty() ? 0 : (int) (100 * least); if (seen != null) { hub.fly(x, seen, home); hub.changed(); } return used + 2;
    }
    /** from the Nexus into the machine. Tried first, and what doesn't go in after all goes back */
    private static long give(Hub hub, List<IItemHandler> to, Key k, long need) {
        if (!k.isItem() || hub.count(k) <= 0) return 0; long done = 0;
        for (IItemHandler h : to) for (int pass = 0; pass < 2; pass++) for (int i = 0; i < h.getSlots(); i++) {
            if (done >= need) return done; ItemStack st = h.getStackInSlot(i); if (pass == 0 == st.isEmpty() || pass == 0 && !ItemStack.isSameItemSameComponents(st, k.one())) continue;
            int ask = (int) Math.min(need - done, k.stackSize()), can = ask - h.insertItem(i, k.stack(ask), true).getCount(); if (can <= 0) continue; int got = (int) hub.take(k, can); if (got <= 0) return done; ItemStack left = h.insertItem(i, k.stack(got), false); if (!left.isEmpty()) hub.force(Key.of(left), left.getCount()); done += got - left.getCount();
        } return done;
    }
}
