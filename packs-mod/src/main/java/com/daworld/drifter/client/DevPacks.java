package com.daworld.drifter.client;

import com.daworld.drifter.*;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Development only, -PdwShowcase=drifterpacks:packs: every window, the bags on stands and in the hand, and the real clicks of a player. */
final class DevPacks {
    private record Step(int delay, Runnable run) { }
    private static final List<Step> STEPS = new ArrayList<>(); private static int at, left = 60, idle; private static boolean made; private static int x, y, z;
    static void init() { if (!Boolean.getBoolean("drifterpacks.showcase")) return; plan(); NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick(Minecraft.getInstance())); }
    private static void at(int wait, Runnable r) { STEPS.add(new Step(wait, r)); }
    private static void shot(String n) { Minecraft mc = Minecraft.getInstance(); net.minecraft.client.Screenshot.grab(mc.gameDirectory, "packs_" + n + ".png", mc.getMainRenderTarget(), m -> Drifter.LOG.info("tour: {}", m.getString())); }
    private static void server(Consumer<ServerPlayer> r) { Minecraft mc = Minecraft.getInstance(); var s = mc.getSingleplayerServer(); s.execute(() -> r.accept(s.getPlayerList().getPlayer(mc.player.getUUID()))); }
    private static Item item(String id) { Item i = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id.contains(":") ? id : "minecraft:" + id)); if (i == Items.AIR) Drifter.LOG.error("tour: no item {}", id); return i; }

    private static void tick(Minecraft mc) {
        if (mc.level == null) { if (++idle > 1200) { Drifter.LOG.error("tour: no world opened"); mc.stop(); } if (made || mc.getOverlay() != null || mc.screen == null || idle < 100 || mc.getLevelSource().levelExists("showcase")) return; made = true; mc.options.onboardAccessibility = false; mc.createWorldOpenFlows().createFreshLevel("showcase", new LevelSettings("showcase", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT), new WorldOptions(1, false, false), r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), new TitleScreen()); return; }
        if (mc.player == null) return; mc.options.pauseOnLostFocus = false; mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE); mc.getToasts().clear(); if (mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) mc.setScreen(null);
        if (at >= STEPS.size() || --left > 0) return; try { STEPS.get(at).run.run(); } catch (RuntimeException e) { Drifter.LOG.error("tour: step " + at, e); } if (++at < STEPS.size()) left = STEPS.get(at).delay;
    }

    private static final String[] THINGS = "raw_iron raw_copper raw_gold coal redstone lapis_lazuli diamond emerald quartz ironstar:abyssite ironstar:star_shard ironstar:fault_shard ironstar:coreglass ironstar:nightsteel_ingot ironstar:tidesteel_ingot ironstar:beltium_ingot ironstar:faultsteel_ingot bread cooked_beef golden_apple arrow ender_pearl blaze_rod bone string gunpowder leather nether_star".split(" ");
    private static final String[][] RACK = {{"feed_plug_1"}, {"xp_plug_1"}, {"xp_plug_1", "feed_plug_1"}, {"xp_plug_1"}, {"xp_plug_1", "feed_plug_1", "refill_plug"}, {"xp_plug_1", "feed_plug_1"}, {"xp_plug_3", "feed_plug_1", "refill_plug"}, {"tank_plug_2", "xp_plug_3", "feed_plug_1", "refill_plug"}, {"tank_plug_4", "xp_plug_3", "feed_plug_3", "refill_plug"}, {"xp_plug_3", "feed_plug_3", "refill_plug", "trash_plug"}};
    private static final String[] CORE = {null, null, null, null, null, "light_singularity_2", "tidal_singularity_5", "living_singularity_4", "soul_singularity_5", "cosmic_black_hole"};
    private static ItemStack full(ServerPlayer p, Tier t) {
        ItemStack s = new ItemStack(Drifter.pack(t)); if (t.power > 0) s.set(Drifter.POWER.get(), t.power * 7 / 10); Store st = Store.of(p.server, s); int k = t.ordinal(), n = 0; for (String q : RACK[k]) st.plugs[n++] = new ItemStack(item("drifterpacks:" + q)); if (CORE[k] != null) st.core(new ItemStack(item("starwrought:" + CORE[k])));
        for (int i = 0; i < Math.min(THINGS.length, 12 + k * 4); i++) { ItemStack q = new ItemStack(item(THINGS[k < 5 && THINGS[i].contains(":") ? i % 9 : i])); int most = st.most(q); st.setItem(i, q.copyWithCount(i % 4 == 0 ? most : 1 + (i * 7919) % most)); } if (t.slots() > 100) st.setItem(t.slots() - 1, new ItemStack(Items.CAKE));
        st.xp = 5000; if (st.tankCount() == 2) { st.handler(0).fill(new FluidStack(Fluids.WATER, st.tankSize(0) * 8 / 10), IFluidHandler.FluidAction.EXECUTE); st.handler(1).fill(new FluidStack(Fluids.LAVA, st.tankSize(1) / 2), IFluidHandler.FluidAction.EXECUTE); } else if (st.tankCount() == 3) { st.handler(1).fill(new FluidStack(Fluids.LAVA, st.tankSize(1) * 8 / 10), IFluidHandler.FluidAction.EXECUTE); st.handler(2).fill(new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse("ironstar:crude_oil")), st.tankSize(2) / 2), IFluidHandler.FluidAction.EXECUTE); }
        return s;
    }
    private static PackScreen win() { return (PackScreen) Minecraft.getInstance().screen; }
    /** puts the pointer at a place in the window (nothing else moves it, as the game isn't in front) */
    private static void mouse(double gx, double gy) {
        Minecraft mc = Minecraft.getInstance(); var w = mc.getWindow(); try { for (var e : new Object[][]{{"xpos", (win().getGuiLeft() + gx) * w.getScreenWidth() / w.getGuiScaledWidth()}, {"ypos", (win().getGuiTop() + gy) * w.getScreenHeight() / w.getGuiScaledHeight()}}) { var f = mc.mouseHandler.getClass().getDeclaredField((String) e[0]); f.setAccessible(true); f.setDouble(mc.mouseHandler, (double) e[1]); } } catch (ReflectiveOperationException e) { Drifter.LOG.error("tour: mouse", e); }
    }
    private static void press(double gx, double gy) { mouse(gx, gy); double a = win().getGuiLeft() + gx, b = win().getGuiTop() + gy; win().mouseClicked(a, b, 0); win().mouseReleased(a, b, 0); }
    private static void expect(String what, Object want, Object got) { if (want.equals(got)) Drifter.LOG.info("tour: ok {} ({})", what, got); else Drifter.LOG.error("tour: WRONG {}: wanted {}, got {}", what, want, got); }

    /** opens the guide book at a chapter (its window belongs to IronStar, so this goes by name) */
    private static void guide(String id) {
        try { Class<?> k = Class.forName("com.daworld.ironstar.client.GuideScreen"); var all = k.getDeclaredMethod("chapters"); all.setAccessible(true); int n = 0; for (Object o : (List<?>) all.invoke(null)) { var m = o.getClass().getDeclaredMethod("id"); m.setAccessible(true); if (id.equals(m.invoke(o))) break; n++; } for (String s : new String[]{"chapter", "page"}) { var f = k.getDeclaredField(s); f.setAccessible(true); f.setInt(null, s.equals("page") ? 0 : n); } var c = k.getDeclaredConstructor(); c.setAccessible(true); Minecraft.getInstance().setScreen((net.minecraft.client.gui.screens.Screen) c.newInstance()); }
        catch (ReflectiveOperationException e) { Drifter.LOG.error("tour: guide", e); }
    }

    private static void plan() {
        Minecraft mc = Minecraft.getInstance();
        at(60, () -> server(p -> { p.setGameMode(GameType.CREATIVE); p.serverLevel().setDayTime(6000); p.serverLevel().setWeatherParameters(6000, 0, false, false); x = p.getBlockX(); y = p.getBlockY(); z = p.getBlockZ(); p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Entity.class, p.getBoundingBox().inflate(40), e -> e != p).forEach(net.minecraft.world.entity.Entity::discard); p.getInventory().clearContent();
            for (int i = 0; i < 10; i++) { ArmorStand a = new ArmorStand(EntityType.ARMOR_STAND, p.serverLevel()); a.moveTo(x + (i % 5 - 2) * 1.6 + .5, y + (i / 5) * 2.4, z + 5, 0, 0); a.setYBodyRot(0); a.setNoGravity(true); a.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Drifter.pack(Tier.ALL[i]))); p.serverLevel().addFreshEntity(a); } p.teleportTo(p.serverLevel(), x + .5, y + .9, z, 0, 0); p.getAbilities().flying = true; p.onUpdateAbilities(); }));
        at(5, () -> { mc.getWindow().setWindowed(1440, 900); mc.options.guiScale().set(3); mc.resizeDisplay(); mc.options.hideGui = true; mc.options.setCameraType(CameraType.FIRST_PERSON); }); at(40, () -> shot("bags_day")); at(2, () -> server(p -> p.serverLevel().setDayTime(18000))); at(30, () -> shot("bags_night")); at(2, () -> server(p -> { p.serverLevel().setDayTime(6000); p.teleportTo(p.serverLevel(), x + 4.2, y + 2.6, z + 2.9, 0, 8); })); at(30, () -> shot("bag_black_hole"));
        at(2, () -> server(p -> { p.teleportTo(p.serverLevel(), x + .5, y, z - 6, 180, 0); p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Drifter.pack(Tier.BELTIUM))); })); at(5, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK)); at(30, () -> shot("worn")); at(2, () -> server(p -> p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Drifter.pack(Tier.BLACK_HOLE))))); at(30, () -> shot("worn_black_hole"));
        at(2, () -> { mc.options.setCameraType(CameraType.FIRST_PERSON); mc.options.hideGui = false; server(p -> { p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY); for (int i = 0; i < 9; i++) p.getInventory().setItem(i, new ItemStack(Drifter.pack(Tier.ALL[i]))); p.getInventory().setItem(9, new ItemStack(Drifter.pack(Tier.BLACK_HOLE))); for (int i = 0; i < 12; i++) p.getInventory().setItem(10 + i, new ItemStack(Drifter.PLUGS.get(i).get())); p.getInventory().selected = 4; }); }); at(20, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), true))); at(20, () -> shot("items")); at(2, () -> mc.setScreen(null));
        for (Tier t : Tier.ALL) { at(5, () -> server(p -> { p.closeContainer(); p.setGameMode(GameType.SURVIVAL); p.getInventory().clearContent(); ItemStack s = full(p, t); p.getInventory().setItem(8, s); p.getInventory().setItem(0, new ItemStack(Items.DIAMOND_SWORD)); p.getInventory().setItem(1, new ItemStack(Items.COOKED_BEEF, 28)); PackItem.open(p, s); })); at(25, () -> mouse(-40, 5)); at(3, () -> shot("menu_" + (t.ordinal() + 1 < 10 ? "0" : "") + (t.ordinal() + 1) + "_" + t.id)); }
        // the last one stays open: a player's own clicks, over the network
        at(5, () -> mouse(118 + 9, 31 + 9)); at(3, () -> shot("tip_item")); at(2, () -> mouse(57 + 37, 68 + 37)); at(3, () -> shot("tip_core")); at(2, () -> mouse(60, 170)); at(3, () -> shot("tip_pull")); at(2, () -> { expect("slots", 540, win().getMenu().store.capacity()); press(118 + 9, 31 + 9); }); at(8, () -> { expect("on the pointer", 64, win().getMenu().getCarried().getCount()); press(118 + 9, 31 + 9); }); at(8, () -> expect("put back", true, win().getMenu().getCarried().isEmpty()));
        at(2, () -> { double a = win().getGuiLeft() + 150, b = win().getGuiTop() + 60; for (int i = 0; i < 100; i++) win().mouseScrolled(a, b, 0, -1); mouse(-40, 5); }); at(4, () -> shot("scrolled")); at(2, () -> { double a = win().getGuiLeft() + 150, b = win().getGuiTop() + 60; for (int i = 0; i < 100; i++) win().mouseScrolled(a, b, 0, 1); });
        at(2, () -> { press(300, 17); for (char c : "ingot".toCharArray()) win().charTyped(c, 0); }); at(5, () -> { expect("found", 4L, win().getMenu().slots.stream().filter(s -> s.index < win().getMenu().room && s.isActive()).count()); mouse(-40, 5); }); at(3, () -> shot("search")); at(2, () -> { ((net.minecraft.client.gui.components.EditBox) win().children().get(0)).setValue(""); press(60, 153); }); at(8, () -> { expect("sorted, same number of stacks", 29, win().getMenu().store.used()); expect("pull", true, win().getMenu().state.getBoolean("pull")); press(60, 170); }); at(8, () -> { expect("pull off", false, win().getMenu().state.getBoolean("pull")); press(60, 187); }); at(6, () -> { mouse(-40, 5); shot("says"); });
        at(4, () -> { var b = win(); press(118 + 34 + 252 - 96 + 10, 244 - 85 - 10); }); at(10, () -> expect("levels taken out", 5, mc.player.experienceLevel)); at(4, () -> shot("after"));
        for (int i = 0; i < 12; i++) { int n = i; at(3, () -> shot("move_" + (n < 10 ? "0" : "") + n)); }
        // worn in the Curios slot, and through death and back
        at(5, () -> server(p -> { p.closeContainer(); p.getInventory().clearContent(); ItemStack s = full(p, Tier.FAULTSTEEL); p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, s); p.setShiftKeyDown(true); s.use(p.level(), p, net.minecraft.world.InteractionHand.MAIN_HAND); p.setShiftKeyDown(false); expect("worn with Curios", Drifter.curios(), !(p.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof PackItem) && !Powers.find(p, null).isEmpty()); PackItem.open(p, Powers.find(p, null)); }));
        at(15, () -> { expect("opened from the back", true, mc.screen instanceof PackScreen); mc.player.closeContainer(); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); mc.options.hideGui = true; }); at(15, () -> { shot("worn_curios"); server(p -> { p.getInventory().add(new ItemStack(Items.STICK)); p.kill(); expect("sticks kept at death", 0, p.getInventory().countItem(Items.STICK)); expect("sticks on the ground", 1, p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(5), i -> i.getItem().is(Items.STICK)).stream().mapToInt(i -> i.getItem().getCount()).sum()); }); }); at(20, () -> { mc.player.respawn(); mc.setScreen(null); });
        at(40, () -> server(p -> { ItemStack s = Powers.find(p, null); expect("the bound pack after death", Drifter.pack(Tier.FAULTSTEEL), s.getItem()); expect("nothing lost in it", 28 + 1, s.isEmpty() ? 0 : Store.of(p.server, s).used()); expect("how many packs", 1L, p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(60), i -> i.getItem().getItem() instanceof PackItem).size() + 1L); }));
        // over the mech suit, from behind and from the side
        for (int k : new int[]{0, 1}) { at(5, () -> server(p -> { p.closeContainer(); p.setGameMode(GameType.CREATIVE); p.getInventory().clearContent(); for (var i : BuiltInRegistries.ITEM) { var n = BuiltInRegistries.ITEM.getKey(i); if (n.getNamespace().equals("ironstar") && n.getPath().startsWith("goliath") && i instanceof net.minecraft.world.item.ArmorItem a && p.getItemBySlot(a.getEquipmentSlot()).isEmpty()) p.setItemSlot(a.getEquipmentSlot(), new ItemStack(i)); } com.daworld.drifter.compat.Curios.find(p, q -> true).shrink(1); ItemStack q = new ItemStack(Drifter.pack(k == 0 ? Tier.BLACK_HOLE : Tier.TIDESTEEL)); p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, q); p.setShiftKeyDown(true); q.use(p.level(), p, net.minecraft.world.InteractionHand.OFF_HAND); p.setShiftKeyDown(false); p.teleportTo(p.serverLevel(), x + .5, y, z - 12, 180, 0); }));
            at(20, () -> { mc.options.hideGui = true; mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); mc.player.setYBodyRot(180 + k * 60); mc.player.yBodyRotO = 180 + k * 60; }); at(2, () -> shot("suit_" + k)); }
        // smaller screens: full HD at the largest size, and the window Minecraft starts with
        for (int[] q : new int[][]{{960, 540}, {854, 480}}) for (Tier t : new Tier[]{Tier.FAULTSTEEL, Tier.BLACK_HOLE}) { at(5, () -> { mc.options.hideGui = false; mc.options.setCameraType(CameraType.FIRST_PERSON); mc.getWindow().setWindowed(q[0], q[1]); mc.options.guiScale().set(2); mc.resizeDisplay(); server(p -> { p.closeContainer(); p.getInventory().clearContent(); ItemStack s = full(p, t); p.getInventory().setItem(8, s); PackItem.open(p, s); }); }); at(25, () -> mouse(-20, 5)); at(3, () -> shot("small_" + q[0] + "_" + t.id)); }
        at(5, () -> { mc.player.closeContainer(); mc.getWindow().setWindowed(1440, 900); mc.options.guiScale().set(3); mc.resizeDisplay(); });
        for (String c : new String[]{"start", "ours", "plugs", "cores"}) { at(5, () -> { mc.options.hideGui = false; mc.options.setCameraType(CameraType.FIRST_PERSON); guide("drifterpacks:" + c); }); at(12, () -> shot("guide_" + c)); }
        at(3, () -> mc.setScreen(null));
        at(10, () -> { Drifter.LOG.info("tour: done"); mc.stop(); });
    }
}
