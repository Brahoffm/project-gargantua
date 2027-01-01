package com.daworld.ironstar.test;

import com.daworld.ironstar.*;
import com.daworld.ironstar.block.RuinBlocks.*;
import com.daworld.ironstar.item.Goliath;
import com.daworld.ironstar.item.Goliath.Tier;
import com.daworld.ironstar.world.*;
import com.mojang.logging.LogUtils;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;

import java.util.*;

import static com.daworld.ironstar.test.StageOneTests.*;

/** Headless checks of weight and pressure, of what changes them, and of the ruins in our three worlds. */
@GameTestHolder(IronStar.MODID)
@PrefixGameTestTemplate(false)
public final class StageTenTests {
    private static double pull(LivingEntity e) { return e.getAttributeValue(Attributes.GRAVITY) / .08; }
    private static void near(GameTestHelper h, double want, double is, String what) { check(h, Math.abs(want - is) < .002, what + ": " + is + " and not " + want); }

    @GameTest(template = "arena") public static void pressureOfThePlace(GameTestHelper h) {
        eq(h, 60, Weight.pressure(180), "halls"); eq(h, 120, Weight.pressure(100), "Narrows"); eq(h, 150, Weight.pressure(30), "lake"); int was = 0; for (int y = 250; y > 0; y--) { int n = Weight.pressure(y); check(h, n >= was, "less pressure further down at " + y); was = n; }
        ServerPlayer p = player(h); int last = -1; for (Tier t : Tier.values()) { StageEightTests.dress(p, t, t == Tier.HOLE ? 0 : 100_000); int b = Weight.bears(p); check(h, b > last, t + " bears no more than the one before"); last = b; }
        // whoever could be somewhere before this still can, and a core changes nothing for the last suit
        StageEightTests.dress(p, Tier.DIVE, 100_000); check(h, !Deep.bears(p, 180), "Dive in the halls"); ItemStack c = new ItemStack(Reg10.PRESSURE_CORE.get(), 2); p.setItemInHand(InteractionHand.MAIN_HAND, c); c.use(h.getLevel(), p, InteractionHand.MAIN_HAND); eq(h, 1, c.getCount(), "cores left"); eq(h, 65, Weight.bears(p), "Dive with a core"); check(h, Deep.bears(p, 180) && !Deep.bears(p, 100), "a braced Dive suit"); c.use(h.getLevel(), p, InteractionHand.MAIN_HAND); eq(h, 1, c.getCount(), "a second core went in");
        StageEightTests.dress(p, Tier.HOLE, 0); c.use(h.getLevel(), p, InteractionHand.MAIN_HAND); eq(h, 1, c.getCount(), "a core for a suit that needs none"); h.succeed();
    }
    @GameTest(template = "arena") public static void anchor(GameTestHelper h) {
        h.setBlock(MID, Reg10.ANCHOR.get()); AnchorBE b = h.getBlockEntity(MID); ServerPlayer p = player(h); BlockPos a = h.absolutePos(MID); p.moveTo(a.getX() + 2.5, a.getY(), a.getZ() + .5); near(h, 1, Weight.at(p), "without power"); var cow = h.spawnWithNoFreeWill(EntityType.COW, MID.east(2));
        b.cell.set(100_000); b.click(p, ItemStack.EMPTY); h.runAfterDelay(25, () -> {
            near(h, 0, Weight.at(p), "floating"); near(h, 0, pull(cow), "the cow"); check(h, b.cell.getEnergyStored() <= 100_000 - 20 * b.uses(), "it uses no power"); b.click(p, ItemStack.EMPTY); near(h, .34, Weight.at(p), "light"); b.click(p, ItemStack.EMPTY); near(h, 1.5, Weight.at(p), "heavy"); Weight.set(p, Weight.at(p)); near(h, 1.5, pull(p), "the player");
            p.moveTo(a.getX() + 9.5, a.getY(), a.getZ() + .5); near(h, 1, Weight.at(p), "out of reach"); p.setShiftKeyDown(true); b.click(p, ItemStack.EMPTY); near(h, 1.5, Weight.at(p), "with more reach"); Weight.set(p, 1); h.setBlock(MID, Blocks.AIR); near(h, 1, Weight.at(p), "after it was taken away"); near(h, 1, pull(cow), "the cow after it was taken away"); h.succeed(); });
    }
    @GameTest(template = "arena") public static void theCoreOfARuin(GameTestHelper h) {
        h.setBlock(MID, Reg10.CORE.get()); CoreBE b = h.getBlockEntity(MID); BlockPos a = h.absolutePos(MID); check(h, b.covers(a.getX() + 5, a.getY(), a.getZ()) && !b.covers(a.getX() + 9, a.getY(), a.getZ()), "how far it reaches"); near(h, 1, b.weight(), "its weight"); b.set(-.5f, 9, 2, 3); CoreBE d = new CoreBE(a, b.getBlockState()); d.loadWithComponents(b.saveWithoutMetadata(h.getLevel().registryAccess()), h.getLevel().registryAccess()); near(h, -.5, d.weight(), "after a restart"); check(h, d.covers(a.getX() + 9, a.getY(), a.getZ()) && !d.covers(a.getX(), a.getY() + 5, a.getZ()), "its reach after a restart"); h.setBlock(MID, Blocks.AIR); h.succeed();
    }
    @GameTest(template = "arena", timeoutTicks = 400) public static void pumpRoom(GameTestHelper h) {
        BlockPos o = new BlockPos(2, 2, 2); for (BlockPos q : BlockPos.betweenClosed(o, o.offset(6, 5, 6))) { BlockPos d = q.subtract(o); boolean e = d.getX() % 6 == 0 || d.getZ() % 6 == 0 || d.getY() % 5 == 0; h.setBlock(q, e ? Blocks.STONE : Blocks.AIR); }
        BlockPos door = o.offset(3, 1, 0); h.setBlock(door, Blocks.IRON_DOOR.defaultBlockState()); h.setBlock(door.above(), Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER)); BlockPos at = o.offset(1, 1, 1); h.setBlock(at, Reg10.PUMP.get()); PumpBE b = h.getBlockEntity(at);
        ServerPlayer p = player(h); BlockPos in = h.absolutePos(o.offset(3, 1, 3)); p.moveTo(in.getX() + .5, in.getY(), in.getZ() + .5); check(h, !Belt.breathes(p), "air without power"); b.cell.set(200_000);
        h.runAfterDelay(30, () -> { eq(h, 5 * 5 * 4 - 1, b.room(), "blocks of the room"); check(h, Belt.breathes(p) && Belt.aired(p), "no air in the room"); p.moveTo(in.getX() + .5, in.getY(), in.getZ() - 5); check(h, !Belt.breathes(p), "air outside"); p.moveTo(in.getX() + .5, in.getY(), in.getZ() + .5);
            for (int k = 0; k < 2; k++) h.setBlock(door.above(k), h.getBlockState(door.above(k)).setValue(DoorBlock.OPEN, true)); });
        h.runAfterDelay(70, () -> check(h, Belt.breathes(p), "no time to shut the door again")); h.runAfterDelay(170, () -> { check(h, !Belt.breathes(p), "air in a room with an open door"); for (int k = 0; k < 2; k++) h.setBlock(door.above(k), h.getBlockState(door.above(k)).setValue(DoorBlock.OPEN, false)); });
        h.runAfterDelay(200, () -> { check(h, Belt.breathes(p), "no air after the door was shut"); h.setBlock(o.offset(6, 2, 3), Blocks.OAK_SLAB); }); h.runAfterDelay(330, () -> { check(h, !Belt.breathes(p), "a slab keeps the air in"); h.setBlock(at, Blocks.AIR); h.succeed(); });
    }
    @GameTest(template = "arena") public static void theSpiral(GameTestHelper h) { Set<ChunkPos> all = new HashSet<>(); for (int n = 0; n < 49; n++) { ChunkPos c = Hollow.cell(n); check(h, all.add(c), "twice: " + c); check(h, Math.abs(c.x) <= 3 && Math.abs(c.z) <= 3, "out of order: " + n + " is " + c); } h.succeed(); }

    private static final String[] FILES = {"broken_ring", "first_eater", "last_street", "crushed_camp", "long_stair_top", "long_stair_turn", "long_stair_foot", "bell_house", "mirrored_court", "archive", "islet_one", "islet_two", "islet_three", "wreck"};
    /** every block of every template is one this game knows, with states it has, and every barrel has loot */
    @GameTest(template = "arena") public static void templates(GameTestHelper h) throws Exception {
        var s = h.getLevel().getServer(); var blocks = s.registryAccess().registryOrThrow(Registries.BLOCK); List<String> bad = new ArrayList<>(); int barrels = 0;
        for (String f : FILES) { CompoundTag t; try (var in = s.getResourceManager().open(IronStar.rl("structure/ruins/" + f + ".nbt"))) { t = NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap()); } ListTag pal = t.getList("palette", 10);
            for (int k = 0; k < pal.size(); k++) { CompoundTag q = pal.getCompound(k), pr = q.getCompound("Properties"); ResourceLocation id = ResourceLocation.parse(q.getString("Name")); if (!blocks.containsKey(id)) { bad.add(f + ": " + id); continue; } var def = blocks.get(id).getStateDefinition(); for (String n : pr.getAllKeys()) if (def.getProperty(n) == null || def.getProperty(n).getValue(pr.getString(n)).isEmpty()) bad.add(f + ": " + id + " " + n + "=" + pr.getString(n)); }
            ListTag all = t.getList("blocks", 10); for (int k = 0; k < all.size(); k++) { CompoundTag n = all.getCompound(k).getCompound("nbt"); if (!n.contains("LootTable")) continue; barrels++; var table = s.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(n.getString("LootTable")))); if (table == net.minecraft.world.level.storage.loot.LootTable.EMPTY) bad.add(f + ": no loot table " + n.getString("LootTable")); } }
        check(h, bad.isEmpty(), String.join(", ", new TreeSet<>(bad))); check(h, barrels > 20, "barrels: " + barrels); h.succeed();
    }
}
