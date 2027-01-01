package com.daworld.nexus;

import com.daworld.nexus.build.Plan;
import com.daworld.nexus.build.Site;
import com.daworld.nexus.scout.Scouts;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.*;

/** The desk of a Nexus. The game of the player only ever knows the rows it shows; everything else is asked for. */
public final class NexusMenu extends AbstractContainerMenu implements Desk {
    public static final int STORE = 0, SCOUT = 1, BUILD = 2, CONTROL = 3, LOOK = 4, GROW = 5, RULES = 6, ROWS = 5, WIDE = 7;
    public final BlockPos at; final Hub hub; private final Player who; public int tab;
    /** in the game of the player */ public Net.Page page = new Net.Page(0, 0, 0, List.of()); public CompoundTag state = new CompoundTag(), map = new CompoundTag(); public Component say; public boolean good; public long said;
    private String find = "", sel = ""; private int sort, first; private Key pick; private long want = 64; private List<Key> found = List.of(); private long foundAt = Long.MIN_VALUE, foundKinds = -1, foundVersion = -1; private boolean again = true; private CompoundTag sent; private Net.Page sentPage; private long mapVersion = -1; private int world; private Scouts seen() { return hub.scouts(world); } private int mapAt;

    public NexusMenu(int id, Inventory inv, RegistryFriendlyByteBuf b) { this(id, inv, b.readBlockPos(), null); state = b.readNbt(); if (state == null) state = new CompoundTag(); tab = state.getInt("level") == 0 ? GROW : STORE; }
    public NexusMenu(int id, Inventory inv, BlockPos at, Hub h) {
        super(Nexus.MENU.get(), id); this.at = at; hub = h; who = inv.player; if (h != null) tab = h.level == 0 ? GROW : STORE;
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Shown(inv, 9 + r * 9 + c, 31 + c * 18, 142 + r * 18)); for (int c = 0; c < 9; c++) addSlot(new Shown(inv, c, 31 + c * 18, 198));
    }
    private final class Shown extends Slot { Shown(Inventory i, int n, int x, int y) { super(i, n, x, y); } @Override public boolean isActive() { return tab == STORE || tab == GROW; } }
    public static void open(Player p, Hub h) {
        if (!(p instanceof ServerPlayer s) || h.home == null) return; if (!h.may(p)) { p.displayClientMessage(Nexus.tr("not_yours", h.ownerName).withStyle(ChatFormatting.GOLD), true); return; } if (h.owner.equals(net.minecraft.Util.NIL_UUID)) { h.owner = p.getUUID(); h.ownerName = p.getName().getString(); h.changed(); }
        CompoundTag t = new CompoundTag(); t.putInt("level", h.level); s.openMenu(new SimpleMenuProvider((i, inv, q) -> new NexusMenu(i, inv, h.home.pos(), h), Nexus.tr("name." + h.level)), b -> { b.writeBlockPos(h.home.pos()); b.writeNbt(t); });
    }
    @Override public boolean stillValid(Player p) { return hub == null || hub.home != null && hub.home.pos().equals(at) && (hub.home.dimension() == p.level().dimension() && at.closerThan(p.blockPosition(), 28) || HallMenu.near(hub, p)) && hub.may(p) && p.isAlive(); }
    @Override public ItemStack quickMoveStack(Player p, int i) {
        Slot s = slots.get(i); if (hub == null || !s.hasItem()) return ItemStack.EMPTY; ItemStack st = s.getItem(); if (tab == GROW) { hand(st); s.setChanged(); return ItemStack.EMPTY; } if (tab != STORE || hub.level == 0) return ItemStack.EMPTY; int n = (int) hub.vault.insert(Key.of(st), st.getCount(), false); if (n == 0) says(Nexus.tr("no_room"), false); else { st.shrink(n); s.setChanged(); again = true; } return ItemStack.EMPTY;
    }
    private void says(Component c, boolean good) { if (who instanceof ServerPlayer p) { CompoundTag t = new CompoundTag(); t.putString("say", Component.Serializer.toJson(c, p.registryAccess())); t.putBoolean("good", good); Net.send(p, new Net.Show(containerId, "say", t)); } }
    @Override public void shown(String what, CompoundTag t) { switch (what) { case "state" -> state = t; case "map" -> map = t; case "say" -> { say = Component.Serializer.fromJson(t.getString("say"), who.registryAccess()); good = t.getBoolean("good"); said = net.minecraft.Util.getMillis(); } default -> { } } }

    // ---------- what the player does
    private Key key(CompoundTag t) { return t.contains("k") ? Key.load(who.registryAccess(), t.getCompound("k")) : null; }
    private Link sup; private Link supplied(int i) { return i >= 0 && i < hub.links.size() && hub.links.get(i).supply ? hub.links.get(i) : null; }
    @Override public void act(ServerPlayer p, String what, CompoundTag t) {
        if (hub == null) return; Key k = key(t); long n = Math.clamp(t.getLong("n"), 0, 1_000_000_000_000L); int i = t.getInt("i"); sent = null; ServerLevel l = p.serverLevel(); if (hub.level == 0 && !Set.of("pay", "recall", "tab", "upgrade").contains(what)) return;
        switch (what) {
            case "tab" -> { tab = Math.clamp(i, 0, 6); mapVersion = -1; again = true; sentPage = null; }
            case "find" -> { String f = t.getString("q").toLowerCase(Locale.ROOT).strip(); f = f.substring(0, Math.min(60, f.length())); int s = Math.floorMod(t.getInt("sort"), 3); if (!f.equals(find) || s != sort) { find = f; sort = s; foundAt = Long.MIN_VALUE; } first = Math.max(0, i); again = true; }
            case "pick" -> { pick = k; want = Math.max(1, n); }
            case "take" -> { if (k == null || !k.isItem()) return; ItemStack c = getCarried(); int most = k.stackSize(), m; if (t.getBoolean("hold")) { if (!c.isEmpty() && !ItemStack.isSameItemSameComponents(c, k.one())) return; m = (int) Math.min(n, most - c.getCount()); if (m <= 0) return; int g = (int) hub.take(k, m); if (g > 0) setCarried(k.stack(c.getCount() + g)); } else give(p, k, n); again = true; }
            case "put" -> { ItemStack c = getCarried(); if (c.isEmpty()) return; if (wet(p, c)) { again = true; return; } int g = (int) hub.vault.insert(Key.of(c), t.getBoolean("one") ? 1 : c.getCount(), false); if (g == 0) says(Nexus.tr("no_room"), false); else { c.shrink(g); setCarried(c); } again = true; }
            case "fill" -> { if (k == null || k.isItem()) return; ItemStack c = getCarried(); if (c.isEmpty()) { says(Nexus.tr("fill.how"), false); return; } boolean many = c.getCount() > 1; ItemStack one = c.copyWithCount(1); var h = Gas.is(k) ? Nexus.GASES ? com.daworld.nexus.compat.Chemicals.held(one) : null : one.getCapability(Capabilities.FluidHandler.ITEM); if (h == null) return; int can = h.fill(k.fluid((int) Math.min(Integer.MAX_VALUE, hub.count(k))), IFluidHandler.FluidAction.SIMULATE); if (can <= 0) return; int got = (int) hub.take(k, can); if (got < can && h.fill(k.fluid(got), IFluidHandler.FluidAction.SIMULATE) < got) { hub.force(k, got); return; } int in = h.fill(k.fluid(got), IFluidHandler.FluidAction.EXECUTE); if (in < got) hub.force(k, got - in); back(p, c, h.getContainer(), many); again = true; }
            case "order" -> { if (k == null || n <= 0) return; int before = hub.jobs.size(); Component no = hub.order(k, Math.min(n, 10_000_000), t.getBoolean("spread")); int on = hub.jobs.size() - before; if (no != null) says(no, false); else { boolean now = hub.jobs.stream().noneMatch(j -> j.key.equals(k)); says(on > 1 ? Nexus.tr("order.spread", Hub.amount(k, n), Hub.name(k), on) : Nexus.tr(now ? "order.done" : "order.begun", Hub.amount(k, n), Hub.name(k)), true); if (now) { hub.fly(0, p.position().add(0, 1, 0), k); if (t.getBoolean("give")) give(p, k, n); } } again = true; }
            case "keep", "limit" -> { if (k == null) return; var m = what.equals("keep") ? hub.keeps : hub.limits; if (n <= 0) m.remove(k); else if (m.size() < 500) m.put(k, n); hub.changed(); }
            case "on" -> { if (i >= 0 && i < 3) { hub.on[i] = !hub.on[i]; looks(l); } }
            case "home" -> { CompoundTag q = new CompoundTag(); q.putLong("at", at.asLong()); q.putInt("job", i); for (ServerPlayer x : l.players()) if (x.blockPosition().closerThan(at, 200)) Net.send(x, new Net.World("home", q)); if (i != 0) for (int w = 0; w < 3; w++) hub.scouts(w).scouts.forEach(s -> { if (s.seeks.isEmpty()) s.wait = 200; }); if (i == 2 || i < 0) hub.sites.forEach(s -> s.paused = true); hub.changed(); }
            case "tool" -> { if (i == 0) { if (p.getInventory().countItem(Nexus.DOCK_ITEM.get()) == 0 && !p.getInventory().add(new ItemStack(Nexus.DOCK_ITEM.get(), 8))) says(Nexus.tr("pockets"), false); else says(Nexus.tr("tool.dock"), true); return; } Item x = Nexus.SCANNER.get(); for (ItemStack s : p.getInventory().items) if (s.is(x)) { CompoundTag q = Tools.data(s); q.putUUID("nexus", hub.id); q.putString("owner", hub.ownerName); Tools.data(s, q); says(Nexus.tr(i == 0 ? "tool.key" : "tool.scanner"), true); return; } ItemStack s = Tools.bound(x, hub); if (!p.getInventory().add(s)) says(Nexus.tr("pockets"), false); else says(Nexus.tr(i == 0 ? "tool.key" : "tool.scanner"), true); }
            case "farm" -> { if (i >= 0 && i < hub.links.size()) { hub.links.get(i).mode(hub, p.server); hub.changed(); } }
            case "supply" -> sup = i >= 0 && i < hub.links.size() ? hub.links.get(i) : null;
            case "supAdd" -> { Link x = supplied(i); if (x != null && k != null && k.isItem() && x.rules.size() < Supply.MOST && x.rules.stream().noneMatch(r -> r.key.equals(k))) { x.rules.add(new Supply.Rule(k, 64, false)); x.next = 0; sup = x; hub.changed(); } }
            case "supSet", "supAll", "supDrop" -> { Link x = supplied(i); int j = t.getInt("j"); if (x != null && j >= 0 && j < x.rules.size()) { Supply.Rule r = x.rules.get(j); switch (what) { case "supSet" -> r.n = Math.clamp(n, 1, 1_000_000); case "supAll" -> r.all = !r.all && Supply.group(r.key) != null; default -> x.rules.remove(j); } x.next = 0; hub.changed(); } }
            case "supUsual" -> { Link x = supplied(i); ServerLevel w = x == null ? null : x.level(p.server); if (w != null && x.rules.isEmpty()) { x.rules.addAll(Supply.usual(w.getBlockEntity(x.at.pos()))); x.next = 0; hub.changed(); } }
            case "supBack" -> { Link x = supplied(i); if (x != null) { x.back ^= true; hub.changed(); } }
            case "unlink" -> { if (i >= 0 && i < hub.links.size()) { Link q = hub.links.remove(i); q.forget(hub); hub.changed(); ServerLevel w = p.server.getLevel(q.at.dimension()); if (q.dock != null && w != null && w.isLoaded(q.dock) && w.getBlockState(q.dock).is(Nexus.DOCK.get())) { w.destroyBlock(q.dock, false); net.neoforged.neoforge.items.ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(Nexus.DOCK_ITEM.get())); } } }
            case "nameLink" -> { if (i >= 0 && i < hub.links.size()) { hub.links.get(i).named = true; hub.links.get(i).name = text(t, 24, hub.links.get(i).name); hub.changed(); } }
            case "seek" -> { if (hub.level < 2) return; Component no = seen().seek(p.server, t.getString("q")); if (no != null) says(no, false); }
            case "plan" -> sel = t.getString("q");
            case "place" -> { Plan q = plan(); if (q == null) return; for (ItemStack s : p.getInventory().items) if (s.is(Nexus.SCANNER.get())) { set(s, q); return; } ItemStack s = Tools.bound(Nexus.SCANNER.get(), hub); set(s, q); if (!p.getInventory().add(s)) says(Nexus.tr("pockets"), false); }
            case "pause" -> { Site s = site(); if (s != null) { s.paused = !s.paused; hub.changed(); } }
            case "down" -> { Site s = site(); if (s != null) { s.takeDown(); hub.changed(); } }
            case "stop" -> { Site s = site(); if (s != null) { hub.sites.remove(s); hub.changed(); } }
            case "namePlan" -> { Plan q = plan(); if (q != null) { q.name = text(t, 24, q.name); q.dirty = true; } }
            case "drop" -> { Plan q = plan(); if (q == null) return; if (hub.sites.stream().anyMatch(s -> s.plan.equals(q.id))) says(Nexus.tr("scan.used"), false); else { hub.plans.remove(q); Hubs.forget(hub, q); } }
            case "look" -> { if (i >= 0 && i < 3) { hub.looks[i] = Look.load(t.getCompound("look"), hub.looks[i]); if (t.getBoolean("all")) for (int j = 0; j < 3; j++) { Look a = hub.looks[i]; hub.looks[j] = new Look(a.hull(), a.body(), a.trim(), a.lights(), a.trail(), hub.looks[j].name()); } looks(l); } }
            case "light" -> { hub.light = Math.floorMod(i, 8); looks(l); }
            case "style" -> { int s = Math.floorMod(i, 4); if (s == hub.style) return; Component no = ControllerBE.change(l, hub, hub.level, s); if (no != null) says(no, false); else says(Nexus.tr("styled"), true); }
            case "world" -> { world = Math.clamp(i, 0, 2); if (world > 0 && !hub.gates[world - 1]) world = 0; mapVersion = -1; }
            case "gate" -> gate(p, l, Math.clamp(i, 0, 1));
            case "pay" -> pay(p); case "upgrade" -> upgrade(l);
            case "feed" -> { Tier q = hub.tier(); if (q.next() == null && q.food().isEmpty() || hub.size >= q.most) { says(Nexus.tr("grow.full"), true); return; } long was = hub.size; for (ItemStack s : p.getInventory().items) { int g = q.food(s) > 0 ? hub.feed(s.getItem(), s.getCount()) : 0; if (g > 0) s.shrink(g); } if (hub.size == was) says(Nexus.tr("grow.none"), false); else { l.playSound(null, at, net.minecraft.sounds.SoundEvents.BEACON_POWER_SELECT, net.minecraft.sounds.SoundSource.BLOCKS, 1, 1); says(Nexus.tr("grow.grown", Hub.big(hub.size)), true); } }
            case "recall" -> { if (!t.hasUUID("id")) return; Hub h = Hubs.get(t.getUUID("id")); if (h == null || h.home != null || !h.owner.equals(p.getUUID()) || !hub.paid.isEmpty()) return; Component no = h.level == 0 ? null : ControllerBE.room(l, h, at, hub.facing, h.level, h.style); if (no != null) { says(no, false); return; } if (l.getBlockEntity(at) instanceof ControllerBE b) { Hub old = hub; old.home = null; Hubs.claim(old); Hubs.remove(old); ControllerBlock.settle(l, at, l.getBlockState(at), b, h); p.closeContainer(); } }
            case "gear" -> { hub.gearRule = Math.floorMod(i, 3); hub.changed(); } case "burn" -> { hub.burnExtra ^= true; hub.changed(); } case "out" -> { hub.pipesOut ^= true; hub.changed(); Hubs.claim(hub); }
            case "allow" -> { if (!p.getUUID().equals(hub.owner)) { says(Nexus.tr("rules.owner"), false); return; } String q = t.getString("q").strip(); ServerPlayer o = p.server.getPlayerList().getPlayerByName(q); if (o == null) says(Nexus.tr("rules.offline", q), false); else if (o != p) { hub.allowed.put(o.getUUID(), o.getName().getString()); hub.changed(); } }
            case "forbid" -> { if (p.getUUID().equals(hub.owner) && t.hasUUID("id")) { hub.allowed.remove(t.getUUID("id")); hub.changed(); } }
            default -> { }
        }
    }
    private static String text(CompoundTag t, int n, String or) { String s = net.minecraft.util.StringUtil.filterText(t.getString("q")).strip(); return s.isEmpty() ? or : s.substring(0, Math.min(n, s.length())); }
    private void set(ItemStack s, Plan q) { CompoundTag c = Tools.data(s); c.putUUID("nexus", hub.id); c.putString("owner", hub.ownerName); c.putString("plan", q.id); c.putInt("turn", 0); Tools.data(s, c); says(Nexus.tr("scan.place", q.name), true); }
    private void looks(ServerLevel l) { hub.changed(); if (l.getBlockEntity(at) instanceof ControllerBE b) b.update(); }
    private Plan plan() { return hub.plans.stream().filter(q -> q.id.equals(sel)).findFirst().orElse(hub.plans.isEmpty() ? null : hub.plans.getLast()); }
    private Site site() { Plan q = plan(); return q == null ? null : hub.sites.stream().filter(s -> s.plan.equals(q.id)).findFirst().orElse(null); }
    /** as many as fit in the pockets; the rest stays where it is */
    private void give(ServerPlayer p, Key k, long n) {
        int most = k.stackSize(), room = 0; Inventory v = p.getInventory(); for (int s = 0; s < 36; s++) { ItemStack x = v.getItem(s); room += x.isEmpty() ? most : ItemStack.isSameItemSameComponents(x, k.one()) ? Math.max(0, most - x.getCount()) : 0; } n = Math.min(n, room); if (n <= 0) { says(Nexus.tr("pockets"), false); return; }
        long g = hub.take(k, n); while (g > 0) { int m = (int) Math.min(most, g); ItemStack s = k.stack(m); v.add(s); g -= m - s.getCount(); if (!s.isEmpty()) { hub.force(k, g); break; } }
    }
    /** pours what is in a bucket or tank in the hand into the Nexus */
    private boolean wet(ServerPlayer p, ItemStack c) {
        if (hub.tier().liquid == 0) return false; ItemStack one = c.copyWithCount(1); var h = one.getCapability(Capabilities.FluidHandler.ITEM); if (h == null && Nexus.GASES) h = com.daworld.nexus.compat.Chemicals.held(one); if (h == null) return false; FluidStack f = h.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE); if (f.isEmpty()) return false; Key k = Key.of(f); long can = hub.vault.room(k); if (can <= 0) return false; FluidStack o = h.drain((int) Math.min(can, f.getAmount()), IFluidHandler.FluidAction.SIMULATE); if (o.isEmpty() || o.getAmount() > can) return false; o = h.drain(o.getAmount(), IFluidHandler.FluidAction.EXECUTE); hub.vault.insert(Key.of(o), o.getAmount(), false); back(p, c, h.getContainer(), c.getCount() > 1); return true;
    }
    private void back(ServerPlayer p, ItemStack c, ItemStack made, boolean many) { if (!many) { setCarried(made); return; } c.shrink(1); setCarried(c); if (!p.getInventory().add(made)) p.drop(made, false); }

    // ---------- growing
    private Tier next() { return hub.level == 0 ? Tier.ONE : hub.tier().next(); }
    private void hand(ItemStack s) { Tier q = next(); if (q != null) { int need = q.parts().getOrDefault(s.getItem(), 0) - hub.paid.getOrDefault(s.getItem(), 0), n = Math.min(need, s.getCount()); if (n > 0 && s.getComponentsPatch().isEmpty()) { hub.paid.merge(s.getItem(), n, Integer::sum); s.shrink(n); hub.changed(); return; } } if (hub.level > 0 && hub.tier().food(s) > 0) { int n = hub.feed(s.getItem(), s.getCount()); s.shrink(n); } }
    /** builds a small portal for the scouts, out of the pockets first and then out of the store */
    private void gate(ServerPlayer p, ServerLevel l, int i) {
        if (hub.level < 2 || hub.gates[i]) return; if (hub.home == null || hub.home.dimension() == Scouts.BEYOND.get(i) || p.server.getLevel(Scouts.BEYOND.get(i)) == null) { says(Nexus.tr("gate.here"), false); return; } var need = Scouts.cost(i);
        for (var e : need.entrySet()) if (has(p, e.getKey()) < e.getValue()) { says(Nexus.tr("grow.parts"), false); return; }
        need.forEach((q, n) -> { int left = n; for (ItemStack s : p.getInventory().items) if (left > 0 && s.is(q) && s.getComponentsPatch().isEmpty()) { int m = Math.min(left, s.getCount()); s.shrink(m); left -= m; } if (left > 0) hub.take(Key.of(q), left); });
        hub.gates[i] = true; hub.changed(); looks(l); world = i + 1; mapVersion = -1; l.playSound(null, at, net.minecraft.sounds.SoundEvents.END_PORTAL_FRAME_FILL, net.minecraft.sounds.SoundSource.BLOCKS, 1, .8f); says(Nexus.tr("gate.built", Nexus.tr("gui.world." + (i + 1))), true);
    }
    private long has(ServerPlayer p, Item q) { long n = hub.count(Key.of(q)); for (ItemStack s : p.getInventory().items) if (s.is(q) && s.getComponentsPatch().isEmpty()) n += s.getCount(); return n; }
    private void pay(ServerPlayer p) { Tier q = next(); if (q == null) return; q.parts().forEach((i, n) -> { for (ItemStack s : p.getInventory().items) if (s.is(i) && n > hub.paid.getOrDefault(i, 0)) { int m = Math.min(n - hub.paid.getOrDefault(i, 0), s.getCount()); if (m > 0 && s.getComponentsPatch().isEmpty()) { hub.paid.merge(i, m, Integer::sum); s.shrink(m); } } int left = n - hub.paid.getOrDefault(i, 0); if (left > 0 && hub.level > 0) { int m = (int) hub.take(Key.of(i), left); if (m > 0) hub.paid.merge(i, m, Integer::sum); } }); hub.changed(); }
    private void upgrade(ServerLevel l) {
        Tier q = next(); if (q == null) return; Map<Item, Integer> need = q.parts(); if (need.size() < q.named()) { says(Nexus.tr("grow.broken"), false); return; } for (var e : need.entrySet()) if (hub.paid.getOrDefault(e.getKey(), 0) < e.getValue()) { says(Nexus.tr("grow.parts"), false); return; }
        Component no = ControllerBE.change(l, hub, q.n(), hub.style); if (no != null) { says(no, false); return; } hub.paid.clear(); hub.changed(); says(Nexus.tr("grow.up", Nexus.tr("name." + q.n())), true);
    }

    // ---------- what the player sees
    /** the kinds that fit the search, in order. Made anew when kinds came or went, at most once a second */
    private void look(long now) {
        long kinds = hub.vault.kindsVersion + hub.linkedKinds, version = hub.vault.version + hub.linkedVersion; boolean stale = foundAt == Long.MIN_VALUE || kinds != foundKinds && now - foundAt >= 20 || sort == 0 && version != foundVersion && now - foundAt >= 60; if (!stale) return; foundAt = now; foundKinds = kinds; foundVersion = version;
        record N(Key k, long n) { } List<N> l = new ArrayList<>(hub.vault.items.size() + hub.vault.fluids.size() + 64); Map<Key, Long> more = hub.linked; for (var e : hub.vault.items) if (fits(e.key)) l.add(new N(e.key, e.n + more.getOrDefault(e.key, 0L))); for (var e : hub.vault.fluids) if (fits(e.key)) l.add(new N(e.key, e.n + more.getOrDefault(e.key, 0L))); more.forEach((k, n) -> { if (hub.vault.count(k) == 0 && fits(k)) l.add(new N(k, n)); });
        if (find.length() > 1) { int m = 0; Set<Key> had = new HashSet<>(); List<List<Crafts.Way>> every = new ArrayList<>(Crafts.ways(who.getServer()).values()); if (hub.hall.stands()) every.addAll(Crafts.liquids(who.getServer())); for (var e : every) { if (m >= 700) break; Key k = e.getFirst().out(); if (fits(k) && hub.count(k) == 0 && had.add(k)) { l.add(new N(k, 0)); m++; } } }
        Comparator<N> c = switch (sort) { case 1 -> Comparator.comparing((N x) -> x.n == 0).thenComparing(x -> x.k.name()); case 2 -> Comparator.comparing((N x) -> x.n == 0).thenComparing(x -> x.k.id().getNamespace()).thenComparing(x -> x.k.name()); default -> Comparator.<N>comparingLong(x -> x.n).reversed().thenComparing(x -> x.k.name()); }; l.sort(c); if (!find.isEmpty()) l.sort(Comparator.comparing((N x) -> !x.k.name().startsWith(find + " @"))); found = l.stream().map(N::k).toList(); again = true;
    }
    private boolean fits(Key k) { return find.isEmpty() || k.name().contains(find); }
    @Override public void broadcastChanges() {
        super.broadcastChanges(); if (hub == null || !(who instanceof ServerPlayer p)) return; long now = p.serverLevel().getGameTime();
        if (tab == STORE && hub.level > 0 && (again || now % 10 == 0)) {
            look(now); again = false; int rows = Math.ceilDiv(found.size(), WIDE), f = Math.clamp(first, 0, Math.max(0, rows - ROWS)); List<Net.Row> l = new ArrayList<>(); for (int i = f * WIDE; i < Math.min(found.size(), (f + ROWS) * WIDE); i++) { Key k = found.get(i); l.add(new Net.Row(k.isItem() ? k.stack(1) : ItemStack.EMPTY, k.isItem() ? FluidStack.EMPTY : k.fluid(1), hub.count(k))); }
            boolean same = sentPage != null && sentPage.total() == found.size() && sentPage.first() == f && sentPage.rows().size() == l.size(); for (int i = 0; same && i < l.size(); i++) same = l.get(i).same(sentPage.rows().get(i)); if (!same) Net.send(p, sentPage = new Net.Page(containerId, found.size(), f, l));
        }
        if (sent == null || now % 10 == 5) { CompoundTag t = state(p); if (!t.equals(sent)) { sent = t; Net.send(p, new Net.Show(containerId, "state", t)); } }
        if (tab == SCOUT && hub.level > 1 && seen().version != mapVersion && (mapVersion < 0 || now - mapAt > 20 || now < mapAt)) { mapVersion = seen().version; mapAt = (int) now; Net.send(p, new Net.Show(containerId, "map", map())); }
    }
    private java.util.stream.Stream<Scouts.Scout> crew() { return java.util.stream.Stream.of(hub.scouts(0), hub.gates[0] ? hub.scouts(1) : null, hub.gates[1] ? hub.scouts(2) : null).filter(Objects::nonNull).flatMap(s -> s.scouts.stream()); }
    private CompoundTag map() { Scouts s = seen(); CompoundTag t = new CompoundTag(); t.putInt("side", s.side); t.putInt("x", s.cx); t.putInt("z", s.cz); t.putByteArray("map", s.map.clone()); ListTag p = new ListTag(); s.palette.forEach(q -> p.add(StringTag.valueOf(q))); t.put("palette", p); ListTag l = new ListTag(); for (var q : s.spots) { CompoundTag c = new CompoundTag(); c.putString("w", q.what()); c.putInt("x", q.x()); c.putInt("z", q.z()); l.add(c); } t.put("spots", l); return t; }
    private CompoundTag key(Key k, HolderLookup.Provider r) { return k.save(r); }
    private CompoundTag state(ServerPlayer p) {
        HolderLookup.Provider r = p.registryAccess(); CompoundTag t = new CompoundTag(); Tier q = hub.tier(); t.putInt("level", hub.level); t.putInt("energy", hub.energy); t.putInt("maxEnergy", hub.maxEnergy()); t.putInt("use", hub.use()); t.putBoolean("runs", hub.running()); t.putBoolean("hall", hub.hall.stands() && hub.hall.pads.length > 1); t.putInt("style", hub.style); t.putInt("light", hub.light);
        if (q != null) { t.putLong("pieces", hub.vault.pieces); t.putLong("size", hub.size); t.putInt("kinds", hub.vault.kinds()); t.putInt("mostKinds", q.kinds); t.putInt("gear", hub.vault.gear); t.putInt("mostGear", q.gear); t.putLong("liquid", hub.vault.liquid / 1000); t.putLong("mostLiquid", q.liquid / 1000); t.putInt("links", hub.links.size()); t.putInt("full", (int) (hub.full() * 100)); t.putInt("jobs", hub.jobs.size()); t.putString("last", hub.lastOrder); if (!hub.jobs.isEmpty()) { var j = hub.jobs.getFirst(); t.putString("job", Hub.big(j.n) + " " + Hub.name(j.key).getString()); t.putInt("jobDone", (int) (100 - 100 * j.left / Math.max(1, j.all))); } }
        switch (tab) {
            case STORE -> { if (pick != null && q != null) { t.put("k", key(pick, r)); t.putLong("has", hub.count(pick)); t.putLong("keep", hub.keeps.getOrDefault(pick, 0L)); t.putLong("limit", hub.limits.getOrDefault(pick, 0L)); if (pick.isItem()) needs(t, r); } }
            case SCOUT -> { if (hub.level > 1) { var c0 = seen().mid(); t.putInt("midX", c0.getX()); t.putInt("midZ", c0.getZ()); t.putString("dim", seen().world().location().toString()); t.putInt("world", world); for (int w = 0; w < 2; w++) { t.putBoolean("gate" + w, hub.gates[w]); if (hub.gates[w]) continue; ListTag g = new ListTag(); Scouts.cost(w).forEach((e, n) -> { CompoundTag c = key(Key.of(e), r); c.putInt("n", n); c.putLong("has", has(p, e)); g.add(c); }); t.put("gateParts" + w, g); } } ListTag l = new ListTag(); for (var s : seen().scouts) { CompoundTag c = new CompoundTag(); c.putInt("x", s.tx); c.putInt("z", s.tz); c.putBoolean("flies", s.flies); c.putString("seeks", s.seeks); c.putInt("p", s.found && s.whole > 0 ? 100 - (int) (100L * Math.max(0, s.until - p.server.getTickCount()) / s.whole) : 0); l.add(c); } t.put("scouts", l); t.putInt("tiles", seen().tiles); t.putString("nothing", seen().nothing); if (seen().last != null) { t.putString("lastWhat", seen().last.what()); t.putInt("lastX", seen().last.x()); t.putInt("lastZ", seen().last.z()); } if (hub.level > 1) { ListTag k = new ListTag(); seen().kinds(p.server).forEach(s -> k.add(StringTag.valueOf(s))); seen().lands(p.server).forEach(s -> k.add(StringTag.valueOf(s))); t.put("find", k); } }
            case BUILD -> { ListTag l = new ListTag(); for (Plan x : hub.plans) { CompoundTag c = new CompoundTag(); c.putString("id", x.id); c.putString("name", x.name); c.putBoolean("site", hub.sites.stream().anyMatch(s -> s.plan.equals(x.id))); l.add(c); } t.put("plans", l); Plan x = plan(); if (x != null) { t.putUUID("nexus", hub.id); t.putString("sel", x.id); t.putIntArray("dims", new int[]{x.w, x.h, x.d, x.blocks()}); ListTag n = new ListTag(); Site s = site(); for (var e : x.needs().entrySet()) { if (n.size() >= 5) break; Key k = Key.of(e.getKey()); CompoundTag c = key(k, r); c.putInt("n", e.getValue()); c.putLong("has", hub.count(k)); n.add(c); } t.put("needs", n); t.putInt("kindsNeeded", x.needs().size()); if (s != null) { t.putInt("stands", s.stands()); t.putInt("blocked", s.blocked()); t.putBoolean("paused", s.paused); t.putBoolean("down", s.down); t.putString("lacks", s.lacks()); t.putBoolean("site", true); } } }
            case CONTROL -> { for (int i = 0; i < 3; i++) t.putBoolean("on" + i, hub.on[i]); t.putInt("sites", hub.sites.size()); t.putInt("flying", (int) crew().filter(s -> s.flies).count()); t.putInt("scouts", (int) crew().count()); if (!hub.sites.isEmpty()) { Site s = hub.sites.getFirst(); hub.plans.stream().filter(x -> x.id.equals(s.plan)).findFirst().ifPresent(x -> { t.putString("site", x.name); t.putInt("sitePart", 100 * s.stands() / Math.max(1, x.blocks())); }); } t.putInt("ms", (int) (p.server.getAverageTickTimeNanos() / 1_000_000)); t.putBoolean("busy", Hubs.busy(p.server)); ListTag l = new ListTag(); for (Link x : hub.links) { CompoundTag c = new CompoundTag(); c.putString("n", x.name); c.putInt("f", x.full); c.putBoolean("farm", x.farm); c.putBoolean("supply", x.supply); c.putString("w", x.what); c.putLong("p", x.at.pos().asLong()); c.putString("d", x.at.dimension().location().getPath()); c.putInt("slots", x.slots); c.putInt("rules", x.rules.size()); c.putInt("s", x.state.ordinal()); l.add(c); } t.put("all", l); int at = sup == null || !sup.supply ? -1 : hub.links.indexOf(sup); if (at < 0) sup = null; else { CompoundTag q2 = new CompoundTag(); q2.putInt("i", at); q2.putString("n", sup.name); q2.putBoolean("back", sup.back); q2.putString("w", sup.what); ServerLevel w = sup.level(p.server); q2.putBoolean("usual", sup.rules.isEmpty() && w != null && !Supply.usual(w.getBlockEntity(sup.at.pos())).isEmpty()); q2.putInt("s", sup.state.ordinal()); ListTag rl = new ListTag(); for (Supply.Rule u : sup.rules) { CompoundTag c = new CompoundTag(); c.put("k", u.key.save(p.registryAccess())); c.putLong("n", u.n); c.putLong("have", u.have); c.putBoolean("out", u.out); c.putBoolean("all", u.all); String g = Supply.group(u.key); if (g != null) c.putString("g", g.substring(g.indexOf(58) + 1)); rl.add(c); } q2.put("rules", rl); t.put("sup", q2); } }
            case LOOK -> { for (int i = 0; i < 3; i++) t.put("look" + i, hub.looks[i].save()); }
            case GROW -> { Tier n = next(); if (n != null) { t.putInt("next", n.n()); ListTag l = new ListTag(); n.parts().forEach((i, c) -> { CompoundTag x = key(Key.of(i), r); x.putInt("n", c); x.putInt("has", hub.paid.getOrDefault(i, 0)); l.add(x); }); t.put("parts", l); } if (q != null) { t.putLong("most", q.most); ListTag l = new ListTag(); int c = 0; for (var e : q.food().entrySet()) { if (c++ >= 6) break; CompoundTag x = key(Key.of(e.getKey()), r); x.putLong("n", Hub.worth(q, e.getValue())); l.add(x); } t.put("food", l); } if (hub.level == 0 && hub.paid.isEmpty()) { ListTag l = new ListTag(); for (Hub h : Hubs.all()) if (h.home == null && h.owner.equals(p.getUUID()) && h != hub) { CompoundTag c = new CompoundTag(); c.putUUID("id", h.id); c.putInt("level", h.level); c.putInt("kinds", h.vault.kinds() + h.vault.gear); l.add(c); } t.put("old", l); } }
            case RULES -> { t.putInt("gearRule", hub.gearRule); t.putBoolean("burn", hub.burnExtra); t.putBoolean("out", hub.pipesOut); t.putString("owner", hub.ownerName); ListTag l = new ListTag(); hub.allowed.forEach((u, n) -> { CompoundTag c = new CompoundTag(); c.putUUID("id", u); c.putString("n", n); l.add(c); }); t.put("allowed", l); }
            default -> { }
        } return t;
    }
    private long needsAt = -1; private Key needsOf; private long needsN; private CompoundTag needsTag = new CompoundTag();
    /** what an order would take, reckoned at most once a second */
    private void needs(CompoundTag t, HolderLookup.Provider r) {
        long v = hub.vault.version + hub.linkedVersion, now = who.level().getGameTime(); if (!pick.equals(needsOf) || needsN != want || needsAt < 0 || now - needsAt > 40) {
            needsOf = pick; needsN = want; needsAt = now; needsTag = new CompoundTag(); Crafts.Plan p = hub.plan(pick, want); needsTag.putBoolean("can", p.ok); ListTag l = new ListTag(); var m = p.ok ? p.change : p.missing; for (var e : m.entrySet()) { if (l.size() >= 4) break; if (p.ok && e.getValue() >= 0) continue; CompoundTag c = e.getKey().save(r); c.putLong("n", Math.abs(e.getValue())); l.add(c); } needsTag.put("list", l); if (p.ok && pick.isItem()) { int parts = hub.parts(p, want); needsTag.putLong("time", hub.time(p, 1)); needsTag.putInt("parts", parts); needsTag.putLong("fast", hub.time(p, parts)); }
        } t.put("needs", needsTag);
    }
}
