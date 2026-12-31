package com.daworld.woodworkershaven.test;

import com.daworld.woodworkershaven.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Headless checks: a survival player saws, shapes, builds, uses and takes away every piece, and nothing is lost or doubled. */
@GameTestHolder(WoodworkersHaven.MODID)
@PrefixGameTestTemplate(false)
public final class CarpentryTests {
    static final String WOOD = "minecraft:spruce_planks"; static final InteractionHand HAND = InteractionHand.MAIN_HAND;
    static ServerPlayer player(GameTestHelper h) {
        var k = net.minecraft.server.network.CommonListenerCookie.createInitial(new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "test-mock-player"), false); ServerPlayer p = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), k.gameProfile(), k.clientInformation());
        var c = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND); new io.netty.channel.embedded.EmbeddedChannel(c); net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(c); h.getLevel().getServer().getPlayerList().placeNewPlayer(c, p, k);
        p.setGameMode(GameType.SURVIVAL); Vec3 at = h.absoluteVec(new Vec3(1.5, 2, 1.5)); p.moveTo(at.x, at.y, at.z, 180, 0); p.getInventory().clearContent();
        for (int x = 0; x < 24; x++) for (int z = 0; z < 24; z++) { h.setBlock(x, 1, z, Blocks.STONE); for (int y = 2; y < 9; y++) h.setBlock(x, y, z, Blocks.AIR); } return p;
    }
    static void check(boolean ok, String what) { if (!ok) throw new net.minecraft.gametest.framework.GameTestAssertException(what); }
    static void eq(Object want, Object got, String what) { check(want.equals(got), what + ": wanted " + want + ", got " + got); }
    static void look(ServerPlayer p, Direction d) { p.setYRot(d.toYRot()); p.setXRot(0); }
    static InteractionResult click(ServerPlayer p, BlockPos at, Direction side, ItemStack s) {
        p.getInventory().selected = 0; if (p.getMainHandItem() != s) p.setItemInHand(HAND, s); Vec3 v = Vec3.atCenterOf(at).add(side.getStepX() * .5, side.getStepY() * .5, side.getStepZ() * .5); return p.gameMode.useItemOn(p, p.serverLevel(), p.getMainHandItem(), HAND, new BlockHitResult(v, side, at, false)); }
    static int has(ServerPlayer p, String part, String f) { int n = 0; for (int i = 0; i < p.getInventory().getContainerSize(); i++) { ItemStack s = p.getInventory().getItem(i); if (s.is(WoodworkersHaven.part(part)) && Finish.of(s).equals(f)) n += s.getCount(); } return n; }
    static List<ItemStack> lying(GameTestHelper h) { List<ItemStack> l = new ArrayList<>(); for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO)).expandTowards(26, 12, 26))) { l.add(e.getItem()); e.discard(); } return l; }
    static String finish(String kind) { return switch (kind) { case "wood" -> WOOD; case "cloth" -> "cloth:sage"; case "metal" -> "metal:silver"; case "top" -> "top:blackmarble"; default -> "enamel:pink"; }; }
    static ItemStack part(Piece p, Piece.Need n) { return n.part().equals("glass") ? new ItemStack(Items.GLASS_PANE, n.count()) : WoodworkersHaven.part(n.part()).of(n.slot() < 0 ? "" : finish(p.slots().get(n.slot()).kind()), n.count()); }
    static int blocks(GameTestHelper h) { int n = 0; for (int x = 0; x < 24; x++) for (int z = 0; z < 24; z++) for (int y = 2; y < 9; y++) if (h.getBlockState(new BlockPos(x, y, z)).getBlock() instanceof PieceBlock) n++; return n; }
    /** lays out a piece with the book, on the ground, on a wall or under a ceiling; returns the block clicked into */
    static BlockPos lay(GameTestHelper h, ServerPlayer p, PieceBlock b, ItemStack with, Direction back) {
        BlockPos at = h.absolutePos(new BlockPos(12, b.piece.mount.equals("floor") ? 2 : 5, 12)); Direction side = Direction.UP; look(p, back);
        if (b.piece.mount.equals("wall")) { side = back.getOpposite(); h.getLevel().setBlockAndUpdate(at.relative(back), Blocks.STONE.defaultBlockState()); } else if (b.piece.mount.equals("ceiling")) { side = Direction.DOWN; h.getLevel().setBlockAndUpdate(at.above(), Blocks.STONE.defaultBlockState()); }
        InteractionResult r = click(p, at.relative(side.getOpposite()), side, with); check(r.consumesAction(), b.piece.id + " can't be put down " + back + ": " + r); return at;
    }
    static PieceBE be(GameTestHelper h, BlockPos at) { return (PieceBE) h.getLevel().getBlockEntity(at); }
    static ItemStack book(PieceBlock b) { ItemStack s = new ItemStack(WoodworkersHaven.BOOK.get()); s.set(WoodworkersHaven.PATTERN.get(), b.piece.id); return s; }
    static List<PieceBlock> pieces() { return WoodworkersHaven.blocks().stream().filter(b -> !(b instanceof WorkBlock)).toList(); }

    @GameTest(template = "arena", timeoutTicks = 100) public static void sawAndBench(GameTestHelper h) {
        ServerPlayer p = player(h); look(p, Direction.NORTH); BlockPos horse = h.absolutePos(new BlockPos(5, 2, 5)), bench = h.absolutePos(new BlockPos(10, 2, 5));
        check(click(p, horse.below(), Direction.UP, new ItemStack(WoodworkersHaven.work("sawhorse"))).consumesAction(), "sawhorse down"); check(click(p, bench.below(), Direction.UP, new ItemStack(WoodworkersHaven.work("carpenters_bench"))).consumesAction(), "bench down"); eq(3, blocks(h), "blocks of the two"); p.getInventory().clearContent();
        click(p, horse, Direction.UP, new ItemStack(Items.SPRUCE_LOG, 3)); eq(3, be(h, horse).load().getCount(), "logs on the sawhorse"); check(p.getMainHandItem().isEmpty(), "logs left the hand"); ItemStack saw = new ItemStack(WoodworkersHaven.SAW.get());
        for (int i = 1; i <= 12; i++) { click(p, horse, Direction.UP, saw); eq(i / 4 * 8, has(p, "plank", WOOD), "planks after " + i + " strokes"); } check(be(h, horse).load().isEmpty(), "no log left"); eq(3, saw.getDamageValue(), "wear on the saw");
        click(p, horse, Direction.UP, new ItemStack(Items.SPRUCE_PLANKS, 1)); for (int i = 0; i < 4; i++) click(p, horse, Direction.UP, saw); eq(26, has(p, "plank", WOOD), "planks with one block of planks more");
        p.getInventory().clearContent(); click(p, bench, Direction.UP, WoodworkersHaven.part("plank").of(WOOD, 7)); eq(7, be(h, bench).load().getCount(), "planks on the bench"); for (int i = 0; i < 4; i++) click(p, bench, Direction.UP, new ItemStack(WoodworkersHaven.PLANE.get()));
        ItemStack on = be(h, bench).load(); eq("board 7", ((PartItem) on.getItem()).kind + " " + on.getCount(), "planed"); eq(WOOD, Finish.of(on), "wood of the boards"); for (int i = 0; i < 4; i++) click(p, bench, Direction.UP, new ItemStack(WoodworkersHaven.MALLET.get())); on = be(h, bench).load(); eq("front 3", ((PartItem) on.getItem()).kind + " " + on.getCount(), "joined"); eq(1, has(p, "board", WOOD), "odd board given back");
        click(p, bench, Direction.UP, ItemStack.EMPTY); eq(3, has(p, "front", WOOD), "fronts taken"); check(be(h, bench).load().isEmpty(), "bench empty");
        p.getInventory().clearContent(); click(p, bench, Direction.UP, WoodworkersHaven.part("plank").of(WOOD, 5)); for (int i = 0; i < 4; i++) click(p, bench, Direction.UP, new ItemStack(WoodworkersHaven.CHISEL.get())); lying(h); h.getLevel().destroyBlock(bench, true); eq(1, blocks(h), "bench gone");
        int legs = 0, benches = 0; for (ItemStack s : lying(h)) { if (s.is(WoodworkersHaven.part("leg"))) legs += s.getCount(); if (s.is(WoodworkersHaven.work("carpenters_bench").asItem())) benches++; } eq(10, legs, "legs from the broken bench"); eq(1, benches, "the bench itself"); h.succeed();
    }

    /** every log of every mod that makes planks can be sawn, and the plank knows its wood */
    @GameTest(template = "arena", timeoutTicks = 100) public static void allWoods(GameTestHelper h) {
        var l = h.getLevel(); int logs = 0; List<String> none = new ArrayList<>(); java.util.Set<String> to = new java.util.TreeSet<>(); for (var i : BuiltInRegistries.ITEM.getTag(ItemTags.LOGS).orElseThrow()) { String f = WorkBlock.planksOf(l, new ItemStack(i.value())); if (f.isEmpty()) none.add(i.getRegisteredName()); else { logs++; to.add(f); } }
        for (String w : WoodworkersHaven.woods()) eq(w, WorkBlock.planksOf(l, new ItemStack(Finish.planks(w))), "planks of " + w); WoodworkersHaven.LOG.info("woods: {} logs give {} kinds of planks, {} kinds of planks in all; not sawn: {}", logs, to.size(), WoodworkersHaven.woods().size(), none);
        for (String w : "oak spruce birch jungle acacia dark_oak mangrove cherry crimson warped".split(" ")) check(to.contains("minecraft:" + w + "_planks"), w + " can't be sawn"); eq("", WorkBlock.planksOf(l, new ItemStack(Items.STONE)), "stone"); h.succeed();
    }

    private static void build(GameTestHelper h, int from, int to) {
        ServerPlayer p = player(h); var all = pieces(); Random r = new Random(from); for (int n = from; n < Math.min(to, all.size()); n++) { PieceBlock b = all.get(n); Piece q = b.piece; Direction back = Direction.from2DDataValue(n); String id = q.id; p.getInventory().clearContent(); lying(h);
            for (int i = 0; i < q.slots().size(); i++) { int k = i; check(q.needs().stream().anyMatch(e -> e.slot() == k), id + ": nothing goes into slot " + i); } check(!q.needs().isEmpty(), id + " needs nothing");
            BlockPos at = lay(h, p, b, book(b), back); eq(q.count(), blocks(h), id + " blocks"); PieceBE e = be(h, at); check(!e.done(), id + " starts unfinished"); BlockState st = h.getLevel().getBlockState(at); BlockPos first = b.first(st, at);
            for (int c = 0; c < q.count(); c++) { eq(c, b.cell(h.getLevel().getBlockState(q.at(first, c, back))), id + " cell"); q.shape(c, back); }
            // half the parts by hand, one unfit, then broken: all of them come back
            List<ItemStack> want = new ArrayList<>(); for (Piece.Need m : q.needs()) want.add(part(q, m)); int half = (want.size() + 1) / 2; for (int i = 0; i < half; i++) { ItemStack s = want.get(i).copy(); click(p, at, Direction.UP, s); check(s.isEmpty(), id + " takes " + want.get(i)); }
            click(p, at, Direction.UP, new ItemStack(Items.DIRT)); h.getLevel().destroyBlock(q.at(first, r.nextInt(q.count()), back), true); eq(0, blocks(h), id + " all gone"); var got = lying(h); for (int i = 0; i < half; i++) { ItemStack w = want.get(i); eq(want.subList(0, half).stream().filter(s -> ItemStack.isSameItemSameComponents(s, w)).mapToInt(ItemStack::getCount).sum(), got.stream().filter(s -> ItemStack.isSameItemSameComponents(s, w)).mapToInt(ItemStack::getCount).sum(), id + " gives back " + w); }
            // again, with everything in the pockets and the mallet
            for (BlockPos o : new BlockPos[]{at.relative(back), at.above()}) h.getLevel().setBlockAndUpdate(o, Blocks.AIR.defaultBlockState()); p.getInventory().clearContent(); at = lay(h, p, b, book(b), back); p.getInventory().clearContent(); for (ItemStack s : want) p.getInventory().add(s.copy()); p.getInventory().setItem(20, p.getInventory().getItem(0)); ItemStack mallet = new ItemStack(WoodworkersHaven.MALLET.get()); p.getInventory().setItem(0, mallet);
            int blows = 0; while (!be(h, at).done() && blows++ < 40) click(p, at, Direction.UP, mallet); check(be(h, at).done(), id + " never gets done: " + p.getInventory().items); eq(q.needs().size() + 3, blows, id + " blows"); for (int i = 1; i < 36; i++) check(p.getInventory().getItem(i).isEmpty(), id + " left over: " + p.getInventory().getItem(i));
            for (int i = 0; i < q.slots().size(); i++) eq(finish(q.slots().get(i).kind()), be(h, at).looks().get(i), id + " look of slot " + i);
            // taken up as one item, put down again somewhere else, and saved and loaded
            h.getLevel().destroyBlock(at, true); eq(0, blocks(h), id + " all gone when finished"); var one = lying(h); eq(1, one.size(), id + " drops one thing"); ItemStack s = one.getFirst(); eq(b.asItem(), s.getItem(), id + " drops itself"); eq(1, s.getCount(), id + " once");
            Direction other = back.getClockWise(); for (BlockPos o : new BlockPos[]{at.relative(back), at.above()}) h.getLevel().setBlockAndUpdate(o, Blocks.AIR.defaultBlockState()); at = lay(h, p, b, s, other); check(p.getMainHandItem().isEmpty(), id + " used up"); eq(q.count(), blocks(h), id + " blocks again");
            for (int i = 0; i < q.count(); i++) { PieceBE k = be(h, q.at(b.first(h.getLevel().getBlockState(at), at), i, other)); check(k.done(), id + " done again"); for (int j = 0; j < q.slots().size(); j++) eq(finish(q.slots().get(j).kind()), k.looks().get(j), id + " keeps its look"); PieceBE copy = new PieceBE(k.getBlockPos(), k.getBlockState()); copy.loadWithComponents(k.saveWithoutMetadata(h.getLevel().registryAccess()), h.getLevel().registryAccess()); eq(k.looks(), copy.looks(), id + " saved"); eq(k.done(), copy.done(), id + " saved"); }
            p.gameMode.changeGameModeForPlayer(GameType.CREATIVE); p.gameMode.destroyBlock(at); p.gameMode.changeGameModeForPlayer(GameType.SURVIVAL); eq(0, blocks(h), id + " gone in creative"); eq(0, lying(h).size(), id + " drops nothing in creative"); for (BlockPos o : new BlockPos[]{at.relative(other), at.above()}) h.getLevel().setBlockAndUpdate(o, Blocks.AIR.defaultBlockState()); }
        h.succeed();
    }
    @GameTest(template = "arena", timeoutTicks = 400) public static void buildA(GameTestHelper h) { build(h, 0, 36); }
    @GameTest(template = "arena", timeoutTicks = 400) public static void buildB(GameTestHelper h) { build(h, 36, 72); }
    @GameTest(template = "arena", timeoutTicks = 400) public static void buildC(GameTestHelper h) { build(h, 72, 108); }
    @GameTest(template = "arena", timeoutTicks = 400) public static void buildD(GameTestHelper h) { build(h, 108, 999); }

    /** what each finished piece does when it is used */
    @GameTest(template = "arena", timeoutTicks = 400) public static void use(GameTestHelper h) {
        ServerPlayer p = player(h); int seats = 0, beds = 0, stores = 0, lights = 0, sinks = 0; ServerLevel l = h.getLevel();
        for (PieceBlock b : pieces()) { Piece q = b.piece; String id = q.id; p.getInventory().clearContent(); BlockPos at = lay(h, p, b, new ItemStack(b), Direction.NORTH); BlockState st = l.getBlockState(at); BlockPos first = b.first(st, at); PieceBE e = be(h, first); lying(h);
            if (q.light) { lights++; check(st.getValue(PieceBlock.LIT), id + " is lit"); eq(14, st.getLightEmission(l, at), id + " light"); p.setShiftKeyDown(true); click(p, at, Direction.UP, ItemStack.EMPTY); p.setShiftKeyDown(false); for (int i = 0; i < q.count(); i++) check(!l.getBlockState(q.at(first, i, Direction.NORTH)).getValue(PieceBlock.LIT), id + " goes out"); }
            if (q.sink) { sinks++; click(p, at, Direction.UP, new ItemStack(Items.BUCKET)); check(p.getMainHandItem().is(Items.WATER_BUCKET), id + " fills a bucket"); p.getInventory().clearContent(); }
            if (q.rows > 0) { stores++; var c = l.getCapability(Capabilities.ItemHandler.BLOCK, at, null); check(c != null && c.getSlots() == q.rows * 9, id + " can be filled by pipes"); check(c.insertItem(q.rows * 9 - 1, new ItemStack(Items.DIAMOND, 5), false).isEmpty(), id + " takes things");
                if (q.seat < 0 && q.bed < 0) { click(p, at, Direction.UP, ItemStack.EMPTY); check(p.containerMenu instanceof StoreMenu, id + " opens"); if (q.doors) check(l.getBlockState(first).getValue(PieceBlock.OPEN), id + " doors open"); eq(5, p.containerMenu.getSlot(q.rows * 9 - 1).getItem().getCount(), id + " shows what is inside"); p.closeContainer(); if (q.doors) check(!l.getBlockState(first).getValue(PieceBlock.OPEN), id + " doors shut"); }
                var tag = e.saveWithoutMetadata(l.registryAccess()); PieceBE copy = new PieceBE(first, l.getBlockState(first)); copy.loadWithComponents(tag, l.registryAccess()); eq(5, copy.inside().getItem(q.rows * 9 - 1).getCount(), id + " saves what is inside"); }
            else check(l.getCapability(Capabilities.ItemHandler.BLOCK, at, null) == null, id + " holds nothing");
            if (q.bed >= 0) { beds++; check(b.isBed(st, l, at, p), id + " is a bed"); check(b.getRespawnPosition(st, net.minecraft.world.entity.EntityType.PLAYER, l, at, 0).isPresent(), id + " wake up beside it"); }
            else if (q.seat >= 0) { seats++; click(p, at, Direction.UP, ItemStack.EMPTY); check(p.getVehicle() instanceof SeatEntity, id + " can be sat on"); double y = p.getVehicle().getY() - first.getY(); check(Math.abs(y - q.seat / 1600d) < .01, id + " seat height " + y); p.stopRiding(); var v = p.position(); check(l.noCollision(p, p.getBoundingBox()), id + " gets up into something at " + v); Vec3 o = h.absoluteVec(new Vec3(1.5, 2, 1.5)); p.moveTo(o.x, o.y, o.z, 180, 0); l.getEntitiesOfClass(SeatEntity.class, new AABB(first).inflate(6)).forEach(net.minecraft.world.entity.Entity::discard); }
            l.destroyBlock(at, true); var d = lying(h); eq(q.rows > 0 ? 5 : 0, d.stream().filter(s -> s.is(Items.DIAMOND)).mapToInt(ItemStack::getCount).sum(), id + " drops what was inside"); eq(1, d.stream().filter(s -> s.is(b.asItem())).mapToInt(ItemStack::getCount).sum(), id + " drops itself");
            for (BlockPos o : new BlockPos[]{at.relative(Direction.NORTH), at.above()}) l.setBlockAndUpdate(o, Blocks.AIR.defaultBlockState()); eq(0, blocks(h), id + " gone"); }
        WoodworkersHaven.LOG.info("use: {} seats, {} beds, {} that hold things, {} lights, {} sinks", seats, beds, stores, lights, sinks); check(seats > 20 && beds > 5 && stores > 40 && lights > 8 && sinks > 0, "too few of a kind"); h.succeed();
    }

    /** paint, cloth, metal and tops on finished furniture; and what doesn't fit isn't used up */
    @GameTest(template = "arena", timeoutTicks = 100) public static void restyle(GameTestHelper h) {
        ServerPlayer p = player(h); int n = 0; for (PieceBlock b : pieces()) { Piece q = b.piece; if (q.slots().isEmpty()) continue; BlockPos at = lay(h, p, b, new ItemStack(b), Direction.NORTH); for (String[] t : new String[][]{{"paint", "paint:terra"}, {"board", WOOD}, {"cloth", "cloth:terra"}, {"fitting", "metal:rose"}, {"top", "top:stone"}, {"enamel", "enamel:blue"}}) {
                ItemStack s = WoodworkersHaven.part(t[0]).of(t[1], 3); if (be(h, at).looks().contains(t[1])) continue; boolean fits = q.slots().stream().anyMatch(k -> Finish.swap(s, k.kind()) != null); click(p, at, Direction.UP, s); if (!fits) { eq(3, s.getCount(), q.id + " wastes " + t[0]); continue; } eq(2, s.getCount(), q.id + " takes " + t[0]); check(be(h, at).looks().stream().anyMatch(f -> Finish.color(f).equals(Finish.color(t[1])) || f.equals(WOOD)), q.id + " looks like " + t[1]); n++; click(p, at, Direction.UP, s); }
            p.stopRiding(); p.closeContainer(); p.getInventory().clearContent(); h.getLevel().destroyBlock(at, false); lying(h); for (BlockPos o : new BlockPos[]{at.relative(Direction.NORTH), at.above()}) h.getLevel().setBlockAndUpdate(o, Blocks.AIR.defaultBlockState()); Vec3 o = h.absoluteVec(new Vec3(1.5, 2, 1.5)); p.moveTo(o.x, o.y, o.z, 180, 0); } check(n > 200, "only " + n + " changes"); h.succeed();
    }

    /** a lamp sits down on a low table, a chair and a lamp on a full block stay where they are */
    @GameTest(template = "arena") public static void sits(GameTestHelper h) {
        ServerPlayer p = player(h); BlockPos at = h.absolutePos(new BlockPos(8, 2, 8)); var l = h.getLevel(); PieceBlock t = WoodworkersHaven.block("coffee_table"), lamp = WoodworkersHaven.block("bedside_lamp"); Placing.set(l, t, at, Direction.NORTH, t.piece.looks(), true); double top = t.piece.top(0) / 1600d; WoodworkersHaven.LOG.info("sits: tops {}", pieces().stream().filter(b -> b.piece.mount.equals("floor") && b.piece.top(0) > 560 && b.piece.top(0) != 1600).map(b -> b.piece.id + " " + b.piece.top(0)).toList());
        look(p, Direction.NORTH); check(click(p, at, Direction.UP, new ItemStack(lamp)).consumesAction(), "nothing can stand on it"); if (!l.getBlockState(at.above()).is(lamp)) { p.closeContainer(); Placing.set(l, lamp, at.above(), Direction.NORTH, lamp.piece.looks(), true); } double low = 1 + l.getBlockState(at.above()).getShape(l, at.above()).min(Direction.Axis.Y); check(Math.abs(low - top) < .01, "lamp at " + low + ", table top at " + top); check(top < 1, "table is a full block"); l.setBlockAndUpdate(at, Blocks.STONE.defaultBlockState()); eq(0.0, l.getBlockState(at.above()).getShape(l, at.above()).min(Direction.Axis.Y), "lamp on stone"); h.succeed();
    }

    /** no room, wrong parts and mixed woods */
    @GameTest(template = "arena", timeoutTicks = 100) public static void careful(GameTestHelper h) {
        ServerPlayer p = player(h); look(p, Direction.NORTH); PieceBlock big = pieces().stream().filter(b -> b.piece.mount.equals("floor") && b.piece.w() >= 3 && b.piece.needs().stream().anyMatch(n -> n.part().equals("board") && n.count() > 2)).findFirst().orElseThrow(); BlockPos at = h.absolutePos(new BlockPos(12, 2, 12)); for (Direction d : Direction.Plane.HORIZONTAL) h.getLevel().setBlockAndUpdate(at.relative(d), Blocks.STONE.defaultBlockState());
        click(p, at.below(), Direction.UP, book(big)); eq(0, blocks(h), "placed without room"); ItemStack it = new ItemStack(big); click(p, at.below(), Direction.UP, it); eq(1, it.getCount(), "item used without room"); for (Direction d : Direction.Plane.HORIZONTAL) h.getLevel().setBlockAndUpdate(at.relative(d), Blocks.AIR.defaultBlockState());
        click(p, at.below(), Direction.UP, book(big)); click(p, at, Direction.UP, WoodworkersHaven.part("board").of(WOOD, 1)); ItemStack oak = WoodworkersHaven.part("board").of("minecraft:oak_planks", 64); int slots = (int) big.piece.slots().stream().filter(s -> s.kind().equals("wood")).count(); click(p, at, Direction.UP, oak); if (slots == 1) eq(64, oak.getCount(), "mixed woods in one part");
        p.getInventory().clearContent(); p.setShiftKeyDown(true); for (int i = 0; i < 3; i++) click(p, at, Direction.UP, ItemStack.EMPTY); p.setShiftKeyDown(false); eq(1, has(p, "board", WOOD), "taken back out"); click(p, at, Direction.UP, new ItemStack(WoodworkersHaven.MALLET.get())); check(!be(h, at).done(), "done without parts"); h.succeed();
    }
}
