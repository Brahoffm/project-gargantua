package com.daworld.ironstar.test;

import com.daworld.ironstar.machine.*;
import com.daworld.ironstar.world.*;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import java.lang.reflect.*;
import java.util.*;

/** Puts a giant into the state a test or a tour wants, from outside: the machines themselves know nothing of tests. */
public final class Rigged {
    private static Object of(Object o, String name, Object... in) {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) for (Method m : c.getDeclaredMethods()) if (m.getName().equals(name) && m.getParameterCount() == in.length) try { m.setAccessible(true); return m.invoke(o, in); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        throw new IllegalStateException("no " + name);
    }
    private static Field field(Object o, String name) { for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) try { Field f = c.getDeclaredField(name); f.setAccessible(true); return f; } catch (NoSuchFieldException ignored) { } throw new IllegalStateException("no " + name); }
    private static void set(Object o, String name, Object v) { try { field(o, name).set(o, v); } catch (IllegalAccessException e) { throw new IllegalStateException(e); } }
    private static Object get(Object o, String name) { try { return field(o, name).get(o); } catch (IllegalAccessException e) { throw new IllegalStateException(e); } }

    public static List<Blueprint.Spot> plan(GiantBE b, int n) { return List.of((Blueprint.Spot[]) of(b, "spots", n)); }
    public static int count(GiantBE b, int n) { return plan(b, n).size(); }
    public static List<BlockPos> places(GiantBE b, int n) { return plan(b, n).stream().map(s -> b.getBlockPos().offset(s.at())).toList(); }
    public static void mendAll(GiantBE b) { of(b, "mend"); }
    /** the well is sunk */
    public static void sunk(GiantBE b) { set(b, "bored", get(b, "SINK")); }
    public static void wetAgain(GiantBE b) { set(b, "wet", true); }
    public static int venting(FaultBE b) { return (int) get(b, "valve"); }
    public static boolean steers(FaultBE b) { return (boolean) get(b, "steer"); }
    public static void press(FaultBE b, float p, float c) { set(b, "pressure", p); set(b, "crack", c); set(b, "rock", 0f); set(b, "toward", 0f); }
    /** as if this much lay under it, all in its own chunk */
    public static void deposit(GiantBE b, int n) {
        ServerLevel l = (ServerLevel) b.getLevel(); ChunkPos c = new ChunkPos(b.getBlockPos()); ResourceLocation k = b instanceof EaterBE ? Deposits.BELT : b instanceof PlatformBE ? Deposits.OFFSHORE : l.getBiome(b.getBlockPos()).is(EaterBE.DIGS) ? Deposits.FAULT : Deposits.SHALE;
        try { var make = Class.forName(b.getClass().getName() + "$Patch").getDeclaredConstructors()[0]; make.setAccessible(true); set(b, "field", new ArrayList<>(List.of(make.newInstance(c, n + Drawn.of(l).taken(k, c))))); wetAgain(b); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }
    private Rigged() { }
}
