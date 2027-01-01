package com.daworld.nexus;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** What those who share a Nexus have reached, as advancements, which the quest book asks for. It is read from how things stand, so a tower from before this was there counts too. */
public final class Deeds {
    private static final int OFTEN = 100;
    private Deeds() { }
    public static void give(ServerPlayer p, String id) { var a = p.server.getAdvancements().get(Nexus.rl(id)); if (a == null) return; var d = p.getAdvancements().getOrStartProgress(a); if (!d.isDone()) for (String c : d.getRemainingCriteria()) p.getAdvancements().award(a, c); }
    /** everyone who may use it and is here */
    public static void give(MinecraftServer s, Hub h, String id) { for (ServerPlayer p : here(s, h)) give(p, id); }
    private static List<ServerPlayer> here(MinecraftServer s, Hub h) {
        List<ServerPlayer> o = new ArrayList<>(); ServerPlayer p = s.getPlayerList().getPlayer(h.owner); if (p != null) o.add(p);
        for (UUID u : h.allowed.keySet()) if (!u.equals(h.owner) && (p = s.getPlayerList().getPlayer(u)) != null) o.add(p); return o;
    }
    static void tick(MinecraftServer s) { if (s.getTickCount() % OFTEN == 57) look(s); }
    public static void look(MinecraftServer s) { for (Hub h : Hubs.all()) { List<ServerPlayer> who = here(s, h); if (!who.isEmpty()) for (String id : of(h)) for (ServerPlayer p : who) give(p, id); } }

    /** all that this one has reached, smaller things first */
    public static List<String> of(Hub h) {
        List<String> o = new ArrayList<>(); if (h.home == null || h.level == 0) return o;
        for (int i = 1; i <= h.level; i++) o.add("nexus_" + i);
        for (Link l : h.links) if (l.farm) { o.add("farm"); break; } for (Link l : h.links) if (l.supply) { o.add("supply"); break; }
        if (h.vault.pieces >= 1_000_000) o.add("million"); if (h.vault.pieces >= 1_000_000_000) o.add("billion");
        for (int w = 0; w < 3; w++) if (h.scouts(w).last != null) { o.add("scout"); break; } if (h.gates[0] || h.gates[1]) o.add("gate");
        Hall a = h.hall; if (!a.stands()) return o;
        for (int i = 1; i <= a.level; i++) o.add("hall_" + i); if (!a.machines.isEmpty()) o.add("chip"); if (a.machines.size() >= 8) o.add("chips");
        for (int i = 1; i <= a.pod; i++) o.add("pod_" + i); if (a.pod > 0 && !a.runes.isEmpty()) o.add("rune"); if (a.pod > 0 && a.runes.containsAll(List.of(Rune.values()))) o.add("runes");
        return o;
    }
}
