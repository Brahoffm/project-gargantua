package com.daworld.drifter;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** The pack window's messages. The items themselves go through Minecraft's own container packets. */
public final class Net {
    /** server to client: PackMenu.state for the open window */
    public record Show(int window, CompoundTag state) implements CustomPacketPayload {
        public static final Type<Show> TYPE = new Type<>(Drifter.rl("show"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Show> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Show::window, ByteBufCodecs.COMPOUND_TAG, Show::state, Show::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    /** client to server: what the player did; see PackMenu.act */
    public record Act(int window, String action, int arg) implements CustomPacketPayload {
        public static final Type<Act> TYPE = new Type<>(Drifter.rl("act"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Act> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Act::window, ByteBufCodecs.stringUtf8(16), Act::action, ByteBufCodecs.VAR_INT, Act::arg, Act::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    /** client to server: the key was pressed */
    public record Open() implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(Drifter.rl("open"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.unit(new Open());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    static void register(RegisterPayloadHandlersEvent e) {
        var r = e.registrar("1");
        r.playToClient(Show.TYPE, Show.CODEC, (m, c) -> c.enqueueWork(() -> { if (c.player().containerMenu instanceof PackMenu p && p.containerId == m.window()) p.state = m.state(); }));
        r.playToServer(Act.TYPE, Act.CODEC, (m, c) -> c.enqueueWork(() -> { if (c.player().containerMenu instanceof PackMenu p && p.containerId == m.window() && p.stillValid(c.player())) p.act(m.action(), m.arg()); }));
        r.playToServer(Open.TYPE, Open.CODEC, (m, c) -> c.enqueueWork(() -> { if (c.player() instanceof ServerPlayer p && !p.isSpectator() && p.isAlive() && !(p.containerMenu instanceof PackMenu)) { var s = Powers.find(p, null); if (!s.isEmpty()) PackItem.open(p, s); } }));
    }
}
