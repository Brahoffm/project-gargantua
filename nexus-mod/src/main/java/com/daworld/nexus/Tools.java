package com.daworld.nexus;

import com.daworld.nexus.build.Plan;
import com.daworld.nexus.build.Site;
import net.minecraft.ChatFormatting;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.neoforge.capabilities.Capabilities;

import java.util.List;
import java.util.UUID;

/** What links storages, and the scanner for buildings, which knows the Nexus it belongs to. */
public final class Tools {
    public static CompoundTag data(ItemStack s) { return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag(); }
    static void data(ItemStack s, CompoundTag t) { s.set(DataComponents.CUSTOM_DATA, CustomData.of(t)); }
    static ItemStack bound(Item i, Hub h) { ItemStack s = new ItemStack(i); CompoundTag t = new CompoundTag(); t.putUUID("nexus", h.id); t.putString("owner", h.ownerName); data(s, t); return s; }
    static Hub hub(ItemStack s) { CompoundTag t = data(s); return t.hasUUID("nexus") ? Hubs.get(t.getUUID("nexus")) : null; }
    static void say(Player p, MutableComponent c, boolean good) { p.displayClientMessage(c.withStyle(good ? ChatFormatting.GREEN : ChatFormatting.GOLD), true); }
    /** a click on a Nexus itself: the tool belongs to it from now on. False when it was no Nexus */
    private static boolean bind(UseOnContext c) { Hub h = Hubs.at(c.getLevel(), c.getClickedPos()); if (h == null || c.getPlayer() == null) return false; if (!h.may(c.getPlayer())) { say(c.getPlayer(), Nexus.tr("not_yours", h.ownerName), false); return true; } CompoundTag t = data(c.getItemInHand()); t.putUUID("nexus", h.id); t.putString("owner", h.ownerName); t.remove("plan"); data(c.getItemInHand(), t); say(c.getPlayer(), Nexus.tr("bound"), true); return true; }
    private static Hub mine(ItemStack s, Player p) { Hub h = hub(s); if (h == null || h.level == 0) say(p, Nexus.tr("tool.none"), false); else if (!h.may(p)) say(p, Nexus.tr("not_yours", h.ownerName), false); else return h; return null; }

    /** why this can't be linked, or null */
    static MutableComponent refuse(Hub h, ServerLevel l, BlockPos p, Direction side) {
        BlockPos other = other(l, p); for (Hub q : Hubs.all()) for (Link x : q.links) if (x.at.dimension() == l.dimension() && (x.at.pos().equals(p) || x.at.pos().equals(other))) return Nexus.tr("dock.twice", x.name);
        Tier t = h.tier(); if (Hubs.at(l, p) != null) return Nexus.tr("link.nexus"); if (h.links.size() >= t.links) return Nexus.tr("link.many", t.links); if (!t.everywhere() && (h.home == null || h.home.dimension() != l.dimension())) return Nexus.tr("link.world"); if (t.reach > 0 && !h.home.pos().closerThan(p, t.reach + .5)) return Nexus.tr("link.far", t.reach);
        // machines that aren't finished yet may be docked to as well: the dock sees when they are
        return holds(l, p, null) || holds(l, p, side) || Supply.machine(l, p) ? null : Nexus.tr("link.empty");
    }
    private static boolean holds(ServerLevel l, BlockPos p, Direction d) { return l.getCapability(Capabilities.ItemHandler.BLOCK, p, d) != null || l.getCapability(Capabilities.FluidHandler.BLOCK, p, d) != null; }
    private static BlockPos other(ServerLevel l, BlockPos p) { var st = l.getBlockState(p); return st.getBlock() instanceof net.minecraft.world.level.block.ChestBlock && st.getValue(net.minecraft.world.level.block.ChestBlock.TYPE) != net.minecraft.world.level.block.state.properties.ChestType.SINGLE ? p.relative(net.minecraft.world.level.block.ChestBlock.getConnectedDirection(st)) : p; }
    /** what it is called: the name of the block, and a number when there are more of them */
    static String label(Hub h, net.minecraft.world.level.block.Block b, Link not) { String n = b.getName().getString(); for (int k = 1; ; k++) { String t = k == 1 ? n : n + " " + k; if (h.links.stream().noneMatch(q -> q != not && q.name.equals(t))) return t; } }
    static Link add(Hub h, ServerLevel l, BlockPos p, Direction side) { Link q = new Link(GlobalPos.of(l.dimension(), p.immutable()), holds(l, p, null) ? null : side, ""); h.links.add(q); q.learn(h, l); h.changed(); return q; }
    /** links it, or lets go of it when it was linked already */
    public static MutableComponent link(Hub h, ServerLevel l, BlockPos p, Direction side) {
        BlockPos other = other(l, p); for (Link q : h.links) if (q.at.dimension() == l.dimension() && (q.at.pos().equals(p) || q.at.pos().equals(other))) { h.links.remove(q); q.forget(h); h.changed(); return Nexus.tr("link.gone", q.name); }
        MutableComponent no = refuse(h, l, p, side); return no != null ? no : Nexus.tr("dock.made", add(h, l, p, side).name, "");
    }

    /** two corners and a click in the air make a scan; with a plan in it, it shows where the building will stand and a click begins it */
    public static final class Scanner extends Item {
        public Scanner(Properties p) { super(p); }
        @Override public InteractionResult useOn(UseOnContext c) {
            if (!(c.getLevel() instanceof ServerLevel l) || c.getPlayer() == null) return InteractionResult.SUCCESS; Player p = c.getPlayer(); if (bind(c)) return InteractionResult.CONSUME; ItemStack s = c.getItemInHand(); Hub h = mine(s, p); if (h == null) return InteractionResult.CONSUME; CompoundTag t = data(s); if (h.level < 2) { say(p, Nexus.tr("scan.level"), false); return InteractionResult.CONSUME; }
            if (t.contains("plan")) { if (p.isShiftKeyDown()) { turn(s, p); return InteractionResult.CONSUME; } Plan q = h.plans.stream().filter(x -> x.id.equals(t.getString("plan"))).findFirst().orElse(null); if (q == null) { t.remove("plan"); data(s, t); return InteractionResult.CONSUME; } BlockPos at = c.getClickedPos().relative(c.getClickedFace()); MutableComponent no = begin(h, l, q, at, Rotation.values()[t.getInt("turn") & 3]); if (no == null) { t.remove("plan"); data(s, t); say(p, Nexus.tr("scan.begun", q.name), true); } else say(p, no, false); return InteractionResult.CONSUME; }
            if (p.isShiftKeyDown()) { save(s, h, l, p); return InteractionResult.CONSUME; } String d = l.dimension().location().toString(); if (!t.contains("a") || t.contains("b") || !t.getString("dim").equals(d)) { t.putLong("a", c.getClickedPos().asLong()); t.remove("b"); t.putString("dim", d); say(p, Nexus.tr("scan.first"), true); } else { t.putLong("b", c.getClickedPos().asLong()); BlockPos a = BlockPos.of(t.getLong("a")), b = c.getClickedPos(); say(p, Nexus.tr("scan.second", 1 + Math.abs(a.getX() - b.getX()), 1 + Math.abs(a.getY() - b.getY()), 1 + Math.abs(a.getZ() - b.getZ())), true); } data(s, t); return InteractionResult.CONSUME;
        }
        private static void turn(ItemStack s, Player p) { CompoundTag t = data(s); t.putInt("turn", t.getInt("turn") + 1 & 3); data(s, t); say(p, Nexus.tr("scan.turned", 90 * t.getInt("turn")), true); }
        @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand hand) { ItemStack s = p.getItemInHand(hand); if (l instanceof ServerLevel w && p.isShiftKeyDown()) { Hub h = mine(s, p); if (h != null) { if (data(s).contains("plan")) turn(s, p); else save(s, h, w, p); } } return InteractionResultHolder.sidedSuccess(s, l.isClientSide); }
        private static void save(ItemStack s, Hub h, ServerLevel l, Player p) {
            CompoundTag t = data(s); if (!t.contains("a") || !t.contains("b") || !t.getString("dim").equals(l.dimension().location().toString())) { say(p, Nexus.tr("scan.how"), false); return; } Object r = scan(h, l, BlockPos.of(t.getLong("a")), BlockPos.of(t.getLong("b"))); if (r instanceof MutableComponent no) { say(p, no, false); return; } Plan q = (Plan) r; t.remove("a"); t.remove("b"); data(s, t); say(p, Nexus.tr("scan.saved", q.name, q.blocks()), true);
        }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) { l.add(Nexus.tr(data(s).contains("plan") ? "scanner.tip.place" : "scanner.tip").withStyle(ChatFormatting.GRAY)); }
    }
    /** a Plan, or what is wrong */
    public static Object scan(Hub h, ServerLevel l, BlockPos a, BlockPos b) {
        int m = h.tier().scan; if (m == 0) return Nexus.tr("scan.level"); if (Math.max(Math.abs(a.getX() - b.getX()), Math.max(Math.abs(a.getY() - b.getY()), Math.abs(a.getZ() - b.getZ()))) >= m) return Nexus.tr("scan.big", m); if (h.plans.size() >= 64) return Nexus.tr("scan.many"); if (!l.hasChunksAt(a, b)) return Nexus.tr("scan.far");
        int n = 1; while (true) { String x = "Scan " + n; if (h.plans.stream().noneMatch(q -> q.name.equals(x))) break; n++; } Plan q = Plan.scan(l, a, b, UUID.randomUUID().toString(), "Scan " + n); if (q.blocks() == 0) return Nexus.tr("scan.empty"); h.plans.add(q); h.changed(); return q;
    }
    public static MutableComponent begin(Hub h, ServerLevel l, Plan q, BlockPos at, Rotation r) { if (!h.running()) return Nexus.tr("order.power"); if (!h.tier().everywhere() && h.home.dimension() != l.dimension()) return Nexus.tr("link.world"); if (h.sites.size() >= 8) return Nexus.tr("scan.sites"); h.sites.add(new Site(UUID.randomUUID(), q.id, l.dimension(), at.immutable(), r)); h.changed(); return null; }
}
