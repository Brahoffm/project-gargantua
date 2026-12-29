package com.daworld.conjunction;

import net.minecraft.world.item.ItemStack;

/** What comes of a collision. */
public record Collide(Star out, int useA, int useB, boolean hurtA, boolean hurtB) {
    /** null if nothing would come of these two */
    public static Collide of(ItemStack a, ItemStack b) {
        Star s = Star.of(a), t = Star.of(b);
        if (s != null && t != null) {
            if (s.same(t)) return s.rank() < Star.TOP ? new Collide(s.rank(s.rank() + 1), 1, 1, false, false) : null;
            if (s.rank() != t.rank() || s.binary() || t.binary() || s.a().type() != Kinds.Type.ORE || t.a().type() != Kinds.Type.ORE) return null;
            boolean first = s.kind().compareTo(t.kind()) < 0; return new Collide(new Star(first ? s.kind() : t.kind(), s.rank(), 0, first ? t.kind() : s.kind()), 1, 1, false, false);
        }
        if (s != null && b.isEmpty()) return s.rank() < Star.TOP && a.getCount() > 1 ? new Collide(s.rank(s.rank() + 1), 2, 0, false, false) : null;
        if (t != null && a.isEmpty()) return t.rank() < Star.TOP && b.getCount() > 1 ? new Collide(t.rank(t.rank() + 1), 0, 2, false, false) : null;
        Collide c = make(a, b); if (c != null) return c; c = make(b, a); return c == null ? null : new Collide(c.out, 0, c.useA, true, false);
    }
    private static Collide make(ItemStack a, ItemStack cat) { if (!(cat.getItem() instanceof Catalyst c)) return null; var k = Kinds.made(a); return k == null || c.tier < k.tier() || a.getCount() < k.count() ? null : new Collide(new Star(k.id(), 1, 0, ""), k.count(), 0, false, true); }
}
