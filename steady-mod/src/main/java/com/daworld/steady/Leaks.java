package com.daworld.steady;

import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

import java.lang.ref.WeakReference;
import java.util.*;

/** Remembers, without holding on to them, the worlds and players that were closed, to see whether something else still does. */
public final class Leaks {
    private static int soon = -1;
    private record Gone(String name, WeakReference<Object> what) {}
    private static final List<Gone> GONE = Collections.synchronizedList(new ArrayList<>());
    static void init() { NeoForge.EVENT_BUS.addListener((LevelEvent.Unload e) -> { if (e.getLevel() instanceof Level l) add((l.isClientSide ? "client " : "server ") + l.dimension().location(), l); });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.Clone e) -> { add("server player", e.getOriginal()); soon = 60; }); NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { add("server player", e.getEntity()); soon = 60; });
        if (!Boolean.getBoolean("steadystar.keep")) NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerContainerEvent.Close e) -> Release.closing(e.getContainer()));
        // on a server too, three seconds after someone died, changed worlds or left
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post e) -> { if (soon < 0 || soon-- > 0 || Boolean.getBoolean("steadystar.keep")) return; long t = System.nanoTime(); int n = Release.run(false) + Release.windows(e.getServer()); for (Level l : e.getServer().getAllLevels()) n += Release.alive(l); if (n > 0) SteadyStar.LOG.info("Steady Star: the server let go of players or worlds in {} places, in {} ms", n, (System.nanoTime() - t) / 1_000_000); }); }
    static void add(String name, Object what) { synchronized (GONE) { GONE.removeIf(g -> g.what.get() == null); } GONE.add(new Gone(name, new WeakReference<>(what))); }
    static boolean closed(Level l) { return gone(l); }
    static boolean gone(Object l) { synchronized (GONE) { for (Gone g : GONE) if (g.what.get() == l) return true; } return false; }
    static int count() { return GONE.size(); }
    /** the closed worlds that are still in memory */
    public static List<String> held() { synchronized (GONE) { GONE.removeIf(g -> g.what.get() == null); return GONE.stream().map(Gone::name).sorted().toList(); } }
    /** the same, counted by kind */
    static Map<String, Integer> short_() { Map<String, Integer> m = new TreeMap<>(); for (String h : held()) m.merge(h, 1, Integer::sum); return m; }
}
