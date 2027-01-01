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
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

import java.util.*;
import java.util.function.ToLongFunction;

/** Every recipe a Nexus can follow, sorted by what it makes, and the reckoning that turns an order into what is taken and what is made. */
public final class Crafts {
    /** one part of a recipe: any of these, n of it */
    public record Part(List<Key> any, long n) { }
    /** what comes out beside the main thing, for certain */
    public record Extra(Key key, long n) { }
    /** machine is null at the crafting table. guests: for recipes of other mods, any of these machines will do, and it has to stand in the Assembly Hall. tools are needed but not used up */
    public record Way(ResourceLocation id, List<Part> in, Key out, int count, List<Extra> also, Item machine, int time, List<Item> guests, List<List<Key>> tools, long fe, /** made beside something else */ boolean side) {
        Way(ResourceLocation id, List<Part> in, Key out, int count, Item machine, int time) { this(id, in, out, count, List.of(), machine, time, List.of(), List.of(), 0, false); }
        public boolean guest() { return !guests.isEmpty(); }
    }
    /** a machine the Assembly Hall can use: how many recipes it has, and what else does the same work */
    public record Machine(Item item, int recipes, List<Item> same) { }
    /** by liquid, and by gas */ private static Map<Object, List<Way>> wet = Map.of(); private static Object wets(Key k) { return Gas.is(k) ? k : k.fluid; } private static List<Way> wet(Key k) { return wet.get(wets(k)); } private static List<Machine> known = List.of(); private static Set<Item> fits = Set.of();
    public static List<Machine> machines(MinecraftServer s) { ways(s); return known; }
    /** the recipes for liquids */ public static Collection<List<Way>> liquids(MinecraftServer s) { ways(s); return wet.values(); }
    public static boolean machine(MinecraftServer s, Item i) { ways(s); return fits.contains(i); }
    private static Map<Item, List<Way>> table; private static RecipeManager of; private static int all;

    /** Read once while the server starts. When recipes change later, the old ones stay in use until the new ones are read, a little every tick: see tick. */
    public static Map<Item, List<Way>> ways(MinecraftServer s) { if (table == null) { reading = new Reading(s); reading.step(Long.MAX_VALUE); reading.done(); } return table; }
    private static Reading reading;
    /** Other mods add recipes when they like, some long after the start. Whatever is new is read in the time a tick has left, so that nobody notices */
    static void tick(MinecraftServer s) {
        if (table == null) return; RecipeManager m = s.getRecipeManager(); if (reading == null) { if (of == m && all == m.getRecipes().size()) return; reading = new Reading(s); }
        long most = Math.clamp(40_000_000 - s.getAverageTickTimeNanos(), 2_000_000, 12_000_000); if (reading.step(System.nanoTime() + most)) reading.done();
    }
    /** one round through all recipes. Those that were there the last time aren't read again */
    private static final class Reading {
        private final MinecraftServer s; private final RecipeManager m; private final RecipeHolder<?>[] list; private final Guests g; private final Map<Recipe<?>, List<Way>> had, now = new IdentityHashMap<>(); private final Map<Item, List<Way>> w = new HashMap<>(); private final Map<Object, List<Way>> f = new HashMap<>(); private final Map<List<Item>, Integer> by = new LinkedHashMap<>();
        private final Map<List<Key>, List<Use>> asks = new HashMap<>(); private final Map<Key, List<List<Use>>> u = new HashMap<>(); private int at, phase, fresh, ticks; private Iterator<List<Way>> lists; private Iterator<Map.Entry<List<Key>, List<Use>>> parts; private long spent, longest;
        Reading(MinecraftServer s) { this.s = s; m = s.getRecipeManager(); list = m.getRecipes().toArray(new RecipeHolder<?>[0]); g = new Guests(s.registryAccess()); had = of == m ? read : Map.of(); /* a reload brings a new manager, and maybe new tags */ if (of != m) SAME.clear(); }
        /** goes on until then, and says whether that was all */
        boolean step(long until) { long t = System.nanoTime(); ticks++; boolean over = go(until); t = System.nanoTime() - t; spent += t; longest = Math.max(longest, t); return over; }
        private boolean go(long until) {
            if (phase == 0) { while (at < list.length) { one(list[at++]); if (System.nanoTime() > until) return false; } rest(); lists = every(); phase = 1; }
            // the table before machines, what a recipe is for before what falls off, and few parts before many
            if (phase == 1) { while (lists.hasNext()) { List<Way> l = lists.next(); if (l.size() > 1) l.sort(ORDER); if (System.nanoTime() > until) return false; } lists = every(); phase = 2; }
            if (phase == 2) { while (lists.hasNext()) { for (Way q : lists.next()) for (Part p : q.in) asks.computeIfAbsent(p.any, k -> new ArrayList<>()).add(new Use(q, p.n)); if (System.nanoTime() > until) return false; } parts = asks.entrySet().iterator(); phase = 3; }
            while (parts.hasNext()) { var e = parts.next(); for (Key k : e.getKey()) u.computeIfAbsent(k, q -> new ArrayList<>()).add(e.getValue()); if (System.nanoTime() > until) return false; } return true;
        }
        private Iterator<List<Way>> every() { return java.util.stream.Stream.concat(w.values().stream(), f.values().stream()).iterator(); }
        private void one(RecipeHolder<?> h) {
            List<Way> l = had.get(h.value()); if (l == null) { fresh++; try { Way own; l = h.value() instanceof Making k ? own(h, k) : Guests.knows(Guests.type(h)) ? g.ways(h) : (own = way(h, s.registryAccess(), s.overworld())) == null ? List.of() : List.of(own); } catch (RuntimeException e) { l = List.of(); Nexus.LOG.debug("The Nexus leaves out {}", h.id(), e); } } now.put(h.value(), l);
            for (Way q : l) { if (q.out.isItem()) w.computeIfAbsent(q.out.item, k -> new ArrayList<>()).add(q); else f.computeIfAbsent(wets(q.out), k -> new ArrayList<>()).add(q); if (q.machine != null) by.merge(q.guest() ? q.guests : List.of(q.machine), 1, Integer::sum); }
        }
        private void rest() {
            for (Way q : Guests.built()) { f.computeIfAbsent(wets(q.out), k -> new ArrayList<>()).add(q); by.merge(q.guests, 1, Integer::sum); }
            // a liquid that no recipe makes, but that some recipe gives in a bucket: that is poured out
            for (Fluid q : BuiltInRegistries.FLUID) { Item b = q.getBucket(); if (b != Items.AIR && q.isSource(q.defaultFluidState()) && !f.containsKey(q) && w.containsKey(b)) f.computeIfAbsent(q, k -> new ArrayList<>()).add(new Way(Nexus.rl("pour"), List.of(new Part(List.of(Key.of(b)), 1)), Key.of(q), 1000, List.of(), null, 0, List.of(), List.of(), 0, false)); }
        }
        /** from now on these are the ones in use */
        void done() {
            Set<Item> fit = new HashSet<>(); by.keySet().forEach(fit::addAll); fit.removeIf(i -> Rune.of(i) != null); fits = fit; of = m; all = list.length; read = now; table = w; wet = f; uses = u; reading = null;
            known = by.entrySet().stream().map(e -> new Machine(e.getKey().getFirst(), e.getValue(), e.getKey())).sorted(Comparator.comparingInt((Machine q) -> -q.recipes)).toList(); if (Boolean.getBoolean("starnexus.checks") && had.isEmpty()) told();
            Nexus.LOG.info("The Nexus knows {} recipes for {} items ({} of {} read anew, {} ms in {} ticks, {} ms at most in one)", w.values().stream().mapToInt(List::size).sum(), w.size(), fresh, list.length, spent / 1_000_000, ticks, longest / 1_000_000);
        }
        /** for our own checks: what was left out, and why */
        private void told() {
            Map<String, List<RecipeHolder<?>>> un = new TreeMap<>(); for (RecipeHolder<?> h : list) if (!Guests.knows(Guests.type(h)) && !(h.value() instanceof Making) && now.get(h.value()).isEmpty()) un.computeIfAbsent(Guests.type(h) + " (" + BuiltInRegistries.RECIPE_SERIALIZER.getKey(h.value().getSerializer()) + ")", k -> new ArrayList<>()).add(h); un.forEach((k, l) -> { for (int i = 0; i < Math.min(3, l.size()); i++) Nexus.LOG.info("UNREAD {} x{} : {} {}", k, l.size(), l.get(i * (l.size() - 1) / 2).id(), g.look(l.get(i * (l.size() - 1) / 2))); });
            g.yes.forEach((k, n) -> Nexus.LOG.info("GUEST {}: {} read, left out {}", k, n, g.no.getOrDefault(k, Map.of()))); g.no.forEach((k, n) -> { if (!g.yes.containsKey(k)) Nexus.LOG.info("GUEST {}: NONE read, left out {}", k, n); }); g.sample.forEach((k, n) -> Nexus.LOG.info("GUESTS {} : {}", k, n));
        }
    }
    private static final Comparator<Way> ORDER = Comparator.comparing((Way q) -> q.machine != null).thenComparing(Way::side).thenComparing(q -> q.in.size()).thenComparing(q -> q.id.toString());
    /** what each recipe came to, by the recipe itself */ private static Map<Recipe<?>, List<Way>> read = Map.of();
    /** done while the server starts, so that nobody waits for it at the first search */
    static void warm(MinecraftServer s) { ways(s).values().forEach(l -> l.getFirst().out.name()); for (Hub h : Hubs.all()) h.vault.items.forEach(e -> e.key.name()); }
    static void forget() { SAME.clear(); reading = null; read = Map.of(); uses = Map.of(); table = null; wet = Map.of(); known = List.of(); fits = Set.of(); of = null; all = 0; }
    private static Item item(String id) { return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).orElse(null); }
    /** what our own machines do. The big ones have no item, so a chip of them stands for it */
    private static List<Way> own(RecipeHolder<?> h, Making m) {
        Item by = switch (m.kind()) { case CRUCIBLE -> item("ironstar:seep_crucible"); case BENCH -> item("ironstar:auto_bench"); case CRUSHER -> item("ironstar:powered_crusher"); case KILN -> item("ironstar:field_kiln"); case SEPARATOR, STILL, SPIN, ARC, MELT, RODS -> Chips.works(m.kind()); default -> item("ironstar:" + m.kind().id); }; if (by == null) return List.of(); List<Part> in = new ArrayList<>();
        for (SizedIngredient i : m.in()) { List<Key> any = any(i.ingredient()); if (any.isEmpty()) return List.of(); in.add(new Part(any, i.count())); } for (SizedFluidIngredient f : m.liquids()) { List<Key> any = Arrays.stream(f.getFluids()).map(Key::of).distinct().toList(); if (any.isEmpty()) return List.of(); in.add(new Part(any, f.amount())); }
        List<Extra> out = new ArrayList<>(); if (!m.result().isEmpty() && m.chance() >= 1) out.add(new Extra(Key.of(m.result()), m.result().getCount())); for (var f : List.of(m.pours(), m.also())) if (!f.isEmpty()) out.add(new Extra(Key.of(f), f.getAmount())); List<List<Key>> tools = m.hammer() ? List.of(List.of(Key.of(item("ironstar:rig_hammer")))) : List.of(); List<Way> l = new ArrayList<>(); int rounds = 1;
        // the extra comes out of so many of a hundred; a recipe with nothing but a chance is done as often as it takes
        if (out.isEmpty() && !m.result().isEmpty()) { rounds = (int) Math.ceil(1 / Math.max(.001, m.chance())); out.add(new Extra(Key.of(m.result()), m.result().getCount())); } int r = rounds; List<Part> all = r == 1 ? in : in.stream().map(p -> new Part(p.any, p.n * r)).toList();
        for (Extra e : out) l.add(new Way(h.id(), all, e.key, (int) e.n, out.stream().filter(x -> x != e).toList(), by, m.time() * r, List.of(), tools, 0, !l.isEmpty())); return l;
    }
    private static Way way(RecipeHolder<?> h, HolderLookup.Provider r, net.minecraft.world.level.Level l) {
        Recipe<?> q = h.value();
        if (q instanceof MakeRecipe m) {
            if (m.kind() != MakeRecipe.Kind.FUSING || !m.possible()) return null; List<Part> in = new ArrayList<>(); for (var p : m.in()) in.add(new Part(any(p.item()), p.n())); return new Way(h.id(), in, Key.of(m.out()), m.out().getCount(), item("starwrought:alloy_fuser"), m.time());
        }
        if (q.isSpecial()) return null; ItemStack out = q.getResultItem(r); if (out == null || out.isEmpty()) return null; Item by; int time = 0;
        if (q instanceof CraftingRecipe) { by = null; if (!(q.getClass() == ShapedRecipe.class || q.getClass() == ShapelessRecipe.class) && !plain((CraftingRecipe) q, out, r, l)) return null; }
        else if (q instanceof AbstractCookingRecipe c) { by = q instanceof SmeltingRecipe ? Items.FURNACE : q instanceof BlastingRecipe ? Items.BLAST_FURNACE : q instanceof SmokingRecipe ? Items.SMOKER : q instanceof CampfireCookingRecipe ? Items.CAMPFIRE : null; if (by == null) return null; time = c.getCookingTime(); } else if (q instanceof StonecutterRecipe) by = Items.STONECUTTER; else return null;
        Map<List<Key>, Long> need = new LinkedHashMap<>(); for (Ingredient i : q.getIngredients()) { if (i.isEmpty()) continue; List<Key> any = any(i); if (any.isEmpty()) return null; need.merge(any, 1L, Long::sum); } if (need.isEmpty()) return null;
        List<Part> in = new ArrayList<>(); need.forEach((k, n) -> in.add(new Part(k, n)));
        return new Way(h.id(), in, Key.of(out), out.getCount(), by, time);
    }
    /** Mods bring their own kinds of table recipes, such as the factories of Mekanism that keep what was in the smaller one. It is tried out: with new parts it has to give just what it shows, and leave nothing unusual behind. */
    private static boolean plain(CraftingRecipe q, ItemStack out, HolderLookup.Provider r, net.minecraft.world.level.Level l) {
        List<Ingredient> in = q.getIngredients(); int n = in.size(); if (n == 0 || n > 81 || l == null) return false; List<ItemStack> all = new ArrayList<>(); for (Ingredient i : in) { if (i.isEmpty()) { all.add(ItemStack.EMPTY); continue; } ItemStack x = Arrays.stream(i.getItems()).filter(y -> !y.isEmpty() && !y.is(Items.BARRIER)).findFirst().orElse(null); if (x == null) return false; all.add(x.copyWithCount(1)); }
        for (int w = Math.min(9, n); w > 0; w--) { if (n % w != 0 || n / w > 9) continue; CraftingInput g = CraftingInput.of(w, n / w, all); if (!q.matches(g, l)) continue; ItemStack got = q.assemble(g, r); if (!ItemStack.matches(got, out)) return false; var rest = q.getRemainingItems(g); for (int i = 0; i < rest.size(); i++) { ItemStack x = i < g.size() ? g.getItem(i) : ItemStack.EMPTY, usual = x.hasCraftingRemainingItem() ? x.getCraftingRemainingItem() : ItemStack.EMPTY; if (!ItemStack.matches(usual, rest.get(i))) return false; } return true; } return false;
    }
    static List<Key> any(Ingredient i) { Set<Key> s = new LinkedHashSet<>(); for (ItemStack x : i.getItems()) if (!x.isEmpty() && !x.is(Items.BARRIER)) s.add(Key.of(x)); List<Key> l = List.copyOf(s); List<Key> was = SAME.putIfAbsent(l, l); return was == null ? l : was; }
    /** the same choice of things stands in very many recipes */ private static final Map<List<Key>, List<Key>> SAME = new HashMap<>();

    // ---------- one order
    /** change: what is used up (below 0) and what there is afterwards (above 0). ticks: how long machines need for it */
    public static final class Plan { public final Map<Key, Long> change = new LinkedHashMap<>(); public final Map<Key, Long> missing = new LinkedHashMap<>(); public final Map<Item, Long> machines = new LinkedHashMap<>(); public boolean ok, hard, /** needs a machine of another mod */ guest, /** the Nexus holds every machine it needs, so it can be made without a pad */ own = true; /** it needs a build pad, and a ritual of the Rune Pod */ public boolean pad, rite; /** by the Assembly Hall, and without it */ public long ticks, slow, /** power those machines would have used */ fe; /** magic the runes give for it, and what of that is filled up for it out of the Nexus */ public final Map<Rune, Long> charge = new EnumMap<>(Rune.class), filled = new EnumMap<>(Rune.class); private final Map<String, Long> sum = new HashMap<>(); private final Map<Way, Long> did = new IdentityHashMap<>(); /** what is made one after the other; those of one stage don't need each other */ public List<Step> steps = List.of(); }
    /** n of a thing made on the way. work: how long one machine would be at it, 0 at the table */
    public record Step(Key key, long n, int stage, long work, /** done by the Rune Pod */ boolean rite) { }
    private static List<Step> steps(Plan p) {
        Map<Key, List<Way>> by = new HashMap<>(); p.did.forEach((w, t) -> { if (t > 0) by.computeIfAbsent(w.out, k -> new ArrayList<>()).add(w); }); Map<Way, Integer> stage = new IdentityHashMap<>(); record At(Key k, int s) { } Map<At, long[]> all = new LinkedHashMap<>();
        by.values().forEach(l -> l.forEach(w -> { int s = stage(w, by, stage); long t = p.did.get(w); long[] a = all.computeIfAbsent(new At(w.out, s), q -> new long[3]); if (Rune.of(w.machine) != null) a[2] = 1; a[0] += t * w.count; a[1] += w.machine == null ? 0 : Math.max(1, w.time) * t; }));
        return all.entrySet().stream().map(e -> new Step(e.getKey().k, e.getValue()[0], e.getKey().s, e.getValue()[1], e.getValue()[2] > 0)).sorted(Comparator.comparingInt(Step::stage).thenComparing(q -> q.key.name())).toList();
    }
    private static int stage(Way w, Map<Key, List<Way>> by, Map<Way, Integer> had) { Integer h = had.get(w); if (h != null) return h; had.put(w, 0); int s = 0; for (Part q : w.in) for (Key k : q.any) for (Way x : by.getOrDefault(k, List.of())) s = Math.max(s, stage(x, by, had) + 1); had.put(w, s); return s; }
    private final Map<Item, List<Way>> ways; private final ToLongFunction<Key> has; private final Plan plan = new Plan(); private final Map<Key, Long> delta = new HashMap<>(); private final Set<Key> busy = new HashSet<>(); private final ArrayDeque<Object[]> undo = new ArrayDeque<>(); private final int most; private final boolean machines; private final Hall hall; private int steps; private Map<Key, Long> firstMissing;
    private Crafts(Map<Item, List<Way>> w, ToLongFunction<Key> has, boolean machines, int most, Hall hall) { ways = w; this.has = has; this.machines = machines; this.most = most; this.hall = hall != null && hall.stands() ? hall : null; }
    /** what it takes to make n more of k. Nothing is moved yet */
    /** What is ordered is never made out of itself, or nine ingots would turn into a block and back again. Only where that really gives more, as with smithing templates, is it allowed. */
    public static Plan plan(MinecraftServer s, ToLongFunction<Key> has, Key k, long n, boolean machines, int most) { return plan(s, has, k, n, machines, most, null); }
    public static Plan plan(MinecraftServer s, ToLongFunction<Key> has, Key k, long n, boolean machines, int most, Hall hall) { return plan(s, has, k, n, machines, most, hall, new Guide()); }
    static Plan plan(MinecraftServer s, ToLongFunction<Key> has, Key k, long n, boolean machines, int most, Hall hall, Guide g) {
        Plan p = reckon(s, x -> x.equals(k) ? 0 : has.applyAsLong(x), k, n, machines, most, hall, g); if (p.ok || p.hard || n > 1_000_000_000 || has.applyAsLong(k) <= 0) return p;
        long ask = n; for (int i = 0; i < 2; i++) { Plan q = reckon(s, has, k, ask, machines, most, hall, g); long got = q.change.getOrDefault(k, 0L); if (!q.ok || got <= 0) return p; if (got >= n) return q; ask = Math.ceilDiv(Math.multiplyExact(ask, n), got); } return p;
    }
    private static Plan reckon(MinecraftServer s, ToLongFunction<Key> has, Key k, long n, boolean machines, int most, Hall hall, Guide g) {
        Crafts c = new Crafts(ways(s), has, machines, most, hall); c.steps = 3000; c.plan.ok = c.make(k, n, 0) && c.steps > 0;
        // most orders are easy. For the others it looks first what can be reached at all with what is there, and what that costs
        if (!c.plan.ok) { if (g.cost == null) g.reach(c);
            for (int round = 0; ; round++) {
                c = new Crafts(ways(s), has, machines, most, hall); c.cost = g.cost; c.best = g.best; c.sure = true; c.steps = 20_000; c.plan.ok = c.make(k, n, 0) && c.steps > 0 && c.lacking.isEmpty(); if (c.plan.ok || round == 4 || c.steps <= 0) break;
                // some of it is there, but not enough: then it is looked at how more of it could be made
                Set<Key> few = new HashSet<>(c.lacking.keySet()); few.removeIf(q -> has.applyAsLong(q) <= 0 || !g.tried.add(q)); if (few.isEmpty()) break; g.spent.addAll(few); g.reach(c); if (g.spent.removeIf(q -> !g.cost.containsKey(q))) g.reach(c);
            } Map<Key, Long> lacking = c.steps > 0 ? c.lacking : Map.of();
            // the way it was reached can still run out of something; then every other way is tried too
            if (!c.plan.ok && g.cost.containsKey(k)) { c = new Crafts(ways(s), has, machines, most, hall); c.cost = g.cost; c.best = g.best; c.steps = 40_000; c.plan.ok = c.make(k, n, 0) && c.steps > 0; c.plan.hard = c.steps <= 0 && lacking.isEmpty(); if (!lacking.isEmpty()) c.firstMissing = lacking; } if (!c.plan.ok && c.dear(k) == Double.MAX_VALUE) { c.firstMissing = null; c.why(k, n, 0, new HashSet<>()); } }
        Plan p = c.plan; if (!p.ok) { if (c.firstMissing != null) p.missing.putAll(c.firstMissing); return p; }
        c.delta.forEach((q, v) -> { if (v != 0) p.change.put(q, v); }); p.machines.forEach((m, t) -> { if (t <= 0) return; if (has.applyAsLong(Key.of(m)) <= 0) p.own = false; long own = Rune.of(m) != null ? 1 : Math.clamp(has.applyAsLong(Key.of(m)), 1, most); p.slow += Math.ceilDiv(t, own); p.ticks += Math.ceilDiv(t, hall == null || !hall.stands() ? own : Math.max(own, hall.batch(m))); }); p.guest = p.sum.getOrDefault("guest", 0L) > 0; p.fe = p.sum.getOrDefault("fe", 0L); p.steps = steps(p); for (Rune r : Rune.values()) if (p.sum.getOrDefault(r.name(), 0L) > 0) p.charge.put(r, p.sum.get(r.name())); p.rite = p.steps.stream().anyMatch(q -> q.work > 0 && q.rite); p.pad = p.steps.stream().anyMatch(q -> q.work > 0 && !q.rite) || p.steps.stream().noneMatch(q -> q.work > 0 && q.key.equals(k)); return p;
    }
    /** what everything costs that can be made at all out of what is there */
    static final class Guide { Map<Key, Double> cost; Map<Key, Way> best; /** there is some, but it has to be made too */ final Set<Key> spent = new HashSet<>(), tried = new HashSet<>(); void reach(Crafts c) { best = new HashMap<>(); cost = c.reach(best, spent); } long of = Long.MIN_VALUE; }
    private Map<Key, Double> cost; /** the recipe that reached a thing first. Its parts were all there before, so these never go round in a circle */ private Map<Key, Way> best; private boolean sure; /** along those ways: all that there is too little of */ private final Map<Key, Long> lacking = new LinkedHashMap<>();
    private record Use(Way way, long n) { }
    private record Got(Key key, double cost, Way way) { }
    /** for each choice of parts the recipes that ask for it, and for each thing the choices it is in */
    private static Map<Key, List<List<Use>>> uses = Map.of();
    /** from the cheapest thing to the dearest: a recipe counts once all its parts are reached. So nothing is ever made out of itself */
    private Map<Key, Double> reach(Map<Key, Way> best, Set<Key> spent) {
        Map<Key, Double> got = new HashMap<>(); Map<Way, double[]> open = new IdentityHashMap<>(); Set<List<Use>> met = Collections.newSetFromMap(new IdentityHashMap<>()); PriorityQueue<Got> next = new PriorityQueue<>(Comparator.comparingDouble(Got::cost)); for (var l : List.of(ways, wet)) for (List<Way> all : l.values()) for (Way w : all) if (w.in.isEmpty() && there(w)) next.add(new Got(w.out, .3 / w.count, w)); for (Key k : uses.keySet()) if (has.applyAsLong(k) > 0 && !spent.contains(k)) next.add(new Got(k, k.isItem() ? 1 : .001, null));
        for (Got g; (g = next.poll()) != null; ) { if (got.putIfAbsent(g.key, g.cost) != null) continue; if (g.way != null) best.put(g.key, g.way); for (List<Use> l : uses.getOrDefault(g.key, List.of())) { if (!met.add(l)) continue; for (Use u : l) {
            double[] a = open.computeIfAbsent(u.way, w -> new double[]{there(w) && w.tools.stream().allMatch(t -> t.stream().anyMatch(q -> has.applyAsLong(q) > 0)) ? w.in.size() : -1, w.machine == null ? .1 : .3}); if (a[0] < 0) continue; a[1] += u.n * g.cost; if (--a[0] == 0 && !got.containsKey(u.way.out)) next.add(new Got(u.way.out, a[1] / u.way.count, u.way)); } } }
        return got;
    }
    private double dear(Key k) { return free(k) > 0 ? 0 : cost.getOrDefault(k, Double.MAX_VALUE); }
    private double dear(Way w) { double c = 0; for (Part p : w.in) { double m = Double.MAX_VALUE; for (Key k : p.any) m = Math.min(m, cost.getOrDefault(k, free(k) > 0 ? 1 : Double.MAX_VALUE)); if (m == Double.MAX_VALUE) return m; c += m * p.n; } return c / w.count; }
    /** goes down to what is really missing, by the recipe that lacks the least */
    private void why(Key k, long n, int deep, Set<Key> seen) {
        List<Way> l = k.isItem() && k.item == Nexus.CHIP.get() ? chips(k) : k.isItem() ? ways.get(k.item) : wet(k); Way best = null; int least = Integer.MAX_VALUE; if (l != null && deep < 12 && seen.add(k)) for (Way w : l) { if (!w.out.equals(k) || !there(w)) continue; int out = 0; boolean round = false; for (Part p : w.in) if (p.any.stream().allMatch(q -> dear(q) == Double.MAX_VALUE)) { out++; round |= p.any.stream().allMatch(seen::contains); } if (!round && out < least) { least = out; best = w; } }
        if (best == null) { if (deep > 0) miss(k, n); lacks(k, n); return; } long times = Math.ceilDiv(n, best.count); if (times > 1_000_000_000) return; for (List<Key> t : best.tools) if (t.stream().noneMatch(q -> has.applyAsLong(q) > 0)) miss(t.getFirst(), 1); for (Part p : best.in) if (p.any.stream().allMatch(q -> dear(q) == Double.MAX_VALUE)) why(p.any.getFirst(), p.n * times, deep + 1, seen);
    }
    private long free(Key k) { return Math.max(0, has.applyAsLong(k) + delta.getOrDefault(k, 0L)); }
    private void add(Key k, long n) { undo.push(new Object[]{delta, k, n}); delta.merge(k, n, Long::sum); }
    private void work(Item m, long t) { undo.push(new Object[]{plan.machines, m, t}); plan.machines.merge(m, t, Long::sum); }
    @SuppressWarnings("unchecked") private void back(int to) { while (undo.size() > to) { Object[] u = undo.pop(); ((Map<Object, Long>) u[0]).merge(u[1], -(long) u[2], Long::sum); } }
    /** adds n of k to what there is, by the first recipe that works out */
    private boolean make(Key k, long n, int deep) {
        if (deep > (cost == null ? 24 : 60) || busy.contains(k)) return false; List<Way> l = k.isItem() && k.item == Nexus.CHIP.get() ? chips(k) : k.isItem() ? ways.get(k.item) : hall == null ? null : wet(k); if (l == null) return false; Way first = best == null ? null : best.get(k); if (first != null && sure) l = List.of(first); else if (sure && deep > 0) return false; else if (cost != null) { Map<Way, Double> c = new IdentityHashMap<>(); for (Way w : l) if (w.out.equals(k) && there(w)) { double q = dear(w); if (q < Double.MAX_VALUE) c.put(w, q); } if (c.isEmpty()) return false; l = c.keySet().stream().sorted(Comparator.comparing((Way w) -> w != first).thenComparingDouble(w -> c.get(w)).thenComparing(w -> w.id.toString())).toList(); } busy.add(k);
        try {
            // first what needs nothing made before, so that ore isn't pressed into blocks only to be smelted
            for (int round = l.size() > 1 && cost == null ? 0 : 1; round < 2; round++) for (Way w : l) { if (!w.out.equals(k)) continue; if (!there(w)) { if (deep == 0 && (w.guest() ? hall != null : machines || hall != null)) miss(Key.of(w.machine), 1); continue; } if (l.size() > 1 && cost == null && round == 0 != ready(w, n)) continue;
                if (--steps <= 0) return false;
                long times = Math.ceilDiv(n, w.count); if (times > Long.MAX_VALUE / 1_000_000) return false; int mark = undo.size(); boolean ok = true; for (List<Key> t : w.tools) if (t.stream().noneMatch(q -> has.applyAsLong(q) > 0)) { miss(t.getFirst(), 1); ok = false; } if (ok) for (Part p : w.in) if (!need(p, p.n * times, w.machine == null, deep)) { ok = false; break; }
                if (ok) { add(k, times * w.count); for (Extra e : w.also) add(e.key, times * e.n); undo.push(new Object[]{plan.did, w, times}); plan.did.merge(w, times, Long::sum); if (w.machine != null) work(w.machine, Math.max(1, w.time) * times); if (w.guest()) sum("guest", 1); if (w.fe > 0) sum(Rune.of(w.machine) instanceof Rune r ? r.name() : "fe", w.fe > Long.MAX_VALUE / 4 / times ? Long.MAX_VALUE / 4 : w.fe * times); return true; } back(mark);
            }
        } finally { busy.remove(k); } return false;
    }
    private List<Way> chips(Key k) { Item m = Chips.machine(k.one()); Way w = hall == null || m == null ? null : hall.chip(m); return w == null ? null : List.of(w); }
    /** its machine is in the Nexus, or its chip is in the hall */
    private boolean there(Way w) { if (w.machine == null) return true; if (w.guest()) { if (hall != null) for (Item i : w.guests) if (hall.has(i)) return true; return false; } return machines && has.applyAsLong(Key.of(w.machine)) > 0 || hall != null && (hall.has(w.machine) || has.applyAsLong(Key.of(w.machine)) > 0); }
    private void sum(String what, long n) { undo.push(new Object[]{plan.sum, what, n}); plan.sum.merge(what, n, Long::sum); }
    private boolean ready(Way w, long n) { long times = Math.ceilDiv(n, w.count); if (times > Long.MAX_VALUE / 1_000_000) return false; for (Part p : w.in) { long left = p.n * times; for (Key k : p.any) if ((left -= free(k)) <= 0) break; if (left > 0) return false; } return true; }
    private boolean need(Part p, long n, boolean table, int deep) {
        for (Key k : p.any) { if (--steps <= 0) return false; long f = Math.min(n, free(k)); if (f <= 0) continue; use(k, f, table); if ((n -= f) == 0) return true; }
        List<Key> any = p.any; if (cost != null) any = any.stream().filter(k -> cost.containsKey(k)).sorted(Comparator.comparingDouble(cost::get)).toList(); if (sure) { for (Key k : any) if (best.containsKey(k)) { int mark = undo.size(); if (make(k, n, deep + 1) && free(k) >= n) { use(k, n, table); return true; } back(mark); if (steps <= 0) return false; break; } lacking.merge(any.isEmpty() ? p.any.getFirst() : any.getFirst(), n, Long::sum); return true; }
        int tries = 0; for (Key k : any) { if (++tries > 40 || steps <= 0) break; int mark = undo.size(); if (make(k, n, deep + 1) && free(k) >= n) { use(k, n, table); return true; } back(mark); }
        miss(p.any.getFirst(), n); lacks(p.any.getFirst(), n); return false;
    }
    /** when everything for it is there but the machine, that is what to say */
    private void lacks(Key k, long n) { List<Way> l = k.isItem() ? ways.get(k.item) : hall == null ? null : wet(k); if (l == null || !machines && hall == null) return; for (Way w : l) if (w.out.equals(k) && !there(w) && (hall != null || !w.guest()) && ready(w, n)) { miss(Key.of(w.machine), 1); return; } }
    /** a bucket comes back everywhere. What a crafting table only borrows, such as a blood orb, is gone when a machine or a ritual takes it */
    private void use(Key k, long n, boolean table) { add(k, -n); if (k.isItem() && k.one().hasCraftingRemainingItem()) { ItemStack r = k.one().getCraftingRemainingItem(); if (!r.isEmpty() && (table || r.getItem() != k.item)) add(Key.of(r), n * r.getCount()); } }
    private void miss(Key k, long n) { if (firstMissing == null) firstMissing = new LinkedHashMap<>(); if (firstMissing.size() < 6 || firstMissing.containsKey(k)) firstMissing.merge(k, n, Math::min); }
}
