package com.daworld.drifter.compat;

import com.daworld.drifter.Drifter;
import com.daworld.drifter.client.PackScreen;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** Keeps JEI's list of items off the rack on the side of the window. */
@JeiPlugin
public final class Jei implements IModPlugin {
    @Override public ResourceLocation getPluginUid() { return Drifter.rl("jei"); }
    @Override public void registerGuiHandlers(IGuiHandlerRegistration r) { r.addGuiContainerHandler(PackScreen.class, new IGuiContainerHandler<>() { @Override public List<Rect2i> getGuiExtraAreas(PackScreen s) { return List.of(s.outside()); } }); }
}
