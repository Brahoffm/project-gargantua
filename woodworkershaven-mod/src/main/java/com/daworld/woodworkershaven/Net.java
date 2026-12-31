package com.daworld.woodworkershaven;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** The one thing the client asks for: which drawing the book in the hand is open at. */
public final class Net {
    public record Choose(String id, boolean off) implements CustomPacketPayload {
        public static final Type<Choose> TYPE = new Type<>(WoodworkersHaven.rl("choose"));
        static final StreamCodec<RegistryFriendlyByteBuf, Choose> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(64), Choose::id, ByteBufCodecs.BOOL, Choose::off, Choose::new);
        @Override public Type<Choose> type() { return TYPE; }
    }
    private Net() { }
    static void register(RegisterPayloadHandlersEvent e) {
        e.registrar("1").playToServer(Choose.TYPE, Choose.CODEC, (m, c) -> { ItemStack s = c.player().getItemInHand(m.off ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND); if (s.is(WoodworkersHaven.BOOK.get()) && WoodworkersHaven.block(m.id) != null) s.set(WoodworkersHaven.PATTERN.get(), m.id); });
    }
}
