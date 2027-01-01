package com.daworld.ironstar.item;

import com.daworld.ironstar.*;
import com.daworld.ironstar.net.Net;
import com.daworld.ironstar.world.Belt;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.*;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

/**
 * The Goliath Suit. All four pieces run on the power in the core, and the piece of the lowest tier says what the suit can do.
 * Everything here asks {@link #on}: whole, and with power or some of the reserve left.
 */
public final class Goliath extends ArmorItem {
    /** weakest first: airtight, then fireproof, then at home in the sea, then up into the air. Armor is given as helmet, chest, legs, boots */
    public enum Tier {
        SEALED("goliath", 0xFF9A3C, 2_000_000, 10, new int[]{3, 8, 6, 3}, 2.5f, .05f), EMBER("goliath_ember", 0xFFC63A, 3_000_000, 12, new int[]{4, 8, 7, 4}, 3, .08f), DIVE("goliath_dive", 0x59E8FF, 4_000_000, 15, new int[]{4, 9, 7, 4}, 4, .1f), BELT("goliath_belt", 0xFF8F2E, 8_000_000, 20, new int[]{4, 10, 8, 5}, 4.5f, .12f),
        FAULT("goliath_fault", 0x6EFFA8, 16_000_000, 30, new int[]{5, 11, 9, 5}, 5, .15f),
        /** its black hole never runs dry, and turns every breath back into oxygen */
        HOLE("goliath_omni", 0xC9B8FF, 0, 0, new int[]{7, 13, 10, 7}, 8, .25f);
        public final String id; public final int color, room, /** ticks of oxygen */ tank; private final int[] armor; private final float tough, still;
        Tier(String id, int color, int room, int minutes, int[] armor, float tough, float still) { this.id = id; this.color = color; this.room = room; tank = minutes * 1200; this.armor = armor; this.tough = tough; this.still = still; }
        public ArmorMaterial material() { return new ArmorMaterial(Map.of(Type.HELMET, armor[0], Type.CHESTPLATE, armor[1], Type.LEGGINGS, armor[2], Type.BOOTS, armor[3], Type.BODY, armor[1]), 18 + ordinal() * 2, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> Ingredient.EMPTY, List.of(), tough, still); }
    }
    /** what the wearer can switch. All start in the state "first" says, so that a new suit just works */
    public enum Switch {
        LAMP(Tier.SEALED, true), DISPLAY(Tier.SEALED, true), DRILL(Tier.SEALED, true), SWIM(Tier.DIVE, true), FLIGHT(Tier.BELT, true), WIDE(Tier.SEALED, true);
        public final Tier from; final boolean first; Switch(Tier from, boolean first) { this.from = from; this.first = first; }
        public String key() { return "ironstar.suit." + name().toLowerCase(Locale.ROOT); }
    }
    /** ticks the suit goes on after the power is gone, and what things cost: a tick, a tick, a tick, a landing, a block, a scan */
    public static final int RESERVE = 1200, AIR = 20, SWIMS = 60, FLIES = 300, LANDS = 1000, DIGS = 300, SCANS = 20_000, REACH = 12, WAIT = 100;
    /** how fast the drill digs and how much harder it hits, by tier */
    private static final int[] SPEED = {12, 14, 17, 22, 32, 60}, HITS = {5, 5, 6, 7, 9, 9}, SIDE = {3, 5, 5, 5, 7, 7};
    /** how many blocks wide and high the drill digs with one stroke */
    public static int side(Tier t) { return SIDE[t.ordinal()]; }
    public final Tier tier;
    public Goliath(Tier tier, Holder<ArmorMaterial> m, Type t, Properties p) { super(m, t, p); this.tier = tier; }

    // ---- what is worn
    private static final EquipmentSlot[] WORN = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    /** the tier of a whole suit, or null */
    public static Tier whole(LivingEntity e) { Tier low = null; for (EquipmentSlot s : WORN) { if (!(e.getItemBySlot(s).getItem() instanceof Goliath g)) return null; if (low == null || g.tier.compareTo(low) < 0) low = g.tier; } return low; }
    public static ItemStack core(LivingEntity e) { return e.getItemBySlot(EquipmentSlot.CHEST); }
    private static boolean endless(ItemStack core) { return core.getItem() instanceof Goliath g && g.tier == Tier.HOLE; }
    public static int charge(ItemStack core) { return core.getOrDefault(Reg.CHARGE.get(), 0); }
    public static int reserve(ItemStack core) { return RESERVE - core.getOrDefault(Reg8.SPENT.get(), 0); }
    /** from 0 to 1 */
    public static float level(ItemStack core) { return endless(core) ? 1 : core.getItem() instanceof Goliath g ? Math.min(1, charge(core) / (float) g.tier.room) : 0; }
    public static boolean powered(LivingEntity e) { ItemStack c = core(e); return endless(c) || charge(c) > 0 || e instanceof Player p && p.hasInfiniteMaterials(); }
    /** the suit keeps out cold and falls; for air it also needs {@link #air}, and for heat {@link #cool} */
    public static boolean on(LivingEntity e) { return whole(e) != null && (powered(e) || reserve(core(e)) > 0); }
    /** from the Ember tier on, nothing burns the wearer */
    public static boolean cool(LivingEntity e) { return on(e) && whole(e).compareTo(Tier.EMBER) >= 0; }
    // ---- oxygen: a tank in the core, of a set size for each tier. It only empties where there is no air, and only an Oxygen Station fills it
    /** ticks a full tank holds, 0 for the endless one and for anything but a core */
    public static int tank(ItemStack core) { return core.getItem() instanceof Goliath g && g.type == Type.CHESTPLATE ? g.tier.tank : 0; }
    public static int used(ItemStack core) { return endless(core) ? 0 : core.getOrDefault(Reg8.BREATHED.get(), 0); }
    /** ticks of oxygen left */
    public static int oxygen(ItemStack core) { return endless(core) ? Integer.MAX_VALUE : Math.max(0, tank(core) - used(core)); }
    /** from 0 to 1 */
    public static float breath(ItemStack core) { return endless(core) ? 1 : tank(core) == 0 ? 0 : oxygen(core) / (float) tank(core); }
    public static String time(int ticks) { return String.format("%d:%02d", ticks / 1200, ticks / 20 % 60); }
    /** the suit gives its wearer air */
    public static boolean air(LivingEntity e) { return on(e) && (oxygen(core(e)) > 0 || e instanceof Player p && p.hasInfiniteMaterials()); }
    /** there is nothing to breathe here but what is in the tank */
    public static boolean airless(Player p) {
        if (outside(p)) return true; var in = p.getEyeInFluidType();
        return !in.isAir() && p.canDrownInFluidType(in) && !MobEffectUtil.hasWaterBreathing(p) && !p.level().getBlockState(BlockPos.containing(p.getEyePosition())).is(net.minecraft.world.level.block.Blocks.BUBBLE_COLUMN);
    }
    private static void breathed(ItemStack core, int n) { if (n <= 0) core.remove(Reg8.BREATHED.get()); else if (n != used(core)) core.set(Reg8.BREATHED.get(), n); }
    /** something takes up to n FE out of the suit, such as a Leech Mite of Stellar Mobs; says how much it got */
    public static int sapped(Player p, int n) { ItemStack c = core(p); if (whole(p) == null || p.hasInfiniteMaterials() || endless(c)) return 0; int h = charge(c), got = Math.min(h, n); if (got > 0) c.set(Reg.CHARGE.get(), h - got); return got; }
    /** a machine fills the tank with up to n ticks; says how many went in */
    public static int breatheIn(ItemStack core, int n) { int in = Math.max(0, Math.min(n, used(core))); if (in > 0) breathed(core, used(core) - in); return in; }
    /** a second of breathing; says whether the wearer was just told about it */
    private static boolean breathe(ServerPlayer p, ItemStack c) {
        if (!airless(p) || !on(p)) return false; breathed(c, Math.min(tank(c), used(c) + 20)); int left = oxygen(c);
        if (left == 0) say(p, Component.translatable("ironstar.oxygen.out"), 0xFF7460, .6f); else if (left < 600 || left < 2400 && p.tickCount % 200 == 0) say(p, Component.translatable("ironstar.oxygen.low", time(left)), left < 600 ? 0xFF7460 : 0xF2A33A, left < 600 ? 1.6f : 1.2f); return left < 600;
    }
    /** cracks in the visor let out as much again as the wearer breathes */
    public static void leak(ServerPlayer p) { ItemStack c = core(p); if (!p.hasInfiniteMaterials() && !endless(c)) breathed(c, Math.min(tank(c), used(c) + 20)); }
    public static boolean has(LivingEntity e, Tier t) { Tier w = whole(e); return w != null && w.compareTo(t) >= 0 && powered(e); }
    public static boolean set(ItemStack core, Switch s) { return (core.getOrDefault(Reg8.SWITCHES.get(), 0) >> s.ordinal() & 1) == 0 == s.first; }
    public static boolean uses(LivingEntity e, Switch s) { return has(e, s.from) && set(core(e), s); }
    public static boolean lamp(Player p) { return uses(p, Switch.LAMP); }
    public static boolean drills(Player p) { return p.getMainHandItem().isEmpty() && uses(p, Switch.DRILL); }
    /** pays from the core: all of it or nothing */
    public static boolean pay(Player p, int n) { ItemStack c = core(p); if (p.hasInfiniteMaterials() || endless(c)) return true; int h = charge(c); if (h < n) return false; c.set(Reg.CHARGE.get(), h - n); return true; }
    /** pays what is there, for things that already happened */
    private static void drain(Player p, int n) { ItemStack c = core(p); if (n > 0 && !p.hasInfiniteMaterials() && !endless(c) && charge(c) > 0) c.set(Reg.CHARGE.get(), Math.max(0, charge(c) - n)); }
    /** charges a worn or carried core; says how much went in */
    public static int fill(ItemStack core, int n) { if (!(core.getItem() instanceof Goliath g) || g.type != Type.CHESTPLATE || g.tier == Tier.HOLE) return 0; int in = Math.max(0, Math.min(n, g.tier.room - charge(core))); if (in > 0) core.set(Reg.CHARGE.get(), charge(core) + in); return in; }

    // ---- every tick
    public static boolean outside(Player p) { return Belt.airless(p.level()) && !Belt.aired(p); }
    /** only here does staying alive cost power */
    public static boolean needed(Player p) { return outside(p) || p.isUnderWater() || cool(p) && Suits.molten(p) || p.isInPowderSnow; }
    private static void give(Player p, Holder<Attribute> a, String id, double n, boolean on) { var i = p.getAttribute(a); if (i == null) return; var k = IronStar.rl(id); if (on && !i.hasModifier(k)) i.addTransientModifier(new AttributeModifier(k, n, AttributeModifier.Operation.ADD_VALUE)); else if (!on && i.hasModifier(k)) i.removeModifier(k); }
    private static final int GLIMPSE = 260;
    private static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return; Headlamp.tick(p); if (p.isSpectator()) return; Tier t = whole(p); boolean flew = p.getAttributeValue(NeoForgeMod.CREATIVE_FLIGHT) > 0;
        give(p, NeoForgeMod.CREATIVE_FLIGHT, "goliath", 1, t != null && uses(p, Switch.FLIGHT)); for (Tier k : Tier.values()) give(p, Attributes.ATTACK_DAMAGE, "goliath_drill_" + k.ordinal(), HITS[k.ordinal()], t == k && drills(p)); give(p, Attributes.STEP_HEIGHT, "goliath", .5, t != null && powered(p));
        if (t == null) return; ItemStack c = core(p); boolean needs = needed(p), free = p.hasInfiniteMaterials() || endless(c);
        if (p.tickCount % 20 == 0) {
            if (charge(c) < ((Goliath) c.getItem()).tier.room) Belt.feed(p, n -> fill(core(p), n));
            int cost = (needs ? AIR : 0) + (p.getAbilities().flying && !p.hasInfiniteMaterials() ? FLIES : 0) + (p.isInWater() && uses(p, Switch.SWIM) && p.getDeltaMovement().lengthSqr() > .002 ? SWIMS : 0); if (cost > 0) drain(p, cost * 20); c = core(p);
            if (has(p, Tier.DIVE) && set(c, Switch.SWIM) && p.isUnderWater()) { var now = p.getEffect(MobEffects.NIGHT_VISION); if (now == null || now.endsWithin(GLIMPSE)) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, GLIMPSE, 0, true, false, false)); }
            if (!free && charge(c) >= ((Goliath) c.getItem()).tier.room / 100 && c.has(Reg8.SPENT.get())) c.remove(Reg8.SPENT.get());
            if (!free && !breathe(p, c)) warn(p, c, needs);
        }
        if (!free && charge(c) == 0) {
            if (needs && reserve(c) > 0) c.set(Reg8.SPENT.get(), Math.min(RESERVE, RESERVE - reserve(c) + 1));
            if (flew && !p.onGround()) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0, true, false, true));               // the thrusters go out, and it sinks instead of dropping
        }
    }
    private static void warn(ServerPlayer p, ItemStack c, boolean needs) {
        float l = level(c); int left = reserve(c); if (l >= .1f || !needs && p.tickCount % 200 != 0) return;
        if (l > 0) { if (p.tickCount % 100 == 0) say(p, Component.translatable("ironstar.suit.low", Math.round(l * 100)), 0xF2A33A, 1.2f); }
        else if (needs && left > 0) say(p, Component.translatable("ironstar.suit.reserve", left / 20), 0xFF7460, left < 300 ? 1.8f : 1.4f); else if (needs) say(p, Component.translatable("ironstar.suit.dead"), 0xFF7460, .6f); else if (p.tickCount % 600 == 0) say(p, Component.translatable("ironstar.suit.empty"), 0xF2A33A, .8f);
    }
    private static void say(ServerPlayer p, Component what, int color, float pitch) { p.displayClientMessage(what.copy().withColor(color), true); p.playNotifySound(SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, .5f, pitch); }

    // ---- the drill arm: an empty hand digs, and in the wide setting a square that grows with the tier
    private static boolean busy;
    /** what the arm can dig: everything Netherite can, whatever tool it takes */
    private static boolean digs(Player p, BlockState s, int cost) { return drills(p) && !s.is(BlockTags.INCORRECT_FOR_NETHERITE_TOOL) && (p.hasInfiniteMaterials() || endless(core(p)) || charge(core(p)) >= cost); }
    private static void dig(ServerPlayer p, BlockPos at, BlockState s) {
        if (busy || s.getDestroySpeed(p.level(), at) <= 0 || !digs(p, s, DIGS) || !pay(p, DIGS) || !uses(p, Switch.WIDE) || p.isShiftKeyDown()) return; float hard = s.getDestroySpeed(p.level(), at);
        Direction.Axis a = p.pick(p.blockInteractionRange() + 1, 0, false) instanceof BlockHitResult h ? h.getDirection().getAxis() : p.getDirection().getAxis(); busy = true;
        try {
            // a wall is dug from the wearer's feet up, so that a big square doesn't take the floor away
            int r = side(whole(p)) / 2, up = a == Direction.Axis.Y ? 0 : Math.max(-r, Math.min(0, p.getBlockY() - at.getY())) + r;
            for (int u = -r; u <= r; u++) for (int v = -r; v <= r; v++) {
                BlockPos q = a == Direction.Axis.Y ? at.offset(u, 0, v) : a == Direction.Axis.X ? at.offset(0, v + up, u) : at.offset(u, v + up, 0); BlockState o = p.level().getBlockState(q); float k = o.getDestroySpeed(p.level(), q);
                if (q.equals(at) || o.isAir() || !o.getFluidState().isEmpty() || k < 0 || k > Math.max(5, hard + 2) || p.level().getBlockEntity(q) != null || !digs(p, o, DIGS) || !pay(p, DIGS)) continue; p.gameMode.destroyBlock(q);
            }
        } finally { busy = false; }
    }

    // ---- the ore scanner
    private static final Map<UUID, Long> LAST = new HashMap<>();
    public static void scan(ServerPlayer p) {
        if (!has(p, Tier.FAULT)) return; long now = p.level().getGameTime(); Long last = LAST.get(p.getUUID()); if (last != null && now - last < WAIT && now >= last) return;
        if (!pay(p, SCANS)) { say(p, Component.translatable("ironstar.suit.no_scan"), 0xFF7460, .6f); return; } LAST.put(p.getUUID(), now); int r = whole(p) == Tier.HOLE ? REACH + 4 : REACH; BlockPos c = p.blockPosition();
        List<Net.Ore> all = new ArrayList<>(); Map<net.minecraft.world.level.block.Block, Integer> kinds = new LinkedHashMap<>();
        for (BlockPos q : BlockPos.withinManhattan(c, r, r, r)) { BlockState s = p.level().getBlockState(q); if (!s.is(Tags.Blocks.ORES)) continue; kinds.merge(s.getBlock(), 1, Integer::sum); if (all.size() < 600) all.add(new Net.Ore(q.immutable(), BuiltInRegistries.BLOCK.getId(s.getBlock()))); }
        if (p.connection.hasChannel(Net.Ores.TYPE)) PacketDistributor.sendToPlayer(p, new Net.Ores(all)); p.playNotifySound(SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, .5f, 1.7f);
        p.displayClientMessage((all.isEmpty() ? Component.translatable("ironstar.suit.scan.none", r) : Component.translatable("ironstar.suit.scan.found", kinds.values().stream().mapToInt(k -> k).sum(), kinds.size())).withColor(all.isEmpty() ? 0x93A0AA : 0x6EFFA8), true);
    }
    /** a press in the suit's window */
    public static void flip(ServerPlayer p, int n) { Tier t = whole(p); if (t == null || n < 0 || n >= Switch.values().length || t.compareTo(Switch.values()[n].from) < 0) return; ItemStack c = core(p); c.set(Reg8.SWITCHES.get(), c.getOrDefault(Reg8.SWITCHES.get(), 0) ^ 1 << n); }

    /** how many pieces of a whole, working suit are covered in Umbrite */
    public static int plated(LivingEntity e) { if (!on(e)) return 0; int n = 0; for (EquipmentSlot s : WORN) if (e.getItemBySlot(s).getOrDefault(com.daworld.ironstar.Reg9.PLATED.get(), false)) n++; return n; }

    /** a new piece takes over everything that was done to the one it is made from: its power, its enchantments, its name */
    public static void inherit(ItemStack from, ItemStack to) { if (from.getItem() instanceof Goliath a && to.getItem() instanceof Goliath b && a.type == b.type) { to.applyComponents(from.getComponentsPatch()); if (b.tier == Tier.HOLE) { to.remove(Reg.CHARGE.get()); to.remove(Reg8.BREATHED.get()); to.remove(Reg8.SPENT.get()); } } }

    public static void init() {
        var bus = NeoForge.EVENT_BUS; bus.addListener(Goliath::tick);
        bus.addListener((LivingIncomingDamageEvent e) -> { var by = e.getSource(); if (e.getEntity() instanceof Player p && (by.is(DamageTypeTags.IS_DROWNING) ? air(p) : by.is(net.minecraft.world.damagesource.DamageTypes.HOT_FLOOR) && cool(p))) e.setCanceled(true); });
        // Umbrite swallows light and blows: a little less damage for each plated piece, and with all four of them monsters see the wearer only from half as far
        bus.addListener((LivingIncomingDamageEvent e) -> { int n = e.getEntity() instanceof Player p ? plated(p) : 0; if (n > 0 && !e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) e.setAmount(e.getAmount() * (1 - .05f * n)); });
        bus.addListener((net.neoforged.neoforge.event.entity.living.LivingEvent.LivingVisibilityEvent e) -> { if (e.getEntity() instanceof Player p && plated(p) == 4) e.modifyVisibility(.5); });
        bus.addListener((LivingFallEvent e) -> { if (e.getEntity() instanceof Player p && whole(p) != null && powered(p) && e.getDistance() > 3) { if (!p.level().isClientSide) { drain(p, LANDS); if (e.getDistance() > 8) p.level().playSound(null, p.blockPosition(), SoundEvents.MACE_SMASH_GROUND, SoundSource.PLAYERS, .5f, .8f); } e.setCanceled(true); } });
        bus.addListener((PlayerEvent.HarvestCheck e) -> { if (!e.canHarvest() && digs(e.getEntity(), e.getTargetBlock(), 0)) e.setCanHarvest(true); });
        bus.addListener((PlayerEvent.BreakSpeed e) -> { Player p = e.getEntity(); if (!digs(p, e.getState(), DIGS)) return; float v = SPEED[whole(p).ordinal()] * (uses(p, Switch.WIDE) && !p.isShiftKeyDown() ? .5f : 1); if (p.isEyeInFluid(FluidTags.WATER)) v *= (float) p.getAttributeValue(Attributes.SUBMERGED_MINING_SPEED); e.setNewSpeed(Math.max(e.getNewSpeed(), v)); });
        bus.addListener((BlockEvent.BreakEvent e) -> { if (e.getPlayer() instanceof ServerPlayer p && !e.isCanceled() && !p.hasInfiniteMaterials()) dig(p, e.getPos().immutable(), e.getState()); });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { LAST.remove(e.getEntity().getUUID()); Headlamp.forget(e.getEntity().getUUID()); });
    }

    // ---- as an item
    @Override public boolean isEnchantable(ItemStack s) { return s.getCount() == 1; }
    @Override public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean slot) { return slot || !a.is(b.getItem()); }
    @Override public boolean isBarVisible(ItemStack s) { return type == Type.CHESTPLATE && tier != Tier.HOLE; }
    @Override public int getBarWidth(ItemStack s) { return Math.round(13 * level(s)); }
    @Override public int getBarColor(ItemStack s) { return tier.color; }
    @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
        if (type == Type.CHESTPLATE) out.add(tier == Tier.HOLE ? Component.translatable("ironstar.suit.endless").withColor(tier.color) : Component.translatable("ironstar.energy", String.format("%,d", charge(s)), String.format("%,d", tier.room)).withColor(0xF2A33A));
        if (type == Type.CHESTPLATE) out.add((tier == Tier.HOLE ? Component.translatable("ironstar.oxygen.endless") : Component.translatable("ironstar.oxygen.tank", time(oxygen(s)), time(tier.tank))).withColor(0x7FD8FF));
        if (s.getOrDefault(com.daworld.ironstar.Reg9.PLATED.get(), false)) out.add(Component.translatable("ironstar.suit.plated").withColor(0xB98CFF));
        if (type == Type.CHESTPLATE) { boolean more = s.getOrDefault(com.daworld.ironstar.Reg10.BRACED.get(), false); int n = com.daworld.ironstar.world.Weight.bears(tier); out.add((tier == Tier.HOLE ? Component.translatable("ironstar.press.endless") : Component.translatable(more ? "ironstar.press.braced" : "ironstar.press.bears", more ? n + com.daworld.ironstar.world.Weight.CORE : n)).withColor(0xC8D0D8)); }
        out.add(Component.translatable("ironstar.suit.whole").withColor(tier.color)); for (Tier t : Tier.values()) if (t.compareTo(tier) <= 0) out.add(Component.translatable("ironstar.suit.gives." + t.name().toLowerCase(Locale.ROOT)).withColor(0x9AA0BC));
    }
}
