package com.daworld.woodworkershaven.client;

import com.daworld.woodworkershaven.*;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Development only, -PdwShowcase=woodworkershaven: every piece by room, the way one is made, and the windows. */
final class DevRooms {
    private record Step(int delay, Runnable run) { }
    private static final List<Step> STEPS = new ArrayList<>(); private static int at, left = 60, idle; private static boolean made; private static int x, y, z;
    static void init() { if (!Boolean.getBoolean("woodworkershaven.showcase")) return; plan(); NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick(Minecraft.getInstance())); }
    private static void at(int wait, Runnable r) { STEPS.add(new Step(wait, r)); }
    private static void shot(String n) { Minecraft mc = Minecraft.getInstance(); net.minecraft.client.Screenshot.grab(mc.gameDirectory, "wood_" + n + ".png", mc.getMainRenderTarget(), m -> WoodworkersHaven.LOG.info("tour: {}", m.getString())); }
    private static void server(Consumer<ServerPlayer> r) { Minecraft mc = Minecraft.getInstance(); var s = mc.getSingleplayerServer(); s.execute(() -> r.accept(s.getPlayerList().getPlayer(mc.player.getUUID()))); }
    private static void tick(Minecraft mc) {
        if (mc.level == null) { if (++idle > 2400) { WoodworkersHaven.LOG.error("tour: no world opened"); mc.stop(); } if (made || mc.getOverlay() != null || mc.screen == null || idle < 100 || mc.getLevelSource().levelExists("showcase")) return; made = true; mc.options.onboardAccessibility = false; mc.createWorldOpenFlows().createFreshLevel("showcase", new LevelSettings("showcase", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT), new WorldOptions(1, false, false), r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), new TitleScreen()); return; }
        if (mc.player == null) return; mc.options.pauseOnLostFocus = false; mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE); mc.getToasts().clear(); if (mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) mc.setScreen(null);
        if (at >= STEPS.size() || --left > 0) return; try { STEPS.get(at).run.run(); } catch (RuntimeException e) { WoodworkersHaven.LOG.error("tour: step " + at, e); } if (++at < STEPS.size()) left = STEPS.get(at).delay;
    }
    private static void put(ServerLevel l, PieceBlock b, BlockPos first, List<String> looks, boolean done) { Placing.set(l, b, first, Direction.NORTH, looks, done); }
    private static void clear(ServerLevel l, int gz) {
        for (int i = -15; i <= 15; i++) for (int j = -12; j <= 6; j++) for (int k = 7; k >= 0; k--) l.setBlock(new BlockPos(x + i, y + k, gz + j), (j == -12 ? Blocks.WHITE_TERRACOTTA : k == 0 && j < -7 ? Blocks.DARK_OAK_PLANKS : Blocks.AIR).defaultBlockState(), 2 | 16);
        for (int i = -15; i <= 15; i++) for (int j = -12; j <= 6; j++) l.setBlock(new BlockPos(x + i, y - 1, gz + j), Blocks.DARK_OAK_PLANKS.defaultBlockState(), 2); List<net.minecraft.world.entity.Entity> gone = new ArrayList<>(); l.getAllEntities().forEach(gone::add); for (var e : gone) if (e != null && !(e instanceof ServerPlayer)) e.discard();
    }
    private record Page(String room, List<PieceBlock> back, List<PieceBlock> front) { }
    /** as many as fit on two rows, the tall and the hanging ones at the back */
    private static List<Page> pages(String room, List<PieceBlock> all) {
        var s = new ArrayList<>(all); List<Page> r = new ArrayList<>(); while (!s.isEmpty()) { Page q = new Page(room, new ArrayList<>(), new ArrayList<>()); for (int row = 0; row < 2; row++) { int k = row, w = -1; for (var it = s.iterator(); it.hasNext(); ) { PieceBlock b = it.next(); boolean up = !b.piece.mount.equals("floor") || b.piece.h() > 1; if ((k == 0) != up || w + b.piece.w() + 1 > 13) continue; w += b.piece.w() + 1; (k == 0 ? q.back : q.front).add(b); it.remove(); } } r.add(q); } return r;
    }
    private static void show(ServerLevel l, Page g, boolean open) {
        clear(l, z); for (int row = 0; row < 2; row++) { var s = row == 0 ? g.back : g.front; int w = s.stream().mapToInt(b -> b.piece.w() + 1).sum() - 1, cx = -(w + 1) / 2; for (PieceBlock b : s) { Piece p = b.piece; int up = (row == 0 ? 1 : 0) + (p.mount.equals("ceiling") ? 2 : p.mount.equals("wall") ? 1 : 0); BlockPos f = new BlockPos(x + cx, y + up, z + (row == 0 ? -11 : -6)); put(l, b, f, p.looks(), true); if (open && p.doors) for (int c = 0; c < p.count(); c++) { BlockPos q = p.at(f, c, Direction.NORTH); l.setBlock(q, l.getBlockState(q).setValue(PieceBlock.OPEN, true), 2); }
            var d = new net.minecraft.world.entity.Display.TextDisplay(net.minecraft.world.entity.EntityType.TEXT_DISPLAY, l); var t = new net.minecraft.nbt.CompoundTag(); d.saveWithoutId(t); t.putString("text", "\"" + p.no + "\""); t.putString("billboard", "center"); d.load(t); d.moveTo(x + cx + p.w() / 2d, y + (row == 0 ? 1.02 : .02), z + (row == 0 ? -11 : -6) + p.d() + .25, 0, 0); l.addFreshEntity(d); cx += p.w() + 1; } }
    }
    private static void cam(ServerPlayer p, double a, double b, double c, float yaw, float pitch) { p.getAbilities().flying = true; p.onUpdateAbilities(); p.teleportTo(p.serverLevel(), a, b - 1.62, c, yaw, pitch); }
    private static PieceBlock find(String n) { return WoodworkersHaven.blocks().stream().filter(b -> b.piece.id.contains(n)).findFirst().orElseThrow(); }
    private static ItemStack part(String k, String f, int n) { return WoodworkersHaven.part(k).of(f, n); }

    private static void plan() {
        Minecraft mc = Minecraft.getInstance(); Map<String, List<PieceBlock>> rooms = new LinkedHashMap<>(); for (PieceBlock b : WoodworkersHaven.blocks()) if (!(b instanceof WorkBlock)) rooms.computeIfAbsent(b.piece.room, k -> new ArrayList<>()).add(b);
        at(60, () -> server(p -> { p.setGameMode(GameType.CREATIVE); p.serverLevel().setDayTime(6000); p.serverLevel().setWeatherParameters(6000, 0, false, false); p.server.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, p.server); x = p.getBlockX(); y = p.getBlockY(); z = p.getBlockZ(); p.getInventory().clearContent(); }));
        at(5, () -> { mc.getWindow().setWindowed(1440, 900); mc.options.guiScale().set(3); mc.options.fov().set(60); mc.options.cloudStatus().set(net.minecraft.client.CloudStatus.OFF); mc.resizeDisplay(); mc.options.hideGui = true; mc.options.setCameraType(CameraType.FIRST_PERSON); });
        if (System.getProperty("woodworkershaven.showcaseMode", "").endsWith("icons")) {
            at(10, DevIcons::collect); at(2, () -> { for (int k = 0; k < DevIcons.pages(); k++) for (int c = 0; c < 2; c++) { int a = k, b = c; STEPS.add(STEPS.size() - 1, new Step(3, () -> mc.setScreen(new DevIcons(a, b == 0 ? 0xFF000000 : 0xFFFFFFFF)))); STEPS.add(STEPS.size() - 1, new Step(8, () -> shot("icons_" + a + "_" + b))); } });
            at(10, () -> { WoodworkersHaven.LOG.info("tour: done"); mc.stop(); }); return;
        }
        int n = 0; for (var r : rooms.entrySet()) for (Page g : pages(r.getKey(), r.getValue())) { int k = n++; String name = (k < 10 ? "0" : "") + k + "_" + r.getKey().toLowerCase().replaceAll("[^a-z]+", "_"); at(3, () -> server(p -> { show(p.serverLevel(), g, false); cam(p, x + .5, y + 4.4, z + 2, 180, 22); })); at(18, () -> shot("room_" + name)); if (java.util.stream.Stream.concat(g.back.stream(), g.front.stream()).anyMatch(b -> b.piece.doors)) { at(2, () -> server(p -> show(p.serverLevel(), g, true))); at(12, () -> shot("open_" + name)); } }
        scenes();
        at(4, () -> server(p -> { ServerLevel l = p.serverLevel(); clear(l, z); java.util.Set<String> all = new java.util.LinkedHashSet<>(); for (var i : net.minecraft.core.registries.BuiltInRegistries.ITEM.getTag(net.minecraft.tags.ItemTags.LOGS).orElseThrow()) { String f = WorkBlock.planksOf(l, new ItemStack(i.value())); if (!f.isEmpty()) all.add(f); } List<String> w = new ArrayList<>(all); PieceBlock b = WoodworkersHaven.block("nightstand"); WoodworkersHaven.LOG.info("tour: {} woods", w.size());
            for (int i = 0; i < Math.min(36, w.size()); i++) { int row = i / 12; List<String> k = new ArrayList<>(b.piece.looks()); k.set(0, w.get(w.size() <= 36 ? i : i * w.size() / 36)); BlockPos f = new BlockPos(x - 6 + i % 12, y + 2 - row, z - 9 + row * 2); for (int q = 1 + row; q <= 2; q++) l.setBlock(new BlockPos(f.getX(), y + 2 - q, f.getZ()), Blocks.DARK_OAK_PLANKS.defaultBlockState(), 2); put(l, b, f, k, true); } cam(p, x + .5, y + 4.6, z + 2.2, 180, 24); })); at(90, () -> shot("woods"));
        // how one is made
        at(4, () -> server(p -> { ServerLevel l = p.serverLevel(); clear(l, z); put(l, WoodworkersHaven.work("sawhorse"), new BlockPos(x - 2, y, z - 6), WoodworkersHaven.work("sawhorse").piece.looks(), true); put(l, WoodworkersHaven.work("carpenters_bench"), new BlockPos(x, y, z - 6), WoodworkersHaven.work("carpenters_bench").piece.looks(), true); cam(p, x + .5, y + 2.3, z - 3, 180, 26);
            BlockPos h = new BlockPos(x - 2, y, z - 6), b = new BlockPos(x, y, z - 6); use(p, h, new ItemStack(Items.CHERRY_LOG, 5)); use(p, b, part("plank", "minecraft:cherry_planks", 24)); p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WoodworkersHaven.SAW.get())); })); at(25, () -> { mc.options.hideGui = false; shot("make_1_sawhorse"); }); at(4, () -> shot("make_1b"));
        String[] tools = {"plane", "chisel"}; for (int i = 0; i < 2; i++) { int k = i; at(4, () -> server(p -> { BlockPos b = new BlockPos(x, y, z - 6); if (k == 1) { use(p, b, ItemStack.EMPTY); p.getInventory().clearContent(); use(p, b, part("plank", "minecraft:cherry_planks", 24)); } ItemStack t = new ItemStack(k == 0 ? WoodworkersHaven.PLANE.get() : WoodworkersHaven.CHISEL.get()); for (int s = 0; s < 4; s++) use(p, b, t); })); at(12, () -> shot("make_2_" + tools[k])); }
        PieceBlock van = find("vanity_table"); for (int i = 0; i < 4; i++) { int k = i; at(4, () -> server(p -> { ServerLevel l = p.serverLevel(); BlockPos f = new BlockPos(x - 1, y, z - 8); if (k == 0) { clear(l, z); put(l, van, f, van.piece.looks(), false); cam(p, x + .2, y + 1.9, z - 4.2, 180, 18); } p.getInventory().clearContent(); if (k > 0 && k < 3) { int c = 0; for (Piece.Need q : van.piece.needs()) if (c++ % 2 == k - 1) { ItemStack s = BookScreen.icon(van.piece, q, van.piece.looks()); p.gameMode.changeGameModeForPlayer(GameType.SURVIVAL); use(p, f, s); p.gameMode.changeGameModeForPlayer(GameType.CREATIVE); } } ItemStack m = new ItemStack(WoodworkersHaven.MALLET.get()); if (k == 3) for (int s = 0; s < 3; s++) use(p, f, m); p.setItemInHand(InteractionHand.MAIN_HAND, m); p.getAbilities().flying = true; p.onUpdateAbilities(); })); at(25, () -> shot("build_" + k)); }
        // the book, and windows
        at(4, () -> server(p -> { ItemStack s = new ItemStack(WoodworkersHaven.BOOK.get()); s.set(WoodworkersHaven.PATTERN.get(), van.piece.id); p.setItemInHand(InteractionHand.MAIN_HAND, s); })); at(10, () -> mc.setScreen(new BookScreen(InteractionHand.MAIN_HAND))); at(12, () -> shot("book")); at(2, () -> mc.setScreen(null)); at(8, () -> shot("book_in_hand"));
        PieceBlock store = WoodworkersHaven.blocks().stream().filter(b -> b.piece.doors && b.piece.rows >= 3 && b.piece.w() > 1).findFirst().orElseThrow(); at(4, () -> server(p -> { ServerLevel l = p.serverLevel(); clear(l, z); BlockPos f = new BlockPos(x - 1, y, z - 8); put(l, store, f, store.piece.looks(), true); var in = ((PieceBE) l.getBlockEntity(f)).inside(); int i = 0; for (Item t : new Item[]{Items.PINK_DYE, Items.DIAMOND, Items.LEATHER_CHESTPLATE, Items.BOOK, Items.CAKE, Items.PEONY}) in.setItem(i++ * 3, new ItemStack(t)); p.getInventory().clearContent(); })); at(8, () -> server(p -> use(p, new BlockPos(x - 1, y, z - 8), ItemStack.EMPTY))); at(18, () -> shot("inside")); at(3, () -> mc.player.closeContainer());
        // sitting and sleeping
        PieceBlock sofa = find("sofa"), bed = WoodworkersHaven.blocks().stream().filter(b -> b.piece.bed >= 0 && b.piece.w() > 1).findFirst().orElseThrow(); at(5, () -> { mc.options.hideGui = true; server(p -> { ServerLevel l = p.serverLevel(); clear(l, z); put(l, sofa, new BlockPos(x - 1, y, z - 8), sofa.piece.looks(), true); use(p, new BlockPos(x, y, z - 8), ItemStack.EMPTY); }); }); at(15, () -> { mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); mc.player.setXRot(8); }); at(12, () -> shot("sit"));
        at(5, () -> server(p -> p.serverLevel().setDayTime(18000))); at(5, () -> server(p -> { p.stopRiding(); ServerLevel l = p.serverLevel(); clear(l, z); put(l, bed, new BlockPos(x - 1, y, z - 8), bed.piece.looks(), true); p.gameMode.changeGameModeForPlayer(GameType.SURVIVAL); p.teleportTo(l, x + .5, y, z - 5.5, 180, 0); use(p, new BlockPos(x - 1, y, z - 7), ItemStack.EMPTY); WoodworkersHaven.LOG.info("tour: asleep {}", p.isSleeping()); })); at(2, () -> mc.options.setCameraType(CameraType.FIRST_PERSON)); at(40, () -> shot("sleep")); at(3, () -> { if (mc.getConnection() != null) mc.getConnection().send(new net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket(mc.player, net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.STOP_SLEEPING)); });
        at(6, () -> { mc.options.setCameraType(CameraType.FIRST_PERSON); server(p -> { p.setGameMode(GameType.CREATIVE); if (p.isSleeping()) p.stopSleepInBed(true, true); p.serverLevel().setDayTime(6000); }); });
        // items: both tabs, and the parts and tools in the pockets
        at(5, () -> { mc.options.hideGui = false; server(p -> { p.setGameMode(GameType.SURVIVAL); p.getInventory().clearContent(); int i = 0; for (Item t : new Item[]{WoodworkersHaven.SAW.get(), WoodworkersHaven.PLANE.get(), WoodworkersHaven.CHISEL.get(), WoodworkersHaven.MALLET.get(), WoodworkersHaven.BOOK.get(), WoodworkersHaven.work("sawhorse").asItem(), WoodworkersHaven.work("carpenters_bench").asItem()}) p.getInventory().setItem(i++, new ItemStack(t)); i = 9; for (String w : new String[]{"oak", "cherry", "warped", "dark_oak"}) for (String k : new String[]{"plank", "board", "leg", "front"}) p.getInventory().setItem(i++, part(k, "minecraft:" + w + "_planks", 8)); for (String[] k : new String[][]{{"cloth", "cloth:pink"}, {"cloth", "cloth:sage"}, {"paint", "paint:hot"}, {"paint", "paint:lav"}, {"fitting", "metal:gold"}, {"fitting", "metal:silver"}, {"top", "top:marble"}, {"top", "top:pinkmarble"}, {"enamel", "enamel:pink"}, {"works", ""}, {"bulb", ""}}) p.getInventory().setItem(i++, part(k[0], k[1], 4)); }); }); at(12, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player))); at(12, () -> shot("items")); at(3, () -> mc.setScreen(null));
        at(4, () -> DevJei.piece(new ItemStack(van))); at(12, () -> shot("jei_piece")); at(3, () -> DevJei.show(part("board", "minecraft:oak_planks", 1))); at(12, () -> shot("jei_board")); at(3, () -> mc.setScreen(null));
        at(10, () -> { WoodworkersHaven.LOG.info("tour: done"); mc.stop(); });
    }
    private static void one(ServerLevel l, String id, int dx, int dy, int dz, Direction back) { PieceBlock b = WoodworkersHaven.block(id); if (b == null) { WoodworkersHaven.LOG.error("tour: no {}", id); return; } Placing.set(l, b, new BlockPos(x + dx, y + dy, z + dz), back, b.piece.looks(), true); }
    private static void room(ServerLevel l, net.minecraft.world.level.block.Block floor, net.minecraft.world.level.block.Block wall) {
        clear(l, z); for (int i = -5; i <= 5; i++) for (int j = -11; j <= -3; j++) for (int k = -1; k <= 4; k++) { boolean w = i == -5 || i == 5 || j == -11; l.setBlock(new BlockPos(x + i, y + k, z + j), (k == -1 ? floor : k == 4 ? Blocks.QUARTZ_BLOCK : w ? k == 0 ? Blocks.QUARTZ_BLOCK : wall : Blocks.AIR).defaultBlockState(), 2 | 16); }
        for (int i = -3; i <= 3; i += 3) for (int j = -9; j <= -3; j += 3) if (l.getBlockState(new BlockPos(x + i, y + 3, z + j)).isAir()) l.setBlock(new BlockPos(x + i, y + 3, z + j), Blocks.LIGHT.defaultBlockState(), 2);
    }
    private static void scenes() {
        at(4, () -> server(p -> { ServerLevel l = p.serverLevel(); room(l, Blocks.CHERRY_PLANKS, Blocks.WHITE_CONCRETE);
            one(l, "canopy_bed", -1, 0, -10, Direction.NORTH); one(l, "nightstand", -2, 0, -10, Direction.NORTH); one(l, "nightstand", 1, 0, -10, Direction.NORTH); one(l, "bedside_lamp", -2, 1, -10, Direction.NORTH); one(l, "bedside_lamp", 1, 1, -10, Direction.NORTH); one(l, "vanity_table_with_mirror", -4, 0, -6, Direction.WEST); one(l, "makeup_chair", -3, 0, -6, Direction.EAST); one(l, "full_length_mirror", -4, 0, -10, Direction.NORTH); one(l, "wardrobe", 4, 0, -9, Direction.EAST); one(l, "dresser", 4, 0, -7, Direction.EAST); one(l, "flower_arrangement", 4, 1, -6, Direction.EAST); one(l, "jewelry_box", 4, 1, -7, Direction.EAST); one(l, "bedroom_bench", -1, 0, -8, Direction.NORTH); one(l, "rug", -1, 0, -7, Direction.NORTH); one(l, "chandelier", 0, 3, -7, Direction.NORTH); one(l, "curtains", 2, 1, -10, Direction.NORTH);
            cam(p, x + .5, y + 2.7, z - .9, 180, 15); })); at(24, () -> shot("scene_bedroom"));
        at(4, () -> server(p -> { ServerLevel l = p.serverLevel(); room(l, Blocks.OAK_PLANKS, Blocks.WHITE_CONCRETE);
            one(l, "kitchen_cabinets", -4, 0, -10, Direction.NORTH); one(l, "sink", -2, 0, -10, Direction.NORTH); one(l, "dishwasher", -1, 0, -10, Direction.NORTH); one(l, "stove", 0, 0, -10, Direction.NORTH); one(l, "coffee_bar_cabinet", 1, 0, -10, Direction.NORTH); one(l, "refrigerator", 3, 0, -10, Direction.NORTH); one(l, "oven", 4, 0, -10, Direction.NORTH); one(l, "kitchen_island", -1, 0, -7, Direction.NORTH); one(l, "bar_stool", -1, 0, -5, Direction.SOUTH); one(l, "bar_stool", 1, 0, -5, Direction.SOUTH); one(l, "pendant_light", -1, 2, -7, Direction.NORTH); one(l, "pendant_light", 1, 2, -7, Direction.NORTH); one(l, "blender", -1, 1, -10, Direction.NORTH); one(l, "kettle", 0, 1, -10, Direction.NORTH); one(l, "flower_arrangement", 0, 1, -7, Direction.NORTH); one(l, "toaster", -1, 1, -7, Direction.NORTH); one(l, "wall_clock", -1, 2, -10, Direction.NORTH); one(l, "round_dining_table", 3, 0, -6, Direction.NORTH); one(l, "pantry_shelves", -4, 0, -6, Direction.WEST);
            cam(p, x + .5, y + 2.7, z - .9, 180, 15); })); at(24, () -> shot("scene_kitchen"));
        at(4, () -> server(p -> { ServerLevel l = p.serverLevel(); room(l, Blocks.BIRCH_PLANKS, Blocks.WHITE_TERRACOTTA);
            one(l, "sectional_sofa", -1, 0, -10, Direction.NORTH); one(l, "coffee_table", -1, 0, -7, Direction.NORTH); one(l, "fireplace", 4, 0, -8, Direction.EAST); one(l, "bookshelf", -4, 0, -7, Direction.WEST); one(l, "accent_chair", 2, 0, -5, Direction.EAST); one(l, "floor_lamp", -2, 0, -10, Direction.NORTH); one(l, "indoor_plant_stand", 2, 0, -10, Direction.NORTH); one(l, "wall_art", 0, 2, -10, Direction.NORTH); one(l, "cat_tower", 4, 0, -10, Direction.NORTH); one(l, "pet_bed", -4, 0, -5, Direction.WEST); one(l, "books_and_magazines", 0, 1, -7, Direction.NORTH); one(l, "chandelier", 0, 3, -7, Direction.NORTH);
            cam(p, x + .5, y + 2.7, z - .9, 180, 15); })); at(24, () -> shot("scene_living_room"));
        at(4, () -> server(p -> { ServerLevel l = p.serverLevel(); room(l, Blocks.SMOOTH_QUARTZ, Blocks.CALCITE);
            one(l, "freestanding_tub", -1, 0, -10, Direction.NORTH); one(l, "bathroom_vanity", -4, 0, -6, Direction.WEST); one(l, "toilet", -4, 0, -10, Direction.NORTH); one(l, "glass_shower_enclosure", 3, 0, -10, Direction.NORTH); one(l, "towel_rack", -2, 0, -10, Direction.NORTH); one(l, "nail_desk", 4, 0, -7, Direction.EAST); one(l, "makeup_chair", 3, 0, -6, Direction.WEST); one(l, "skincare_shelves", -1, 2, -10, Direction.NORTH); one(l, "massage_chair", 0, 0, -6, Direction.EAST); one(l, "candles", 1, 0, -10, Direction.NORTH); one(l, "makeup_organizer", 4, 1, -7, Direction.EAST); one(l, "pendant_light", 0, 2, -7, Direction.NORTH);
            cam(p, x + .5, y + 2.7, z - .9, 180, 15); })); at(24, () -> shot("scene_bath_and_beauty"));
    }
    private static void use(ServerPlayer p, BlockPos at, ItemStack s) { p.setItemInHand(InteractionHand.MAIN_HAND, s); p.gameMode.useItemOn(p, p.serverLevel(), s, InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(at), Direction.UP, at, false)); }
}
