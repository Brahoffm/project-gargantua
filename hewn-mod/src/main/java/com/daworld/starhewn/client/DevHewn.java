package com.daworld.starhewn.client;

import com.daworld.starhewn.Hewn;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.*;
import java.util.function.Consumer;

/** Development only, -Dstarhewn.showcase=true: pictures of every block, and of a hall built from them. */
final class DevHewn {
    private record Step(int delay, Runnable run) { }
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger(); private static final List<Step> STEPS = new ArrayList<>(); private static int at, left = 80, idle; private static boolean made; private static final int Y = 160;
    static void init() { if (!Boolean.getBoolean("starhewn.showcase")) return; plan(); NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick(Minecraft.getInstance())); }
    private static void at(int wait, Runnable r) { STEPS.add(new Step(wait, r)); }
    private static void shot(String n) { at(2, () -> { Minecraft mc = Minecraft.getInstance(); net.minecraft.client.Screenshot.grab(mc.gameDirectory, "hewn_" + n + ".png", mc.getMainRenderTarget(), m -> LOG.info("tour: {}", m.getString())); }); }
    private static void server(Consumer<ServerLevel> r) { Minecraft mc = Minecraft.getInstance(); var s = mc.getSingleplayerServer(); s.execute(() -> { try { r.accept(s.overworld()); } catch (RuntimeException e) { LOG.error("tour: WRONG server", e); } }); }
    private static void tick(Minecraft mc) {
        if (mc.level == null) {
            if (++idle > 2400) { LOG.error("tour: WRONG no world opened"); mc.stop(); } if (made || mc.getOverlay() != null || mc.screen == null || idle < 100 || mc.getLevelSource().levelExists("showcase")) return; made = true; mc.options.onboardAccessibility = false;
            mc.createWorldOpenFlows().createFreshLevel("showcase", new LevelSettings("showcase", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT), new WorldOptions(7, true, false), a -> a.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.NORMAL).value().createWorldDimensions(), new TitleScreen()); return;
        }
        if (mc.player == null) return; mc.options.pauseOnLostFocus = false; mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE); mc.getToasts().clear(); if (mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) mc.setScreen(null);
        if (at >= STEPS.size() || --left > 0) return; try { STEPS.get(at).run.run(); } catch (RuntimeException e) { LOG.error("tour: WRONG step " + at, e); } if (++at < STEPS.size()) left = STEPS.get(at).delay;
    }
    private static void stand(double x, double y, double z, float yaw, float pitch) { Minecraft mc = Minecraft.getInstance(); var id = mc.player.getUUID(); mc.options.hideGui = true; server(l -> { ServerPlayer p = l.getServer().getPlayerList().getPlayer(id); p.getAbilities().flying = true; p.onUpdateAbilities(); p.teleportTo(l, x, y, z, yaw, pitch); }); }
    private static void cmd(ServerLevel l, String c) { l.getServer().getCommands().performPrefixedCommand(l.getServer().createCommandSourceStack().withSuppressedOutput().withLevel(l), c); }
    private static BlockState st(String s) { return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(s.contains(":") ? s : "starhewn:" + s)).orElseThrow(() -> new IllegalStateException("no block " + s)).defaultBlockState(); }
    private static void set(ServerLevel l, int x, int y, int z, BlockState s) { l.setBlock(new BlockPos(x, Y + y, z), s, 3); }
    private static void box(ServerLevel l, int x, int y, int z, int a, int b, int c, BlockState s) { for (BlockPos p : BlockPos.betweenClosed(x, Y + y, z, a, Y + b, c)) l.setBlock(p, s, 3); }
    private static boolean brick(String s) { return List.of("husk", "bog", "cinder").contains(s); }
    private static String plain(String s) { return s.equals("meteorite") ? "stellarores:meteorite" : brick(s) ? "ironstar:" + s + "_bricks" : "ironstar:" + s; }
    private static String polished(String s) { return s.equals("meteorite") ? "polished_meteorite" : "ironstar:polished_" + s + (brick(s) ? "_brick" : ""); }

    private static void plan() {
        at(20, () -> Minecraft.getInstance().getWindow().setWindowed(1600, 900)); at(60, () -> server(l -> { l.setDayTime(5000); for (String c : "gamerule doDaylightCycle false;gamerule doWeatherCycle false;gamerule doMobSpawning false;weather clear".split(";")) cmd(l, c); for (int x = -32; x < 160; x += 16) cmd(l, "forceload add " + x + " -48 " + (x + 15) + " 48"); }));
        at(80, () -> server(l -> { for (int x = -32; x < 160; x += 16) box(l, x, -1, -48, x + 15, -1, 48, x < 28 ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.SMOOTH_STONE.defaultBlockState()); }));
        // a wall of every stone: eight or seven fields of 3 by 3, and the parts below
        at(20, () -> server(l -> { for (int k = 0; k < Hewn.STONES.length; k++) { String s = Hewn.STONES[k]; int z = -40, x = k * 14; List<String> f = new ArrayList<>(List.of(plain(s), polished(s))); if (!brick(s)) f.add(s + "_bricks"); f.addAll(List.of("smooth_" + s + "_bricks", s + "_tiles", s + "_pillar", "chiseled_" + s + (brick(s) ? "_bricks" : ""), "starlit_" + s + "_bricks"));
            for (int i = 0; i < f.size(); i++) box(l, x + i % 4 * 3, 5 - i / 4 * 3, z, x + i % 4 * 3 + 2, 7 - i / 4 * 3, z, st(f.get(i)));
            String b = brick(s) ? "ironstar:" + s + "_brick" : s + "_brick"; for (int i = 0; i < 12; i++) { String p = i < 6 ? b : "smooth_" + s + "_brick"; set(l, x + i, 0, z + 2, i % 6 < 2 ? st(p + "_stairs").setValue(StairBlock.FACING, Direction.NORTH) : i % 6 < 4 ? st(p + "_slab").setValue(SlabBlock.TYPE, i % 2 == 0 ? SlabType.BOTTOM : SlabType.TOP) : Blocks.AIR.defaultBlockState()); if (i % 6 > 3) l.setBlockAndUpdate(new BlockPos(x + i, Y, z + 2), Block.updateFromNeighbourShapes(st(p + "_wall"), l, new BlockPos(x + i, Y, z + 2))); } } }));
        for (int k = 0; k < Hewn.STONES.length; k++) { int x = k * 14; at(6, () -> stand(x + 6, Y + 2.2, -29.5, 180, 0)); at(26, () -> { }); shot("stone_" + Hewn.STONES[k]); }
        // the metals and gems: a column of five for each
        at(4, () -> server(l -> { int c = 0; for (String[] g : new String[][]{Hewn.METALS, Hewn.GEMS}) for (String m : g) { int x = c % 14 * 2, y = c / 14 * 6; c++; String[] f = {(List.of("silicon", "charcoal").contains(m) ? "starlinks:" : "stellarores:") + m + "_block", m + "_bricks", "smooth_" + m + "_bricks", m + "_tiles", m + "_pillar", "chiseled_" + m}; for (int i = 0; i < 6; i++) box(l, x, y + i, 40, x + 1, y + i, 40, st(f[5 - i])); } }));
        at(6, () -> stand(7, Y + 4.4, 48.5, 180, 0)); at(40, () -> { }); shot("metals_1"); at(3, () -> stand(21, Y + 4.4, 48.5, 180, 0)); at(26, () -> { }); shot("metals_2");
        at(4, () -> server(DevHewn::house)); at(6, () -> stand(14, Y + 5.5, 24, 148, 9)); at(80, () -> { }); shot("hall_day"); at(3, () -> stand(0.5, Y + 1.4, 8.6, 180, 1)); at(30, () -> { }); shot("hall_inside"); at(3, () -> server(l -> l.setDayTime(18000))); at(3, () -> stand(11, Y + 3, 21, 150, 4)); at(60, () -> { }); shot("hall_night"); at(3, () -> stand(0.5, Y + 1.4, 8.6, 180, 1)); at(40, () -> { }); shot("hall_inside_night");
        // the stonecutter, as a player sees it
        at(4, () -> server(l -> { l.setDayTime(5000); ServerPlayer p = l.getServer().getPlayerList().getPlayers().getFirst(); p.getInventory().clearContent(); p.getInventory().setItem(0, new ItemStack(st("stellarores:meteorite").getBlock(), 64)); set(l, 0, 0, 4, Blocks.STONECUTTER.defaultBlockState()); p.openMenu(Blocks.STONECUTTER.defaultBlockState().getMenuProvider(l, new BlockPos(0, Y, 4))); }));
        at(30, () -> { Minecraft mc = Minecraft.getInstance(); var m = mc.player.containerMenu; mc.gameMode.handleInventoryMouseClick(m.containerId, 29, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, mc.player); }); at(30, () -> { Minecraft mc = Minecraft.getInstance(); LOG.info("tour: stonecutter offers {}", mc.player.containerMenu instanceof net.minecraft.world.inventory.StonecutterMenu s ? s.getNumRecipes() : -1); }); shot("stonecutter");
        at(20, () -> { LOG.info("tour: done"); Minecraft.getInstance().stop(); });
    }
    /** a small hall of meteorite with other stones, to see how they go together */
    private static void house(ServerLevel l) {
        int w = 8, d = 10; BlockState brick = st("meteorite_bricks"), smooth = st("smooth_meteorite_bricks"), pil = st("meteorite_pillar"), lit = st("starlit_meteorite_bricks"), chis = st("chiseled_meteorite"), tile = st("meteorite_tiles"), pol = st("polished_meteorite");
        box(l, -w - 1, -1, -d - 1, w + 1, -1, d + 1, pol); for (int x = -w + 1; x < w; x++) for (int z = -d + 1; z < d; z++) set(l, x, -1, z, (Math.floorDiv(x, 2) + Math.floorDiv(z, 2) & 1) == 0 ? st("smooth_husk_concrete_bricks") : st("husk_concrete_tiles")); box(l, -1, -1, -d + 1, 1, -1, d + 6, st("smooth_beltrock_bricks"));
        for (int y = 0; y < 7; y++) for (int x = -w; x <= w; x++) for (int z = -d; z <= d; z++) { boolean ex = Math.abs(x) == w, ez = Math.abs(z) == d; if (!ex && !ez) continue; boolean post = ex && ez || ex && z % 5 == 0 || ez && Math.abs(x) == 4; set(l, x, y, z, y == 0 ? smooth : y == 6 ? chis : post ? pil : y == 3 && !(ez && Math.abs(x) < 4) ? lit : brick); }
        for (int s : new int[]{-1, 1}) for (int z = -d; z < d; z += 5) box(l, s * w, 1, z + 2, s * w, 2, z + 3, Blocks.GLASS.defaultBlockState());
        box(l, -1, 0, d, 1, 3, d, Blocks.AIR.defaultBlockState()); for (int s : new int[]{-1, 1}) { set(l, s, 3, d, st("meteorite_brick_stairs").setValue(StairBlock.HALF, Half.TOP).setValue(StairBlock.FACING, s < 0 ? Direction.WEST : Direction.EAST)); box(l, s * 2, 0, d, s * 2, 4, d, pil); } box(l, -2, 4, d, 2, 4, d, lit);
        for (int k = 0; k < 5; k++) for (int z = -d - 1; z <= d + 1; z++) for (int s : new int[]{-1, 1}) for (int q = 0; q < 2; q++) { int x = s * (w + 1 - k * 2 - q); if (q == 0) set(l, x, 7 + k, z, st("smooth_tarstone_brick_stairs").setValue(StairBlock.FACING, s < 0 ? Direction.EAST : Direction.WEST)); else set(l, x, 7 + k, z, Math.abs(z) == d ? brick : st("smooth_tarstone_bricks")); if (q == 0 && Math.abs(z) == d && k > 0) box(l, Math.min(x, -x), 6 + k, z, Math.max(x, -x), 6 + k, z, k == 2 ? lit : brick); }
        box(l, 0, 12, -d - 1, 0, 12, d + 1, st("smooth_tarstone_brick_slab"));
        for (int s : new int[]{-1, 1}) { for (int z = -d + 4; z <= d - 4; z += 4) { box(l, s * 4, 0, z, s * 4, 6, z, pil); set(l, s * 4, 0, z, chis); set(l, s * 4, 4, z, st("chiseled_brass")); set(l, s * 4, 6, z, chis); set(l, s * 3, 4, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true)); set(l, s * 3, 5, z, st("brass_tiles")); set(l, s * 5, 4, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true)); set(l, s * 5, 5, z, st("brass_tiles")); } for (int z = -d + 2; z < d; z += 4) set(l, s * 7, 0, z, Blocks.LANTERN.defaultBlockState()); box(l, s * 4, 7, -d + 1, s * 4, 7, d - 1, pil.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z)); }
        box(l, -3, 0, -d + 1, 3, 0, -d + 3, pol); for (int x = -3; x <= 3; x++) set(l, x, 0, -d + 4, st("polished_meteorite_stairs").setValue(StairBlock.FACING, Direction.NORTH)); box(l, -1, 1, -d + 1, 1, 3, -d + 1, st("chiseled_corestone")); box(l, 0, 1, -d + 1, 0, 4, -d + 1, st("starlit_corestone_bricks")); box(l, -3, 1, -d + 1, -3, 5, -d + 1, st("brass_pillar")); box(l, 3, 1, -d + 1, 3, 5, -d + 1, st("brass_pillar"));
        for (int s : new int[]{-1, 1}) { for (int z = d + 1; z < d + 9; z++) { BlockPos p = new BlockPos(s * 3, Y, z); l.setBlockAndUpdate(p, st("meteorite_brick_wall")); } for (int z = d + 1; z < d + 9; z++) { BlockPos p = new BlockPos(s * 3, Y, z); l.setBlockAndUpdate(p, Block.updateFromNeighbourShapes(l.getBlockState(p), l, p)); } set(l, s * 3, 1, d + 4, st("starlit_twinstone_bricks")); set(l, s * 3, 1, d + 8, st("starlit_twinstone_bricks")); }
        box(l, -2, -1, d + 2, 2, -1, d + 9, st("smooth_beltrock_bricks"));
    }
}
