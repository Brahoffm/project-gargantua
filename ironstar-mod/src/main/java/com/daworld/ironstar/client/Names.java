package com.daworld.ironstar.client;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;

import java.util.*;
import java.util.regex.Pattern;

/**
 * Finds the things that a text speaks of by their names, so that the guide can open them. A word between stars may leave out "ingot" or "bucket"; in the rest of a text only whole names count:
 * ours with a capital letter, and the game's own where the name can't mean anything else. tools/quest_names.py goes by the same rules.
 */
public final class Names {
    /** an item, or a chapter of the guide (and then no item) */
    public record Link(ItemStack stack, int chapter) { }
    /** words that are also the name of an item but hardly ever mean it */
    private static final Set<String> NEVER = Set.of("light", "void", "star", "stars", "black hole", "black holes", "end", "air", "map", "soul", "souls");
    /** the game's own things with a name of one word that is safe to link wherever it stands */
    private static final Set<String> SINGLE = Set.of("coal", "charcoal", "bucket", "diamond", "emerald", "obsidian", "glowstone", "bookshelf", "gunpowder");
    private static final Map<String, String> GIANT = Map.of("leviathan", "run5", "worldeater", "run6", "faultbreaker", "run7");
    private static final Pattern WORD = Pattern.compile("[A-Za-z0-9'-]+");
    private static final Set<String> MORE = Set.of("starlinks", "hungrymimics", "woodworkershaven");
    private static Map<String, ItemStack> ours, game, all; private static Map<String, Integer> titles;

    public static boolean own(String mod) { return GuideScreen.hasBook(mod) || MORE.contains(mod); }
    private static void learn() {
        if (ours != null) return; Map<String, ItemStack> o = new HashMap<>(), m = new HashMap<>(), a = new HashMap<>();
        for (var i : BuiltInRegistries.ITEM) {
            String mod = BuiltInRegistries.ITEM.getKey(i).getNamespace(), n; ItemStack s = new ItemStack(i); if (s.isEmpty()) continue;
            try { n = s.getHoverName().getString().toLowerCase(Locale.ROOT).trim(); } catch (RuntimeException e) { continue; }       // an item of another mod that can't say its name yet
            if (!n.isEmpty() && !NEVER.contains(n)) (own(mod) ? o : mod.equals("minecraft") ? m : a).putIfAbsent(n, s);
        }
        titles = new HashMap<>(); var c = GuideScreen.chapters(); for (int k = 0; k < c.size(); k++) titles.putIfAbsent(c.get(k).title().getString().toLowerCase(Locale.ROOT), k);
        game = m; all = a; ours = o;
    }
    /** after a change of language or of what the game has loaded */
    public static void forget() { ours = null; TEXTS.clear(); }

    private static List<String> forms(String q) { List<String> l = new ArrayList<>(List.of(q)); if (q.endsWith("ies")) l.add(q.substring(0, q.length() - 3) + "y"); if (q.endsWith("es")) l.add(q.substring(0, q.length() - 2)); if (q.endsWith("s")) l.add(q.substring(0, q.length() - 1)); return l; }
    /** what a word between stars stands for, or null */
    static Link starred(String w) {
        learn(); String q = w.toLowerCase(Locale.ROOT).replaceAll(":.*", "").replaceAll("^[\\s.,!]+|[\\s.,!]+$", ""); if (q.isEmpty() || NEVER.contains(q)) return null;
        if (GIANT.containsKey(q)) return new Link(ItemStack.EMPTY, GuideScreen.find(GIANT.get(q)));
        for (var d : List.of(ours, game)) for (String f : forms(q)) for (String end : new String[]{"", " ingot", " bucket", " dust", " block"}) { ItemStack s = d.get(f + end); if (s == null && end.equals(" bucket")) s = d.get("bucket of " + f); if (s != null) return new Link(s, -1); }
        for (String f : forms(q)) if (titles.containsKey(f)) return new Link(ItemStack.EMPTY, titles.get(f)); return null;
    }
    /** the thing with exactly this name, ours before the game's before any other mod's; empty when there is none */
    public static ItemStack exact(String name) { learn(); for (var d : List.of(ours, game, all)) for (String f : forms(name.toLowerCase(Locale.ROOT))) { ItemStack s = d.containsKey(f) ? d.get(f) : d.get(f + " bucket"); if (s != null) return s; } return ItemStack.EMPTY; }

    /** a text of the guide, with what it speaks of marked: the "insertion" of the style is the number of the link */
    record Text(Component text, List<Link> links) { }
    private static final Map<String, Text> TEXTS = new HashMap<>();
    static Text read(String s) {
        return TEXTS.computeIfAbsent(s, k -> { MutableComponent c = Component.empty(); List<Link> l = new ArrayList<>(); String[] p = k.split("\\*", -1);
            for (int n = 0; n < p.length; n++) { if (p[n].isEmpty()) continue; Link whole = n % 2 == 1 ? starred(p[n]) : null; if (whole != null) add(c, p[n], whole, l); else scan(c, p[n], n % 2 == 1 ? Ui.AMBER : -1, l); } return new Text(c, l); });
    }
    private static void add(MutableComponent c, String s, Link l, List<Link> all) { c.append(Component.literal(s).withStyle(Style.EMPTY.withColor(Ui.AMBER & 0xFFFFFF).withInsertion(String.valueOf(all.size())))); all.add(l); }
    private static void scan(MutableComponent c, String t, int colour, List<Link> all) {
        learn(); List<int[]> w = new ArrayList<>(); var m = WORD.matcher(t); while (m.find()) w.add(new int[]{m.start(), m.end()}); int from = 0;
        for (int a = 0; a < w.size(); a++) for (int b = Math.min(w.size(), a + 6); b > a; b--) {
            int x = w.get(a)[0], y = w.get(b - 1)[1]; String s = t.substring(x, y); Link l = whole(s, b - a); if (l == null) continue;
            if (x > from) c.append(plain(t.substring(from, x), colour)); add(c, s, l, all); from = y; a = b - 1; break;
        }
        if (from < t.length()) c.append(plain(t.substring(from), colour));
    }
    private static MutableComponent plain(String s, int colour) { var c = Component.literal(s); return colour == -1 ? c : c.withColor(colour & 0xFFFFFF); }
    private static Link whole(String s, int words) {
        for (int k = 0; k < s.length(); k++) { char q = s.charAt(k); if (!Character.isLetterOrDigit(q) && q != ' ' && q != '\'' && q != '-' || q > 127) return null; }
        String q = s.toLowerCase(Locale.ROOT); if (NEVER.contains(q)) return null; boolean big = Character.isUpperCase(s.charAt(0)); if (big && GIANT.containsKey(q)) return new Link(ItemStack.EMPTY, GuideScreen.find(GIANT.get(q)));
        for (String f : forms(q)) { if (big && ours.containsKey(f)) return new Link(ours.get(f), -1); if (big && ours.containsKey(f + " bucket")) return new Link(ours.get(f + " bucket"), -1); if (game.containsKey(f) && (words > 1 || SINGLE.contains(f))) return new Link(game.get(f), -1); } return null;
    }
}
