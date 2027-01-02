package com.daworld.starcharts;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.logging.LogUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import org.slf4j.Logger;

/** Our quests, kept in this mod. The quest book (FTB Quests) reads files from its config folder once the server has started, so they are put there just before. */
@Mod(StarCharts.MODID)
public final class StarCharts {
    @SuppressWarnings("unused") private static final String MARK = "Made for Project Gargantua and exclusive to it. (c) 2026 Project Gargantua. All rights reserved: not to be copied, reuploaded or put in other packs.";
    public static final String MODID = "starcharts";
    private static final String TABLE = "reward_tables/";     // how a table is told from a tab in starcharts.txt
    private static final String GROUPS = "groups";             // and the order of the sections
    /** sections of ours from older versions: 1.1.1 and before had every mod in one */
    private static final List<String> OLD = List.of("31EF7579F31D7E1F");
    private static final Logger LOG = LogUtils.getLogger();

    public StarCharts() {
        if (!net.neoforged.fml.ModList.get().isLoaded("ftbquests")) return;     // no quest book, nothing to put in it
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, ServerAboutToStartEvent.class, e -> {
            Path book = FMLPaths.CONFIGDIR.get().resolve("ftbquests");
            if (!welcome(book)) { LOG.info("Star Charts: this quest book already has quests of its own and stays as it is. To add ours, put an empty file named starcharts.txt into config/ftbquests"); return; }
            try { LOG.info("Star Charts: {}", install(FMLPaths.CONFIGDIR.get().resolve("ftbquests/quests"))); }
            catch (Exception x) { LOG.error("Star Charts could not put its quests into the quest book", x); }
        });
    }

    /** ours only go into a book that is empty or that already has ours, never uninvited into someone else's */
    public static boolean welcome(Path book) {
        if (Files.exists(book.resolve("starcharts.txt"))) return true;
        Path chapters = book.resolve("quests/chapters"); if (!Files.isDirectory(chapters)) return true;
        try (var l = Files.list(chapters)) { return l.noneMatch(f -> f.toString().endsWith(".snbt")); } catch (IOException e) { return false; }
    }
    private static final java.util.regex.Pattern THING = java.util.regex.Pattern.compile("\"#?([a-z0-9_]+):[a-z0-9_/.-]+\"");
    /** the mods whose things a tab or reward table names and that are not here; such a tab could not be finished */
    static java.util.Set<String> missing(String file) {
        var out = new java.util.TreeSet<String>(); var m = THING.matcher(file);
        while (m.find()) { String n = m.group(1); if (!FREE.contains(n) && !net.neoforged.fml.ModList.get().isLoaded(MOD_OF.getOrDefault(n, n))) out.add(n); }
        return out;
    }
    /** things named after something other than the mod they come with */
    private static final Map<String, String> MOD_OF = Map.of("towns_and_towers", "t_and_t");
    private static final java.util.Set<String> FREE = java.util.Set.of("c", "minecraft", "neoforge", "ftbquests");
    private static Map<String, String> usable(Map<String, String> all, String folder) throws IOException {
        Map<String, String> l = new LinkedHashMap<>(); java.util.Set<String> not = new java.util.TreeSet<>();
        for (var e : all.entrySet()) { var no = missing(new String(bytes(folder + "/" + e.getKey() + ".snbt"), StandardCharsets.UTF_8)); if (no.isEmpty()) l.put(e.getKey(), e.getValue()); else not.addAll(no); }
        if (!not.isEmpty()) LOG.info("Star Charts: {} of {} {} left out, these mods are not here: {}", all.size() - l.size(), all.size(), folder, not);
        return l;
    }

    /**
     * Writes each tab that is new, missing, or changed since it was last written. A tab that only the server's owner changed stays as it is until this mod brings a newer one.
     * What was written is remembered in starcharts.txt beside the quests folder. Tabs of anyone else are never touched.
     */
    public static String install(Path quests) throws IOException {
        Path note = quests.resolveSibling("starcharts.txt"), chapters = quests.resolve("chapters"), langFile = quests.resolve("lang/en_us.snbt"), groupFile = quests.resolve("chapter_groups.snbt");
        Files.createDirectories(chapters); Files.createDirectories(langFile.getParent());
        Map<String, String> had = Files.exists(note) ? pairs(Files.readAllLines(note)) : new LinkedHashMap<>(), ours = usable(pairs(lines("index.txt")), "chapters");
        CompoundTag lang = Files.exists(langFile) ? read(langFile) : new CompoundTag(); int written = 0, texts = 0;
        for (var e : ours.entrySet()) {
            String name = e.getKey(), stamp = e.getValue(); Path to = chapters.resolve(name + ".snbt"); boolean fresh = !stamp.equals(had.get(name));
            if (fresh || !Files.exists(to)) { Files.write(to, bytes("chapters/" + name + ".snbt")); written++; }
            CompoundTag words = parse(names(bytes("lang/" + name + ".snbt")));
            for (String key : words.getAllKeys()) if (fresh || !lang.contains(key)) { if (!words.get(key).equals(lang.get(key))) texts++; lang.put(key, words.get(key)); }
        }
        // rewards by chance and by choice: one file for each table, and their titles
        Path tables = quests.resolve("reward_tables"); Files.createDirectories(tables); Map<String, String> loot = usable(pairs(lines("tables.txt")), "reward_tables"); boolean titles = false;
        for (var e : loot.entrySet()) {
            Path to = tables.resolve(e.getKey() + ".snbt"); boolean fresh = !e.getValue().equals(had.get(TABLE + e.getKey())); titles |= fresh;
            if (fresh || !Files.exists(to)) { Files.write(to, bytes("reward_tables/" + e.getKey() + ".snbt")); written++; }
        }
        CompoundTag names = parse(bytes("lang/reward_tables.snbt"));
        for (String key : names.getAllKeys()) if ((titles || !lang.contains(key)) && !names.get(key).equals(lang.get(key))) { texts++; lang.put(key, names.get(key)); }
        String order = had.remove(GROUPS), place = Integer.toHexString(String.join("\n", lines("groups.txt")).hashCode());
        int gone = 0; for (String name : had.keySet()) {
            boolean table = name.startsWith(TABLE); String file = table ? name.substring(TABLE.length()) : name;
            if (!(table ? loot : ours).containsKey(file) && Files.deleteIfExists((table ? tables : chapters).resolve(file + ".snbt"))) gone++;
        }
        CompoundTag groups = Files.exists(groupFile) ? read(groupFile) : new CompoundTag(); boolean moved = groups(groups, lang, ours.keySet(), chapters, !place.equals(order));
        if (texts > 0 || moved) write(langFile, lang);
        if (moved) write(groupFile, groups);
        List<String> now = new ArrayList<>(); ours.forEach((k, v) -> now.add(k + " " + v)); loot.forEach((k, v) -> now.add(TABLE + k + " " + v)); now.add(GROUPS + " " + place); Files.write(note, now);
        return ours.size() + " tabs, " + loot.size() + " reward tables, " + written + " written, " + gone + " taken away, " + texts + " texts changed";
    }

    /**
     * groups.txt: "id place title". Adds ours where they are missing. When this mod brings a new order, ours go to the top in that order with their new names,
     * and sections of anyone else follow as they were. Between such changes the order and names that are there stay.
     */
    private static boolean groups(CompoundTag file, CompoundTag lang, java.util.Set<String> tabs, Path chapters, boolean fresh) throws IOException {
        StringBuilder used = new StringBuilder(); for (String t : tabs) used.append(new String(bytes("chapters/" + t + ".snbt"), StandardCharsets.UTF_8));
        List<String[]> ours = new ArrayList<>(); for (String l : lines("groups.txt")) { String[] p = l.split(" ", 3); if (used.indexOf("group: \"" + p[0] + "\"") >= 0) ours.add(p); }
        List<CompoundTag> list = new ArrayList<>(); for (Tag t : file.getList("chapter_groups", Tag.TAG_COMPOUND)) list.add((CompoundTag) t);
        boolean changed = false; int at = 0;
        if (fresh) for (String id : OLD) if (list.stream().anyMatch(g -> g.getString("id").equals(id)) && !inUse(id, chapters)) { list.removeIf(g -> g.getString("id").equals(id)); lang.remove("chapter_group." + id + ".title"); changed = true; }
        for (String[] p : ours) {
            CompoundTag g = list.stream().filter(x -> x.getString("id").equals(p[0])).findFirst().orElse(null); String key = "chapter_group." + p[0] + ".title";
            if (g == null || fresh) { if (g == null) { g = new CompoundTag(); g.putString("id", p[0]); } else list.remove(g); list.add(Math.min(fresh ? at : Integer.parseInt(p[1]), list.size()), g); changed = true; }
            if (fresh || !lang.contains(key)) { lang.putString(key, p[2]); changed = true; }
            at++;
        }
        if (changed) { ListTag all = new ListTag(); all.addAll(list); file.put("chapter_groups", all); }
        return changed;
    }
    /** whether any tab, ours or not, still stands in that section */
    private static boolean inUse(String group, Path chapters) throws IOException {
        List<Path> all; try (var l = Files.list(chapters)) { all = l.filter(f -> f.toString().endsWith(".snbt")).toList(); }
        for (Path f : all) if (Files.readString(f).contains("\"" + group + "\"")) return true;
        return false;
    }

    /** {*:Seep Crucible} is a name that a click opens, which IronStar sees to; without it only the name stays */
    private static byte[] names(byte[] b) { return net.neoforged.fml.ModList.get().isLoaded("ironstar") ? b : new String(b, StandardCharsets.UTF_8).replaceAll("\\{\\*:([^}]*)\\}", "$1").getBytes(StandardCharsets.UTF_8); }
    private static byte[] bytes(String name) throws IOException { try (InputStream in = StarCharts.class.getResourceAsStream("/starcharts/" + name)) { if (in == null) throw new IOException("missing in the mod: " + name); return in.readAllBytes(); } }
    private static List<String> lines(String name) throws IOException { return new String(bytes(name), StandardCharsets.UTF_8).lines().filter(l -> !l.isBlank()).toList(); }
    private static Map<String, String> pairs(List<String> lines) { Map<String, String> m = new LinkedHashMap<>(); for (String l : lines) { int i = l.indexOf(' '); if (i > 0) m.put(l.substring(0, i), l.substring(i + 1).trim()); } return m; }

    // the quest book's own reader and writer, which come with it (FTB Library)
    private static Object snbt(String name, Class<?>[] types, Object... with) throws IOException {
        try { return Class.forName("dev.ftb.mods.ftblibrary.snbt.SNBT").getMethod(name, types).invoke(null, with); }
        catch (java.lang.reflect.InvocationTargetException e) { throw new IOException(name, e.getCause()); } catch (ReflectiveOperationException e) { throw new IOException("the quest book's library has changed: " + name, e); }
    }
    private static CompoundTag read(Path p) throws IOException { return (CompoundTag) snbt("tryRead", new Class<?>[]{Path.class}, p); }
    private static CompoundTag parse(byte[] b) throws IOException { return (CompoundTag) snbt("readLines", new Class<?>[]{List.class}, new String(b, StandardCharsets.UTF_8).lines().toList()); }
    private static void write(Path p, CompoundTag t) throws IOException { snbt("tryWrite", new Class<?>[]{Path.class, CompoundTag.class}, p, t); }
}
