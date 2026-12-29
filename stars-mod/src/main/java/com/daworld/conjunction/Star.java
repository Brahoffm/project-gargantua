package com.daworld.conjunction;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/** What a star is: its kind, its rank from 1 to 6, which of its things it gives, and for a Binary Star the other kind. */
public record Star(String kind, int rank, int pick, String twin) {
    public static final int TOP = 6;
    public static final Codec<Star> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("kind").forGetter(Star::kind), Codec.intRange(1, TOP).optionalFieldOf("rank", 1).forGetter(Star::rank), Codec.INT.optionalFieldOf("pick", 0).forGetter(Star::pick), Codec.STRING.optionalFieldOf("twin", "").forGetter(Star::twin)).apply(i, Star::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Star> STREAM = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Star::kind, ByteBufCodecs.VAR_INT, Star::rank, ByteBufCodecs.VAR_INT, Star::pick, ByteBufCodecs.STRING_UTF8, Star::twin, Star::new);

    public static Star of(ItemStack s) { Star q = s.get(Conjunction.STAR.get()); return q == null || q.a() == null || q.binary() && q.b() == null ? null : q; }
    public static ItemStack stack(Star s) { ItemStack i = new ItemStack(Conjunction.STAR_ITEM.get()); i.set(Conjunction.STAR.get(), s); return i; }
    public static ItemStack stack(String kind, int rank) { return stack(new Star(kind, rank, 0, "")); }

    public Kinds.Kind a() { return Kinds.of(kind); }
    public Kinds.Kind b() { return twin.isEmpty() ? null : Kinds.of(twin); }
    public boolean binary() { return !twin.isEmpty(); }
    public boolean is(String k) { return kind.equals(k); }
    /** the same but for what was picked */
    public boolean same(Star o) { return o != null && kind.equals(o.kind) && twin.equals(o.twin) && rank == o.rank; }
    /** how many times what a Dwarf gives */
    public int times() { return 1 << rank - 1; }
    public Star rank(int r) { return new Star(kind, r, pick, twin); }
    public Star pick(int p) { return new Star(kind, rank, p, twin); }
    /** it can be blown up: a Quasar that gives things of its own */
    public boolean nova() { return rank == TOP && a().type() != Kinds.Type.WONDER && !a().drop(pick).liquid(); }

    public MutableComponent name() { return binary() ? Component.translatable("conjunction.star.binary", Component.translatable(a().key()), Component.translatable(b().key())) : Component.translatable("conjunction.star", Component.translatable(a().key())); }
    public MutableComponent rankName() { return Component.translatable("conjunction.rank." + rank); }
}
