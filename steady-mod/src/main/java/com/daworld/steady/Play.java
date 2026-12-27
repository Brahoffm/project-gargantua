package com.daworld.steady;

import net.minecraft.client.*;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;

import java.lang.reflect.Field;
import java.util.*;
import java.util.regex.Pattern;

/** Development only, -Dsteadystar.play=true: what a player does, across every mod of the pack. Machines, mobs, books, windows, recipe pages, other worlds, death. */
final class Play {
    private record Step(String what, int ticks, Runnable run) {}
    private static final Pattern NOT = Pattern.compile("grave|tomb|tnt|nuke|bomb|warhead|explos|creeper|black_hole|wither|dragon|command|structure|jigsaw|spawner|portal|eater|devour|meteor|debug");
    private static final Pattern READ = Pattern.compile("book|guide|manual|tablet|lexicon|codex|journal|terminal|scanner|remote|backpack|wand|staff|gadget|compass|notes");
    private static final Pattern KEY = Pattern.compile("open|gui|menu|screen|map|book|guide|quest|config|setting|inventory|backpack|skill|team|curio|wheel|radial"), KEYNOT = Pattern.compile("reload|shader|screenshot|record|quit|toggle|zoom");
    private static final Deque<Step> TODO = new ArrayDeque<>(); private static int wait, windows, broken; private static final Map<String, Integer> SEEN = new TreeMap<>();
    private static final List<BlockPos> PLACED = Collections.synchronizedList(new ArrayList<>());

    static void begin(Minecraft mc) {
        TODO.clear(); PLACED.clear(); wait = 60; windows = 0; broken = 0; MinecraftServer s = mc.getSingleplayerServer(); if (s == null) return;
        run("gamerule doMobSpawning false", "gamerule doDaylightCycle false", "gamerule randomTickSpeed 0", "gamerule keepInventory true", "gamerule mobGriefing false", "difficulty easy", "execute in overworld run tp @a 80 -58 60");
        // machines, three with a window from every mod
        Map<String, List<Block>> by = new TreeMap<>(); for (Block b : BuiltInRegistries.BLOCK) { ResourceLocation id = BuiltInRegistries.BLOCK.getKey(b); if (b instanceof EntityBlock && !NOT.matcher(id.getPath()).find()) by.computeIfAbsent(id.getNamespace(), k -> new ArrayList<>()).add(b); }
        int[] spot = {0};
        for (var e : by.entrySet()) step("place " + e.getKey(), 1, () -> s.execute(() -> {
            ServerLevel l = s.overworld(); int got = 0, tried = 0; List<Block> all = e.getValue(); int jump = Math.max(1, all.size() / 24);
            for (int i = 0; i < all.size() && got < 3 && tried < 24; i += jump, tried++) { BlockPos p = new BlockPos(spot[0] % 40 * 4, -60, spot[0] / 40 * 4); try { l.setBlock(p, all.get(i).defaultBlockState(), 3); if (l.getBlockEntity(p) instanceof MenuProvider || tried == 0 && l.getBlockEntity(p) != null) { got++; spot[0]++; PLACED.add(p); } else l.setBlock(p, Blocks.AIR.defaultBlockState(), 2); } catch (Throwable t) { broken++; l.setBlock(p, Blocks.AIR.defaultBlockState(), 2); } }
        }));
        step("open the machines", 60, () -> {
            log("machines placed: {}", PLACED.size()); List<Step> more = new ArrayList<>();
            for (BlockPos p : List.copyOf(PLACED)) { more.add(new Step("go to " + p, 2, () -> s.execute(() -> { for (var pl : s.getPlayerList().getPlayers()) pl.teleportTo(p.getX() + .5, p.getY() + 1.2, p.getZ() - 1.2); })));
                more.add(new Step("open " + p, 4, () -> { mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(p), Direction.NORTH, p, false)); })); more.add(new Step("close", 1, () -> close(mc))); }
            Collections.reverse(more); more.forEach(TODO::addFirst);
        });
        stage("machines");
        // books, tools and bags, two of every mod
        for (Item i : some(BuiltInRegistries.ITEM, 2, id -> READ.matcher(id).find())) { step("hold " + i, 2, () -> s.execute(() -> { for (var pl : s.getPlayerList().getPlayers()) pl.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(i)); })); step("use " + i, 5, () -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND)); step("close", 1, () -> close(mc)); }
        step("empty the hand", 2, () -> run("clear @a")); stage("books and tools");
        // the windows behind keys
        step("inventory", 20, () -> mc.setScreen(new InventoryScreen(mc.player))); step("close", 1, () -> close(mc));
        for (KeyMapping k : keys()) { step("key " + k.getName(), 5, () -> click(k)); step("close", 1, () -> close(mc)); }
        step("quest book", 40, () -> run("execute as @a run ftbquests open_book")); step("close", 1, () -> close(mc)); stage("windows");
        if (net.neoforged.fml.ModList.get().isLoaded("jei")) { for (Item i : some(BuiltInRegistries.ITEM, 1, id -> true)) step("recipes " + i, 2, () -> Recipes.show(new ItemStack(i))); step("close", 2, () -> { close(mc); close(mc); }); stage("recipe pages"); }
        // creatures, two of every mod
        List<EntityType<?>> mobs = some(BuiltInRegistries.ENTITY_TYPE, 2, id -> true, t -> t.getCategory() != MobCategory.MISC);
        step("go to the creatures", 20, () -> run("execute in overworld run tp @a 80 -50 -40 180 25"));
        for (EntityType<?> t : mobs) step("creature " + t, 1, () -> s.execute(() -> { try { Entity e = t.create(s.overworld()); if (e != null) { int n = TODO.size(); e.moveTo(66 + n * 3 % 30, -60, -52 - n * 7 % 24); e.setInvulnerable(true); s.overworld().addFreshEntity(e); } } catch (Throwable x) { broken++; } }));
        step("watch them", 200, () -> log("kinds of creatures: {}", mobs.size())); step("send them away", 20, () -> s.execute(() -> {
            List<Entity> all = new ArrayList<>(); s.overworld().getAllEntities().forEach(all::add); Set<String> bare = new TreeSet<>();
            for (Entity e : all) { if (e instanceof net.minecraft.world.entity.player.Player) continue; if (e instanceof LivingEntity v && v.getLootTable() == null) { bare.add(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString()); e.discard(); } else try { e.kill(); } catch (Throwable t) { broken++; e.discard(); } }
            log("creatures whose mod gave them no drops, the game would crash when they die: {}", bare); })); step("and what they drop", 20, () -> s.execute(() -> { List<Entity> all = new ArrayList<>(); s.overworld().getAllEntities().forEach(all::add); for (Entity e : all) if (!(e instanceof net.minecraft.world.entity.player.Player)) e.discard(); })); stage("creatures");
        // other worlds
        for (ResourceKey<Level> k : s.levelKeys().stream().sorted(Comparator.comparing(k -> k.location().toString())).toList()) if (!k.location().getPath().contains("orbit")) step("go to " + k.location(), 70, () -> run("execute in " + k.location() + " run tp @a 8 140 8"));
        step("back", 60, () -> run("execute in overworld run tp @a 80 -58 60")); stage("other worlds");
        for (int i = 0; i < 3; i++) { step("die", 30, () -> run("gamemode survival @a", "kill @a")); step("come back", 40, () -> { mc.player.respawn(); mc.setScreen(null); run("gamemode creative @a"); }); }
        stage("deaths"); step("wait", 200, () -> { }); stage("ten quiet seconds");
    }
    /** false when all is done */
    static boolean tick(Minecraft mc) {
        if (wait-- > 0) return true; Step s = TODO.poll(); if (s == null) { log("windows seen: {}, kinds: {}, things that refused: {}", windows, SEEN.size(), broken); return false; }
        SteadyStar.LOG.debug("STEADY-STEP {}", s.what); wait = s.ticks;
        try { s.run.run(); } catch (Throwable t) { broken++; SteadyStar.LOG.warn("STEADY-STEP {} refused: {}", s.what, t.toString()); }
        return true;
    }
    private static void step(String what, int ticks, Runnable r) { TODO.add(new Step(what, ticks, r)); }
    private static void stage(String s) { step("stage", 1, () -> log("after {}: {} MB used, windows {}, still held: {}", s, Tour.used(), windows, Leaks.short_())); }
    private static void log(String s, Object... a) { SteadyStar.LOG.info("STEADY play: " + s, a); }
    private static void run(String... c) { MinecraftServer s = Minecraft.getInstance().getSingleplayerServer(); if (s != null) s.execute(() -> { for (String x : c) s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), x); }); }
    private static void close(Minecraft mc) {
        if (mc.screen != null) { windows++; SEEN.merge(mc.screen.getClass().getName(), 1, Integer::sum); }
        try { if (mc.player.containerMenu != mc.player.inventoryMenu) mc.player.closeContainer(); } finally { mc.setScreen(null); }
    }
    @SafeVarargs private static <T> List<T> some(Registry<T> r, int each, java.util.function.Predicate<String> name, java.util.function.Predicate<T>... more) {
        Map<String, Integer> n = new HashMap<>(); List<T> out = new ArrayList<>();
        for (T t : r) { ResourceLocation id = r.getKey(t); if (NOT.matcher(id.getPath()).find() || !name.test(id.getPath()) || Arrays.stream(more).anyMatch(m -> !m.test(t))) continue; if (n.merge(id.getNamespace(), 1, Integer::sum) <= each) out.add(t); } return out;
    }
    @SuppressWarnings("unchecked") private static List<KeyMapping> keys() {
        try { Field f = KeyMapping.class.getDeclaredField("ALL"); f.setAccessible(true); return ((Map<String, KeyMapping>) f.get(null)).values().stream().filter(k -> { String n = k.getName().toLowerCase(Locale.ROOT); return !Set.of("key.categories.movement", "key.categories.misc", "key.categories.multiplayer").contains(k.getCategory()) && KEY.matcher(n).find() && !KEYNOT.matcher(n).find(); }).toList(); }
        catch (ReflectiveOperationException e) { log("keys can't be read: {}", e.toString()); return List.of(); }
    }
    private static void click(KeyMapping k) { try { Field f = KeyMapping.class.getDeclaredField("clickCount"); f.setAccessible(true); f.setInt(k, 1); } catch (ReflectiveOperationException e) { broken++; } }
}
