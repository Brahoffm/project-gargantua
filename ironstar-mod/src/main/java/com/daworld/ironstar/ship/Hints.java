package com.daworld.ironstar.ship;

import com.daworld.ironstar.IronStar;
import com.daworld.ironstar.Reg11;
import com.daworld.ironstar.net.Net;
import com.daworld.ironstar.world.Belt;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

/** What tells a player, bit by bit, that one world is left: the dark disc in the sky of the belt, the radio of the ship, and the edge it won't cross. */
public final class Hints {
    public static final int LINES = 12; private static final String RADIO = "ironstar_radio", HOLE = "ironstar_hole_key"; private static final Map<UUID, Integer> TOLD = new HashMap<>();
    /** how far out the lamps begin to fail, and how far out the ship turns round */
    public static final int FAILS = 2200, EDGE = 2800;
    private static boolean done(ServerPlayer p, ResourceLocation id) { var a = p.server.getAdvancements().get(id); return a != null && p.getAdvancements().getOrStartProgress(a).isDone(); }
    /** 0 a star that is missing, 1 after the three giants, 2 after the Undermaw */
    public static int stage(ServerPlayer p) { if (done(p, ResourceLocation.fromNamespaceAndPath("stellarmobs", "undermaw"))) return 2; for (String s : new String[]{"leviathan", "worldeater", "faultbreaker"}) if (!done(p, IronStar.rl(s))) return 0; return 1; }
    static void tick(ServerPlayer p) {
        boolean belt = Belt.here(p.level()); if (belt && !p.isSpectator()) Places.look(p); if (belt || p.level().dimension() == Yard.CABINS) { int s = stage(p); if (TOLD.getOrDefault(p.getUUID(), -1) != s && p.connection.hasChannel(Net.Sky.TYPE)) { TOLD.put(p.getUUID(), s); PacketDistributor.sendToPlayer(p, new Net.Sky(s)); } } else TOLD.remove(p.getUUID());
        CompoundTag k = Belt.kept(p); if (k.getBoolean(HOLE)) return; var hole = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("starwrought", "cosmic_black_hole")); if (hole == net.minecraft.world.item.Items.AIR || !p.getInventory().hasAnyMatching(i -> i.is(hole))) return;
        k.putBoolean(HOLE, true); ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(Reg11.KEYS.get(4).get())); p.sendSystemMessage(Component.translatable("ironstar.hint.hole").withColor(0xB7A4E0)); p.playNotifySound(SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1, .5f);
    }
    /** the next line, one for each flight */
    static void radio(ServerPlayer p) {
        CompoundTag k = Belt.kept(p); int n = k.getInt(RADIO); if (n >= LINES) return; k.putInt(RADIO, n + 1); p.sendSystemMessage(Component.translatable("ironstar.radio").withColor(0x6FC9C0).append(Component.translatable("ironstar.radio." + (n + 1)).withStyle(ChatFormatting.ITALIC).withColor(0xC9D6D4)));
        p.playNotifySound(SoundEvents.BREEZE_IDLE_AIR, SoundSource.PLAYERS, .6f, .5f); p.playNotifySound(SoundEvents.COPPER_BULB_TURN_ON, SoundSource.PLAYERS, .8f, .6f); Yard.award(p, "radio"); if (n + 1 == LINES) Yard.award(p, "radio_all");
    }
    static void edge(Ship s, ServerPlayer p) {
        if (s.from == null) s.from = s.position(); Vec3 way = s.position().subtract(s.from); double far = way.dot(Yard.DISC);
        if (s.is(Ship.TURNS)) { if (far < EDGE - 120) { s.turns(false); s.lamps(0); s.from = s.position().subtract(Yard.DISC.scale(FAILS - 400)); p.sendSystemMessage(Component.translatable("ironstar.ship.log").withColor(0xE2C078).append(Component.translatable("ironstar.ship.edge").withStyle(ChatFormatting.ITALIC).withColor(0xEDE7D8))); Yard.award(p, "edge"); p.playNotifySound(SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, .8f, .7f); } return; }
        int how = far > EDGE - 200 ? 2 : far > FAILS ? 1 : 0; if ((how == 2) != s.is(Ship.DARK) || (how == 1) != s.is(Ship.FLICKER)) { s.lamps(how); if (how > 0) p.playNotifySound(how == 2 ? SoundEvents.BEACON_DEACTIVATE : SoundEvents.COPPER_BULB_TURN_OFF, SoundSource.PLAYERS, 1, .5f); } if (far > EDGE) { s.turns(true); p.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1, .5f); }
    }
    static void clear() { TOLD.clear(); }
    private Hints() { }
}
