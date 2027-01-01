package com.daworld.nexus.compat;

import appeng.api.AECapabilities;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import com.daworld.nexus.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** To Applied Energistics 2 a whole Nexus is one drive: a Storage Bus on any part of it, and terminals and autocrafting see everything. Only loaded when that mod is there. */
public final class AppliedEnergistics {
    public static void register(RegisterCapabilitiesEvent e, Block[] all) { e.registerBlock(AECapabilities.ME_STORAGE, (l, p, s, b, d) -> { Hub h = Hubs.at(l, p); return h == null || h.level == 0 ? null : new Drive(h); }, all); }
    /** a Storage Bus asks for every single kind whether it can be taken, so the way back from AE2's word to ours is remembered */ private static final java.util.IdentityHashMap<AEKey, Key> BACK = new java.util.IdentityHashMap<>();
    private static Key key(AEKey k) { Key q = BACK.get(k); return q != null ? q : fresh(k); }
    private static Key fresh(AEKey k) { return k instanceof AEItemKey i ? Key.of(i.getReadOnlyStack()) : k instanceof AEFluidKey f ? Key.of(f.toStack(1)) : MORE ? AeGases.from(k) : null; }
    /** whether AE2 knows gases here */ private static final boolean MORE = net.neoforged.fml.ModList.get().isLoaded("appmek");
    /** null for what AE2 has no word for */ private static AEKey key(Key k) { if (k.ae == null) { k.ae = k.isItem() ? AEItemKey.of(k.one()) : !Gas.is(k) ? AEFluidKey.of(k.fluid(1)) : MORE ? AeGases.to(k) : null; if (k.ae == null) return null; if (BACK.size() > 60_000) BACK.clear(); BACK.put((AEKey) k.ae, k); } return (AEKey) k.ae; }
    public record Drive(Hub h) implements MEStorage {
        @Override public long insert(AEKey k, long n, Actionable a, IActionSource s) { Key q = key(k); return q == null ? 0 : h.offer(q, n, a == Actionable.SIMULATE); }
        @Override public long extract(AEKey k, long n, Actionable a, IActionSource s) { Key q = key(k); if (q == null || n <= 0 || !h.running()) return 0; return a == Actionable.SIMULATE ? Math.min(n, h.count(q)) : h.take(q, n); }
        @Override public void getAvailableStacks(KeyCounter c) { if (!h.running()) return; for (var e : h.vault.items) c.add(key(e.key), e.n); for (var e : h.vault.fluids) add(c, e.key, e.n); h.linked.forEach((k, n) -> add(c, k, n)); }
        private static void add(KeyCounter c, Key k, long n) { AEKey q = key(k); if (q != null) c.add(q, n); }
        @Override public boolean isPreferredStorageFor(AEKey k, IActionSource s) { Key q = key(k); return q != null && h.vault.count(q) > 0; }
        @Override public Component getDescription() { return Component.translatable("starnexus.name." + h.level); }
    }
}
