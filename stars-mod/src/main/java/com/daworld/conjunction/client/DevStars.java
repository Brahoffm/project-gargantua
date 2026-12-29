package com.daworld.conjunction.client;

import com.daworld.conjunction.*;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Development only, -PdwShowcase=conjunction:stars: galaxies of every size, the collider at work, every window, and the real clicks of a player. */
final class DevStars {
    private record Step(int delay, Runnable run) { }
    private static final List<Step> STEPS = new ArrayList<>(); private static int at, left = 60, idle; private static boolean made; private static int x, y, z; private static BlockPos small, mid, big, col;
    static void init() { if (!Boolean.getBoolean("conjunction.showcase")) return; plan(); NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick(Minecraft.getInstance())); }
    private static void at(int wait, Runnable r) { STEPS.add(new Step(wait, r)); }
    private static void shot(String n) { Minecraft mc = Minecraft.getInstance(); net.minecraft.client.Screenshot.grab(mc.gameDirectory, "stars_" + n + ".png", mc.getMainRenderTarget(), m -> Conjunction.LOG.info("tour: {}", m.getString())); }
    private static void server(Consumer<ServerPlayer> r) { Minecraft mc = Minecraft.getInstance(); var s = mc.getSingleplayerServer(); s.execute(() -> { try { r.accept(s.getPlayerList().getPlayer(mc.player.getUUID())); } catch (RuntimeException e) { Conjunction.LOG.error("tour: server", e); } }); }
    private static void expect(String what, Object want, Object got) { if (want.equals(got)) Conjunction.LOG.info("tour: ok {} ({})", what, got); else Conjunction.LOG.error("tour: WRONG {}: wanted {}, got {}", what, want, got); }

    private static void tick(Minecraft mc) {
        if (mc.level == null) {
            if (++idle > 1200) { Conjunction.LOG.error("tour: no world opened"); mc.stop(); } if (made || mc.getOverlay() != null || mc.screen == null || idle < 100 || mc.getLevelSource().levelExists("showcase")) return; made = true; mc.options.onboardAccessibility = false;
            mc.createWorldOpenFlows().createFreshLevel("showcase", new LevelSettings("showcase", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT), new WorldOptions(7, false, false), a -> a.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), new TitleScreen()); return;
        }
        if (mc.player == null) return; mc.options.pauseOnLostFocus = false; mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE); mc.getToasts().clear(); if (mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) mc.setScreen(null);
        if (at >= STEPS.size() || --left > 0) return; try { STEPS.get(at).run.run(); } catch (RuntimeException e) { Conjunction.LOG.error("tour: step " + at, e); } if (++at < STEPS.size()) left = STEPS.get(at).delay;
    }
    private static HeartScreen win() { return (HeartScreen) Minecraft.getInstance().screen; }
    /** puts the pointer at a place in the window (nothing else moves it, as the game isn't in front) */
    private static void mouse(double gx, double gy) {
        Minecraft mc = Minecraft.getInstance(); var w = mc.getWindow(); var s = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) mc.screen;
        try { for (var e : new Object[][]{{"xpos", (s.getGuiLeft() + gx) * w.getScreenWidth() / w.getGuiScaledWidth()}, {"ypos", (s.getGuiTop() + gy) * w.getScreenHeight() / w.getGuiScaledHeight()}}) { var f = mc.mouseHandler.getClass().getDeclaredField((String) e[0]); f.setAccessible(true); f.setDouble(mc.mouseHandler, (double) e[1]); } } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }
    private static void press(double gx, double gy, int b) { mouse(gx, gy); double a = win().getGuiLeft() + gx, c = win().getGuiTop() + gy; win().mouseClicked(a, c, b); win().mouseReleased(a, c, b); }
    private static void guide(String id, int page) {
        try { Class<?> k = Class.forName("com.daworld.ironstar.client.GuideScreen"); var all = k.getDeclaredMethod("chapters"); all.setAccessible(true); int n = 0; for (Object o : (List<?>) all.invoke(null)) { var m = o.getClass().getDeclaredMethod("id"); m.setAccessible(true); if (id.equals(m.invoke(o))) break; n++; } int[] v = {n, page}; int j = 0; for (String s : new String[]{"chapter", "page"}) { var f = k.getDeclaredField(s); f.setAccessible(true); f.setInt(null, v[j++]); } var c = k.getDeclaredConstructor(); c.setAccessible(true); Minecraft.getInstance().setScreen((net.minecraft.client.gui.screens.Screen) c.newInstance()); }
        catch (ReflectiveOperationException e) { Conjunction.LOG.error("tour: guide", e); }
    }
    private static final String[] SHOW = "iron gold diamond redstone emerald copper lapis iridium tide verdant beltium faultsteel prism inferno frost amethyst geode ender eclipse wanderer harvest spore deep relic terra umbrite wishing echo netherite stardust ruby sapphire uranium".split(" ");
    private static HeartBE galaxy(ServerPlayer p, BlockPos at, int orbits) {
        var l = p.serverLevel(); for (int n = 0; n < 24; n++) l.setBlockAndUpdate(HeartBE.tile(at, n), Conjunction.TILE.get().defaultBlockState()); l.setBlockAndUpdate(at, Conjunction.HEART.get().defaultBlockState()); HeartBE h = (HeartBE) l.getBlockEntity(at); h.orbits = orbits; h.formed = true; h.missing = 0; int k = 0;
        for (int i = 0; i < HeartBE.STARS && h.open(i); i++) { while (Kinds.of(SHOW[k % SHOW.length]) == null) k++; h.stars.setItem(i, Star.stack(new Star(SHOW[k++ % SHOW.length], orbits == 1 ? 1 : 1 + (i * 5 + i / 6) % 6, 0, ""))); h.grown[i] = .35 + (i * 37 % 60) / 100.; } h.stars.setChanged(); return h;
    }
    private static void look(double px, double py, double pz, float yaw, float pitch) { server(p -> { p.getAbilities().flying = true; p.onUpdateAbilities(); p.teleportTo(p.serverLevel(), px, py, pz, yaw, pitch); }); }
    private static void open(BlockPos b) { server(p -> p.serverLevel().getBlockState(b).useWithoutItem(p.serverLevel(), p, new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(b), net.minecraft.core.Direction.UP, b, false))); }

    private static void plan() {
        Minecraft mc = Minecraft.getInstance();
        at(60, () -> { mc.getWindow().setWindowed(1440, 900); mc.options.guiScale().set(3); mc.resizeDisplay(); mc.options.hideGui = true; server(p -> { p.setGameMode(GameType.CREATIVE); var l = p.serverLevel(); l.setDayTime(6000); l.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, p.server); l.setWeatherParameters(6000, 0, false, false); x = p.getBlockX(); y = p.getBlockY(); z = p.getBlockZ(); l.getEntitiesOfClass(Entity.class, p.getBoundingBox().inflate(40), e -> e != p).forEach(Entity::discard); p.getInventory().clearContent();
            small = new BlockPos(x - 8, y, z + 9); mid = new BlockPos(x, y, z + 9); big = new BlockPos(x + 8, y, z + 9); col = new BlockPos(x, y, z - 6); galaxy(p, small, 1); galaxy(p, mid, 2); galaxy(p, big, 3); l.setBlockAndUpdate(col, Conjunction.COLLIDER.get().defaultBlockState()); }); });
        at(20, () -> look(x + .5, y + 4, z - 3, 0, 12)); at(40, () -> shot("three_day")); at(2, () -> server(p -> p.serverLevel().setDayTime(18000))); at(30, () -> shot("three_night")); at(2, () -> look(x + 8.5, y + 2.6, z + 3.4, 0, 3)); at(30, () -> shot("full_near")); at(12, () -> shot("full_near2")); at(2, () -> look(x + 8.5, y + 8.5, z + 5.5, 0, 62)); at(30, () -> shot("full_above")); at(2, () -> look(x - 7.5, y + 3.2, z + 5.7, 0, 38)); at(30, () -> shot("small_near"));
        // one flare, step by step
        at(2, () -> server(p -> { HeartBE h = (HeartBE) p.serverLevel().getBlockEntity(small); for (int i = 0; i < 4; i++) h.grown[i] = new double[]{.08, .25, .5, .9993}[i]; h.stars.setChanged(); })); for (int i = 0; i < 8; i++) { int n = i; at(5, () -> shot("flare_" + n)); }
        // the collider
        at(2, () -> look(x + .5, y + .6, z - 4, 180, 32)); at(5, () -> server(p -> ((ColliderBE) p.serverLevel().getBlockEntity(col)).c.setItem(0, new ItemStack(Items.IRON_INGOT, 64)))); at(20, () -> shot("collider_rest")); at(2, () -> server(p -> ((ColliderBE) p.serverLevel().getBlockEntity(col)).c.setItem(1, new ItemStack(Conjunction.CATALYSTS.get(0).get())))); for (int i = 0; i < 7; i++) { int n = i; at(11, () -> shot("collide_" + n)); }
        at(2, () -> { mc.options.hideGui = false; open(col); }); at(8, () -> { mouse(-60, 5); shot("collider_menu"); }); at(60, () -> server(p -> p.closeContainer()));
        // the heart's window
        at(5, () -> server(p -> { p.setGameMode(GameType.SURVIVAL); HeartBE h = (HeartBE) p.serverLevel().getBlockEntity(big); for (int t = 0; t < 72000 * 2; t += 200) h.grow(200); p.teleportTo(p.serverLevel(), x + 8.5, y + 1, z + 7, 0, 30); p.getInventory().setItem(0, new ItemStack(Items.BUCKET, 3)); p.getInventory().setItem(1, Star.stack("iron", 2)); p.getInventory().setItem(2, Star.stack(new Star("gold", 3, 0, "diamond"))); for (int i = 0; i < 6; i++) p.getInventory().setItem(3 + i, i < 4 ? Star.stack("iron", i + 3) : new ItemStack(Conjunction.CATALYSTS.get(i).get())); p.getInventory().setItem(12, new ItemStack(Conjunction.ORBIT_2.get())); p.getInventory().setItem(13, new ItemStack(Conjunction.ORBIT_3.get())); for (int i = 0; i < 4; i++) p.getInventory().setItem(14 + i, new ItemStack(Conjunction.CATALYSTS.get(i).get())); }));
        at(5, () -> open(big)); at(20, () -> { mouse(-60, 5); }); at(3, () -> shot("menu_all")); at(2, () -> { int[] q = HeartMenu.place(12); press(q[0] + 8, q[1] + 8, 1); mouse(-60, 5); }); at(6, () -> shot("menu_prism")); at(2, () -> press(183 + 5 * 18 + 8, 107 + 74 + 8, 0)); at(10, () -> { expect("picked over the network", 5, Star.of(win().getMenu().slots.get(12).getItem()).pick()); shot("menu_picked"); });
        at(2, () -> { ItemStack s = win().getMenu().shed().getFirst(); press(167 + 8, 22 + 8, 0); }); at(10, () -> { expect("on the pointer", 64, win().getMenu().getCarried().getCount()); press(8 + 5, 164 + 5 + 36, 0); }); at(5, () -> mouse(167 + 27, 22 + 8)); at(3, () -> shot("menu_tip"));
        at(2, () -> { expect("pointer empty again", true, win().getMenu().getCarried().isEmpty()); press(8 + 8, 222 + 8, 0); }); at(8, () -> press(335, 60, 0)); at(10, () -> { expect("a bucket filled", 1, mc.player.getInventory().countItem(Items.WATER_BUCKET) + (win().getMenu().getCarried().is(Items.WATER_BUCKET) ? 1 : 0)); press(8 + 5 * 18, 200 + 5, 0); });
        // a Quasar and its supernova
        at(5, () -> server(p -> { HeartBE h = (HeartBE) p.serverLevel().getBlockEntity(big); h.stars.setItem(0, Star.stack("gold", 6)); h.grown[0] = .8; h.shone[0] = 3; h.stars.setChanged(); })); at(5, () -> { int[] q = HeartMenu.place(0); press(q[0] + 8, q[1] + 8, 1); mouse(183 + 120, 107 + 48); }); at(6, () -> shot("menu_quasar")); at(2, () -> press(183 + 120, 107 + 48, 0)); at(4, () -> press(183 + 120, 107 + 48, 0)); at(8, () -> { expect("the Quasar is gone", true, win().getMenu().slots.get(0).getItem().isEmpty()); mc.options.hideGui = true; mc.player.closeContainer(); }); at(2, () -> look(x + 8.5, y + 3, z + 1.5, 0, 0)); at(4, () -> server(p -> { HeartBE h = (HeartBE) p.serverLevel().getBlockEntity(big); h.stars.setItem(0, Star.stack("gold", 6)); h.shone[0] = 3; h.nova(0); })); at(6, () -> shot("nova_0")); at(10, () -> shot("nova_1"));
        // small windows, and a heart without its floor
        at(5, () -> { mc.options.hideGui = false; mc.getWindow().setWindowed(854, 480); mc.options.guiScale().set(2); mc.resizeDisplay(); server(p -> p.teleportTo(p.serverLevel(), x + 8.5, y + 1, z + 7, 0, 30)); open(big); }); at(15, () -> { mouse(-20, 5); shot("menu_smallest"); }); at(5, () -> { mc.player.closeContainer(); mc.getWindow().setWindowed(1440, 900); mc.options.guiScale().set(3); mc.resizeDisplay(); });
        at(5, () -> server(p -> { for (int i = 0; i < 9; i++) p.serverLevel().setBlockAndUpdate(HeartBE.tile(small, i), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()); p.teleportTo(p.serverLevel(), x - 7.5, y + 1, z + 5.5, 0, 25); })); at(30, () -> shot("missing")); at(2, () -> open(small)); at(10, () -> { mouse(-60, 5); shot("menu_missing"); }); at(5, () -> server(p -> p.closeContainer()));
        // in the hand, and in the book
        at(5, () -> server(p -> { p.setItemInHand(InteractionHand.MAIN_HAND, Star.stack("diamond", 4)); p.teleportTo(p.serverLevel(), x + .5, y, z - 1, 180, 5); })); at(20, () -> shot("hand"));
        for (boolean b : new boolean[]{true, false}) { at(5, () -> { try { var f = Class.forName("com.daworld.ironstar.client.GuideScreen").getDeclaredField("jei"); f.setAccessible(true); @SuppressWarnings("unchecked") var j = (java.util.function.BiConsumer<ItemStack, Boolean>) f.get(null); j.accept(b ? Star.stack("diamond", 1) : new ItemStack(Items.QUARTZ), true); } catch (ReflectiveOperationException e) { Conjunction.LOG.error("tour: jei", e); } }); at(15, () -> shot(b ? "jei_make" : "jei_gives")); at(2, () -> mc.setScreen(null)); }
        for (String c : new String[]{"start", "grow", "world", "wonder"}) { at(5, () -> guide("conjunction:" + c, 0)); at(12, () -> shot("guide_" + c)); } at(3, () -> mc.setScreen(null)); at(10, () -> { Conjunction.LOG.info("tour: done"); mc.stop(); });
    }
}
