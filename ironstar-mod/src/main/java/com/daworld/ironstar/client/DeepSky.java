package com.daworld.ironstar.client;

import com.daworld.ironstar.Reg9;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/** No sky at all: the Deep Fault is under everything. Far things fade into the dark, as the biome colours it; in the lake there is nothing but light. */
final class DeepSky extends DimensionSpecialEffects {
    DeepSky() { super(Float.NaN, false, SkyType.NONE, false, false); }
    @Override public Vec3 getBrightnessDependentFogColor(Vec3 c, float light) { return c; }
    @Override public boolean isFoggyAt(int x, int z) { return false; }
    private static boolean sunk(ViewportEvent e) { var c = e.getCamera(); return c.isInitialized() && c.getEntity() != null && c.getEntity().level().getBlockState(c.getBlockPosition()).is(Reg9.LIGHT.get()); }
    static void init() {
        NeoForge.EVENT_BUS.addListener((ViewportEvent.RenderFog e) -> { if (sunk(e)) { e.setNearPlaneDistance(0); e.setFarPlaneDistance(7); e.setCanceled(true); } });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFogColor e) -> { if (sunk(e)) { e.setRed(.42f); e.setGreen(.95f); e.setBlue(.6f); } });
    }
}
