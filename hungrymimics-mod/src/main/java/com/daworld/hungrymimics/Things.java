package com.daworld.hungrymimics;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

import java.util.ArrayList;
import java.util.List;

/** The small items of the kitchen. */
final class Things {
    private static void say(List<Component> l, String k, Object... a) { l.add(Component.translatable("gui.hungrymimics." + k, a).withStyle(ChatFormatting.GRAY)); }
    private static void hints(String name, List<Component> l) {
        var i = Kitchen.INGREDIENTS.get(name); if (i == null) return; boolean own = Kitchen.FAVORITE.containsValue(name);
        if (i.source() == 'c' || i.source() == 't') { say(l, i.source() == 'c' ? "grows" : "grows_tree"); if (!own) say(l, "first"); } if (name.equals("shrimp")) say(l, "fished");
        if (own) Kitchen.FAVORITE.forEach((pot, f) -> { if (f.equals(name)) l.add(Component.translatable("gui.hungrymimics.favorite", Component.translatable("block.hungrymimics." + pot + "_pot")).withStyle(ChatFormatting.GOLD)); });
    }
    static final class Plain extends Item { private final String name; Plain(String name, Properties p) { super(p); this.name = name; } @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) { hints(name, l); } }
    /** planted by putting it in the ground, like a potato */
    static final class Seed extends ItemNameBlockItem { private final String name; Seed(String name, Block b, Properties p) { super(b, p); this.name = name; } @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) { hints(name, l); } }
    /** stays on the crafting grid and wears a little */
    static final class Tool extends Item {
        Tool(int uses) { super(new Properties().durability(uses)); }
        @Override public boolean hasCraftingRemainingItem(ItemStack s) { return s.getDamageValue() + 1 < s.getMaxDamage(); }
        @Override public ItemStack getCraftingRemainingItem(ItemStack s) { if (!hasCraftingRemainingItem(s)) return ItemStack.EMPTY; ItemStack c = s.copyWithCount(1); c.setDamageValue(s.getDamageValue() + 1); return c; }
    }
    /** Three things to plant. It gives a player everything once before anything comes twice. */
    static final class Pouch extends Item {
        private static final String GOT = "hungrymimics_plants";
        Pouch() { super(new Properties()); }
        @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
            ItemStack s = p.getItemInHand(h);
            if (!l.isClientSide) {
                CompoundTag keep = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG); List<String> got = new ArrayList<>(); keep.getList(GOT, Tag.TAG_STRING).forEach(t -> got.add(t.getAsString()));
                for (int i = 0; i < 3; i++) { List<String> left = Kitchen.plants(); left.removeAll(got); if (left.isEmpty()) { got.clear(); left = Kitchen.plants(); } String n = left.get(l.random.nextInt(left.size())); got.add(n); ItemStack out = new ItemStack(HungryMimics.item(n), 2); if (!p.getInventory().add(out)) p.drop(out, false); }
                ListTag t = new ListTag(); got.forEach(g -> t.add(StringTag.valueOf(g))); keep.put(GOT, t); p.getPersistentData().put(Player.PERSISTED_NBT_TAG, keep); s.consume(1, p); l.playSound(null, p.blockPosition(), SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 1, 1);
            }
            return InteractionResultHolder.sidedSuccess(s, l.isClientSide);
        }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) { say(l, "pouch"); say(l, "pouch2"); }
    }
    /** something extra to find: pouches in the grass, shrimp on the hook */
    static final class Find extends LootModifier {
        static final MapCodec<Find> CODEC = RecordCodecBuilder.mapCodec(i -> codecStart(i).and(i.group(BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(f -> f.item), Codec.INT.fieldOf("min").forGetter(f -> f.min), Codec.INT.fieldOf("max").forGetter(f -> f.max))).apply(i, Find::new));
        private final Item item; private final int min, max;
        Find(LootItemCondition[] c, Item item, int min, int max) { super(c); this.item = item; this.min = min; this.max = max; }
        @Override protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> l, LootContext c) { l.add(new ItemStack(item, min + c.getRandom().nextInt(max - min + 1))); return l; }
        @Override public MapCodec<? extends IGlobalLootModifier> codec() { return CODEC; }
    }
    private Things() { }
}
