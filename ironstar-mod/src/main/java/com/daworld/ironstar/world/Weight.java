package com.daworld.ironstar.world;

import com.daworld.ironstar.IronStar;
import com.daworld.ironstar.Reg10;
import com.daworld.ironstar.item.Goliath;
import com.daworld.ironstar.net.Net;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

/** How heavy everybody is and how hard a place presses on them. Every place in our own worlds has both numbers; the Overworld, the Nether and the End have neither. */
public final class Weight {
    /** the Hollow, which belongs to another of our mods */
    public static final ResourceKey<Level> HOLLOW = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("dwquests", "the_hollow"));
    /** the boss arenas lie within this, and everybody weighs there what they always did */
    public static final int ARENA = 110;
    public static final float BELT = .34f;

    // ---- weight
    /** something that decides how heavy things are around it: 1 is normal, 0 floats, and below 0 they fall up */
    public interface Source { boolean covers(double x, double y, double z); float weight(); /** the smallest one wins */ double size(); }
    private static final Map<Level, Set<Source>> ALL = new WeakHashMap<>();
    public static void add(Level l, Source s) { if (l != null && !l.isClientSide) ALL.computeIfAbsent(l, k -> Collections.newSetFromMap(new IdentityHashMap<>())).add(s); }
    public static void remove(Level l, Source s) { Set<Source> a = l == null || l.isClientSide ? null : ALL.get(l); if (a != null) a.remove(s); }
    public static void clear() { ALL.clear(); STRAIN.clear(); TOLD.clear(); }
    /** what the place itself does, without any machine */
    public static float place(Level l, BlockPos p) {
        if (Belt.here(l)) { String b = l.getBiome(p).unwrapKey().map(k -> k.location().getPath()).orElse(""); return switch (b) { case "lost_meadow" -> .6f; case "lost_depths" -> .7f; case "lost_nether" -> .8f; case "lost_end" -> .45f; default -> BELT; }; }
        if (Deep.here(l)) return p.getY() < Deep.LAKE ? 1.2f : p.getY() < Deep.NARROWS ? 1.15f : 1.1f;
        return l.dimension() == HOLLOW && Math.max(Math.abs(p.getX()), Math.abs(p.getZ())) > ARENA ? .6f : 1;
    }
    public static float at(Player p) {
        double y = p.getY() + p.getBbHeight() / 2; Source best = null; for (Source s : ALL.getOrDefault(p.level(), Set.of())) if (s.covers(p.getX(), y, p.getZ()) && (best == null || s.size() < best.size())) best = s;
        return best != null ? best.weight() : Belt.here(p.level()) && Belt.weighs(p) ? 1 : place(p.level(), p.blockPosition());
    }
    private static final ResourceLocation LIGHT = IronStar.rl("belt");
    /** falls hurt as little as before in the belt, and a little more where it is heavy */
    public static float falls(float g) { return g >= 1 ? g : Math.max(0, .25f + (g - BELT) / (1 - BELT) * .75f); }
    public static void set(LivingEntity e, float g) {
        for (var a : List.of(Attributes.GRAVITY, Attributes.FALL_DAMAGE_MULTIPLIER)) {
            var i = e.getAttribute(a); if (i == null) continue; double n = (a == Attributes.GRAVITY ? g : falls(g)) - 1; var was = i.getModifier(LIGHT);
            if (Math.abs(n) < 1e-4) { if (was != null) i.removeModifier(LIGHT); } else if (was == null || Math.abs(was.amount() - n) > 1e-4) i.addOrUpdateTransientModifier(new AttributeModifier(LIGHT, n, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }
    /** this one falls up, and sees and walks the other way round. True on both sides */
    public static boolean turned(Player p) { return p.getAttributes() != null && p.getAttributeValue(Attributes.GRAVITY) < -1e-4 && !p.getAbilities().flying && !p.isSpectator() && !p.isPassenger(); }
    public static boolean floats(Player p) { return Math.abs(p.getAttributeValue(Attributes.GRAVITY)) < 1e-4 && !p.getAbilities().flying && !p.isSpectator(); }

    // ---- pressure
    /** in the Deep Fault it grows with the depth; everywhere else there is none that matters */
    public static int pressure(Level l, double y) { return Deep.here(l) ? pressure(y) : 0; }
    public static int pressure(double y) {
        int line = Deep.NARROWS - 4; if (y >= line + 12) return 60; if (y >= line) return 80 - (int) Math.floor((y - line) / 12 * 20); if (y >= line - 10) return 81 + (int) ((line - y) / 10 * 39);
        return y >= Deep.LAKE ? 120 : y >= Deep.LAKE - 15 ? 120 + (int) (Deep.LAKE - y) * 2 : 150;
    }
    private static final int[] BEARS = {10, 20, 45, 80, 160, Integer.MAX_VALUE};
    public static final int CORE = 20;
    /** how much this suit bears, 0 without a whole one that has power */
    public static int bears(Player p) { Goliath.Tier t = Goliath.whole(p); return t == null || !Goliath.on(p) ? 0 : t == Goliath.Tier.HOLE ? Integer.MAX_VALUE : BEARS[t.ordinal()] + (Goliath.core(p).getOrDefault(Reg10.BRACED.get(), false) ? CORE : 0); }
    public static int bears(Goliath.Tier t) { return BEARS[t.ordinal()]; }
    public static int felt(Player p) { return Belt.aired(p) ? 0 : pressure(p.level(), p.getY()); }

    /** how far each player's suit has given way: 0 whole, 1 crushed */
    private static final Map<UUID, Float> STRAIN = new HashMap<>();
    public static float strain(Player p) { return STRAIN.getOrDefault(p.getUUID(), 0f); }
    /** seconds until the weight gets through: in a suit, and without one */
    public static final int HOLDS = 15, BARE = 4, MENDS = 8; static final int EVERY = 10;
    /** from here on the visor is cracked and oxygen leaks */
    public static final float CRACKED = .33f;
    /** every ten ticks. Says whether it hurts now */
    public static boolean press(ServerPlayer p) {
        boolean safe = p.hasInfiniteMaterials() || p.isSpectator() || felt(p) <= bears(p), suit = Goliath.on(p); float was = strain(p), now = Math.clamp(was + EVERY / 20f / (safe ? -MENDS : suit ? HOLDS : BARE), 0f, 1f); if (now <= 0) STRAIN.remove(p.getUUID()); else STRAIN.put(p.getUUID(), now);
        if (safe) return false; Level l = p.level();
        if (was == 0 || p.tickCount % 40 < EVERY && now < CRACKED) l.playSound(null, p.blockPosition(), SoundEvents.IRON_GOLEM_HURT, SoundSource.PLAYERS, .7f, .45f + l.random.nextFloat() * .15f);
        if (suit && (was < CRACKED && now >= CRACKED || was < .66f && now >= .66f || was < 1 && now >= 1)) l.playSound(null, p.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, .8f, 1.4f - now * .5f);
        if (now >= CRACKED && suit && p.tickCount % 20 < EVERY) Goliath.leak(p); return now >= 1;
    }

    // ---- every tick
    private record Told(float g, int press, int bears, int strain) { }
    private static final Map<UUID, Told> TOLD = new HashMap<>(); private static final Told NOTHING = new Told(1, -1, 0, 0);
    public static boolean ours(Level l) { return Belt.here(l) || Deep.here(l) || l.dimension() == HOLLOW; }
    private static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) { turn(e.getEntity()); return; }
        if (p.tickCount % 2 == 0) { float g = p.isSpectator() ? 1 : at(p); set(p, g); if (g <= 0) p.resetFallDistance(); } turn(p);
        if (p.tickCount % EVERY != 0) return; if (!Deep.here(p.level())) STRAIN.remove(p.getUUID());
        boolean here = ours(p.level()); float g = (float) (p.getAttributeValue(Attributes.GRAVITY) / .08); Told t = here || Math.abs(g - 1) > .01f ? new Told(Math.round(g * 100) / 100f, here ? felt(p) : -1, bears(p), Math.round(strain(p) * 100)) : NOTHING;
        if (!t.equals(TOLD.getOrDefault(p.getUUID(), NOTHING)) && p.connection.hasChannel(Net.Load.TYPE)) { TOLD.put(p.getUUID(), t); PacketDistributor.sendToPlayer(p, new Net.Load(t.g, t.press, t.bears, t.strain)); }
    }
    /** the eyes of somebody who stands on the ceiling are near the floor of their own box */
    private static final Set<Player> TURNED = Collections.newSetFromMap(Collections.synchronizedMap(new WeakHashMap<>()));
    private static void turn(Player p) { boolean now = turned(p); if (now != TURNED.contains(p)) { if (now) TURNED.add(p); else TURNED.remove(p); p.refreshDimensions(); } }
    private static void size(EntityEvent.Size e) { if (e.getEntity() instanceof Player p && TURNED.contains(p)) { var s = e.getNewSize(); e.setNewSize(s.withEyeHeight(Math.max(.1f, s.height() - s.eyeHeight()))); } }
    public static void init() {
        var bus = NeoForge.EVENT_BUS; bus.addListener(Weight::tick); bus.addListener(Weight::size);
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { STRAIN.remove(e.getEntity().getUUID()); TOLD.remove(e.getEntity().getUUID()); });
        bus.addListener((PlayerEvent.PlayerRespawnEvent e) -> { STRAIN.remove(e.getEntity().getUUID()); TOLD.remove(e.getEntity().getUUID()); }); bus.addListener((PlayerEvent.PlayerLoggedInEvent e) -> TOLD.remove(e.getEntity().getUUID()));
    }
    private Weight() { }
}
