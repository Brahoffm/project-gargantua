package com.daworld.conjunction;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** The messages of the galaxy's window. */
public final class Net {
    /** server to client: what lies in the heart */
    public record Show(int window, CompoundTag state) implements CustomPacketPayload {
        public static final Type<Show> TYPE = new Type<>(Conjunction.rl("show"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Show> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Show::window, ByteBufCodecs.TRUSTED_COMPOUND_TAG, Show::state, Show::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    /** client to server: what the player did; see HeartMenu.act */
    public record Act(int window, String action, int a, int b) implements CustomPacketPayload {
        public static final Type<Act> TYPE = new Type<>(Conjunction.rl("act"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Act> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Act::window, ByteBufCodecs.stringUtf8(16), Act::action, ByteBufCodecs.VAR_INT, Act::a, ByteBufCodecs.VAR_INT, Act::b, Act::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    static void register(RegisterPayloadHandlersEvent e) {
        var r = e.registrar("1");
        r.playToClient(Show.TYPE, Show.CODEC, (m, c) -> c.enqueueWork(() -> { if (c.player().containerMenu instanceof HeartMenu p && p.containerId == m.window()) p.state = m.state(); }));
        r.playToServer(Act.TYPE, Act.CODEC, (m, c) -> c.enqueueWork(() -> { if (c.player().containerMenu instanceof HeartMenu p && p.containerId == m.window() && p.stillValid(c.player()) && !c.player().isSpectator()) p.act(m.action(), m.a(), m.b()); }));
    }
}
