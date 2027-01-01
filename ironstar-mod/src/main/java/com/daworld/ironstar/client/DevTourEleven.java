package com.daworld.ironstar.client;

import com.daworld.ironstar.*;
import com.daworld.ironstar.block.Doors.*;
import com.daworld.ironstar.block.HeatBlock;
import com.daworld.ironstar.block.RuinBlocks.PumpBE;
import com.daworld.ironstar.net.Net;
import com.daworld.ironstar.ship.*;
import com.daworld.ironstar.world.*;
import net.minecraft.client.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import static com.daworld.ironstar.client.DevTour.*;

/** Development only, mode tour11: doors, the wreck, the ship from every side and with every part, its windows, its cabin, and the dark disc. */
final class DevTourEleven {
    private static BoundingBox wreck; private static UUID id; private static Vec3 up;
    private static void look(ServerPlayer p, ServerLevel l, Vec3 eye, Vec3 to) { Vec3 d = to.subtract(eye); p.teleportTo(l, eye.x, eye.y - p.getEyeHeight(), eye.z, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()))); }
    private static Ship ship(ServerPlayer p) { return id == null ? null : Yard.loaded(p.server, id); }
    private static void ship(int wait, String name, double x, double y, double z, java.util.function.Consumer<Ship> how) { at(5, () -> server(p -> { Ship s = ship(p); if (s == null) { log("NO ship"); return; } how.accept(s); Vec3 c = s.position().add(0, 3, 0); look(p, p.serverLevel(), c.add(x, y, z), c); })); at(wait, () -> shot(name)); }
    private static void build(Ship s, int a, int b, int c, int h, int m, int g) { s.part(0, a); s.part(1, b); s.part(2, c); s.dye(0, h); s.dye(1, m); s.dye(2, g); }
    static void plan(Minecraft mc) {
        boolean all = "tour11".equals(System.getProperty("ironstar.showcaseMode"));
        at(20, () -> { mc.getWindow().setWindowed(1600, 900); mc.options.guiScale().set(3); mc.options.fov().set(70); mc.options.renderDistance().set(10); mc.options.hideGui = true; mc.resizeDisplay(); });
        // the doors in the Deep Fault's colors, with a room behind them
        if (all) { at(5, () -> server(p -> { p.setGameMode(GameType.CREATIVE); ServerLevel l = p.server.overworld(); BlockPos q = new BlockPos(0, 200, 0); for (BlockPos f : BlockPos.betweenClosed(q.offset(-9, -1, -7), q.offset(9, 6, 0))) { BlockPos d = f.subtract(q); boolean e = Math.abs(d.getX()) == 9 || d.getY() == -1 || d.getY() == 6 || d.getZ() == -7 || d.getZ() == 0; l.setBlock(f, (e ? d.getY() == -1 ? Reg3b("deck_plating") : d.getY() > 3 && d.getY() < 6 && d.getZ() == 0 ? Reg3b("bellsteel_panel") : Reg3b("dark_hull") : Blocks.AIR).defaultBlockState(), 3); } for (BlockPos f : BlockPos.betweenClosed(q.offset(-10, -1, 1), q.offset(10, -1, 9))) l.setBlock(f, Reg3b("deck_plating").defaultBlockState(), 3);
                int[][] hole = {{-7, 1, 2, 0}, {-4, 2, 2, 1}, {0, 3, 3, 2}, {5, 1, 2, 0}, {6, 1, 2, 0}}; SlideDoor[] kind = {Reg11.BULKHEAD.get(), Reg11.STAR_DOOR.get(), Reg11.GREAT_DOOR.get()}; for (int[] k : hole) { SlideDoor d = kind[k[3]]; var s = d.defaultBlockState().setValue(HeatBlock.FACING, Direction.SOUTH); for (int c = 0; c < k[1]; c++) for (int r = 0; r < k[2]; r++) { BlockPos at = q.offset(k[0] + c, r, 0); l.setBlock(at, s, 2); } Direction a = SlideDoor.across(s); BlockPos base = a.getStepX() > 0 ? q.offset(k[0], 0, 0) : q.offset(k[0] + k[1] - 1, 0, 0); for (int c = 0; c < k[1]; c++) for (int r = 0; r < k[2]; r++) l.setBlock(base.relative(a, c).above(r), s.setValue(com.daworld.ironstar.block.Doors.COL, c).setValue(com.daworld.ironstar.block.Doors.ROW, r), 3); }
                l.setBlock(q.offset(3, 0, -5), Reg10.PUMP.get().defaultBlockState(), 3); ((PumpBE) l.getBlockEntity(q.offset(3, 0, -5))).cell.set(300_000); for (int x = -6; x < 8; x += 4) l.setBlock(q.offset(x, 5, -3), Blocks.SEA_LANTERN.defaultBlockState(), 3); p.getAbilities().flying = true; p.onUpdateAbilities(); look(p, l, new Vec3(.5, 202.6, 9.5), new Vec3(.5, 201.6, 0)); }));
            at(90, () -> shot("s_doors")); at(5, () -> server(p -> look(p, p.serverLevel(), new Vec3(-.4, 201.6, 3.6), new Vec3(.2, 201.2, 0)))); at(6, () -> shot("s_doors_half")); at(30, () -> shot("s_doors_open")); at(5, () -> server(p -> look(p, p.serverLevel(), new Vec3(-4.4, 201.2, -3.5), new Vec3(-2.4, 200.9, 0)))); at(40, () -> shot("s_doors_in"));
            at(5, () -> server(p -> look(p, p.serverLevel(), new Vec3(6, 201.4, 3.5), new Vec3(6, 201, 0)))); at(40, () -> shot("s_bulkhead")); at(5, () -> { server(p -> { int k = 0; for (ItemStack i : List.of(new ItemStack(Reg11.BULKHEAD.get()), new ItemStack(Reg11.STAR_DOOR.get()), new ItemStack(Reg11.GREAT_DOOR.get()), new ItemStack(Reg11.DOCK.get()), new ItemStack(Reg11.BEACON.get()), new ItemStack(Reg11.DRIVE.get()), new ItemStack(Reg11.BOUND_STAR.get()), new ItemStack(Reg11.DARK_STAR.get()))) p.getInventory().setItem(k++, i); for (Part q : Part.values()) p.getInventory().setItem(k++, new ItemStack(q.item())); for (var q : Reg11.KEYS) p.getInventory().setItem(k++, new ItemStack(q.get())); p.setGameMode(GameType.SURVIVAL); }); mc.options.hideGui = false; }); at(20, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player))); at(15, () -> shot("s_items")); at(3, () -> { mc.setScreen(null); mc.options.hideGui = true; server(p -> { p.getInventory().clearContent(); p.setGameMode(GameType.SPECTATOR); }); }); }
        // the wreck
        at(5, () -> server(p -> { p.setGameMode(GameType.SPECTATOR); p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 99999, 0, true, false)); ServerLevel l = p.server.getLevel(Belt.KEY); var h = l.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, IronStar.rl("wreck"))); var f = l.getChunkSource().getGenerator().findNearestMapStructure(l, HolderSet.direct(h), new BlockPos(0, 64, 0), 60, false); if (f == null) { log("NO wreck"); return; } wreck = l.structureManager().getStartForStructure(SectionPos.of(f.getFirst()), h.value(), l.getChunk(f.getFirst())).getBoundingBox(); log("RUIN wreck at {}", wreck); Vec3 c = Vec3.atCenterOf(wreck.getCenter()).add(0, 5, 0); look(p, l, c.add(-14, 9, -23), c); }));
        at(150, () -> shot("s_wreck")); at(5, () -> server(p -> { Vec3 c = Vec3.atCenterOf(wreck.getCenter()).add(0, 5, 0); look(p, p.serverLevel(), c.add(20, 7, -17), c.add(-2, 0, 0)); })); at(50, () -> shot("s_wreck_2")); BlockPos[] heart = new BlockPos[1];
        at(5, () -> server(p -> { ServerLevel l = p.serverLevel(); for (BlockPos q : BlockPos.betweenClosed(wreck.minX(), wreck.minY(), wreck.minZ(), wreck.maxX(), wreck.maxY(), wreck.maxZ())) if (l.getBlockState(q).is(Reg11.WRECK.get())) heart[0] = q.immutable(); look(p, l, Vec3.atCenterOf(heart[0]).add(.3, 1.4, -5.5), Vec3.atCenterOf(heart[0])); })); at(50, () -> shot("s_wreck_heart"));
        at(5, () -> { if (mc.level.getBlockEntity(heart[0]) instanceof Dock.WreckBE b) WreckScreen.open(b); mc.options.hideGui = false; }); at(20, () -> shot("s_wreck_ui")); at(3, () -> { mc.setScreen(null); mc.options.hideGui = true; server(p -> { p.setGameMode(GameType.CREATIVE); ((Dock.WreckBE) p.serverLevel().getBlockEntity(heart[0])).hand(p); p.getAbilities().flying = true; p.onUpdateAbilities(); Vec3 c = Vec3.atCenterOf(heart[0]); look(p, p.serverLevel(), c.add(-12, 9, -18), c.add(3, 2, 0)); }); });
        at(70, () -> shot("s_wreck_wakes")); at(90, () -> server(p -> { p.setGameMode(GameType.SPECTATOR); var s = p.serverLevel().getEntitiesOfClass(Ship.class, new net.minecraft.world.phys.AABB(heart[0]).inflate(60)); if (s.isEmpty()) { log("NO ship rose"); return; } id = s.get(0).getUUID(); s.get(0).charge(99_000_000); look(p, p.serverLevel(), s.get(0).position().add(-15, 8, -15), s.get(0).position().add(0, 2, 0)); })); at(20, () -> shot("s_risen"));
        // the ship, high over the plates
        at(5, () -> server(p -> { Ship s = ship(p); up = new Vec3(s.getX(), 235, s.getZ()); s.moveTo(up.x, up.y, up.z, 35, 0); look(p, p.serverLevel(), up.add(14, 7, 15), up.add(0, 3, 0)); })); ship(40, "s_ship", 15, 5, 13, s -> { }); ship(25, "s_ship_back", -14, 7, -16, s -> { }); ship(25, "s_ship_side", 20, 1, -12, s -> { }); ship(25, "s_ship_below", 9, -11, 12, s -> { }); ship(25, "s_ship_top", 1, 20, 3, s -> { });
        if (all) { ship(25, "s_parts_1", 15, 5, 13, s -> build(s, 1, 1, 1, -1, -1, -1)); ship(25, "s_parts_2", 15, 5, 13, s -> { build(s, 2, 2, 2, DyeColor.BLACK.getId(), DyeColor.ORANGE.getId(), DyeColor.RED.getId()); s.setCustomName(Component.literal("Ember Crown")); }); ship(25, "s_parts_3", 15, 5, 13, s -> build(s, 0, 2, 1, DyeColor.WHITE.getId(), -1, DyeColor.MAGENTA.getId())); ship(25, "s_parts_4", 20, 2, -10, s -> build(s, 1, 0, 2, DyeColor.GREEN.getId(), DyeColor.LIGHT_GRAY.getId(), DyeColor.LIME.getId())); }
        ship(25, "s_drive", -17, 6, -17, s -> { build(s, 0, 0, 0, -1, -1, -1); s.setCustomName(Component.literal("Farwake")); s.drive(true); s.sockets(4); });
        // in it
        at(5, () -> server(p -> { p.setGameMode(GameType.CREATIVE); Ship s = ship(p); for (int k = 0; k < 3; k++) Places.add(p, List.of("Home", "Star shards", "The big one").get(k), s.blockPosition().offset(300 * k + 200, 10 * k, -170 * k)); p.startRiding(s, true); mc.options.hideGui = false; })); at(50, () -> shot("s_seat")); at(5, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK)); at(15, () -> shot("s_flight")); at(2, () -> mc.options.keyUp.setDown(true)); at(60, () -> { shot("s_flight_2"); log("SHIP flies at {} a tick, {} from the start, {} away from the server", mc.player.getVehicle() instanceof Ship s ? s.pace : -1, mc.player.position().distanceTo(up), "?"); mc.options.keyUp.setDown(false); mc.options.setCameraType(CameraType.FIRST_PERSON); });
        at(15, () -> { if (mc.player.getVehicle() instanceof Ship s) net.neoforged.neoforge.network.PacketDistributor.sendToServer(new Net.ShipDo(s.getId(), 8, "Here")); }); at(25, () -> shot("s_window")); at(5, () -> { mc.setScreen(null); if (mc.player.getVehicle() instanceof Ship s) net.neoforged.neoforge.network.PacketDistributor.sendToServer(new Net.ShipDo(s.getId(), 0, "")); }); at(25, () -> { shot("s_hold"); mc.player.closeContainer(); });
        at(5, () -> server(p -> { if (p.getVehicle() instanceof Ship s) { log("SHIP on the server {} from the pilot", s.distanceTo(p)); Yard.enter(p, s); } })); at(80, () -> shot("s_cabin")); at(3, () -> server(p -> p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ() + 9, 180, 5))); at(20, () -> shot("s_cabin_2")); at(5, () -> server(Yard::leave)); at(60, () -> { shot("s_back"); log("SHIP after the cabin: {}", mc.player.getVehicle()); });
        // the dock
        at(5, () -> server(p -> { p.stopRiding(); Ship s = ship(p); ServerLevel l = p.serverLevel(); BlockPos q = s.blockPosition().offset(0, -8, 0); for (BlockPos f : BlockPos.betweenClosed(q.offset(-4, 0, -4), q.offset(4, 0, 4))) l.setBlock(f, Reg3b("deck_plating").defaultBlockState(), 3); l.setBlock(q.above(), Reg11.DOCK.get().defaultBlockState(), 3); var d = (Dock.DockBE) l.getBlockEntity(q.above()); d.cell.set(3_000_000); d.stock.setItem(0, new ItemStack(Items.RED_DYE, 3)); d.stock.setItem(1, new ItemStack(Part.SAILS.item())); d.stock.setItem(2, new ItemStack(Reg11.BOUND_STAR.get(), 2)); p.setGameMode(GameType.SURVIVAL); p.getAbilities().invulnerable = true; p.onUpdateAbilities(); p.teleportTo(l, q.getX() + 2.5, q.getY() + 1, q.getZ() + .5, 90, 10); })); at(50, () -> shot("s_dock")); at(3, () -> server(p -> { for (BlockPos q : BlockPos.betweenClosed(p.blockPosition().offset(-4, -2, -4), p.blockPosition().offset(4, 2, 4))) if (p.serverLevel().getBlockEntity(q) instanceof Dock.DockBE d) { d.click(p, ItemStack.EMPTY); return; } log("NO dock"); })); at(40, () -> { shot("s_dock_ui"); mc.player.closeContainer(); mc.options.hideGui = true; });
        // what hangs in the sky
        at(5, () -> server(p -> { p.setGameMode(GameType.SPECTATOR); Vec3 e = p.position().add(0, 20, 0); look(p, p.serverLevel(), e, e.add(Yard.DISC.scale(100)).add(0, 38, 0)); System.setProperty("ironstar.disc", "true"); })); for (int k = 0; k < 3; k++) { int n = k; at(20, () -> DarkDisc.told(n)); at(8, () -> shot("s_disc_" + n)); }
        at(20, () -> { log("TOUR DONE"); mc.stop(); });
    }
    private static Block Reg3b(String n) { return net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(IronStar.rl(n)); }
}
