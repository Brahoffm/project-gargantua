package com.daworld.conjunction;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** What a player has reached, as advancements, which the quest book asks for. It is read from the stars they carry and from the galaxy they look into, so what was there before counts too. */
public final class Deeds {
    private Deeds() { }
    public static void give(ServerPlayer p, String id) { var a = p.server.getAdvancements().get(Conjunction.rl(id)); if (a == null) return; var d = p.getAdvancements().getOrStartProgress(a); if (!d.isDone()) for (String c : d.getRemainingCriteria()) p.getAdvancements().award(a, c); }
    private static void star(ServerPlayer p, Star s) {
        if (s.rank() >= 2) give(p, "sun"); if (s.rank() >= 4) give(p, "giant"); if (s.rank() >= Star.TOP) give(p, "quasar");
        if (s.binary()) give(p, "binary"); else if (s.a().type() == Kinds.Type.WORLD) give(p, "world"); else if (s.a().type() == Kinds.Type.WONDER) give(p, "wonder");
    }
    /** the stars they carry */
    public static void look(ServerPlayer p) { var v = p.getInventory(); for (int i = 0; i < v.getContainerSize(); i++) { ItemStack t = v.getItem(i); if (t.getItem() instanceof StarItem) { Star s = Star.of(t); if (s != null) star(p, s); } } }
    /** the galaxy whose window they have open */
    public static void look(ServerPlayer p, HeartBE b) {
        if (!b.formed) return; int n = 0; for (int i = 0; i < HeartBE.STARS; i++) { Star s = b.star(i); if (s == null) continue; n++; star(p, s); }
        if (n > 0) give(p, "galaxy"); if (n == HeartBE.STARS) give(p, "full");
    }
}
