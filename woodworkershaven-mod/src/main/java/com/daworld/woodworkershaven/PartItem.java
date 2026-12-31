package com.daworld.woodworkershaven;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** A plank or anything made on the way to a piece of furniture. What it is made of is on the item. */
public final class PartItem extends Item {
    public final String kind, plain;
    public PartItem(Properties p, String kind, String plain) { super(p); this.kind = kind; this.plain = plain; }
    public ItemStack of(String finish, int n) { ItemStack s = new ItemStack(this, n); if (!finish.isEmpty()) s.set(WoodworkersHaven.FINISH.get(), List.of(finish)); return s; }

    @Override public Component getName(ItemStack s) { Component n = super.getName(s); String f = Finish.of(s); return f.isEmpty() ? n : Component.translatable("item.woodworkershaven.of", Finish.name(f), n); }
    @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) { l.add(Component.translatable("item.woodworkershaven." + kind + ".tip").withColor(0xB9A6AE)); }
}
