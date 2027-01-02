package com.daworld.ironstar.client;

import com.daworld.ironstar.compat.Fills;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

import java.util.*;

import static com.daworld.ironstar.client.DevTour.*;

/** Development only, mode quests: our chapters in the pack's quest book (asked for by name, this mod is built without it), and JEI's page for every bucket. */
final class DevTourQuests {
    private static Object call(Object o, String n, Object... a) { try { Class<?> c = o instanceof Class<?> k ? k : o.getClass(); for (var m : c.getMethods()) if (m.getName().equals(n) && m.getParameterCount() == a.length) return m.invoke(o instanceof Class<?> ? null : o, a); throw new NoSuchMethodException(n); } catch (ReflectiveOperationException e) { log("QUESTS can't {}: {}", n, String.valueOf(e.getCause() == null ? e : e.getCause())); return null; } }
    static void plan(Minecraft mc) {
        at(20, () -> { mc.getWindow().setWindowed(1600, 900); mc.options.guiScale().set(2); mc.resizeDisplay(); });
        log("QUESTS waits for the book"); ready(mc, 60);
    }
    /** the quest book and JEI both come in a while after the player does */
    private static void ready(Minecraft mc, int left) {
        at(20, () -> { Object f = null; try { f = call(cls(), "getInstance"); } catch (IllegalStateException e) { left(mc); return; } if ((f == null || DevTour.jei == null && !Boolean.getBoolean("ironstar.questCheck")) && left > 0) ready(mc, left - 1); else left(mc); });
    }
    private static void left(Minecraft mc) {
        at(40, () -> { try {
            Object file = call(Class.forName("dev.ftb.mods.ftbquests.client.ClientQuestFile"), "getInstance"); List<Object> ours = new ArrayList<>();
            for (Object g : (List<?>) call(file, "getChapterGroups")) { List<?> cs = (List<?>) call(g, "getChapters"); String t = String.valueOf(((net.minecraft.network.chat.Component) call(g, "getTitle")).getString()); log("QUESTS section '{}' with {} chapters", t, cs.size()); if (t.contains("Project Gargantua")) ours.addAll(cs); }
            if (Boolean.getBoolean("ironstar.questCheck")) check(ours); for (Object c : ours) log("QUESTS chapter '{}' {} quests", ((net.minecraft.network.chat.Component) call(c, "getTitle")).getString(), ((List<?>) call(c, "getQuests")).size());
if (Boolean.getBoolean("ironstar.questCheck")) { near(file, ours); at(20, () -> { log("TOUR DONE"); mc.stop(); }); return; }
int n = 0; for (Object c : ours) { int k = n++; at(5, () -> gui = call(cls(), "openGui")); at(10, () -> call(gui, "selectChapter", c)); at(10, () -> { mouse(4, 200); list(true); }); at(10, () -> { list(true); shot("q_" + k); }); at(3, () -> { mouse(790, 440); list(false); for (int z = 0; z < 2; z++) call(gui, "addZoom", -1d); }); at(10, () -> shot("q_" + k + "_far")); }
            if (Boolean.getBoolean("ironstar.questCheck")) { at(20, () -> { log("TOUR DONE"); mc.stop(); }); return; } at(5, () -> { mc.setScreen(null); }); buckets(mc);
        } catch (ClassNotFoundException e) { log("QUESTS no quest book"); buckets(mc); } });
    }
    /** the big page of our own mods, stage by stage, and some of the other chapters */
    private static void near(Object book, List<Object> ours) {
        Object page = ours.get(0); view(page, -4, 0, 0, "page_all"); words(page); double[][] at = {{0, 0}, {22, -12}, {26, 2}, {-18, -4}, {-14, 14}, {8, 18}, {26, 18}, {-30, -24}}; for (int i = 0; i < at.length; i++) view(page, 0, at[i][0], at[i][1], "page_" + i);
        List<Object> all = new ArrayList<>(); for (Object g : (Collection<?>) call(book, "getChapterGroups")) all.addAll((Collection<?>) call(g, "getChapters"));
        for (Object c : all) { String t = ((net.minecraft.network.chat.Component) call(c, "getTitle")).getString(), n = t.replaceAll("[^A-Za-z]+", "_"); if (List.of("Chapter 1: First Light", "Chapter 2: The Road to the Stars", "Chapter 3: The Cosmic Black Hole", "Create", "Mystical Agriculture", "Welcome", "Hungry Mimics").contains(t)) view(c, -3, 0, 0, "tab_" + n); }
    }
    /** a quest with names in its text, and what a click on one does */
    private static void words(Object page) {
        Object q = null; for (Object o : (Collection<?>) call(page, "getQuests")) if (String.valueOf(call(o, "getRawDescription")).contains("{*:Seep}")) { q = o; break; } log("QUESTS with names: {}", q); Object quest = q; if (q == null) return;
        at(2, () -> { try { var c = (net.minecraft.network.chat.Component) call(Class.forName("dev.ftb.mods.ftblibrary.util.client.ClientTextComponentUtils"), "parse", "Look for {*:Seep} here"); c.visit((st, x) -> { log("QUESTS text '{}' click {}", x, st.getClickEvent()); return Optional.empty(); }, net.minecraft.network.chat.Style.EMPTY); } catch (ClassNotFoundException e) { log("QUESTS no parser"); }
            for (String s : new String[]{"ironstar:seep_crucible", "minecraft:iron_ingot", "minecraft:crafting_table"}) { var i = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(s))); for (Recipes.Ask a : Recipes.Ask.values()) { long z = System.nanoTime(); int n = Recipes.source.find(i, a, null).size(); log("QUESTS 2 {} {} {} lines in {} ms", s, a, n, (System.nanoTime() - z) / 1000000); } } });
        at(5, () -> call(gui, "viewQuest", quest)); at(15, () -> shot("q_words")); at(5, () -> { var c = com.daworld.ironstar.compat.QuestWords.class; try { var w = c.getDeclaredMethod("word", String.class); w.setAccessible(true); var s = (net.minecraft.network.chat.Component) w.invoke(null, "*:Seep Crucible"); log("QUESTS click {}", Minecraft.getInstance().screen.handleComponentClicked(s.getStyle())); } catch (ReflectiveOperationException e) { log("QUESTS no words: {}", e.toString()); } });
        at(10, () -> { window("after a name in a quest"); shot("q_words_click"); Minecraft.getInstance().screen.onClose(); }); at(5, () -> window("back at the quests"));
    }
    private static void view(Object c, int zoom, double x, double y, String name) {
        at(5, () -> gui = call(cls(), "openGui")); at(8, () -> call(gui, "selectChapter", c)); at(8, () -> { mouse(780, 20); list(false); for (int z = 0; z < Math.abs(zoom); z++) call(gui, "addZoom", zoom > 0 ? 1d : -1d); });
        at(4, () -> { try { var f = gui.getClass().getDeclaredField("questPanel"); f.setAccessible(true); call(f.get(gui), "scrollTo", x, y); } catch (ReflectiveOperationException | RuntimeException e) { log("QUESTS can't move: {}", e.toString()); } }); at(10, () -> shot("q_" + name));
    }
    /** every item that is asked for is there, and the quests that ask for something special take that and nothing less */
    private static void check(List<Object> chapters) {
        int tasks = 0, bad = 0; Map<String, Object> by = new HashMap<>();
        for (Object c : chapters) for (Object q : (List<?>) call(c, "getQuests")) { String t = ((net.minecraft.network.chat.Component) call(q, "getTitle")).getString(); for (Object k : (Collection<?>) call(q, "getTasks")) { tasks++;
            if (k.getClass().getSimpleName().equals("ItemTask")) { by.putIfAbsent(t, k); List<?> l = (List<?>) call(k, "getValidDisplayItems"); if (l.isEmpty() || l.stream().anyMatch(i -> ((ItemStack) i).isEmpty() || i.toString().contains("missing_item"))) { bad++; log("QUESTS wants nothing real: {} {}", t, l); } }
            if (k.getClass().getSimpleName().equals("AdvancementTask")) { var f = net.minecraft.client.Minecraft.getInstance().getSingleplayerServer().getAdvancements(); try { var d = k.getClass().getDeclaredField("advancement"); d.setAccessible(true); if (f.get((net.minecraft.resources.ResourceLocation) d.get(k)) == null) { bad++; log("QUESTS no such advancement: {} {}", t, d.get(k)); } } catch (ReflectiveOperationException e) { bad++; log("QUESTS can't look: {}", e.toString()); } } } }
        log("QUESTS {} goals in our chapters, {} bad", tasks, bad); var r = net.minecraft.client.Minecraft.getInstance().level.registryAccess();
        for (String[] w : new String[][]{{"Perfect!", "hungrymimics:beef_stew[hungrymimics:quality=4]", "hungrymimics:beef_stew[hungrymimics:quality=3]"}, {"Miner's Brew", "minecraft:potion[hungrymimics:brew=\"miners_brew\",hungrymimics:quality=4]", "minecraft:potion[hungrymimics:brew=\"haste\"]"}, {"Second Wind", "minecraft:potion[hungrymimics:brew=\"second_wind\"]", "minecraft:potion"},
                {"Iron Drifter Pack", "drifterpacks:netherite_pack", "drifterpacks:leather_pack"}, {"Your first star", "conjunction:star[conjunction:star={kind:\"iron\",rank:3}]", "conjunction:catalyst_1"}, {"Lunar Catalyst", "conjunction:catalyst_6", "conjunction:catalyst_1"}, {"A rune circuit", "starnexus:rune_blood", "starnexus:blank_rune"}, {"Star-lit", "starhewn:starlit_bog_bricks", "starhewn:meteorite_bricks"}, {"Sawing", "woodworkershaven:plank", "woodworkershaven:board"}})
            try { boolean[] got = new boolean[2]; for (int i = 0; i < 2; i++) { var x = new net.minecraft.commands.arguments.item.ItemParser(r).parse(new com.mojang.brigadier.StringReader(w[i + 1])); ItemStack s = new ItemStack(x.item(), 1); s.applyComponents(x.components()); got[i] = (Boolean) call(by.get(w[0]), "test", s); } log("QUESTS {} takes the right one {}, and a wrong one {}", w[0], got[0], got[1]); }
            catch (Exception e) { log("QUESTS {} can't be tried: {}", w[0], e.toString()); }
    }
    private static Object gui;
    private static void list(boolean open) { try { var f = gui.getClass().getDeclaredField("chapterPanel"); f.setAccessible(true); call(f.get(gui), "setExpanded", open); } catch (ReflectiveOperationException e) { log("QUESTS no list: {}", e.toString()); } }
    private static Class<?> cls() { try { return Class.forName("dev.ftb.mods.ftbquests.client.ClientQuestFile"); } catch (ClassNotFoundException e) { throw new IllegalStateException(e); } }
    /** what our mods ask of each other: JEI's page and the guide's page of each */
    private static void links(Minecraft mc) {
        for (String s : ("ironstar:leviathan_controller ironstar:worldeater_controller ironstar:faultbreaker_controller ironstar:hydraulic_piston ironstar:heating_coil ironstar:perforator ironstar:star_dust ironstar:wheel_hub starwrought:meteor_drill starwrought:stellar_casing starwrought:star_cell starwrought:salvage_beacon "
                + "starwrought:star_foundry starwrought:void_collector starwrought:singularity_press starwrought:star_forge").split(" ")) {
            at(2, () -> { mc.setScreen(null); page(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(s))), true); }); at(5, () -> { log("LINK {}: {}", s, mc.screen == null ? "NOTHING" : mc.screen.getClass().getSimpleName()); shot("l_" + s.replace(':', '_')); });
        }
        for (String s : new String[]{"starwrought:meteor_drill", "starwrought:stellar", "starwrought:star_cell", "starwrought:star_forge", "dwquests:metal"}) { int c = GuideScreen.find(s), m = DevGuide.count(c); for (int p = 0; p < m; p++) { int q = p; at(3, () -> { GuideScreen.open(c, q); mouse(5, 5); }); at(6, () -> shot("lg_" + s.replace(':', '_') + "_" + q)); } }
        for (String s : new String[]{"welcome", "starhold:silo_hot", "starwrought:star_forge", "dwquests:echo", "dwquests:start", "dwquests:rift", "dwquests:sigils"}) { at(3, () -> { GuideScreen.open(GuideScreen.find(s), s.endsWith("rift") ? 1 : 0); mouse(5, 5); }); at(8, () -> shot("lb_" + s.replace(':', '_'))); }
        for (var i : net.minecraft.core.registries.BuiltInRegistries.ITEM.keySet()) if (i.getPath().contains("scythe") && i.getNamespace().equals("dwquests")) log("STILL THERE {}", i);
        at(5, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player))); at(5, () -> { if (filter != null) filter.accept("guide"); }); at(20, () -> shot("l_guides")); at(3, () -> { if (filter != null) filter.accept("@dwquests"); }); at(20, () -> shot("l_hollow"));
    }
    private static void buckets(Minecraft mc) {
        Set<String> done = new LinkedHashSet<>();
        for (Fills f : Fills.all(mc.level)) if (done.add(f.liquid().id())) { String id = f.liquid().id(); at(2, () -> { mc.setScreen(null); page(new ItemStack(f.liquid().bucket().get()), true); }); at(3, () -> { log("BUCKET {}: {}", id, mc.screen == null ? "NOTHING" : mc.screen.getClass().getSimpleName()); shot("b_" + id); }); }
        for (net.minecraft.world.level.ItemLike i : List.<net.minecraft.world.level.ItemLike>of(com.daworld.ironstar.Reg3.MELT_BUCKET.get(), com.daworld.ironstar.Reg.BENCH.get())) { at(2, () -> { mc.setScreen(null); page(new ItemStack(i), true); }); at(5, () -> shot("m_" + i.asItem().toString().replace("ironstar:", ""))); }
        links(mc);
        at(2, () -> { mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)); if (filter != null) filter.accept("@ironstar bucket"); }); at(20, () -> shot("m_list"));
        at(10, () -> { log("BUCKET {} liquids", done.size()); log("TOUR DONE"); mc.stop(); });
    }
}
