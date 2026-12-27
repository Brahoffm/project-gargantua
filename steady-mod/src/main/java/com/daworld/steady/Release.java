package com.daworld.steady;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Lets go of closed worlds that other mods still hold on to. Where to look is listed in steadystar/holders.txt, found with tools/HeldWorlds.java.
 * A plain line empties the whole field, as it was before the first world; "in" empties only what belongs to the closed world inside it.
 * "drop" empties the field whatever is in it, "clear" empties the list or table in it (or the tables in the list) and keeps that; both only in the menu.
 * "out" takes out of a list what knows something that is over. "a.B.C>d" is the field d inside of what a.B.C holds.
 * [server] and [client] say whose thread the places below belong to.
 * Only what belongs to a closed world is emptied; anything of a running one, and every other setting of a mod, stays as it is.
 */
final class Release {
    private static final int DEEP = 9;
    private static volatile List<String> places; private static final Set<String> told = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** true for a world, server, player, creature, block or chunk whose world is over */
    static boolean over(Object o) {
        return switch (o) {
            case Level l -> Leaks.closed(l);
            case MinecraftServer s -> s.isStopped();
            case net.minecraft.world.entity.player.Player p -> Leaks.closed(p.level()) || Leaks.gone(p);      // the body someone had before dying or changing worlds
            case Entity e -> Leaks.closed(e.level());
            case net.minecraft.world.entity.player.Inventory i -> over(i.player);
            case net.minecraft.world.inventory.Slot s -> over(s.container);
            case net.minecraft.world.inventory.AbstractContainerMenu m -> { for (var s : m.slots) if (over(s)) yield true; yield false; }
            case net.neoforged.neoforge.event.entity.EntityEvent e -> over(e.getEntity());
            case BlockEntity b -> b.getLevel() != null && Leaks.closed(b.getLevel());
            case LevelChunk c -> Leaks.closed(c.getLevel());
            case Thread t -> t.getState() == Thread.State.TERMINATED;
            case net.neoforged.neoforge.event.server.ServerLifecycleEvent e -> e.getServer().isStopped();
            case null, default -> false;
        };
    }
    /** goes through the list; gives back how many places had something */
    static int run() { return run(null); }
    /** while the game goes on: only the places of one side, on that side's own thread, and only what is over. null in the menu: everything */
    static int run(Boolean client) {
        int n = 0; boolean mine = false;
        for (String line : places()) { if (line.startsWith("[")) { mine = client == null || client == line.equals("[client]"); continue; } if (!mine || client != null && (line.startsWith("clear ") || line.startsWith("drop "))) continue; boolean inside = line.startsWith("in "), clear = line.startsWith("clear "), drop = line.startsWith("drop "), out = line.startsWith("out "); String p = line.substring(line.indexOf(' ') + 1); try {
            String[] way = p.split(">"); p = way[0]; int dot = p.lastIndexOf('.'); Class<?> c; try { c = Class.forName(p.substring(0, dot), false, Release.class.getClassLoader()); } catch (ClassNotFoundException | LinkageError gone) { continue; }
            Field f = field(c, p.substring(dot + 1)); if (f == null || !Modifier.isStatic(f.getModifiers())) { tell(p + " is not there any more"); continue; }
            f.setAccessible(true); Object at = null, v = f.get(null); int[] freed = {0};
            for (int i = 1; i < way.length && v != null; i++) { at = v; f = null; for (Class<?> k = v.getClass(); k != null && f == null; k = k.getSuperclass()) f = field(k, way[i]); if (f == null) throw new NoSuchFieldException(way[i]); f.setAccessible(true); v = f.get(at); }
            if (v == null) continue; if (out) { if (((Collection<?>) v).removeIf(e -> leads(e, 0))) n++; continue; }
            if (drop) { f.set(at, empty(f)); n++; continue; }
            if (clear) { if (v instanceof com.google.common.cache.Cache<?, ?> k) k.invalidateAll(); else if (v instanceof Map<?, ?> m) m.clear(); else if (v instanceof Collection<?> l) { boolean slots = !l.isEmpty(); for (Object e : l) slots &= e == null || e instanceof Map; if (!slots) l.clear(); else for (Object e : l) if (e instanceof Map<?, ?> m && !m.isEmpty()) m.clear();      /* a fixed number of slots with a table each: the slots stay */ } n++; continue; }
            if (over(v) | clean(v, 0, Collections.newSetFromMap(new IdentityHashMap<>()), freed) || freed[0] > 0 && !inside) { if (inside || Modifier.isFinal(f.getModifiers())) tell(p + " can't be emptied"); else { f.set(at, null); freed[0]++; } }
            if (freed[0] > 0) { n++; SteadyStar.LOG.debug("Steady Star: let go of a closed world in {}", p); }
        } catch (Throwable t) { tell(p + " is left alone, because of " + t); } }
        return client == null ? n + listeners() : n;
    }
    /** things that still listen to the game's events after their world is over */
    private static int listeners() {
        int n = 0;
        try {
            Object lists = get(net.neoforged.neoforge.common.NeoForge.EVENT_BUS, "listenerLists"); Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>()), gone = Collections.newSetFromMap(new IdentityHashMap<>());
            for (Object list : List.copyOf(((Map<?, ?>) get(lists, "backingMap")).values())) {
                if (!(get(list, "listeners") instanceof java.util.concurrent.atomic.AtomicReference<?> r) || !(r.get() instanceof Object[] all)) continue;
                for (Object l : all) { Field f = l == null ? null : field(l.getClass(), "instance"); if (f == null) continue; f.setAccessible(true); Object who = f.get(l); int[] freed = {0}; if (who == null || who instanceof Class) continue; if (over(who)) { gone.add(who); continue; } clean(who, DEEP - 6, seen, freed); if (freed[0] > 0) n++; }
            }
            for (Object who : gone) { net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(who); n++; }      // machines and creatures that listened themselves
            // the bus keeps the old list until the event comes by again, which for some is only in the next world: so ask for it now
            if (!gone.isEmpty()) for (Object list : List.copyOf(((Map<?, ?>) get(lists, "backingMap")).values())) { Method m = list.getClass().getDeclaredMethod("getListeners"); m.setAccessible(true); m.invoke(list); }
        } catch (Throwable t) { tell("listeners are left alone, because of " + t); }
        return n;
    }
    /** a world that goes on, on its own thread: the game's spare list of its creatures, which is emptied before it is used again anyway */
    static int alive(Level l) {
        int n = 0;
        try {
            Object ticks = get(l, l.isClientSide ? "tickingEntities" : "entityTickList");
            if (get(ticks, "iterated") == null && get(ticks, "passive") instanceof Map<?, ?> m && !m.isEmpty()) { for (Object e : m.values()) if (over(e)) { n++; break; } m.clear(); }
        } catch (Throwable t) { tell("a world that goes on is left alone, because of " + t); }
        return n;
    }
    private static List<Field> of(Object o, Class<?> kind) { List<Field> out = new ArrayList<>(); for (Class<?> c = o.getClass(); c != null && ours(c); c = c.getSuperclass()) for (Field f : fields(c)) if (!Modifier.isStatic(f.getModifiers()) && kind.isAssignableFrom(f.getType())) { f.setAccessible(true); out.add(f); } return out; }
    private record Opened(java.lang.ref.WeakReference<BlockEntity> machine, java.lang.ref.WeakReference<net.minecraft.world.inventory.AbstractContainerMenu> window) {}
    private static final List<Opened> OPENED = new ArrayList<>();
    /** someone closed a window: some machines remember it (the scroll forge) or its slots (Steve's Carts' cargo manager) for good, and with it whoever had it open */
    static void closing(net.minecraft.world.inventory.AbstractContainerMenu m) {
        try { for (Field f : of(m, BlockEntity.class)) if (f.get(m) instanceof BlockEntity b && knows(b, m, false)) OPENED.add(new Opened(new java.lang.ref.WeakReference<>(b), new java.lang.ref.WeakReference<>(m))); }
        catch (Throwable t) { tell("the window " + m.getClass().getName() + " is left alone, because of " + t); }
    }
    /** does the machine still know this window? With `forget` it won't any more */
    private static boolean knows(BlockEntity b, net.minecraft.world.inventory.AbstractContainerMenu m, boolean forget) throws IllegalAccessException {
        boolean yes = false;
        for (Field g : of(b, net.minecraft.world.inventory.AbstractContainerMenu.class)) if (g.get(b) == m && !Modifier.isFinal(g.getModifiers())) { yes = true; if (forget) g.set(b, null); }
        for (Field g : of(b, List.class)) if (g.get(b) instanceof List<?> l && l.stream().anyMatch(e -> e instanceof net.minecraft.world.inventory.Slot && m.slots.contains(e))) { yes = true; if (forget) l.removeIf(e -> e instanceof net.minecraft.world.inventory.Slot && m.slots.contains(e)); }
        return yes;
    }
    /** once that player is gone, and nobody else has the same kind of window open. Before the first window there is nothing in there either */
    static int windows(MinecraftServer s) {
        int n = 0;
        for (Iterator<Opened> i = OPENED.iterator(); i.hasNext(); ) { Opened o = i.next(); BlockEntity b = o.machine.get(); var m = o.window.get(); if (b == null || m == null) { i.remove(); continue; }
            if (!over(m) || s.getPlayerList().getPlayers().stream().anyMatch(p -> p.containerMenu.getClass() == m.getClass())) continue; i.remove();
            try { if (knows(b, m, true)) n++; } catch (Throwable t) { tell(b.getClass().getName() + " is left alone, because of " + t); }
        }
        return n;
    }
    static Object get(Object o, String n) throws ReflectiveOperationException { for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) { Field f = field(c, n); if (f != null) { f.setAccessible(true); return f.get(o); } } throw new NoSuchFieldException(n); }

    /** the pictures of multiblocks in Immersive Engineering's manual are made once and keep the world of that moment. They get the one that is there now, or none in the menu */
    static void manual(Level now) {
        try {
            Class<?> c = Class.forName("blusunrize.immersiveengineering.client.manual.ManualElementMultiblock", false, Release.class.getClassLoader()); Field level = c.getDeclaredField("level"); level.setAccessible(true);
            Object book = Class.forName("blusunrize.immersiveengineering.api.ManualHelper", false, Release.class.getClassLoader()).getMethod("getManual").invoke(null); if (book == null) return;
            for (Object pair : (Collection<?>) get(book, "autoloadedEntries")) for (Object e : (Collection<?>) get(((com.mojang.datafixers.util.Pair<?, ?>) pair).getSecond(), "specialElements")) { Object made = get(e, "element"); try { made = get(made, "value"); } catch (NoSuchFieldException x) { continue; } if (c.isInstance(made)) level.set(made, now); }
        } catch (ClassNotFoundException none) { } catch (Throwable t) { tell("the engineer's manual is left alone, because of " + t); }
    }
    /** Athena keeps the text of every block's model file once the game has loaded, about half a gigabyte. It has a way to be told to stop */
    static void models() {
        try { Class.forName("earth.terrarium.athena.impl.loading.AthenaResourceLoader", false, Release.class.getClassLoader()).getMethod("setGetter", java.util.function.Function.class).invoke(null, (Object) null); }
        catch (ClassNotFoundException none) { } catch (Throwable t) { tell("Athena is left alone, because of " + t); }
    }
    /** does it know something that is over? Looks only, changes nothing */
    private static boolean leads(Object o, int deep) {
        if (o == null || deep > 3) return false; if (over(o)) return true;
        for (Class<?> c = o.getClass(); c != null && ours(c); c = c.getSuperclass()) for (Field f : fields(c)) if (!Modifier.isStatic(f.getModifiers()) && !f.getType().isPrimitive()) try { f.setAccessible(true); if (leads(f.get(o), deep + 1)) return true; } catch (IllegalAccessException | InaccessibleObjectException x) { }
        return false;
    }
    private static boolean gentle;
    /** for things that go on being used, such as what draws the creatures: only what is over itself is taken out, never what leads to it. Gives back how much */
    static synchronized int gently(Collection<?> things) {
        int[] freed = {0}; Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>()); gentle = true;
        try { for (Object o : things) try { clean(o, DEEP - 3, seen, freed); } catch (Throwable t) { tell(o.getClass().getName() + " is left alone, because of " + t); } } finally { gentle = false; }
        return freed[0];
    }
    private static final Map<Class<?>, List<Field>> KNOWS = new HashMap<>();
    /** the same for very many things: looks only at fields made for a creature or a world */
    static int quickly(Iterable<?> things) {
        int n = 0;
        for (Object o : things) { if (o == null || !ours(o.getClass())) continue; for (Field f : KNOWS.computeIfAbsent(o.getClass(), k -> { List<Field> l = new ArrayList<>(); for (Class<?> c = k; c != null && ours(c); c = c.getSuperclass()) for (Field g : fields(c)) if (!Modifier.isStatic(g.getModifiers()) && !Modifier.isFinal(g.getModifiers()) && (Entity.class.isAssignableFrom(g.getType()) || Level.class.isAssignableFrom(g.getType()))) { g.setAccessible(true); l.add(g); } return l; })) try { if (over(f.get(o))) { f.set(o, null); n++; } } catch (IllegalAccessException x) { } }
        return n;
    }
    private static void tell(String s) { if (told.add(s)) SteadyStar.LOG.warn("Steady Star: {}", s); }

    /** empties what is over inside `o`. True if something is left that could not be taken out, so that whoever holds `o` has to let go of it */
    private static boolean clean(Object o, int deep, Set<Object> seen, int[] freed) throws ReflectiveOperationException {
        if (o == null || deep > DEEP || !seen.add(o)) return false; boolean stuck = false;
        if (o instanceof Map<?, ?> m) {
            for (Iterator<? extends Map.Entry<?, ?>> i = m.entrySet().iterator(); i.hasNext(); ) { var e = i.next(); if (over(e.getKey()) || over(e.getValue()) || clean(e.getKey(), deep + 1, seen, freed) | clean(e.getValue(), deep + 1, seen, freed)) try { i.remove(); freed[0]++; } catch (UnsupportedOperationException x) { stuck = true; } } return stuck;
        }
        if (o instanceof Collection<?> l) {
            List<Object> out = new ArrayList<>(); for (Object e : l) if (over(e) || clean(e, deep + 1, seen, freed)) out.add(e); if (out.isEmpty()) return false;
            Set<Object> away = Collections.newSetFromMap(new IdentityHashMap<>()); away.addAll(out); try { l.removeIf(away::contains); freed[0] += out.size(); return false; } catch (UnsupportedOperationException x) { return true; }
        }
        Class<?> c = o.getClass(); if (o instanceof Object[] a) { for (int i = 0; i < a.length; i++) if (over(a[i]) || clean(a[i], deep + 1, seen, freed)) { a[i] = null; freed[0]++; } return false; }
        if (!ours(c)) return false;
        for (; c != null && ours(c); c = c.getSuperclass()) for (Field f : fields(c)) {
            if (Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive()) continue; Object v;
            try { f.setAccessible(true); v = f.get(o); } catch (InaccessibleObjectException x) { continue; }
            if (v == null || !(over(v) || clean(v, deep + 1, seen, freed) && !gentle)) continue;
            // what is fixed for good inside a record or a lambda can't be changed: then the whole of it has to go
            try { f.set(o, empty(f)); freed[0]++; } catch (IllegalAccessException x) { stuck = true; }
        }
        return stuck;
    }
    /** some are called without a look whether they are there: those get one that does nothing */
    private static Object empty(Field f) {
        Class<?> t = f.getType(); if (t == Runnable.class) return (Runnable) () -> { }; if (t == java.util.function.BooleanSupplier.class) return (java.util.function.BooleanSupplier) () -> false;
        return t == java.util.function.BiFunction.class ? (java.util.function.BiFunction<Object, Object, Object>) (a, b) -> Optional.empty() : null;
    }
    /** things of mods only: the game's own objects lead everywhere */
    private static boolean ours(Class<?> c) { String n = c.getName(); return !(c.isArray() || c.isEnum() || n.startsWith("java.") || n.startsWith("javax.") || n.startsWith("jdk.") || n.startsWith("sun.") || n.startsWith("net.minecraft.") || n.startsWith("com.mojang.") || n.startsWith("net.neoforged.") || n.startsWith("org.slf4j.") || n.startsWith("org.apache.")) || n.startsWith("net.minecraft.world.item.Item$TooltipContext"); }

    private static final Map<Class<?>, Field[]> FIELDS = Collections.synchronizedMap(new WeakHashMap<>());
    /** on a server some classes of mods can't be looked at, because they speak of the screen: those are left alone */
    private static Field[] fields(Class<?> c) { Field[] f = FIELDS.get(c); if (f == null) { try { f = c.getDeclaredFields(); } catch (RuntimeException | LinkageError onlyInTheGame) { f = new Field[0]; } FIELDS.put(c, f); } return f; }
    private static Field field(Class<?> c, String n) { for (Field f : fields(c)) if (f.getName().equals(n)) return f; return null; }
    private static List<String> places() {
        if (places != null) return places;
        try (var r = new BufferedReader(new InputStreamReader(Objects.requireNonNull(Release.class.getResourceAsStream("/steadystar/holders.txt")), StandardCharsets.UTF_8))) { places = r.lines().map(s -> s.replaceAll("#.*", "").strip()).filter(s -> !s.isEmpty()).toList(); }
        catch (Exception e) { places = List.of(); SteadyStar.LOG.error("Steady Star: its list is missing", e); }
        return places;
    }
}
