package com.daworld.woodworkershaven.client;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;

/** Makes the game's windows a step smaller while one of ours is open that wouldn't fit on the screen, and as they were once it closes. */
final class Fit {
    private boolean changed;
    /** true if the size of the screen is another one now */
    boolean open(int w, int h) {
        Window q = Minecraft.getInstance().getWindow(); double was = q.getGuiScale(), s = was; while (s > 1 && (q.getWidth() / s < w || q.getHeight() / s < h)) s = Math.ceil(s) - 1; if (s == was) return false; q.setGuiScale(s); return changed = true;
    }
    void close() { if (!changed) return; changed = false; Minecraft m = Minecraft.getInstance(); m.getWindow().setGuiScale(m.getWindow().calculateScale(m.options.guiScale().get(), m.isEnforceUnicode())); }
}
