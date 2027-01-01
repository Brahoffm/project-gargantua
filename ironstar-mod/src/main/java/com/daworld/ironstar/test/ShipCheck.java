package com.daworld.ironstar.test;

import com.daworld.ironstar.Reg11;
import com.daworld.ironstar.ship.*;
import com.daworld.ironstar.world.Belt;
import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.*;

/** The ship in the real belt, from the wreck to the jump. Goes on from where RuinsCheck ends and stops the server when it is done. */
@net.neoforged.fml.common.EventBusSubscriber(modid = com.daworld.ironstar.IronStar.MODID)
public final class ShipCheck {
    private static List<String> bad; private static BoundingBox wreck; private static MinecraftServer server; private static ServerLevel belt; private static ServerPlayer p; private static Ship s; private static int tick, step, wait, count; private static Vec3 mark; private static BlockPos heart; private static int power; private static double most; private static boolean saw; private static UUID id;
    private static void check(boolean ok, String what) { if (!ok) { bad.add(what); LogUtils.getLogger().info("SHIP wrong: {}", what); } }
    static void begin(MinecraftServer srv, List<String> into, BoundingBox at) { server = srv; bad = into; wreck = at; }
    private static void join() { CommonListenerCookie c = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "ship-check"), false); p = new ServerPlayer(server, belt, c.gameProfile(), c.clientInformation()); Connection n = new Connection(PacketFlow.SERVERBOUND); new EmbeddedChannel(n); server.getPlayerList().placeNewPlayer(n, p, c); p.setGameMode(GameType.SURVIVAL); p.getAbilities().invulnerable = true; }
    private static void next(int ticks, String what) { LogUtils.getLogger().info("SHIP {} at tick {}: {}", step, tick, what); step++; wait = ticks; count = 0; }
    @SubscribeEvent public static void tick(ServerTickEvent.Post e) {
        if (server == null) return; tick++; if (p != null) try { p.doTick(); ((ServerLevel) p.level()).getChunkSource().move(p); } catch (Throwable x) { check(false, "the player: " + x); } if (wait-- > 0) return;
        try { run(); } catch (Throwable x) { LogUtils.getLogger().error("SHIP broke", x); bad.add("step " + step + ": " + x); step = 99; wait = 0; }
        if (tick > 2600) { bad.add("took too long, at step " + step); step = 99; } if (step == 99) { LogUtils.getLogger().info("RUINS done, {} problems: {}", bad.size(), bad); MinecraftServer o = server; server = null; o.halt(false); }
    }
    private static void fly(float look, float up, boolean rise) { s.steer(1, 0, rise, false); s.fly(look, up); most = Math.max(most, s.getDeltaMovement().length()); }
    private static void run() {
        switch (step) {
            case 0 -> { belt = server.getLevel(Belt.KEY); for (BlockPos q : BlockPos.betweenClosed(wreck.minX(), wreck.minY(), wreck.minZ(), wreck.maxX(), wreck.maxY(), wreck.maxZ())) if (belt.getBlockState(q).is(Reg11.WRECK.get())) heart = q.immutable(); check(heart != null, "the wreck has no heart"); join(); p.teleportTo(belt, heart.getX() + .5, heart.getY() + 2, heart.getZ() - 3.5, 0, 0); Dock.WreckBE b = (Dock.WreckBE) belt.getBlockEntity(heart); int free = 0; for (int k = 1; k < 6; k++) if (belt.getBlockState(heart.offset(0, 0, -k)).isAir() || belt.getBlockState(heart.offset(0, 1, -k)).isAir()) free++; check(free > 3, "no way to the heart: " + free); for (Dock.Need n : Dock.needs()) p.getInventory().add(new ItemStack(n.item(), n.count())); b.hand(p); check(b.rising(), "it does not wake"); next(Dock.WreckBE.RISES + 20, "the wreck wakes"); }
            case 1 -> { var all = belt.getEntitiesOfClass(Ship.class, new net.minecraft.world.phys.AABB(heart).inflate(70)); check(all.size() == 1, "ships: " + all.size()); s = all.get(0); id = s.getUUID(); int left = 0; for (BlockPos q : BlockPos.betweenClosed(wreck.minX(), wreck.minY(), wreck.minZ(), wreck.maxX(), wreck.maxY(), wreck.maxZ())) if (belt.getBlockState(q).is(Reg11.WRECK_HULL.get()) || belt.getBlockState(q).is(Reg11.WRECK_GOLD.get())) left++; check(left == 0, left + " blocks of the wreck are left"); check(belt.noBlockCollision(s, s.getBoundingBox()), "it is stuck"); p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); s.interact(p, InteractionHand.MAIN_HAND); check(p.getVehicle() == s, "can't board"); next(5, "boarded at " + s.blockPosition()); }
            case 2 -> { check(Belt.breathes(p) && com.daworld.ironstar.world.Weight.at(p) > .9, "no air or weight aboard"); s.charge(Ship.ROOM); power = s.power(); mark = s.position(); most = 0; next(0, "starts"); }
            case 3 -> { fly(Yard.AWAY, count < 40 ? -45 : 0, count < 60); if (++count < 300) return; double d = s.position().distanceTo(mark); int used = power - s.power(); check(most > 1.25 && most < 1.7, "speed: " + most); check(d > 250, "way: " + d); check(used > d * 250 && used < d * 400 + 7000, "power: " + used + " for " + d); check(p.distanceTo(s) < 6, "the pilot is left behind"); next(0, "flew " + (int) d + " blocks for " + used + " FE, at most " + most + " a tick"); }
            case 4 -> { fly(Yard.AWAY + 180, 0, false); if (++count < 90) return; check(Belt.kept(p).getInt("ironstar_radio") == 1, "the radio says " + Belt.kept(p).getInt("ironstar_radio")); s.from = s.position().subtract(Yard.DISC.scale(Hints.FAILS + 10)); mark = s.position(); saw = false; next(0, "the radio spoke once"); }
            case 5 -> { s.charge(Ship.ROOM); fly(Yard.AWAY + 180, 0, false); saw |= s.is(Ship.TURNS); if (count == 20) check(s.is(Ship.FLICKER), "the lamps don't flicker"); if (++count < 900 && !(saw && !s.is(Ship.TURNS))) return; double f = s.position().subtract(mark).dot(Yard.DISC); check(saw, "it does not turn round"); check(!s.is(Ship.TURNS) && !s.is(Ship.DARK), "the lamps stay out"); next(1, "turned round at the edge after " + count + " ticks, " + (int) f + " blocks along"); }
            case 6 -> { check(Yard.enter(p, s), "no cabin"); check(p.level().dimension() == Yard.CABINS && p.getVehicle() == null, "not in the cabin"); BlockPos c = Yard.cabin(Yard.saw(s).cabin); check(p.level().getBlockState(c.offset(0, 1, -Yard.LONG)).is(Reg11.HATCH.get()), "no hatch"); check(p.level().noCollision(p), "in a wall"); check(Yard.aboard(p, s), "not aboard"); int holes = 0; for (BlockPos q : BlockPos.betweenClosed(c.offset(-Yard.WIDE, 0, -Yard.LONG), c.offset(Yard.WIDE, Yard.HIGH, Yard.LONG))) { BlockPos d = q.subtract(c); if ((Math.abs(d.getX()) == Yard.WIDE || Math.abs(d.getZ()) == Yard.LONG || d.getY() == 0 || d.getY() == Yard.HIGH) && p.level().getBlockState(q).isAir()) holes++; } check(holes == 0, holes + " holes in the cabin"); next(40, "in the cabin"); }
            case 7 -> { check(!Belt.airless(p.level()) && com.daworld.ironstar.world.Weight.at(p) > .99, "no air or weight in the cabin"); p.teleportTo((ServerLevel) p.level(), p.getX(), 30, p.getZ(), 0, 0); next(5, "falls out of the cabin"); }
            case 8 -> { check(p.getY() > 60, "falls out of the cabin for good"); Yard.leave(p); next(12, "leaves"); }
            case 9 -> { if (p.getVehicle() == null && ++count < 230) return; s = Yard.loaded(server, id); check(s != null && p.getVehicle() == s, "not back in the ship: " + p.level().dimension().location() + " " + p.getVehicle()); s.drive(true); s.sockets(4); s.charge(Ship.ROOM); mark = s.position().add(900, 0, -700); power = s.power(); String no = s.leap(mark); check(no == null, "no jump: " + no); next(100, "jumps"); }
            case 10 -> { check(s.position().distanceTo(mark) < 70, "the jump went to " + s.position() + " and not " + mark); check(p.getVehicle() == s, "the pilot is not there: " + p.position()); check(power - s.power() >= Ship.JUMP, "a jump for " + (power - s.power())); Yard.getOut(p); p.teleportTo(server.overworld(), 0, 120, 0, 0, 0); next(420, "jumped; now everybody leaves"); }
            case 11 -> { if (Yard.loaded(server, id) != null && ++count < 900) return; check(Yard.loaded(server, id) == null, "it stays loaded"); saw = false; s = null; p.teleportTo(belt, mark.x + 2000, 300, mark.z, 0, 0); Yard.fetch(server, id, f -> { s = f; Yard.move(f, belt, p.position()); }, () -> saw = true); next(210, "called from far away"); }
            case 12 -> { check(s != null && !saw, "it is not found again"); if (s != null) { check(s.distanceTo(p) < 120, "it does not come: " + s.position() + ", " + p.position()); int n = 0; for (Entity f : belt.getAllEntities()) if (f instanceof Ship) n++; check(n == 1, n + " ships now"); check(s.drive() && s.sockets() == 4, "it lost its drive"); } check(Hints.stage(p) == 0, "stage"); step = 98; next(0, "done"); }
            default -> step = 99;
        }
    }
}
