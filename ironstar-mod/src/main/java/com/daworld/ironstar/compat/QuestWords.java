package com.daworld.ironstar.compat;

import com.daworld.ironstar.client.ItemScreen;
import com.daworld.ironstar.client.Names;
import com.daworld.ironstar.client.Recipes;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Names in the text of a quest that open our recipe window. Star Charts writes them as {*:Seep Crucible}; the quest book's library hands what stands between braces and has a colon in it to whoever asks for it, and that is asked for here by name,
 * since this mod is built without it. A click runs a command that stays on the player's own side.
 */
public final class QuestWords {
    private static final String COMMAND = "gargantua_recipes";
    public static void init() {
        NeoForge.EVENT_BUS.addListener((RegisterClientCommandsEvent e) -> e.getDispatcher().register(Commands.literal(COMMAND).then(Commands.argument("item", StringArgumentType.greedyString()).executes(c -> {
            var id = ResourceLocation.tryParse(StringArgumentType.getString(c, "item")); ItemStack s = id == null ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.get(id)); if (s.isEmpty()) return 0; Minecraft.getInstance().tell(() -> ItemScreen.open(s, (Recipes.Ask) null)); return 1; }))));
        if (!net.neoforged.fml.ModList.get().isLoaded("ftblibrary")) return;
        try {
            Class<?> parser = Class.forName("dev.ftb.mods.ftblibrary.util.CustomComponentParser");
            Object ours = Proxy.newProxyInstance(QuestWords.class.getClassLoader(), new Class<?>[]{parser}, (p, m, a) -> switch (m.getName()) { case "parse" -> word((String) a[0]); case "equals" -> p == a[0]; case "hashCode" -> System.identityHashCode(p); default -> "words of Project Gargantua"; });
            Class.forName("dev.ftb.mods.ftblibrary.util.client.ClientTextComponentUtils").getMethod("addCustomParser", parser).invoke(null, ours);
        } catch (ReflectiveOperationException e) { com.mojang.logging.LogUtils.getLogger().error("names in quests can't be opened", e); }
    }
    /** null when it isn't one of ours; a name that nothing here has stays a plain word */
    static Component word(String s) {
        if (!s.startsWith("*:")) return null; String name = s.substring(2); ItemStack i = Names.exact(name); if (i.isEmpty()) return Component.literal(name);
        ItemStack tip = i.copy(); List<Component> lore = new ArrayList<>(); Component in = Recipes.source.madeIn(i); Style plain = Style.EMPTY.withItalic(false); if (in != null) lore.add(Component.translatable("ironstar.item.made", in).withStyle(plain.withColor(0x93A0AA))); lore.add(Component.translatable("ironstar.item.more").withStyle(plain.withColor(0xF2A33A))); tip.set(DataComponents.LORE, new ItemLore(lore));
        return Component.literal(name).withStyle(Style.EMPTY.withColor(0xF2A33A).withUnderlined(true).withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_ITEM, new HoverEvent.ItemStackInfo(tip))).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/" + COMMAND + " " + BuiltInRegistries.ITEM.getKey(i.getItem()))));
    }
}
