package com.daworld.nexus;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;

import java.util.*;

/** The desk of an Assembly Hall: what is on the pads, the machines that stand in it, and what it still needs to grow. */
public final class HallMenu extends AbstractContainerMenu implements Desk {
    public static final int WORK = 0, KNOWN = 1, GROW = 2, CHIPS = 3, RACK = 4, RUNES = 5;
    public final BlockPos at; final Hub hub; private final Player who; public int tab; /** the pattern that is looked at */ private Item pick; /** in the game of the player */ public CompoundTag state = new CompoundTag(), known = new CompoundTag(); public Component say; /** what is on the pads, and the plan of what is looked at */ public CompoundTag lanes = new CompoundTag(), plan = new CompoundTag(), found = new CompoundTag(); public long lanesAt; public boolean good; public long said; private CompoundTag sent;
    public HallMenu(int id, Inventory inv, RegistryFriendlyByteBuf b) { this(id, inv, b.readBlockPos(), null); state = b.readNbt(); if (state == null) state = new CompoundTag(); tab = state.getInt("level") == 0 ? GROW : WORK; }
    public HallMenu(int id, Inventory inv, BlockPos at, Hub h) {
        super(Nexus.HALL_MENU.get(), id); this.at = at; hub = h; who = inv.player; if (h != null) tab = h.hall.level == 0 ? GROW : WORK;
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Shown(inv, 9 + r * 9 + c, 31 + c * 18, 142 + r * 18)); for (int c = 0; c < 9; c++) addSlot(new Shown(inv, c, 31 + c * 18, 198));
    }
    private final class Shown extends Slot { Shown(Inventory i, int n, int x, int y) { super(i, n, x, y); } @Override public boolean isActive() { return tab != KNOWN && tab != WORK; } }
    public static void open(Player p, Hub h) {
        if (!(p instanceof ServerPlayer s) || h.hall.home == null) return; if (!h.may(p)) { p.displayClientMessage(Nexus.tr("not_yours", h.ownerName).withStyle(ChatFormatting.GOLD), true); return; }
        CompoundTag t = new CompoundTag(); t.putInt("level", h.hall.level); BlockPos at = h.hall.home.pos(); s.openMenu(new SimpleMenuProvider((i, inv, q) -> new HallMenu(i, inv, at, h), Nexus.tr("hall.name." + h.hall.level)), b -> { b.writeBlockPos(at); b.writeNbt(t); });
    }
    @Override public boolean stillValid(Player p) { return hub == null || near(hub, p) && hub.hall.home.pos().equals(at) && hub.may(p) && p.isAlive(); }
    static boolean near(Hub h, Player p) { return h.hall.home != null && h.hall.home.dimension() == p.level().dimension() && h.hall.home.pos().closerThan(p.blockPosition(), 34); }
    @Override public ItemStack quickMoveStack(Player p, int i) { Slot s = slots.get(i); if (hub == null || !s.hasItem()) return ItemStack.EMPTY; ItemStack st = s.getItem(); if (tab == GROW) { hand(st); s.setChanged(); } else if (tab == RUNES) { if (Rune.of(st.getItem()) == null) podHand(st); else rune(st); s.setChanged(); } else if ((tab == RACK || tab == CHIPS) && put(st)) s.setChanged(); return ItemStack.EMPTY; }
    private void says(Component c, boolean good) { if (who instanceof ServerPlayer p) { CompoundTag t = new CompoundTag(); t.putString("say", Component.Serializer.toJson(c, p.registryAccess())); t.putBoolean("good", good); Net.send(p, new Net.Show(containerId, "say", t)); } }
    @Override public void shown(String what, CompoundTag t) { switch (what) { case "state" -> state = t; case "known" -> known = t; case "lanes" -> { lanes = t; lanesAt = net.minecraft.Util.getMillis(); } case "plan" -> plan = t; case "found" -> found = t; case "say" -> { say = Component.Serializer.fromJson(t.getString("say"), who.registryAccess()); good = t.getBoolean("good"); said = net.minecraft.Util.getMillis(); } default -> { } } }

    // ---------- the Rune Pod
    private Map<Item, Integer> podParts() { return hub.hall.pod >= 3 ? null : Tier.list(Halls.podParts(hub.hall.pod + 1)); }
    private void podHand(ItemStack s) { var q = podParts(); Hall a = hub.hall; if (q == null || a.level == 0 || !s.getComponentsPatch().isEmpty()) return; int n = Math.min(q.getOrDefault(s.getItem(), 0) - a.podPaid.getOrDefault(s.getItem(), 0), s.getCount()); if (n > 0) { a.podPaid.merge(s.getItem(), n, Integer::sum); s.shrink(n); a.changed(); } }
    private boolean rune(ItemStack s) { Hall a = hub.hall; Rune r = Rune.of(s.getItem()); Component no = r == null ? Nexus.tr("pod.only") : a.pod == 0 ? Nexus.tr("pod.first") : a.runes.contains(r) ? Nexus.tr("hall.twice") : a.runes.size() >= a.runeRoom() ? Nexus.tr("pod.full") : null; if (no != null) { says(no, false); return false; } a.runes.add(r); s.shrink(1); a.changed(); says(Nexus.tr("pod.placed"), true); return true; }
    private void podRaise(ServerLevel l) {
        Hall a = hub.hall; var q = podParts(); if (q == null) return; int n = a.pod + 1; if (a.level < n) { says(Nexus.tr("hall.nexus", Nexus.tr("hall.name." + n)), false); return; } if (q.size() < Halls.podParts(n).split(", ").length) { says(Nexus.tr("grow.broken"), false); return; } for (var e : q.entrySet()) if (a.podPaid.getOrDefault(e.getKey(), 0) < e.getValue()) { says(Nexus.tr("grow.parts"), false); return; }
        Component no = HallBE.pod(l, hub, n); if (no != null) { says(no, false); return; } a.podPaid.clear(); a.changed(); says(Nexus.tr("grow.up", Nexus.tr("pod.name." + n)), true);
    }
    // ---------- what the player does
    private boolean put(ItemStack s) {
        Hall a = hub.hall; if (a.level == 0) { says(Nexus.tr("hall.first"), false); return false; } Item m = Chips.machine(s);
        if (m != null && s.is(Nexus.PATTERN.get())) { var n = Chips.parts(s); if (n.isEmpty() || !Crafts.machine(who.getServer(), m)) { says(Nexus.tr("hall.unknown", s.getHoverName()), false); return false; } a.patterns.put(m, n); pick = m; s.shrink(1); ItemStack blank = new ItemStack(Nexus.PATTERN.get()); if (!who.getInventory().add(blank)) who.drop(blank, false); a.changed(); says(Nexus.tr("hall.learned", new ItemStack(m).getHoverName()), true); return true; }
        if (m == null || !s.is(Nexus.CHIP.get())) { says(Nexus.tr(Crafts.machine(who.getServer(), s.getItem()) ? "hall.chip_first" : "hall.unknown", s.getHoverName()), false); return false; } if (!Crafts.machine(who.getServer(), m)) { says(Nexus.tr("hall.unknown", s.getHoverName()), false); return false; } if (a.has(m)) { says(Nexus.tr("hall.twice"), false); return false; } if (a.machines.size() >= a.room()) { says(Nexus.tr("hall.full"), false); return false; }
        a.machines.add(m); s.shrink(1); a.changed(); says(Nexus.tr("hall.placed"), true); return true;
    }
    @Override public void act(ServerPlayer p, String what, CompoundTag t) {
        if (hub == null) return; Hall a = hub.hall; int i = t.getInt("i"); sent = null; ServerLevel l = p.serverLevel();
        switch (what) {
            case "tab" -> { tab = Math.clamp(i, 0, 5); laneJobs = null; if (tab == KNOWN) known(p); }
            case "slot" -> { ItemStack c = getCarried(); if (!c.isEmpty()) { if (put(c)) setCarried(c); } else if (i >= 0 && i < a.machines.size()) { ItemStack s = Chips.chip(a.machines.remove(i)); a.changed(); if (t.getBoolean("quick")) { if (!p.getInventory().add(s)) p.drop(s, false); } else setCarried(s); } }
            case "pick" -> { var all = List.copyOf(a.patterns.keySet()); if (i >= 0 && i < all.size()) pick = all.get(i); else { ItemStack c = getCarried(); if (!c.isEmpty() && put(c)) setCarried(c); } }
            case "chip" -> { if (pick == null || !a.patterns.containsKey(pick)) return; if (!a.stands()) { says(Nexus.tr("hall.first"), false); return; } Component no = hub.order(Key.of(Chips.chip(pick)), 1); says(no == null ? Nexus.tr("hall.chip_begun", new ItemStack(pick).getHoverName()) : no, no == null); }
            case "find" -> { ListTag q = new ListTag(); String f = t.getString("q").strip().toLowerCase(Locale.ROOT); if (!f.isEmpty() && f.length() <= 60) { List<Key> hits = new ArrayList<>(); Crafts.ways(p.server).forEach((x, w) -> { Key k = w.getFirst().out(); if (k.name().contains(f)) hits.add(k); }); Crafts.liquids(p.server).forEach(w -> { Key k = w.getFirst().out(); if (k.name().contains(f)) hits.add(k); }); hits.sort(Comparator.comparing((Key k) -> !k.name().startsWith(f)).thenComparingInt(k -> k.name().length()).thenComparing(Key::name)); for (Key k : hits.subList(0, Math.min(HITS, hits.size()))) { CompoundTag c = k.save(p.registryAccess()); c.putLong("has", hub.count(k)); q.add(c); } } CompoundTag c = new CompoundTag(); c.put("all", q); Net.send(p, new Net.Show(containerId, "found", c)); }
            case "want" -> { Key k = Key.load(p.registryAccess(), t.getCompound("k")); if (k != null) want = k; amount = Math.clamp(t.getLong("n"), 0, 1_000_000_000_000L); spread = t.getBoolean("spread"); fresh = true; }
            case "build" -> { if (want == null || amount < 1) return; Component no = hub.order(want, amount, spread); says(no == null ? Nexus.tr("hall.begun", Hub.amount(want, amount), Hub.name(want)) : no, no == null); fresh = true; }
            case "nexus" -> { if (hub.home == null) says(Nexus.tr("hall.no_nexus"), false); else NexusMenu.open(p, hub); }
            case "outline" -> { int n = Math.min(3, a.level + 1); if (l.getBlockEntity(at) instanceof HallBE b) { b.outline(b.outline > 0 ? 0 : n); if (b.outline > 0) { Component no = Hall.room(l, hub, at, a.facing, n); says(no == null ? Nexus.tr("hall.fits") : no, no == null); } } }
            case "pay" -> { var q = parts(); if (q != null) { q.forEach((x, n) -> { for (ItemStack s : p.getInventory().items) if (s.is(x)) hand(s); int left = n - a.paid.getOrDefault(x, 0); if (left > 0) { int m = (int) hub.take(Key.of(x), left); if (m > 0) a.paid.merge(x, m, Integer::sum); } }); a.changed(); } }
            case "raise" -> raise(l);
            case "rune" -> { ItemStack c = getCarried(); if (!c.isEmpty()) { if (rune(c)) setCarried(c); } else if (i >= 0 && i < a.runes.size()) { ItemStack s = new ItemStack(a.runes.remove(i).item()); a.changed(); if (t.getBoolean("quick")) { if (!p.getInventory().add(s)) p.drop(s, false); } else setCarried(s); } }
            case "podpay" -> { var q = podParts(); if (q != null && a.level > 0) { q.forEach((x, n) -> { for (ItemStack s : p.getInventory().items) if (s.is(x)) podHand(s); int left = n - a.podPaid.getOrDefault(x, 0); if (left > 0) { int m = (int) hub.take(Key.of(x), left); if (m > 0) a.podPaid.merge(x, m, Integer::sum); } }); a.changed(); } }
            case "podraise" -> podRaise(l);
            case "podoutline" -> { if (a.level > 0 && l.getBlockEntity(at) instanceof HallBE b) { b.outline(b.outline > 0 ? 0 : HallBE.POD); if (b.outline > 0) { Component no = a.podRoom(l); says(no == null ? Nexus.tr("hall.fits") : no, no == null); } } }
            default -> { }
        }
    }
    /** so many things a search shows */ public static final int HITS = 57;
    private Key want; private long amount, planAt = -99, lanesSent; private boolean spread, fresh, ran; private Hub.Job[] laneJobs; private CompoundTag planSent;
    private void work(ServerPlayer p) {
        Hall a = hub.hall; long now = p.serverLevel().getGameTime(); var r = p.registryAccess(); Hub.Job[] on = java.util.stream.Stream.concat(Arrays.stream(a.pads), Arrays.stream(a.rites)).map(q -> q.job).toArray(Hub.Job[]::new); boolean run = hub.running() && a.powered;
        // the player's game goes on by itself, so this is only sent when something else goes on a pad, and now and then
        if (!Arrays.equals(on, laneJobs) || run != ran || Math.abs(now - lanesSent) > 100) { laneJobs = on; ran = run; lanesSent = now; ListTag l = new ListTag(); for (Hub.Job j : on) { CompoundTag c = new CompoundTag(); if (j != null) { c.putLong("all", j.all); c.putLong("at", j.all - j.left); c.put("legs", Hub.legs(j.legs.isEmpty() ? List.of(new Hub.Leg(j.key, j.n, 0, j.all, false)) : j.legs, r)); } l.add(c); } CompoundTag t = new CompoundTag(); t.put("pads", l); t.putInt("rites", a.rites.length); Net.send(p, new Net.Show(containerId, "lanes", t)); fresh = true; }
        if (want == null || Math.abs(now - planAt) < (fresh ? 5 : 40)) return; planAt = now; fresh = false; CompoundTag t = new CompoundTag(); t.put("k", want.save(r)); t.putLong("n", amount);
        if (amount > 0) {
            Crafts.Plan q = hub.plan(want, amount); t.putBoolean("ok", q.ok); t.putBoolean("hard", q.hard); ListTag l = new ListTag(); if (q.ok) q.charge.forEach((x, m) -> { CompoundTag c = Key.of(x.item()).save(r); c.putLong("n", m); c.putLong("has", a.charge[x.ordinal()]); c.putBoolean("charge", true); l.add(c); }); for (var e : (q.ok ? q.change : q.missing).entrySet()) { if (q.ok && e.getValue() >= 0) continue; if (l.size() >= 30) break; CompoundTag c = e.getKey().save(r); c.putLong("n", Math.abs(e.getValue())); c.putLong("has", hub.count(e.getKey())); l.add(c); } t.put("list", l);
            if (q.ok) { int parts = hub.parts(q, amount); long time = hub.time(q, spread ? parts : 1); t.putLong("time", time); t.putBoolean("waits", time > 0 && a.spare(q.pad, q.rite) == 0 && (q.guest || !q.own || hub.level < 2)); t.putInt("parts", parts); t.putLong("one", hub.time(q, 1)); t.putLong("fast", hub.time(q, parts)); t.putInt("steps", (int) q.steps.stream().filter(s -> s.n() > 0).count()); if (time > 0 && a.stands() && a.spare(q.pad, q.rite) > 0) { ListTag w = new ListTag(); for (var g : Hub.legs(q, want, amount, time, spread ? parts : 1)) w.add(Hub.legs(g, r)); t.put("lanes", w); } }
        }
        if (!t.equals(planSent)) { planSent = t; Net.send(p, new Net.Show(containerId, "plan", t)); }
    }
    private Map<Item, Integer> parts() { return hub.hall.level >= 3 ? null : Tier.list(Halls.parts(hub.hall.level + 1)); }
    private void hand(ItemStack s) { var q = parts(); if (q == null || !s.getComponentsPatch().isEmpty()) return; int n = Math.min(q.getOrDefault(s.getItem(), 0) - hub.hall.paid.getOrDefault(s.getItem(), 0), s.getCount()); if (n > 0) { hub.hall.paid.merge(s.getItem(), n, Integer::sum); s.shrink(n); hub.hall.changed(); } }
    private void raise(ServerLevel l) {
        Hall a = hub.hall; var q = parts(); if (q == null) return; int n = a.level + 1; if (hub.level < n) { says(Nexus.tr("hall.nexus", Nexus.tr("name." + n)), false); return; } if (q.size() < Halls.parts(n).split(", ").length) { says(Nexus.tr("grow.broken"), false); return; } for (var e : q.entrySet()) if (a.paid.getOrDefault(e.getKey(), 0) < e.getValue()) { says(Nexus.tr("grow.parts"), false); return; }
        Component no = HallBE.change(l, hub, n); if (no != null) { says(no, false); return; } a.paid.clear(); a.changed(); says(Nexus.tr("grow.up", Nexus.tr("hall.name." + n)), true);
    }
    /** every machine it could use, the ones with the most recipes first */
    private void known(ServerPlayer p) { CompoundTag t = new CompoundTag(); ListTag l = new ListTag(); for (Crafts.Machine m : Crafts.machines(p.server)) { CompoundTag c = new CompoundTag(); c.putString("i", BuiltInRegistries.ITEM.getKey(m.item()).toString()); c.putInt("n", m.recipes()); c.putInt("same", m.same().size()); c.putBoolean("has", m.same().stream().anyMatch(hub.hall::has) || hub.level > 0 && hub.count(Key.of(m.item())) > 0 && m.item().builtInRegistryHolder().key().location().getNamespace().matches("ironstar|starwrought|minecraft")); l.add(c); } t.put("all", l); Net.send(p, new Net.Show(containerId, "known", t)); }

    // ---------- what the player sees
    @Override public void broadcastChanges() {
        super.broadcastChanges(); if (hub == null || !(who instanceof ServerPlayer p)) return; Hall a = hub.hall; var r = p.registryAccess(); CompoundTag t = new CompoundTag(); t.putInt("level", a.level); t.putInt("nexus", hub.level); t.putBoolean("runs", hub.running() && a.powered); t.putLong("use", a.level == 0 ? 0 : Halls.use(a.level)); t.putLong("now", a.use()); int few = Math.max(1, hub.maxEnergy() / 100); t.putInt("energy", hub.energy / few * few); t.putInt("maxEnergy", hub.maxEnergy()); t.putLong("wait", a.waiting()); t.putInt("room", a.room());
        if (tab == WORK) work(p); if (tab == RACK) { ListTag m = new ListTag(); a.machines.forEach(i -> m.add(StringTag.valueOf(BuiltInRegistries.ITEM.getKey(i).toString()))); t.put("machines", m); }
        if (tab == CHIPS) { ListTag l = new ListTag(); a.patterns.forEach((i, n) -> { CompoundTag c = new CompoundTag(); c.putString("i", BuiltInRegistries.ITEM.getKey(i).toString()); c.putInt("s", a.has(i) ? 2 : a.making(i) ? 1 : 0); if (i == pick) c.putBoolean("pick", true); l.add(c); }); t.put("patterns", l); if (pick == null && !a.patterns.isEmpty()) pick = a.patterns.keySet().iterator().next();
            Crafts.Way w = pick == null ? null : a.chip(pick); if (w != null) { ListTag q = new ListTag(); for (Crafts.Part x : w.in()) { CompoundTag c = x.any().getFirst().save(r); c.putLong("n", x.n()); c.putLong("has", hub.count(x.any().getFirst())); q.add(c); } t.put("need", q); } }
        if (tab == GROW) { var q = parts(); if (q != null) { ListTag l = new ListTag(); q.forEach((i, n) -> { CompoundTag c = Key.of(i).save(r); c.putInt("n", n); c.putInt("has", a.paid.getOrDefault(i, 0)); l.add(c); }); t.put("parts", l); } t.putBoolean("outline", p.level().getBlockEntity(at) instanceof HallBE b && b.outline > 0); }
        if (tab == RUNES) { t.putInt("pod", a.pod); t.putLong("full", a.full()); ListTag u = new ListTag(); for (Rune x : a.runes) { CompoundTag c = new CompoundTag(); c.putInt("r", x.ordinal()); c.putLong("n", a.charge[x.ordinal()]); u.add(c); } t.put("runes", u); var q = podParts(); if (q != null) { ListTag l = new ListTag(); q.forEach((i, n) -> { CompoundTag c = Key.of(i).save(r); c.putInt("n", n); c.putInt("has", a.podPaid.getOrDefault(i, 0)); l.add(c); }); t.put("parts", l); } t.putBoolean("outline", p.level().getBlockEntity(at) instanceof HallBE b && b.outline > 0); }
        if (!t.equals(sent)) { sent = t; Net.send(p, new Net.Show(containerId, "state", t)); }
    }
    static Item item(String s) { return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(s)).orElse(Items.AIR); }
}
