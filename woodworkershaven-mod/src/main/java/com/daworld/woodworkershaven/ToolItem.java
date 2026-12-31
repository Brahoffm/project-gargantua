package com.daworld.woodworkershaven;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** A carpenter's hand tool. What it does is up to the block it is used on. */
public final class ToolItem extends Item {
    private final String id;
    public ToolItem(Properties p, String id) { super(p); this.id = id; }
    @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) { l.add(Component.translatable("item.woodworkershaven." + id + ".tip").withColor(0xB9A6AE)); }
}
