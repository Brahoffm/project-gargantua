package com.daworld.nexus;

import com.daworld.ironstar.Reg;
import com.daworld.ironstar.machine.Making;
import com.daworld.starwrought.recipe.MakeRecipe;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

import java.util.*;
import java.util.function.ToLongFunction;

/** Every recipe a Nexus can follow, sorted by what it makes, and the reckoning that turns an order into what is taken and what is made. */
public final class Crafts {
    /** one part of a recipe: any of these, n of it */
    public record Part(List<Key> any, long n) { }
    /** machine is null at the crafting table */
    public record Way(ResourceLocation id, List<Part> in, Key out, int count, List<Key> left, Item machine, int time) { }
    private static Map<Item, List<Way>> table; private static RecipeManager of; private static int all;

    /** made once, and again after the recipes were loaded anew */
    public static Map<Item, List<Way>> ways(MinecraftServer s) {
        RecipeManager m = s.getRecipeManager(); /* a reload brings a new manager; some mods only put the same recipes in again */ if (table != null && of == m && all == m.getRecipes().size()) return table; long t = System.nanoTime(); Map<Item, List<Way>> w = new HashMap<>(); var r = s.registryAccess(); all = m.getRecipes().size();
        for (RecipeHolder<?> h : m.getRecipes()) try { Way q = way(h, r); if (q != null) w.computeIfAbsent(q.out.item, k -> new ArrayList<>()).add(q); } catch (RuntimeException e) { Nexus.LOG.debug("The Nexus leaves out {}", h.id(), e); }
        // the table before machines, and few parts before many
        w.values().forEach(l -> l.sort(Comparator.comparing((Way q) -> q.machine != null).thenComparing(q -> q.in.size()).thenComparing(q -> q.id.toString()))); of = m; table = w;
        Nexus.LOG.info("The Nexus knows {} recipes for {} items ({} ms)", w.values().stream().mapToInt(List::size).sum(), w.size(), (System.nanoTime() - t) / 1_000_000); return w;
    }
    /** done while the server starts, so that nobody waits for it at the first search */
    static void warm(MinecraftServer s) { ways(s).values().forEach(l -> l.getFirst().out.name()); for (Hub h : Hubs.all()) h.vault.items.forEach(e -> e.key.name()); }
    static void forget() { SAME.clear(); table = null; of = null; all = 0; }
    private static Item item(String id) { return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).orElse(null); }
    private static Way way(RecipeHolder<?> h, HolderLookup.Provider r) {
        Recipe<?> q = h.value();
        if (q instanceof Making m) {
            if (m.result().isEmpty() || m.hammer() || m.chance() < 1 && m.extra().isEmpty()) { if (m.result().isEmpty() || m.hammer()) return null; }
            Item by = m.kind() == Making.Kind.BENCH ? item("ironstar:auto_bench") : item("ironstar:" + m.kind().id); if (by == null) return null; List<Part> in = new ArrayList<>();
            for (SizedIngredient i : m.in()) { List<Key> any = any(i.ingredient()); if (any.isEmpty()) return null; in.add(new Part(any, i.count())); } for (SizedFluidIngredient f : m.liquids()) { List<Key> any = Arrays.stream(f.getFluids()).map(Key::of).distinct().toList(); if (any.isEmpty()) return null; in.add(new Part(any, f.amount())); }
            return new Way(h.id(), in, Key.of(m.result()), m.result().getCount(), List.of(), by, m.time());
        }
        if (q instanceof MakeRecipe m) {
            if (m.kind() != MakeRecipe.Kind.FUSING || !m.possible()) return null; List<Part> in = new ArrayList<>(); for (var p : m.in()) in.add(new Part(any(p.item()), p.n())); return new Way(h.id(), in, Key.of(m.out()), m.out().getCount(), List.of(), item("starwrought:alloy_fuser"), m.time());
        }
        if (q.isSpecial()) return null; ItemStack out = q.getResultItem(r); if (out == null || out.isEmpty()) return null; Item by; int time = 0;
        if (q instanceof CraftingRecipe) { by = null; if (!(q.getClass() == ShapedRecipe.class || q.getClass() == ShapelessRecipe.class)) return null; }
        else if (q instanceof SmeltingRecipe c) { by = Items.FURNACE; time = c.getCookingTime(); } else if (q instanceof StonecutterRecipe) by = Items.STONECUTTER; else return null;
        Map<List<Key>, Long> need = new LinkedHashMap<>(); for (Ingredient i : q.getIngredients()) { if (i.isEmpty()) continue; List<Key> any = any(i); if (any.isEmpty()) return null; need.merge(any, 1L, Long::sum); } if (need.isEmpty()) return null;
        List<Part> in = new ArrayList<>(); List<Key> left = new ArrayList<>(); need.forEach((k, n) -> in.add(new Part(k, n)));
        return new Way(h.id(), in, Key.of(out), out.getCount(), left, by, time);
    }
    private static List<Key> any(Ingredient i) { Set<Key> s = new LinkedHashSet<>(); for (ItemStack x : i.getItems()) if (!x.isEmpty() && !x.is(Items.BARRIER)) s.add(Key.of(x)); List<Key> l = List.copyOf(s); List<Key> was = SAME.putIfAbsent(l, l); return was == null ? l : was; }
    /** the same choice of things stands in very many recipes */ private static final Map<List<Key>, List<Key>> SAME = new HashMap<>();

    // ---------- one order
    /** change: what is used up (below 0) and what there is afterwards (above 0). ticks: how long machines need for it */
    public static final class Plan { public final Map<Key, Long> change = new LinkedHashMap<>(); public final Map<Key, Long> missing = new LinkedHashMap<>(); public final Map<Item, Long> machines = new LinkedHashMap<>(); public boolean ok, hard; public long ticks; }
    private final Map<Item, List<Way>> ways; private final ToLongFunction<Key> has; private final Plan plan = new Plan(); private final Map<Key, Long> delta = new HashMap<>(); private final Set<Key> busy = new HashSet<>(); private final ArrayDeque<Object[]> undo = new ArrayDeque<>(); private final int most; private final boolean machines; private int steps; private Map<Key, Long> firstMissing;
    private Crafts(Map<Item, List<Way>> w, ToLongFunction<Key> has, boolean machines, int most) { ways = w; this.has = has; this.machines = machines; this.most = most; }
    /** what it takes to make n more of k. Nothing is moved yet */
    /** What is ordered is never made out of itself, or nine ingots would turn into a block and back again. Only where that really gives more, as with smithing templates, is it allowed. */
    public static Plan plan(MinecraftServer s, ToLongFunction<Key> has, Key k, long n, boolean machines, int most) {
        Plan p = reckon(s, x -> x.equals(k) ? 0 : has.applyAsLong(x), k, n, machines, most); if (p.ok || p.hard || n > 1_000_000_000 || has.applyAsLong(k) <= 0) return p;
        long ask = n; for (int i = 0; i < 2; i++) { Plan q = reckon(s, has, k, ask, machines, most); long got = q.change.getOrDefault(k, 0L); if (!q.ok || got <= 0) return p; if (got >= n) return q; ask = Math.ceilDiv(Math.multiplyExact(ask, n), got); } return p;
    }
    private static Plan reckon(MinecraftServer s, ToLongFunction<Key> has, Key k, long n, boolean machines, int most) {
        Crafts c = new Crafts(ways(s), has, machines, most); Plan p = c.plan; c.steps = 40_000; p.ok = c.make(k, n, 0) && c.steps > 0; p.hard = c.steps <= 0; if (!p.ok) { if (c.firstMissing != null) p.missing.putAll(c.firstMissing); return p; }
        c.delta.forEach((q, v) -> { if (v != 0) p.change.put(q, v); }); p.machines.forEach((m, t) -> p.ticks += Math.ceilDiv(t, Math.clamp(has.applyAsLong(Key.of(m)), 1, most))); return p;
    }
    private long free(Key k) { return Math.max(0, has.applyAsLong(k) + delta.getOrDefault(k, 0L)); }
    private void add(Key k, long n) { undo.push(new Object[]{delta, k, n}); delta.merge(k, n, Long::sum); }
    private void work(Item m, long t) { undo.push(new Object[]{plan.machines, m, t}); plan.machines.merge(m, t, Long::sum); }
    @SuppressWarnings("unchecked") private void back(int to) { while (undo.size() > to) { Object[] u = undo.pop(); ((Map<Object, Long>) u[0]).merge(u[1], -(long) u[2], Long::sum); } }
    /** adds n of k to what there is, by the first recipe that works out */
    private boolean make(Key k, long n, int deep) {
        if (deep > 24 || !k.isItem() || busy.contains(k)) return false; List<Way> l = ways.get(k.item); if (l == null) return false; busy.add(k);
        try {
            // first what needs nothing made before, so that ore isn't pressed into blocks only to be smelted
            for (int round = l.size() > 1 ? 0 : 1; round < 2; round++) for (Way w : l) { if (l.size() > 1 && round == 0 != ready(w, n)) continue;
                if (!w.out.equals(k)) continue; if (--steps <= 0) return false; if (w.machine != null && (!machines || has.applyAsLong(Key.of(w.machine)) <= 0)) { if (machines && deep == 0) miss(Key.of(w.machine), 1); continue; }
                long times = Math.ceilDiv(n, w.count); if (times > Long.MAX_VALUE / 1_000_000) return false; int mark = undo.size(); boolean ok = true; for (Part p : w.in) if (!need(p, p.n * times, times, deep)) { ok = false; break; }
                if (ok) { add(k, times * w.count); if (w.machine != null) work(w.machine, Math.max(1, w.time) * times); return true; } back(mark);
            }
        } finally { busy.remove(k); } return false;
    }
    private boolean ready(Way w, long n) { long times = Math.ceilDiv(n, w.count); if (times > Long.MAX_VALUE / 1_000_000) return false; for (Part p : w.in) { long left = p.n * times; for (Key k : p.any) if ((left -= free(k)) <= 0) break; if (left > 0) return false; } return true; }
    private boolean need(Part p, long n, long times, int deep) {
        for (Key k : p.any) { if (--steps <= 0) return false; long f = Math.min(n, free(k)); if (f <= 0) continue; use(k, f); if ((n -= f) == 0) return true; }
        int tries = 0; for (Key k : p.any) { if (++tries > 40 || steps <= 0) break; int mark = undo.size(); if (make(k, n, deep + 1) && free(k) >= n) { use(k, n); return true; } back(mark); }
        miss(p.any.getFirst(), n); return false;
    }
    private void use(Key k, long n) { add(k, -n); if (k.isItem() && k.one().hasCraftingRemainingItem()) { ItemStack r = k.one().getCraftingRemainingItem(); if (!r.isEmpty()) add(Key.of(r), n * r.getCount()); } }
    private void miss(Key k, long n) { if (firstMissing == null) firstMissing = new LinkedHashMap<>(); if (firstMissing.size() < 6 || firstMissing.containsKey(k)) firstMissing.merge(k, n, Math::min); }
}
