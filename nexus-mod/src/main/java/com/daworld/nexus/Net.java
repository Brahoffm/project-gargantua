package com.daworld.nexus;

import com.daworld.nexus.build.Plan;
import com.daworld.nexus.build.Site;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.*;
import java.util.function.Consumer;

/** The messages of the Nexus. Of what lies in it only the rows one looks at are ever sent. */
public final class Net {
    public record Do(int window, String what, CompoundTag t) implements CustomPacketPayload {
        public static final Type<Do> TYPE = new Type<>(Nexus.rl("do")); static final StreamCodec<RegistryFriendlyByteBuf, Do> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Do::window, ByteBufCodecs.stringUtf8(16), Do::what, ByteBufCodecs.COMPOUND_TAG, Do::t, Do::new); @Override public Type<Do> type() { return TYPE; }
    }
    public record Show(int window, String what, CompoundTag t) implements CustomPacketPayload {
        public static final Type<Show> TYPE = new Type<>(Nexus.rl("show")); static final StreamCodec<RegistryFriendlyByteBuf, Show> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Show::window, ByteBufCodecs.stringUtf8(16), Show::what, ByteBufCodecs.TRUSTED_COMPOUND_TAG, Show::t, Show::new); @Override public Type<Show> type() { return TYPE; }
    }
    public record Row(ItemStack item, FluidStack fluid, long n) {
        static final StreamCodec<RegistryFriendlyByteBuf, Row> CODEC = StreamCodec.composite(ItemStack.OPTIONAL_STREAM_CODEC, Row::item, FluidStack.OPTIONAL_STREAM_CODEC, Row::fluid, ByteBufCodecs.VAR_LONG, Row::n, Row::new);
        public Key key() { return item.isEmpty() ? Key.of(fluid) : Key.of(item); }
        boolean same(Row o) { return n == o.n && ItemStack.isSameItemSameComponents(item, o.item) && FluidStack.isSameFluidSameComponents(fluid, o.fluid); }
    }
    public record Page(int window, int total, int first, List<Row> rows) implements CustomPacketPayload {
        public static final Type<Page> TYPE = new Type<>(Nexus.rl("page")); static final StreamCodec<RegistryFriendlyByteBuf, Page> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Page::window, ByteBufCodecs.VAR_INT, Page::total, ByteBufCodecs.VAR_INT, Page::first, Row.CODEC.apply(ByteBufCodecs.list(64)), Page::rows, Page::new); @Override public Type<Page> type() { return TYPE; }
    }
    /** a drone goes somewhere: only a picture */
    public record Fly(BlockPos home, int job, Vec3 to, ItemStack item) implements CustomPacketPayload {
        public static final Type<Fly> TYPE = new Type<>(Nexus.rl("fly")); static final StreamCodec<RegistryFriendlyByteBuf, Vec3> VEC = StreamCodec.composite(ByteBufCodecs.DOUBLE, Vec3::x, ByteBufCodecs.DOUBLE, Vec3::y, ByteBufCodecs.DOUBLE, Vec3::z, Vec3::new);
        static final StreamCodec<RegistryFriendlyByteBuf, Fly> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Fly::home, ByteBufCodecs.VAR_INT, Fly::job, VEC, Fly::to, ItemStack.OPTIONAL_STREAM_CODEC, Fly::item, Fly::new); @Override public Type<Fly> type() { return TYPE; }
    }
    /** what is being built around here, and a plan that was asked for */
    public record World(String what, CompoundTag t) implements CustomPacketPayload {
        public static final Type<World> TYPE = new Type<>(Nexus.rl("world")); static final StreamCodec<RegistryFriendlyByteBuf, World> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(16), World::what, ByteBufCodecs.TRUSTED_COMPOUND_TAG, World::t, World::new); @Override public Type<World> type() { return TYPE; }
    }
    public record Want(UUID nexus, String plan) implements CustomPacketPayload {
        public static final Type<Want> TYPE = new Type<>(Nexus.rl("want")); static final StreamCodec<RegistryFriendlyByteBuf, Want> CODEC = StreamCodec.composite(net.minecraft.core.UUIDUtil.STREAM_CODEC, Want::nexus, ByteBufCodecs.stringUtf8(40), Want::plan, Want::new); @Override public Type<Want> type() { return TYPE; }
    }
    /** set by the client */ public static Consumer<Fly> fly = f -> { }; public static Consumer<World> world = w -> { };
    public static void send(ServerPlayer p, CustomPacketPayload m) { if (p.connection != null && p.connection.hasChannel(m.type())) PacketDistributor.sendToPlayer(p, m); }

    static void register(RegisterPayloadHandlersEvent e) {
        var r = e.registrar("1");
        r.playToServer(Do.TYPE, Do.CODEC, (m, c) -> c.enqueueWork(() -> { if (c.player() instanceof ServerPlayer p && p.containerMenu instanceof Desk n && p.containerMenu.containerId == m.window && p.containerMenu.stillValid(p) && !p.isSpectator()) n.act(p, m.what, m.t); }));
        r.playToServer(Want.TYPE, Want.CODEC, (m, c) -> c.enqueueWork(() -> { if (c.player() instanceof ServerPlayer p) plan(p, m.nexus, m.plan); }));
        r.playToClient(Show.TYPE, Show.CODEC, (m, c) -> c.enqueueWork(() -> { if (c.player().containerMenu instanceof Desk n && c.player().containerMenu.containerId == m.window) n.shown(m.what, m.t); }));
        r.playToClient(Page.TYPE, Page.CODEC, (m, c) -> c.enqueueWork(() -> { if (c.player().containerMenu instanceof NexusMenu n && n.containerId == m.window) n.page = m; }));
        r.playToClient(Fly.TYPE, Fly.CODEC, (m, c) -> c.enqueueWork(() -> fly.accept(m))); r.playToClient(World.TYPE, World.CODEC, (m, c) -> c.enqueueWork(() -> world.accept(m)));
    }
    private static final Map<UUID, Integer> ASKED = new HashMap<>();
    private static void plan(ServerPlayer p, UUID id, String plan) {
        Hub h = Hubs.get(id); if (h == null) return; int now = p.server.getTickCount(); if (Math.abs(now - ASKED.getOrDefault(p.getUUID(), -99)) < 4) return; ASKED.put(p.getUUID(), now); Plan q = h.plans.stream().filter(x -> x.id.equals(plan)).findFirst().orElse(null); if (q == null) return;
        if (h.may(p) || h.sites.stream().anyMatch(s -> s.plan.equals(plan) && s.dim == p.level().dimension() && s.at.closerThan(p.blockPosition(), 220))) { CompoundTag t = q.save(); t.putUUID("nexus", id); send(p, new World("plan", t)); }
    }
    private static final Set<UUID> SAW = new HashSet<>();
    /** twice a second: the buildings going up near each player */
    static void sites(MinecraftServer s) {
        if (s.getTickCount() % 10 != 1) return;
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            ListTag l = new ListTag(); for (Hub h : Hubs.all()) for (Site q : h.sites) if (q.dim == p.level().dimension() && q.at.closerThan(p.blockPosition(), 200)) { CompoundTag t = new CompoundTag(); t.putUUID("nexus", h.id); t.putUUID("id", q.id); t.putString("plan", q.plan); t.putLong("at", q.at.asLong()); t.putInt("turn", q.turn.ordinal()); t.putBoolean("down", q.down); t.putBoolean("rests", q.paused || !h.running() || !h.on[2]); t.put("look", h.looks[2].save()); t.putInt("crew", h.level == 3 ? 6 : 4); t.putLongArray("latest", q.latest.stream().map(BlockPos::asLong).toList()); l.add(t); }
            if (l.isEmpty() && !SAW.contains(p.getUUID())) continue; if (l.isEmpty()) SAW.remove(p.getUUID()); else SAW.add(p.getUUID()); CompoundTag t = new CompoundTag(); t.put("all", l); send(p, new World("sites", t));
        }
    }
}
