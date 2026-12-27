package com.daworld.steady;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;

import java.util.*;

/** What draws creatures and items often remembers the last one it drew, and with it the whole world that one was in. */
final class Drawn {
    private static boolean told;
    static int forget(Minecraft mc) {
        try {
            List<Object> all = new ArrayList<>(((Map<?, ?>) Release.get(mc.getEntityRenderDispatcher(), "renderers")).values()); all.addAll(mc.getEntityRenderDispatcher().getSkinMap().values()); all.addAll(((Map<?, ?>) Release.get(mc.getBlockEntityRenderDispatcher(), "renderers")).values());
            for (Object r : List.copyOf(all)) if (r instanceof LivingEntityRenderer<?, ?> l) { all.add(l.getModel()); all.addAll((Collection<?>) Release.get(l, "layers")); }
            all.removeIf(Objects::isNull);
            return Release.gently(all) + Release.quickly(((Map<?, ?>) Release.get(mc.getItemRenderer().getItemModelShaper(), "models")).values());
        } catch (Throwable t) { if (!told) SteadyStar.LOG.warn("Steady Star: what draws creatures is left alone, because of {}", t.toString()); told = true; return 0; }
    }
}
