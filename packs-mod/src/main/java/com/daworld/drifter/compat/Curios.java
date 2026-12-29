package com.daworld.drifter.compat;

import com.daworld.drifter.PackItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.function.Predicate;

/** Only loaded when Curios is there: a pack in its back slot. */
public final class Curios {
    public static ItemStack find(LivingEntity e, Predicate<ItemStack> which) {
        var h = CuriosApi.getCuriosInventory(e).orElse(null); if (h == null) return ItemStack.EMPTY; var c = h.getEquippedCurios();
        for (int i = 0; i < c.getSlots(); i++) if (c.getStackInSlot(i).getItem() instanceof PackItem && which.test(c.getStackInSlot(i))) return c.getStackInSlot(i);
        return ItemStack.EMPTY;
    }
    /** puts it on the back if there is a free place */
    public static boolean wear(LivingEntity e, ItemStack s) {
        var h = CuriosApi.getCuriosInventory(e).flatMap(c -> c.getStacksHandler("back")).orElse(null); if (h == null) return false; var st = h.getStacks();
        for (int i = 0; i < st.getSlots(); i++) if (st.getStackInSlot(i).isEmpty()) { st.setStackInSlot(i, s.copy()); return true; }
        return false;
    }
    /** whether the wearer wants to see what is in that slot */
    public static ItemStack shown(LivingEntity e) {
        var h = CuriosApi.getCuriosInventory(e).orElse(null); if (h == null) return ItemStack.EMPTY;
        return h.findFirstCurio(s -> s.getItem() instanceof PackItem).filter(r -> r.slotContext().visible()).map(r -> r.stack()).orElse(ItemStack.EMPTY);
    }
}
