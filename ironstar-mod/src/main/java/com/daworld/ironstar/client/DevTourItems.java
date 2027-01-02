package com.daworld.ironstar.client;

import com.daworld.ironstar.Reg;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import static com.daworld.ironstar.client.DevTour.*;

/** Development only, -PdwShowcase=items: the recipe window for all kinds of things, names in the guide, and the recipes button on two machines. */
final class DevTourItems {
    private static ItemStack item(String id) { return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id))); }
    static void plan(Minecraft mc) {
        at(20, () -> { mc.getWindow().setWindowed(1600, 900); mc.options.guiScale().set(3); mc.resizeDisplay(); server(p -> o = p.blockPosition()); });
        for (String id : new String[]{"ironstar:seep_crucible", "ironstar:field_kiln", "ironstar:guide", "minecraft:iron_ingot", "minecraft:crafting_table", "minecraft:bedrock"}) for (Recipes.Ask a : Recipes.Ask.values()) {
            at(5, () -> { mc.setScreen(null); ItemScreen.open(item(id), a); }); at(8, () -> { window(id + " " + a); shot("item_" + id.replaceAll(".*:", "") + "_" + a.name().toLowerCase()); });
        }
        // the page that started it: names in the paragraph, the note over one, and a click
        at(5, () -> { mc.setScreen(null); GuideScreen.open(GuideScreen.find("crucible"), 0); }); at(5, () -> shot("item_guide"));
        at(3, () -> mouse(cx() + 16, cy() - 39)); at(6, () -> shot("item_guide_note")); at(3, () -> press(cx() + 16, cy() - 39)); at(8, () -> { window("after the name"); shot("item_guide_click"); mc.screen.onClose(); }); at(5, () -> window("back"));
        // the button, in the crucible and the kiln
        for (var b : new net.minecraft.world.level.block.Block[]{Reg.CRUCIBLE.get(), Reg.KILN.get()}) {
            at(5, () -> { mc.setScreen(null); server(p -> { p.serverLevel().setBlockAndUpdate(o.offset(2, 0, 2), b.defaultBlockState()); }); });
            at(20, () -> server(p -> { BlockPos q = o.offset(2, 0, 2); if (p.serverLevel().getBlockEntity(q) instanceof net.minecraft.world.MenuProvider m) p.openMenu(m, q); else log("no menu on {}", b); }));
            at(15, () -> { String n = BuiltInRegistries.BLOCK.getKey(b).getPath(); window(n); shot("item_button_" + n); for (var w : mc.screen == null ? java.util.List.<net.minecraft.client.gui.components.events.GuiEventListener>of() : mc.screen.children()) if (w instanceof RecipeButton r) { log("button on {}", n); r.onClick(0, 0); break; } });
            at(8, () -> { window("after the button"); shot("item_makes_" + BuiltInRegistries.BLOCK.getKey(b).getPath()); });
        }
        at(10, () -> { mc.setScreen(null); log("TOUR DONE"); mc.stop(); });
    }
}
