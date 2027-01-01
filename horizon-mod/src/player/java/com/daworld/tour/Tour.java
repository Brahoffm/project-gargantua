package com.daworld.tour;

import com.daworld.hollowvoid.menu.Hub;
import com.daworld.hollowvoid.merchant.*;
import com.daworld.hollowvoid.rift.HollowRift;
import com.daworld.vault.bank.Banker;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import java.util.*;
import java.util.function.Consumer;

/** Not part of the mod: ./gradlew runPlayer -PdwJar=<the finished jar> plays that jar by itself in a fresh survival world with nothing but this mod. The Esc menu, the Merchant, the Hollow and back, a banker, the guide, and what can't be obtained. */
@Mod(value = "horizontour", dist = Dist.CLIENT)
public final class Tour {
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();
    static final List<String> OURS = List.of("starwrought", "drifterpacks", "conjunction", "starnexus", "ironstar", "stellarores", "starhewn", "starhold", "startouched", "stararmory", "stellarmobs", "dwquests", "dwvault");
    private record Step(int after, Runnable job) { }
    private static final Deque<Step> STEPS = new ArrayDeque<>(); private static int wait, since, bad; private static boolean made, planned; private static volatile boolean busy; private static volatile Vec3 was = Vec3.ZERO;
    public Tour() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            Minecraft mc = Minecraft.getInstance(); if (mc.player == null || mc.level == null) { world(mc); return; }
            mc.options.pauseOnLostFocus = false; mc.getToasts().clear(); if (!planned) { planned = true; if (Boolean.getBoolean("tour.look")) look(mc); else plan(mc); } if (busy) return;
            Step s = STEPS.peek(); if (s != null && ++since >= s.after) { STEPS.poll(); since = 0; try { s.job.run(); } catch (Throwable x) { bad++; LOG.error("TOUR step failed", x); } }
        });
    }
    private static void world(Minecraft mc) {
        if (made || mc.getOverlay() != null || mc.screen == null || ++wait < 60) return; made = true; mc.options.onboardAccessibility = false;
        mc.createWorldOpenFlows().createFreshLevel("solo", new LevelSettings("solo", GameType.SURVIVAL, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT), new WorldOptions(20261227L, true, false), r -> r.registryOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.NORMAL).value().createWorldDimensions(), mc.screen);
    }
    private static void at(int after, Runnable r) { STEPS.add(new Step(after, r)); }
    private static void log(String s, Object... a) { LOG.info("TOUR " + s, a); }
    private static void ok(boolean b, String what) { if (!b) bad++; log("{} {}", b ? "ok" : "WRONG", what); }
    private static void server(Consumer<ServerPlayer> job) { Minecraft mc = Minecraft.getInstance(); var srv = mc.getSingleplayerServer(); busy = true; srv.execute(() -> { try { job.accept(srv.getPlayerList().getPlayer(mc.player.getUUID())); } catch (Throwable x) { bad++; LOG.error("TOUR step failed", x); } busy = false; }); }
    private static void shot(String n) { Minecraft mc = Minecraft.getInstance(); Screenshot.grab(mc.gameDirectory, "hz_" + n + ".png", mc.getMainRenderTarget(), m -> { }); }
    private static net.minecraft.world.item.Item item(String id) { return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)); }

    /** the suits, the armor and the ship, whose models the mods read from files of their own */
    private static void look(Minecraft mc) {
        at(60, () -> server(p -> { p.setGameMode(GameType.CREATIVE); p.getAbilities().flying = true; p.onUpdateAbilities(); var l = p.serverLevel(); l.setDayTime(5000); l.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, p.server); l.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, p.server); int x0 = p.getBlockX(), z0 = p.getBlockZ(); was = new Vec3(x0 + .5, 201, z0 + .5);
            for (int x = -9; x <= 9; x++) for (int z = -5; z <= 9; z++) l.setBlock(new BlockPos(x0 + x, 200, z0 + z), net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState(), 2);
            int k = 0; for (var tier : com.daworld.ironstar.item.Goliath.Tier.values()) { var a = new net.minecraft.world.entity.decoration.ArmorStand(l, x0 + .5 + (k++ - 2.5) * 2, 201, z0 + 3.5); a.setYRot(180); for (int i = 0; i < 4; i++) { ItemStack q = new ItemStack(com.daworld.ironstar.Reg8.piece(tier, i)); a.setItemSlot(com.daworld.ironstar.Reg8.TYPES[i].getSlot(), q); } l.addFreshEntity(a); }
            for (String set : SETS.keySet()) { var a = new net.minecraft.world.entity.decoration.ArmorStand(l, x0 + .5 + (k++ - 7.5) * 3, 201, z0 - 3.5); a.setYRot(0); for (String piece : SETS.get(set)) { ItemStack q = new ItemStack(item("stararmory:" + set + piece)); if (q.isEmpty()) { ok(false, "no " + set + piece); continue; } a.setItemSlot(((net.minecraft.world.item.Equipable) q.getItem()).getEquipmentSlot(), q); } l.addFreshEntity(a); }
            p.teleportTo(l, was.x, 201, was.z - 2.2, 0, 4); }));
        at(80, () -> { mc.options.hideGui = true; mc.options.fov().set(70); }); at(5, () -> shot("suits")); at(5, () -> server(p -> p.teleportTo(p.serverLevel(), was.x, 201, was.z + 2.2, 180, 4))); at(30, () -> shot("armor"));
        at(5, () -> server(p -> { var l = p.server.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, ResourceLocation.parse("ironstar:shattered_belt"))); for (var c : com.daworld.startouched.ship.ShipPlan.cells(net.minecraft.world.level.block.Rotation.NONE, 'b', 0, 0)) { ok(!c.state().isAir(), "ship"); break; }
            int n = 0; for (int cx = -6; cx <= 6; cx++) for (int cz = -6; cz <= 6; cz++) for (var c : com.daworld.startouched.ship.ShipPlan.cells(net.minecraft.world.level.block.Rotation.NONE, 'b', cx, cz)) { l.setBlock(c.at().offset(8, 230, 8), c.state(), 2 | 16); n++; } log("ok the ship has {} blocks", n); p.teleportTo(l, 8, 262, 98, 180, 18); p.getAbilities().flying = true; p.onUpdateAbilities(); }));
        at(160, () -> shot("ship")); at(10, () -> log("DONE, {} wrong", bad)); at(10, mc::stop);
    }
    private static final Map<String, List<String>> SETS = new LinkedHashMap<>(); static { for (String s : List.of("tide", "belt", "fault", "omni")) SETS.put(s, List.of("_helmet", "_chestplate", "_leggings", "_boots")); }
    private static void plan(Minecraft mc) {
        at(60, () -> { ok(!Hub.here, "no spawn island here"); ok(!Hub.wares.isEmpty() && !Hub.wares.contains("mantle"), "wares " + Hub.wares); mc.pauseGame(false); });
        at(20, () -> { ok(mc.screen instanceof PauseScreen, "Minecraft's own Esc menu: " + mc.screen); shot("esc"); mc.setScreen(null); });
        at(5, () -> server(p -> { p.setGameMode(GameType.CREATIVE); MerchantVisits.startVisit(p.server, MerchantData.today()); var m = MerchantVisits.merchant(p.server); ok(m != null, "the Merchant is here"); var l = p.serverLevel(); BlockPos b = m.blockPosition();
            ok(l.getBlockState(b).isAir() && !l.getBlockState(b.below()).isAir(), "he stands on open ground at " + b.toShortString()); Vec3 f = Vec3.directionFromRotation(0, m.getYRot()); p.teleportTo(l, m.getX() + f.x * 3.4, m.getY() + .2, m.getZ() + f.z * 3.4, m.getYRot() + 180, 2); }));
        at(50, () -> shot("merchant")); at(5, () -> server(p -> MerchantShop.talk(p, MerchantVisits.merchant(p.server)))); at(40, () -> { ok(mc.screen instanceof com.daworld.hollowvoid.client.MerchantScreen, "his window"); shot("wares"); mc.setScreen(null); });
        at(5, () -> server(p -> { was = p.position(); p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("dwquests:hollow_mark"))); }));
        at(10, () -> mc.options.keyUse.setDown(true)); at(55, () -> mc.options.keyUse.setDown(false));
        at(160, () -> server(p -> { ok(p.level().dimension() == HollowRift.DIM, "in the Hollow: " + p.level().dimension().location()); ok(!p.serverLevel().getBlockState(new BlockPos(0, 64, 0)).isAir(), "its arena is built"); ok(p.getMainHandItem().getCount() == 1, "the Mark is kept"); p.teleportTo(p.serverLevel(), .5, 78, -30, 0, 22); p.getAbilities().flying = true; p.onUpdateAbilities(); }));
        at(60, () -> { mc.options.hideGui = true; }); at(5, () -> shot("hollow")); at(5, () -> { mc.options.hideGui = false; server(p -> p.teleportTo(p.serverLevel(), .5, 68, -40.5, 0, 0)); });
        at(40, () -> server(p -> ok(p.level().dimension() == Level.OVERWORLD && p.position().distanceTo(was) < 2, "back where the Mark was used: " + p.position() + " from " + was)));
        at(5, () -> server(p -> { p.setGameMode(GameType.CREATIVE); var l = p.serverLevel(); BlockPos b = MerchantVisits.ground(l, p.blockPosition().offset(8, 0, 8)).below(); p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("dwvault:nyx_contract")));
            var r = p.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.upFromBottomCenterOf(b, 1), net.minecraft.core.Direction.UP, b, false))); var n = l.getEntitiesOfClass(Banker.class, new AABB(b).inflate(4)); ok(n.size() == 1, "Nyx came: " + r);
            Vec3 f = Vec3.directionFromRotation(0, n.getFirst().getYRot()); p.teleportTo(l, n.getFirst().getX() + f.x * 3.2, n.getFirst().getY() + .3, n.getFirst().getZ() + f.z * 3.2, n.getFirst().getYRot() + 180, 4); }));
        at(40, () -> shot("nyx")); at(5, () -> server(p -> com.daworld.vault.bank.BankMenu.open(p, true, p.position()))); at(40, () -> { ok(mc.screen instanceof com.daworld.vault.client.BankScreen, "her bank"); shot("bank"); mc.player.closeContainer(); });
        at(5, () -> com.daworld.ironstar.client.GuideScreen.open()); at(20, () -> { shot("guide"); com.daworld.ironstar.client.GuideScreen.openBook("dwquests"); }); at(20, () -> { shot("guide_hollow"); mc.setScreen(null); });
        at(5, () -> server(p -> { var l = p.serverLevel(); p.setGameMode(GameType.CREATIVE); p.getAbilities().flying = true; p.onUpdateAbilities(); BlockPos b = new BlockPos(p.getBlockX(), 220, p.getBlockZ()), c = b.offset(6, 0, 3); nexus = b; for (int x = -4; x <= 9; x++) for (int z = 0; z <= 8; z++) l.setBlockAndUpdate(b.offset(x, -1, z), net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState());
            p.teleportTo(l, b.getX() + 1.5, 220, b.getZ() + 5.5, 180, 0); l.setBlockAndUpdate(c, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState()); ((net.minecraft.world.level.block.entity.ChestBlockEntity) l.getBlockEntity(c)).setItem(0, new ItemStack(item("minecraft:oak_log"), 64)); use(p, "starnexus:controller", b.below(), net.minecraft.core.Direction.UP);
            var h = com.daworld.nexus.Hubs.at(l, b); ok(h != null, "a Nexus where its controller was placed"); ok(com.daworld.nexus.ControllerBE.change(l, h, 3, 0) == null, "its tower goes up"); h.energy = h.maxEnergy(); }));
        at(120, () -> server(p -> { var h = com.daworld.nexus.Hubs.at(p.serverLevel(), nexus); h.energy = h.maxEnergy(); use(p, "starnexus:dock", nexus.offset(6, 0, 3), net.minecraft.core.Direction.UP); ok(h.links.size() == 1, "the dock found its Nexus"); }));
        at(60, () -> server(p -> { var h = com.daworld.nexus.Hubs.at(p.serverLevel(), nexus); ok(h.count(com.daworld.nexus.Key.of(item("minecraft:oak_log"))) == 64, "it sees the logs in the chest"); var no = h.order(com.daworld.nexus.Key.of(item("minecraft:chest")), 2); ok(no == null, "an order for chests: " + (no == null ? "taken" : no.getString())); com.daworld.nexus.NexusMenu.open(p, h); }));
        at(80, () -> { ok(mc.screen instanceof com.daworld.nexus.client.NexusScreen, "its desk is open"); shot("nexus_desk"); }); at(5, () -> server(p -> { var h = com.daworld.nexus.Hubs.at(p.serverLevel(), nexus); long n = h.count(com.daworld.nexus.Key.of(item("minecraft:chest"))); ok(n == 2, "the ordered chests are there: " + n); p.closeContainer(); p.teleportTo(p.serverLevel(), nexus.getX() + 12, 232, nexus.getZ() + 26, 155, 14); }));
        // the Assembly Hall and its Rune Pod
        at(5, () -> server(p -> { var l = p.serverLevel(); var h = com.daworld.nexus.Hubs.at(l, nexus); desk = nexus.offset(0, 0, 40); h.energy = h.maxEnergy(); for (int x = -2; x <= 2; x++) l.setBlockAndUpdate(desk.offset(x, -1, 0), net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState()); p.teleportTo(l, desk.getX() + .5, 220, desk.getZ() + 3.5, 180, 0); }));
        at(20, () -> server(p -> { var h = com.daworld.nexus.Hubs.at(p.serverLevel(), nexus); use(p, "starnexus:hall", desk.below(), net.minecraft.core.Direction.UP); ok(com.daworld.nexus.Hall.at(p.serverLevel(), desk) == h, "the hall's desk found its Nexus"); var no = com.daworld.nexus.HallBE.change(p.serverLevel(), h, 2); ok(no == null, "the hall goes up " + (no == null ? "" : no.getString())); no = com.daworld.nexus.HallBE.pod(p.serverLevel(), h, 1); ok(no == null, "its Rune Pod too " + (no == null ? "" : no.getString())); h.hall.machines.add(item("minecraft:furnace")); h.hall.changed(); h.vault.insert(com.daworld.nexus.Key.of(item("minecraft:raw_iron")), 64, false); }));
        at(120, () -> server(p -> { var h = com.daworld.nexus.Hubs.at(p.serverLevel(), nexus); h.energy = h.maxEnergy(); var no = h.order(com.daworld.nexus.Key.of(item("minecraft:iron_block")), 2); ok(no == null && h.jobs.size() == 1, "an order for the hall " + (no == null ? "" : no.getString())); com.daworld.nexus.HallMenu.open(p, h); }));
        at(20, () -> { ok(mc.screen instanceof com.daworld.nexus.client.HallScreen, "the hall's window is open"); shot("hall_window"); }); at(5, () -> { mc.setScreen(null); mc.options.hideGui = true; server(p -> p.teleportTo(p.serverLevel(), desk.getX() + 18, 226, desk.getZ() + 12, 140, 15)); }); at(40, () -> shot("hall")); at(400, () -> server(p -> { var h = com.daworld.nexus.Hubs.at(p.serverLevel(), nexus); long n = h.count(com.daworld.nexus.Key.of(item("minecraft:iron_block"))); ok(n == 2, "raw iron became blocks in the hall: " + n); p.teleportTo(p.serverLevel(), nexus.getX() + 12, 232, nexus.getZ() + 26, 155, 14); }));
        at(60, () -> { mc.options.hideGui = true; }); at(5, () -> shot("nexus")); at(5, () -> { mc.options.hideGui = false; com.daworld.ironstar.client.GuideScreen.openBook("starnexus"); }); at(20, () -> { shot("guide_nexus"); mc.setScreen(null); });
        at(5, () -> server(Tour::loose));
        at(10, () -> mc.setScreen(new net.neoforged.neoforge.client.gui.ModListScreen(mc.screen))); at(30, () -> { shot("mods"); log("DONE, {} wrong", bad); }); at(20, mc::stop);
    }
    private static BlockPos nexus = BlockPos.ZERO, desk = BlockPos.ZERO;
    private static void use(ServerPlayer p, String id, BlockPos on, net.minecraft.core.Direction side) { ItemStack s = new ItemStack(item(id)); p.setItemInHand(InteractionHand.MAIN_HAND, s); p.gameMode.useItemOn(p, p.serverLevel(), s, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(on).add(Vec3.atLowerCornerOf(side.getNormal()).scale(.5)), side, on, false)); }
    /** what of ours no recipe makes, no loot table names, and is in a creative tab all the same */
    private static void loose(ServerPlayer p) {
        Set<ResourceLocation> have = new HashSet<>(); var rm = p.server.getRecipeManager();
        for (var r : rm.getRecipes()) try { var s = r.value().getResultItem(p.registryAccess()); if (!s.isEmpty()) have.add(BuiltInRegistries.ITEM.getKey(s.getItem())); var j = net.minecraft.world.item.crafting.Recipe.CODEC.encodeStart(p.registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE), r.value()).result(); j.ifPresent(q -> find(q.toString(), have)); } catch (Throwable ignored) { }
        for (String f : new String[]{"loot_table", "loot_modifiers"}) p.server.getResourceManager().listResources(f, x -> x.getPath().endsWith(".json")).values().forEach(x -> { try (var in = x.openAsReader()) { find(in.lines().reduce("", (a, b) -> a + b), have); } catch (Exception ignored) { } });
        Set<ResourceLocation> shown = new TreeSet<>(); net.minecraft.world.item.CreativeModeTabs.tryRebuildTabContents(p.level().enabledFeatures(), false, p.registryAccess()); for (var t : BuiltInRegistries.CREATIVE_MODE_TAB) for (var s : t.getDisplayItems()) { var k = BuiltInRegistries.ITEM.getKey(s.getItem()); if (OURS.contains(k.getNamespace()) || k.getNamespace().equals("starlinks")) shown.add(k); }
        int all = shown.size(); shown.removeAll(have); log("{} of our items shown, {} with no recipe or loot: {}", all, shown.size(), shown);
        Map<String, Integer> empty = new TreeMap<>(); for (var r : rm.getRecipes()) if (OURS.contains(r.id().getNamespace()) && !r.value().isSpecial() && r.value().getIngredients().stream().anyMatch(i -> !i.isEmpty() && i.hasNoItems())) empty.merge(r.id().toString(), 1, Integer::sum); log("{} recipes of ours ask for something that isn't there: {}", empty.size(), empty.keySet());
        ok(empty.isEmpty(), "every recipe can be made");
    }
    private static final java.util.regex.Pattern ID = java.util.regex.Pattern.compile("\"([a-z0-9_]+:[a-z0-9_/]+)\"");
    private static void find(String s, Set<ResourceLocation> to) { var m = ID.matcher(s); while (m.find()) if (OURS.contains(m.group(1).substring(0, m.group(1).indexOf(':')))) to.add(ResourceLocation.parse(m.group(1))); }
}
