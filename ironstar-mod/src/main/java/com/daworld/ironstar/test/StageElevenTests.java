package com.daworld.ironstar.test;

import com.daworld.ironstar.*;
import com.daworld.ironstar.block.Doors.*;
import com.daworld.ironstar.block.HeatBlock;
import com.daworld.ironstar.block.RuinBlocks.PumpBE;
import com.daworld.ironstar.ship.*;
import com.daworld.ironstar.world.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;

import java.util.*;

import static com.daworld.ironstar.test.StageOneTests.*;

/** Headless checks of the airtight doors and of the ship, as far as the flat test world can show them. What needs the real belt is in ShipCheck. */
@GameTestHolder(IronStar.MODID)
@PrefixGameTestTemplate(false)
public final class StageElevenTests {
    private static final BlockPos O = new BlockPos(2, 2, 2);
    /** a stone wall from west to east with a hole in it */
    private static void wall(GameTestHelper h, int z, int x0, int x1, int top, int hx, int w, int high) { for (int x = x0; x <= x1; x++) for (int y = 2; y <= top; y++) h.setBlock(new BlockPos(x, y, z), x >= hx && x < hx + w && y >= 3 && y < 3 + high ? Blocks.AIR : Blocks.STONE); }
    /** as a player would, standing south of it and clicking this block of the hole */
    private static void hang(GameTestHelper h, ServerPlayer p, Item door, BlockPos hole) { ItemStack i = new ItemStack(door); BlockPos a = h.absolutePos(hole); p.moveTo(a.getX() + .5, a.getY(), a.getZ() + 3.5, 180, 0); p.setItemInHand(InteractionHand.MAIN_HAND, i); var c = new BlockPlaceContext(h.getLevel(), p, InteractionHand.MAIN_HAND, i, new BlockHitResult(Vec3.atCenterOf(a), Direction.UP, a, false)); var r = ((BlockItem) door).place(c); check(h, r.consumesAction(), "the door can't be placed: " + r); }
    private static DoorBE door(GameTestHelper h, BlockPos p) { var s = h.getBlockState(p); check(h, s.getBlock() instanceof SlideDoor, "no door at " + p + ": " + s); BlockPos a = h.absolutePos(p); return ((SlideDoor) s.getBlock()).main(h.getLevel(), a, s); }

    /** every door finds its hole from any block of it, is one thing, and gives one item back */
    @GameTest(template = "arena") public static void doorsFitTheirHoles(GameTestHelper h) {
        ServerPlayer p = player(h); var all = List.of(Reg11.BULKHEAD, Reg11.STAR_DOOR, Reg11.GREAT_DOOR);
        for (var b : all) { SlideDoor d = b.get(); for (int c = 0; c < d.wide; c++) for (int r = 0; r < d.high; r++) {
            wall(h, 6, 2, 10, 7, 5, d.wide, d.high); hang(h, p, b.get().asItem(), new BlockPos(5 + c, 3 + r, 6)); for (int x = 0; x < d.wide; x++) for (int y = 0; y < d.high; y++) check(h, h.getBlockState(new BlockPos(5 + x, 3 + y, 6)).is(d), d + " does not fill its hole from " + c + ", " + r);
            check(h, door(h, new BlockPos(5, 3, 6)) != null && door(h, new BlockPos(5, 3, 6)) == door(h, new BlockPos(4 + d.wide, 2 + d.high, 6)), "one door, two minds"); h.getLevel().destroyBlock(h.absolutePos(new BlockPos(5 + c, 3 + r, 6)), true, p); for (int x = 0; x < d.wide; x++) for (int y = 0; y < d.high; y++) check(h, h.getBlockState(new BlockPos(5 + x, 3 + y, 6)).isAir(), "a piece of " + d + " is left");
            var items = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(h.absolutePos(new BlockPos(6, 4, 6))).inflate(6)); int n = items.stream().filter(e -> e.getItem().is(b.get().asItem())).mapToInt(e -> e.getItem().getCount()).sum(); eq(h, 1, n, "items from " + d); items.forEach(net.minecraft.world.entity.Entity::discard); } }
        h.succeed();
    }
    /** a closed room with one door of each kind: shut it is tight; a Star Door stays tight while it is open, a Bulkhead Door held open does not */
    private static BlockPos room(GameTestHelper h, Item door, int w, int high) { for (BlockPos q : BlockPos.betweenClosed(O, O.offset(7, 5, 6))) { BlockPos d = q.subtract(O); boolean e = d.getX() % 7 == 0 || d.getZ() % 6 == 0 || d.getY() % 5 == 0; h.setBlock(q, e ? Blocks.STONE : Blocks.AIR); } for (int x = 0; x < w; x++) for (int y = 0; y < high; y++) h.setBlock(O.offset(3 + x, 1 + y, 6), Blocks.AIR); ServerPlayer who = player(h); hang(h, who, door, O.offset(3, 1, 6)); BlockPos away = h.absolutePos(O.offset(5, 1, 1)); who.moveTo(away.getX() + .5, away.getY(), away.getZ() + .5); BlockPos pump = O.offset(1, 1, 1); h.setBlock(pump, Reg10.PUMP.get()); PumpBE b = h.getBlockEntity(pump); b.cell.set(200_000); return pump; }
    @GameTest(template = "arena", timeoutTicks = 500) public static void bulkheadHoldsAir(GameTestHelper h) {
        room(h, Reg11.BULKHEAD.get().asItem(), 1, 2); DoorBE d = door(h, O.offset(3, 1, 6)); ServerPlayer p = player(h); BlockPos in = h.absolutePos(O.offset(5, 1, 3)); p.moveTo(in.getX() + .5, in.getY(), in.getZ() + .5);
        h.runAfterDelay(40, () -> { check(h, Belt.breathes(p), "no air behind a shut Bulkhead Door"); d.press(p); }); h.runAfterDelay(50, () -> check(h, d.open() && Belt.breathes(p), "it does not open, or the air is gone at once")); h.runAfterDelay(150, () -> { check(h, !d.open(), "it does not shut by itself"); check(h, Belt.breathes(p), "no air after one went through"); h.setBlock(O.offset(3, 1, 7), Blocks.REDSTONE_BLOCK); });
        h.runAfterDelay(430, () -> { check(h, d.open(), "redstone does not hold it open"); check(h, !Belt.breathes(p), "air in a room whose door is held open"); h.succeed(); });
    }
    @GameTest(template = "arena", timeoutTicks = 400) public static void starDoorHoldsAir(GameTestHelper h) {
        room(h, Reg11.STAR_DOOR.get().asItem(), 2, 2); DoorBE d = door(h, O.offset(3, 1, 6)); ServerPlayer p = player(h); BlockPos in = h.absolutePos(O.offset(3, 1, 5)); p.moveTo(in.getX() + 1, in.getY(), in.getZ() + .5); d.owner = p.getUUID(); var z = EntityType.ZOMBIE.create(h.getLevel());
        h.runAfterDelay(40, () -> { check(h, d.open(), "it does not open for somebody in front of it"); var s = h.getBlockState(O.offset(3, 1, 6)); BlockPos a = h.absolutePos(O.offset(3, 1, 6)); check(h, s.getCollisionShape(h.getLevel(), a, net.minecraft.world.phys.shapes.CollisionContext.of(p)).isEmpty(), "the film stops people"); check(h, !s.getCollisionShape(h.getLevel(), a, net.minecraft.world.phys.shapes.CollisionContext.of(z)).isEmpty(), "the film lets a zombie in"); });
        h.runAfterDelay(300, () -> { check(h, d.open() && Belt.breathes(p), "no air behind the film"); d.press(p); p.setShiftKeyDown(true); d.press(p); eq(h, DoorBE.TEAM, d.mode(), "mode"); d.press(p); eq(h, DoorBE.SIGNAL, d.mode(), "mode"); p.setShiftKeyDown(false); }); h.runAfterDelay(390, () -> { check(h, !d.open(), "it opens for people although it listens to redstone only"); h.succeed(); });
    }
    @GameTest(template = "arena", timeoutTicks = 400) public static void airlock(GameTestHelper h) {
        room(h, Reg11.BULKHEAD.get().asItem(), 1, 2); for (int z = 7; z < 12; z++) for (int x = 2; x < 7; x++) for (int y = 2; y < 7; y++) { boolean e = x == 2 || x == 6 || y == 2 || y == 6 || z == 11; h.setBlock(O.offset(x - 1, y - 2, z), e ? Blocks.STONE : Blocks.AIR); } h.setBlock(O.offset(3, 1, 11), Blocks.AIR); h.setBlock(O.offset(3, 2, 11), Blocks.AIR); ServerPlayer p = player(h); hang(h, p, Reg11.BULKHEAD.get().asItem(), O.offset(3, 1, 11));
        DoorBE a = door(h, O.offset(3, 1, 6)), b = door(h, O.offset(3, 1, 11)); BlockPos far = h.absolutePos(O.offset(5, 1, 3)); a.owner = b.owner = p.getUUID(); a.link(p); b.link(p); check(h, b.getBlockPos().equals(a.mate()) && a.getBlockPos().equals(b.mate()), "not linked"); ServerPlayer q = player(h); b.link(q); check(h, a.mate() != null, "a stranger parts them"); p.moveTo(far.getX() + .5, far.getY(), far.getZ() + .5); BlockPos mid = h.absolutePos(O.offset(3, 1, 9)); q.moveTo(far.getX() + .5, far.getY(), far.getZ() + 1.5);
        boolean[] seen = new boolean[3]; h.onEachTick(() -> { if (a.open() && b.open()) h.fail("both doors of the airlock are open"); seen[0] |= a.open(); seen[1] |= b.open(); });
        h.runAfterDelay(50, () -> { a.press(p); b.press(p); }); h.runAfterDelay(60, () -> check(h, a.open() ^ b.open(), "neither opens, or both")); h.runAfterDelay(250, () -> { check(h, seen[0] && seen[1], "one of them never opened: " + seen[0] + seen[1]); q.moveTo(mid.getX() + .5, mid.getY(), mid.getZ() + .5); });
        h.runAfterDelay(300, () -> { check(h, Belt.airAt(h.getLevel(), Vec3.atCenterOf(mid)), "no air in the chamber"); h.setBlock(O.offset(3, 1, 11), Blocks.AIR); check(h, a.mate() == null, "linked to a door that is gone"); h.succeed(); });
    }

    // ---- the ship
    private static Ship ship(GameTestHelper h, Player owner) { Ship s = new Ship(Reg11.SHIP_ENTITY.get(), h.getLevel()); BlockPos a = h.absolutePos(new BlockPos(8, 8, 8)); s.owner = owner == null ? null : owner.getUUID(); s.moveTo(a.getX() + .5, a.getY(), a.getZ() + .5, 0, 0); h.getLevel().addFreshEntity(s); return s; }
    @GameTest(template = "arena") public static void sixSeats(GameTestHelper h) {
        ServerPlayer p = player(h), q = player(h); Ship s = ship(h, p); q.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); s.interact(q, InteractionHand.MAIN_HAND); check(h, q.getVehicle() == null, "a stranger boards"); s.open(true); s.interact(p, InteractionHand.MAIN_HAND); List<ServerPlayer> all = new ArrayList<>(List.of(p)); for (int k = 0; k < 6; k++) { ServerPlayer r = player(h); s.interact(r, InteractionHand.MAIN_HAND); all.add(r); }
        eq(h, 6, s.getPassengers().size(), "people aboard"); check(h, all.get(6).getVehicle() == null, "a seventh seat"); check(h, s.getControllingPassenger() == p, "who flies"); Set<Vec3> at = new HashSet<>(); for (var e : s.getPassengers()) { s.positionRider(e); at.add(e.position()); check(h, e.distanceTo(s) < 6, "a seat far away"); } eq(h, 6, at.size(), "different seats");
        p.setShiftKeyDown(true); p.stopRiding(); check(h, p.getVehicle() == s, "sinking throws people out"); Yard.getOut(p); check(h, p.getVehicle() == null, "no way out"); check(h, h.getLevel().noCollision(p), "set down in a wall"); s.hurt(h.getLevel().damageSources().playerAttack(p), 1000); check(h, !s.isRemoved(), "it can be broken"); all.forEach(Yard::getOut); s.discard(); h.succeed();
    }
    @GameTest(template = "arena") public static void dock(GameTestHelper h) {
        ServerPlayer p = player(h); Ship s = ship(h, p); h.setBlock(new BlockPos(3, 2, 3), Reg11.DOCK.get()); Dock.DockBE d = h.getBlockEntity(new BlockPos(3, 2, 3)); d.cell.set(3_000_000); h.runAfterDelay(45, () -> {
            check(h, d.ship() == s, "the dock does not see the ship"); check(h, s.power() > 300_000, "it does not charge: " + s.power()); for (Part q : Part.values()) check(h, q.item() != Items.AIR && Dock.DockBE.fits(new ItemStack(q.item())) && Reg11.partOf(q.item()) == q, "part " + q);
            check(h, !d.press(p, Part.STONES.ordinal(), ""), "a part for nothing"); d.stock.setItem(0, new ItemStack(Part.STONES.item())); check(h, d.press(p, Part.STONES.ordinal(), "") && s.around() == Part.STONES && s.pages() == 2, "the stones don't go on"); check(h, d.stock.getItem(0).is(Part.RINGS.item()) || d.stock.countItem(Part.RINGS.item()) == 1, "the rings are gone"); s.hold[1].setItem(5, new ItemStack(Items.DIRT)); check(h, !d.press(p, Part.RINGS.ordinal(), ""), "the hold spills"); s.hold[1].clearContent(); check(h, d.press(p, Part.RINGS.ordinal(), "") && s.pages() == 1, "back to rings");
            for (Part q : List.of(Part.STORAGE, Part.BATTERY, Part.BUNKS)) p.getInventory().add(new ItemStack(q.item())); check(h, d.press(p, Part.STORAGE.ordinal(), "") && d.press(p, Part.BATTERY.ordinal(), "") && !d.press(p, Part.BUNKS.ordinal(), ""), "two extras"); eq(h, Ship.ROOM + Ship.BIGGER, s.room(), "room with a battery"); check(h, d.press(p, Part.STORAGE.ordinal(), "") && d.press(p, Part.BUNKS.ordinal(), "") && s.has(Part.BUNKS) && s.has(Part.BATTERY), "a place that was free");
            p.getInventory().add(new ItemStack(Items.RED_DYE)); check(h, d.press(p, Dock.HULL + DyeColor.RED.getId(), "") && s.dye(0) == DyeColor.RED.getId() && s.dye(1) == -1 && p.getInventory().countItem(Items.RED_DYE) == 0, "red"); check(h, !d.press(p, Dock.GLOW + 3, ""), "a dye for nothing"); check(h, d.press(p, Dock.HULL + 16, "") && s.dye(0) == -1, "as it was");
            check(h, !d.press(p, Dock.SOCKET, ""), "a star without a drive"); p.getInventory().add(new ItemStack(Reg11.DRIVE.get())); check(h, d.press(p, Dock.DRIVE, "") && s.drive(), "the drive"); p.getInventory().add(new ItemStack(Reg11.BOUND_STAR.get(), 6)); for (int k = 1; k < 5; k++) check(h, d.press(p, Dock.SOCKET, "") && s.sockets() == k, "star " + k); check(h, !d.press(p, Dock.SOCKET, ""), "the fifth socket takes a star"); eq(h, 2, p.getInventory().countItem(Reg11.BOUND_STAR.get()), "stars left"); p.getInventory().add(new ItemStack(Reg11.DARK_STAR.get())); check(h, !d.press(p, Dock.SOCKET, "") && p.getInventory().countItem(Reg11.DARK_STAR.get()) == 1, "the dark star is taken");
            check(h, "only_belt".equals(s.leap(Vec3.ZERO)), "it jumps outside the belt"); d.press(p, Dock.NAME, "  Ada's Hope, the second of that name  "); eq(h, 24, s.getCustomName().getString().length(), "a name that is too long"); ServerPlayer q = player(h); q.getInventory().add(new ItemStack(Items.BLUE_DYE)); check(h, !d.press(q, Dock.METAL + DyeColor.BLUE.getId(), ""), "a stranger paints it");
            // all of it is still there after it was saved
            s.stow(new ItemStack(Items.DIAMOND, 7)); CompoundTag t = new CompoundTag(); check(h, s.save(t), "not saved"); Ship c = (Ship) EntityType.create(t, h.getLevel()).orElseThrow(); check(h, c.drive() && c.sockets() == 4 && c.has(Part.BUNKS) && c.has(Part.BATTERY) && p.getUUID().equals(c.owner) && c.power() == s.power() && c.hold[0].countItem(Items.DIAMOND) == 7 && s.getUUID().equals(c.getUUID()) && c.hasCustomName(), "what was saved is not what was there");
            check(h, d.press(p, Dock.DRIVE, "") && !s.drive() && d.stock.countItem(Reg11.BOUND_STAR.get()) + p.getInventory().countItem(Reg11.BOUND_STAR.get()) == 6, "stars are lost with the drive"); s.discard(); h.succeed(); });
    }
    /** the way it flies: only in the belt; elsewhere it stands still, and nobody gets a free lift */
    @GameTest(template = "arena") public static void onlyInTheBelt(GameTestHelper h) { ServerPlayer p = player(h); Ship s = ship(h, p); s.charge(1_000_000); p.startRiding(s, true); Vec3 was = s.position(); s.steer(1, 0, true, false); for (int k = 0; k < 20; k++) s.fly(0, 0); check(h, s.position().equals(was), "it flies here"); s.discard(); h.succeed(); }
    @GameTest(template = "arena", timeoutTicks = 260) public static void theWreckWakes(GameTestHelper h) {
        ServerPlayer p = player(h); h.setBlock(new BlockPos(8, 3, 8), Reg11.WRECK.get()); for (int k = 0; k < 5; k++) { h.setBlock(new BlockPos(6 + k, 3, 10), Reg11.WRECK_HULL.get()); h.setBlock(new BlockPos(6 + k, 4, 10), Reg11.WRECK_GOLD.get()); } h.setBlock(new BlockPos(6, 5, 10), Blocks.STONE); Dock.WreckBE b = h.getBlockEntity(new BlockPos(8, 3, 8));
        for (Dock.Need n : Dock.needs()) check(h, n.item() != Items.AIR, "a part that does not exist"); eq(h, 0, b.hand(p), "handed in nothing"); Dock.Need a = Dock.needs()[0]; p.getInventory().add(new ItemStack(a.item(), a.count() + 10)); eq(h, a.count(), b.hand(p), "handed in"); eq(h, 10, p.getInventory().countItem(a.item()), "left over"); check(h, !b.rising(), "too soon"); for (Dock.Need n : Dock.needs()) p.getInventory().add(new ItemStack(n.item(), n.count())); b.hand(p); check(h, b.rising(), "it does not wake");
        h.runAfterDelay(Dock.WreckBE.RISES + 20, () -> { var all = h.getLevel().getEntitiesOfClass(Ship.class, new AABB(h.absolutePos(new BlockPos(8, 8, 8))).inflate(30), s -> p.getUUID().equals(s.owner)); eq(h, 1, all.size(), "ships"); Ship s = all.get(0); check(h, s.prow() == Part.MOON && s.heart() == Part.STAR && s.around() == Part.RINGS && s.power() == Ship.ROOM / 4, "the first ship"); for (int k = 0; k < 5; k++) check(h, h.getBlockState(new BlockPos(6 + k, 3, 10)).isAir() && h.getBlockState(new BlockPos(6 + k, 4, 10)).isAir(), "some of the wreck is left"); check(h, h.getBlockState(new BlockPos(6, 5, 10)).is(Blocks.STONE), "it takes the rock with it"); check(h, h.getLevel().noBlockCollision(s, s.getBoundingBox()), "it is stuck"); s.discard(); h.succeed(); });
    }
    @GameTest(template = "arena") public static void beacon(GameTestHelper h) {
        ServerPlayer p = player(h), q = player(h); Ship s = ship(h, p); ItemStack i = new ItemStack(Reg11.BEACON.get()); q.setItemInHand(InteractionHand.MAIN_HAND, i); s.interact(q, InteractionHand.MAIN_HAND); check(h, !i.has(Reg11.SHIP.get()), "a stranger binds it"); p.setItemInHand(InteractionHand.MAIN_HAND, i); s.interact(p, InteractionHand.MAIN_HAND); check(h, s.getUUID().equals(i.get(Reg11.SHIP.get())) && p.getVehicle() == null, "not bound"); Yard.Rec r = Yard.saw(s), o = Yard.saw(ship(h, q)); check(h, r.cabin != o.cabin, "two ships share a cabin"); check(h, Yard.loaded(h.getLevel().getServer(), s.getUUID()) == s, "not found"); s.discard(); h.succeed();
    }
    private static void grant(ServerPlayer p, String id) { var a = p.server.getAdvancements().get(net.minecraft.resources.ResourceLocation.parse(id)); if (a == null) throw new IllegalStateException(id); for (String c : p.getAdvancements().getOrStartProgress(a).getRemainingCriteria()) p.getAdvancements().award(a, c); }
    /** the dark disc grows when the three giants are done, and again after the Undermaw */
    @GameTest(template = "arena") public static void theDiscGrows(GameTestHelper h) { ServerPlayer p = player(h); eq(h, 0, Hints.stage(p), "at first"); grant(p, "ironstar:leviathan"); grant(p, "ironstar:worldeater"); eq(h, 0, Hints.stage(p), "after two"); grant(p, "ironstar:faultbreaker"); eq(h, 1, Hints.stage(p), "after three"); grant(p, "stellarmobs:undermaw"); eq(h, 2, Hints.stage(p), "after the Undermaw"); h.succeed(); }
    @GameTest(template = "arena") public static void fivePieces(GameTestHelper h) { check(h, Reg11.KEYS.size() == 5, "pieces"); var all = h.getLevel().getRecipeManager().getRecipes().stream().filter(r -> r.value().getResultItem(h.getLevel().registryAccess()).is(Reg11.DARK_STAR.get())).toList(); eq(h, 1, all.size(), "ways to put them together"); for (String t : List.of("bell", "wreck", "archive_sealed")) { var table = h.getLevel().getServer().reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, IronStar.rl("chests/ruin_" + t))); int n = 0; var in = new net.minecraft.world.level.storage.loot.LootParams.Builder(h.getLevel()).withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, Vec3.ZERO).create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST); for (ItemStack i : table.getRandomItems(in)) if (Reg11.KEYS.stream().anyMatch(k -> i.is(k.get()))) n += i.getCount(); eq(h, 1, n, "pieces in " + t); } h.succeed(); }
}
