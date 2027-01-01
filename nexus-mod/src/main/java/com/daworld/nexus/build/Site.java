package com.daworld.nexus.build;

import com.daworld.nexus.*;
import com.daworld.nexus.Key;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.EventHooks;

import java.util.*;

/** One building on its way up (or down again). A few blocks each tick, only where the land is loaded, and never over anything that stands there already. */
public final class Site {
    public final UUID id; public final String plan; public final ResourceKey<Level> dim; public final BlockPos at; public final Rotation turn; public boolean paused, down; public int done, blocked; public String lacks = "";
    /** what the builders put there themselves: only that is ever taken down */ private final BitSet mine = new BitSet(); private int[] order; private int next, rest, found; private Hub hub; private Plan p; private double share; public final ArrayDeque<BlockPos> latest = new ArrayDeque<>();
    public Site(UUID id, String plan, ResourceKey<Level> dim, BlockPos at, Rotation turn) { this.id = id; this.plan = plan; this.dim = dim; this.at = at; this.turn = turn; }
    public boolean begun() { return !mine.isEmpty(); }
    /** where a cell of the plan is in the world; the corner stays where it was put, however it is turned */
    public static BlockPos place(Plan p, BlockPos at, Rotation r, BlockPos c) { return at.offset(switch (r) { case CLOCKWISE_90 -> new BlockPos(p.d - 1 - c.getZ(), c.getY(), c.getX()); case CLOCKWISE_180 -> new BlockPos(p.w - 1 - c.getX(), c.getY(), p.d - 1 - c.getZ()); case COUNTERCLOCKWISE_90 -> new BlockPos(c.getZ(), c.getY(), p.w - 1 - c.getX()); default -> c; }); }
    private static boolean whole(BlockState s) { return s.isCollisionShapeFullBlock(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO); }
    private void sort() {
        // whole blocks from the bottom up, then what hangs on them
        List<Integer> l = new ArrayList<>(); for (int i = 0; i < p.cells.length; i++) if (p.cells[i] != 0) l.add(i); boolean[] w = new boolean[p.palette.size()]; for (int i = 1; i < w.length; i++) try { w[i] = whole(p.palette.get(i)); } catch (RuntimeException e) { w[i] = false; }
        l.sort(Comparator.comparingInt(i -> w[p.cells[i]] ? 0 : 1)); order = l.stream().mapToInt(Integer::intValue).toArray();
    }
    public void tick(Hub h, MinecraftServer s, boolean may) {
        hub = h; if (p == null) { p = h.plans.stream().filter(q -> q.id.equals(plan)).findFirst().orElse(null); if (p == null) { h.sites.remove(this); h.changed(); return; } sort(); }
        if (paused || !may || --rest > 0) return; ServerLevel l = s.getLevel(dim); if (l == null) return; share += h.tier().build / (double) Math.max(1, h.sites.size()); int look = 400; FakePlayer who = null;
        while (share >= 1 && look-- > 0) {
            if (next >= order.length) { round(l); return; } int i = order[down ? order.length - 1 - next : next]; BlockPos q = place(p, at, turn, p.pos(i)); if (!l.isLoaded(q)) { next++; found++; continue; }
            BlockState want = p.state(i).rotate(l, q, turn), is = l.getBlockState(q);
            if (down) { next++; if (!mine.get(i)) continue; mine.clear(i); if (is.getBlock() != want.getBlock() || l.getBlockEntity(q) != null) continue; int c = Plan.cost(want); l.setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE); if (c > 0) h.force(Key.of(want.getBlock().asItem()), c); seen(q, want); share--; continue; }
            if (is.getBlock() == want.getBlock()) { next++; done++; continue; } if (mine.get(i)) mine.clear(i);
            if (!is.canBeReplaced() || !l.getWorldBorder().isWithinBounds(q) || l.isOutsideBuildHeight(q)) { next++; blocked++; continue; }
            if (who == null) who = FakePlayerFactory.get(l, new GameProfile(h.owner, h.ownerName.isEmpty() ? "Nexus" : h.ownerName)); if (s.isUnderSpawnProtection(l, q, who) || !l.mayInteract(who, q)) { next++; blocked++; continue; }
            if (!l.isUnobstructed(want, q, CollisionContext.empty())) { next++; found++; continue; }   // someone stands there: next round
            int c = Plan.cost(want); Key k = Key.of(want.getBlock().asItem()); if (c > 0 && !have(k, c)) { next++; found++; if (lacks.isEmpty()) lacks = Hub.name(k).getString(); continue; }
            if (c > 0 && h.take(k, c) < c) { next++; found++; continue; }
            BlockSnapshot was = BlockSnapshot.create(l.dimension(), l, q); l.setBlock(q, want, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE); if (EventHooks.onBlockPlace(who, was, Direction.UP)) { was.restore(Block.UPDATE_CLIENTS); if (c > 0) h.force(k, c); next++; blocked++; continue; }
            mine.set(i); next++; done++; seen(q, want); share--; h.changed();
        }
        if (look <= 0) share = Math.min(share, 1);
    }
    private final Map<Key, Integer> tried = new HashMap<>();
    /** makes what is missing, all of it at once */
    private boolean have(Key k, int c) {
        if (hub.count(k) >= c) return true; int now = Hubs.server().getTickCount(); if (tried.getOrDefault(k, 0) > now) return false; tried.put(k, now + 100); long left = p.needs().getOrDefault(k.item, c); for (Hub.Job j : hub.jobs) if (j.key.equals(k)) return false; String was = hub.lastOrder; boolean ok = hub.order(k, Math.min(left, 4096)) == null || hub.order(k, c) == null; hub.lastOrder = was; return ok && hub.count(k) >= c;
    }
    private void seen(BlockPos q, BlockState s) { latest.addLast(q); while (latest.size() > 6) latest.removeFirst(); hub.fly(2, q.getCenter(), Key.of(s.getBlock().asItem())); }
    private void round(ServerLevel l) {
        boolean all = found == 0; if (all) { finish(l); if (!down) com.daworld.nexus.Deeds.give(l.getServer(), hub, "builder"); hub.sites.remove(this); hub.changed(); return; } lastDone = done; lastBlocked = blocked; lastLacks = lacks; next = found = done = blocked = 0; lacks = ""; rest = 40; tried.values().removeIf(v -> v < Hubs.server().getTickCount());
    }
    private int lastDone, lastBlocked; private String lastLacks = "";
    /** how much stands, how many places are taken by something else, and what there isn't enough of */
    public int stands() { return Math.max(done, lastDone); } public int blocked() { return Math.max(blocked, lastBlocked); } public String lacks() { return lacks.isEmpty() ? lastLacks : lacks; }
    /** now that everything is there, fences join, and water and redstone notice */
    private void finish(ServerLevel l) { for (int i : order) { BlockPos q = place(p, at, turn, p.pos(i)); if (!l.isLoaded(q)) continue; BlockState s = l.getBlockState(q), n = down ? s : Block.updateFromNeighbourShapes(s, l, q); if (!down && s.getBlock() == p.state(i).getBlock() && !n.isAir() && n != s) l.setBlock(q, n, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE); l.blockUpdated(q, s.getBlock()); } }
    public void takeDown() { down = true; paused = false; next = done = blocked = found = 0; lacks = lastLacks = ""; lastDone = lastBlocked = 0; rest = 0; }
    public CompoundTag save() { CompoundTag t = new CompoundTag(); t.putUUID("id", id); t.putString("plan", plan); t.putString("dim", dim.location().toString()); t.putLong("at", at.asLong()); t.putInt("turn", turn.ordinal()); t.putBoolean("paused", paused); t.putBoolean("down", down); t.putLongArray("mine", mine.toLongArray()); return t; }
    public static Site load(CompoundTag t) { Site s = new Site(t.getUUID("id"), t.getString("plan"), ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("dim"))), BlockPos.of(t.getLong("at")), Rotation.values()[Math.floorMod(t.getInt("turn"), 4)]); s.paused = t.getBoolean("paused"); s.down = t.getBoolean("down"); s.mine.or(BitSet.valueOf(t.getLongArray("mine"))); return s; }
}
