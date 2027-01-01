package com.daworld.ironstar.ship;

import com.daworld.ironstar.Reg;
import com.daworld.ironstar.Reg11;
import com.daworld.ironstar.block.HeatBlock;
import com.daworld.ironstar.machine.BenchMenu;
import com.daworld.ironstar.machine.Cell;
import com.daworld.ironstar.machine.SmallBE;
import com.daworld.ironstar.world.Belt;
import com.daworld.ironstar.world.Friends;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** The Ship Dock, its window, the wreck that becomes a ship, and the hatch of the cabin. */
public final class Dock {
    /** what can be asked of a dock: parts from 0, extras among them; 20 on: dye the hull, 40 on: the metal, 60 on: the glow, each with 16 for "as it was"; the drive; one of its sockets; the name */
    public static final int HULL = 20, METAL = 40, GLOW = 60, DRIVE = 90, SOCKET = 91, NAME = 92, REACH = 28;
    public static class DockBE extends SmallBE implements MenuProvider {
        public final Cell cell = new Cell(4_000_000, 50_000, 0, this::setChanged); public final SimpleContainer stock = new SimpleContainer(18) { @Override public void setChanged() { super.setChanged(); DockBE.this.setChanged(); } @Override public boolean canPlaceItem(int k, ItemStack i) { return fits(i); } @Override public boolean stillValid(Player p) { return !isRemoved() && p.canInteractWithBlock(worldPosition, 4); } }; private int ship = -1;
        public DockBE(BlockPos p, BlockState s) { super(Reg11.DOCK_BE.get(), p, s); }
        public static boolean fits(ItemStack i) { return i.is(Reg11.DRIVE.get()) || i.is(Reg11.BOUND_STAR.get()) || i.getItem() instanceof DyeItem || Reg11.partOf(i.getItem()) != null; }
        /** the ship that floats near here, or null. The client knows it by its number */
        public Ship ship() { return level == null ? null : level.getEntity(ship) instanceof Ship s && !s.isRemoved() ? s : null; }
        @Override public void tick() {
            if (!(level instanceof ServerLevel l)) return; long t = l.getGameTime();
            if (t % 20 == 0) { var c = worldPosition.getCenter(); Ship near = l.getEntitiesOfClass(Ship.class, new AABB(worldPosition).inflate(REACH), s -> !s.isRemoved()).stream().min(java.util.Comparator.comparingDouble(s -> s.distanceToSqr(c))).orElse(null); int id = near == null ? -1 : near.getId(); lit(near != null); if (id != ship) { ship = id; sync(); } }
            Ship s = ship(); if (s == null || t % 5 != 0) return; int in = s.charge(Math.min(cell.getEnergyStored(), 100_000)); if (in > 0) { cell.use(in); setChanged(); if (t % 20 == 0) { var a = worldPosition.getCenter().add(0, .6, 0); var d = s.position().add(0, 2, 0).subtract(a); for (int k = 0; k < 12; k++) l.sendParticles(ParticleTypes.ELECTRIC_SPARK, a.x + d.x * k / 12, a.y + d.y * k / 12, a.z + d.z * k / 12, 1, .05, .05, .05, 0); } }
        }
        private boolean take(Player p, Item i, boolean really) { if (p.hasInfiniteMaterials()) return true; for (Container c : new Container[]{stock, p.getInventory()}) for (int k = 0; k < c.getContainerSize(); k++) if (c.getItem(k).is(i)) { if (really) c.removeItem(k, 1); return true; } return false; }
        private void back(Player p, ItemStack i) { if (p.hasInfiniteMaterials()) return; ItemStack left = stock.addItem(i); if (!left.isEmpty()) ItemHandlerHelper.giveItemToPlayer(p, left); }
        private void no(Player p, String k, Object... a) { Ship.say(p, "dock." + k, 0xF2A33A, a); level.playSound(null, worldPosition, SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, .6f, 1.2f); }
        /** false when it could not be done; then the player was told why */
        public boolean press(Player p, int what, String text) {
            Ship s = ship(); if (s == null) { no(p, "none"); return false; } if (!Friends.of(s.owner, p)) { Ship.say(p, "not_yours", 0xFF7460); return false; } Part[] all = Part.values();
            if (what >= 0 && what < all.length) {
                Part q = all[what]; if (q.kind < 3) { if (s.has(q)) return false; Part old = Part.of(q.kind, s.part(q.kind)); if (s.wouldSpill(old)) { no(p, "spill"); return false; } if (!take(p, q.item(), true)) { no(p, "missing", q.item().getDescription()); return false; } s.part(q.kind, q.nth()); back(p, new ItemStack(old.item())); }
                else if (s.has(q)) { if (s.wouldSpill(q)) { no(p, "spill"); return false; } s.extra(s.extra(0) == q ? 0 : 1, null); back(p, new ItemStack(q.item())); }
                else { int at = s.extra(0) == null ? 0 : s.extra(1) == null ? 1 : -1; if (at < 0) { no(p, "both"); return false; } if (!take(p, q.item(), true)) { no(p, "missing", q.item().getDescription()); return false; } s.extra(at, q); }
                done(p, s); if (p instanceof ServerPlayer sp) Yard.award(sp, "ship_part"); return true;
            }
            if (what >= HULL && what <= GLOW + 16 && (what - HULL) % 20 <= 16) { int w = (what - HULL) / 20, c = (what - HULL) % 20; if (c == 16) c = -1; if (s.dye(w) == c) return false; if (c >= 0 && !take(p, DyeItem.byColor(DyeColor.byId(c)), true)) { no(p, "missing", DyeItem.byColor(DyeColor.byId(c)).getDescription()); return false; } s.dye(w, c); done(p, s); return true; }
            if (what == DRIVE) { if (s.drive()) { s.drive(false); back(p, new ItemStack(Reg11.DRIVE.get())); if (s.sockets() > 0) back(p, new ItemStack(Reg11.BOUND_STAR.get(), s.sockets())); s.sockets(0); } else { if (!take(p, Reg11.DRIVE.get(), true)) { no(p, "missing", Reg11.DRIVE.get().getDescription()); return false; } s.drive(true); s.sockets(0); } done(p, s); return true; }
            if (what == SOCKET) { if (!s.drive()) return false; if (s.sockets() >= Ship.FULL) { no(p, take(p, Reg11.DARK_STAR.get(), false) && !p.hasInfiniteMaterials() ? "fifth_star" : "fifth"); return false; } if (!take(p, Reg11.BOUND_STAR.get(), true)) { no(p, "missing", Reg11.BOUND_STAR.get().getDescription()); return false; } s.sockets(s.sockets() + 1); done(p, s); if (s.sockets() == Ship.FULL && p instanceof ServerPlayer sp) Yard.award(sp, "star_drive"); return true; }
            if (what == NAME) { String n = tidy(text); s.setCustomName(n.isEmpty() ? null : Component.literal(n)); Yard.saw(s); return true; } return false;
        }
        static String tidy(String t) { String n = net.minecraft.util.StringUtil.filterText(t).trim(); return n.length() > 24 ? n.substring(0, 24) : n; }
        private void done(Player p, Ship s) { level.playSound(null, s.blockPosition(), SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1, .8f); level.playSound(null, s.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.5f, .8f); if (level instanceof ServerLevel l) l.sendParticles(ParticleTypes.END_ROD, s.getX(), s.getY() + 3, s.getZ(), 60, 4, 2, 4, .05); setChanged(); }
        @Override public boolean click(Player p, ItemStack i) { if (p instanceof ServerPlayer sp) sp.openMenu(this, worldPosition); return true; }
        @Override public int signal() { Ship s = ship(); return s == null ? 0 : 1 + (int) (14L * s.power() / s.room()); }
        @Override public void gone() { Containers.dropContents(level, worldPosition, stock); }
        @Override public Component getDisplayName() { return Component.translatable("block.ironstar.ship_dock"); }
        @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player p) { return new DockMenu(id, inv, this); }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.putInt("energy", cell.getEnergyStored()); t.put("stock", stock.createTag(r)); }
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { CompoundTag t = super.getUpdateTag(r); t.remove("stock"); t.putInt("ship", ship); return t; }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); cell.set(t.getInt("energy")); if (t.contains("stock")) stock.fromTag(t.getList("stock", 10), r); if (t.contains("ship")) ship = t.getInt("ship"); }
    }
    public static class DockMenu extends AbstractContainerMenu {
        public final DockBE dock; private final DataSlot low = DataSlot.standalone(), high = DataSlot.standalone();
        public DockMenu(int id, Inventory inv, DockBE d) {
            super(Reg11.DOCK_MENU.get(), id); dock = d; for (int k = 0; k < 18; k++) addSlot(new Slot(d.stock, k, 8 + k % 9 * 18, 146 + k / 9 * 18) { @Override public boolean mayPlace(ItemStack i) { return DockBE.fits(i); } });
            for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, 9 + r * 9 + c, 178 + c * 18, 146 + r * 18)); for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 178 + c * 18, 204)); addDataSlot(low); addDataSlot(high);
        }
        public int power() { return (high.get() & 0xFFFF) << 16 | low.get() & 0xFFFF; }
        @Override public void broadcastChanges() { int e = dock.cell.getEnergyStored(); low.set((short) (e & 0xFFFF)); high.set((short) (e >> 16)); super.broadcastChanges(); }
        @Override public boolean stillValid(Player p) { return dock.stock.stillValid(p); }
        @Override public ItemStack quickMoveStack(Player p, int n) { Slot s = slots.get(n); if (!s.hasItem()) return ItemStack.EMPTY; ItemStack i = s.getItem(), was = i.copy(); if (n < 18 ? !moveItemStackTo(i, 18, slots.size(), true) : !DockBE.fits(i) || !moveItemStackTo(i, 0, 18, false)) return ItemStack.EMPTY; if (i.isEmpty()) s.setByPlayer(ItemStack.EMPTY); else s.setChanged(); return was; }
    }

    // ---- the wreck
    /** what it still needs: item and how many */
    public record Need(Item item, int count) { }
    private static Need[] needs; public static Need[] needs() { if (needs == null) needs = new Need[]{new Need(Reg.part("beltium_plate"), 24), new Need(Reg.part("chimegold_plate"), 16), new Need(com.daworld.ironstar.Reg3.item("coreglass"), 8), new Need(com.daworld.ironstar.Reg3.item("star_shard"), 12), new Need(Reg.MOTOR.get(), 8), new Need(com.daworld.ironstar.Reg3.item("dusk_processor"), 3)}; return needs; }
    public static class WreckBE extends SmallBE {
        private final int[] given = new int[6]; private int rising = -1; private java.util.UUID who;
        public static final int RISES = 120, WIDE = 26;
        public WreckBE(BlockPos p, BlockState s) { super(Reg11.WRECK_BE.get(), p, s); }
        @Override public boolean click(Player p, ItemStack i) { if (level.isClientSide) com.daworld.ironstar.client.WreckScreen.open(this); return true; }
        public int given(int k) { return given[k]; } public boolean rising() { return rising >= 0; }
        public boolean whole() { for (int k = 0; k < 6; k++) if (given[k] < needs()[k].count) return false; return true; }
        /** takes what this player carries of it. Says how many things it took */
        public int hand(Player p) {
            if (rising >= 0) return 0; int n = 0; Need[] all = needs(); for (int k = 0; k < 6; k++) { int want = all[k].count - given[k]; if (want <= 0) continue; if (p.hasInfiniteMaterials()) { given[k] += want; n += want; continue; } Item i = all[k].item; int got = p.getInventory().clearOrCountMatchingItems(s -> s.is(i), want, p.inventoryMenu.getCraftSlots()); given[k] += got; n += got; }
            if (n > 0) { level.playSound(null, worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, .7f, 1.3f); if (whole()) { rising = 0; who = p.getUUID(); level.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2, .5f); } sync(); } return n;
        }
        private java.util.List<BlockPos> rest;
        @Override public void tick() {
            if (!(level instanceof ServerLevel l) || rising < 0) return; if (rest == null) { rest = new java.util.ArrayList<>(); for (BlockPos q : BlockPos.betweenClosed(worldPosition.offset(-WIDE, -12, -WIDE), worldPosition.offset(WIDE, 20, WIDE))) { Block b = l.getBlockState(q).getBlock(); if (b == Reg11.WRECK_HULL.get() || b == Reg11.WRECK_GOLD.get() || b == Reg11.WRECK_LAMP.get()) rest.add(q.immutable()); } rest.sort(java.util.Comparator.comparingDouble(q -> -q.distSqr(worldPosition))); }
            rising++; int left = Math.max(1, RISES - rising), n = (rest.size() + left - 1) / left; for (int k = 0; k < n && !rest.isEmpty(); k++) { BlockPos q = rest.remove(0); BlockState s = l.getBlockState(q); l.setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2); if (k % 4 == 0) l.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, s), q.getX() + .5, q.getY() + .5, q.getZ() + .5, 4, .3, .3, .3, .1); }
            double a = rising * .3, r = 7 * (1 - rising / (double) RISES) + 1; for (int k = 0; k < 3; k++) l.sendParticles(ParticleTypes.END_ROD, worldPosition.getX() + .5 + Math.cos(a + k * 2.1) * r, worldPosition.getY() + 2 + rising * .04, worldPosition.getZ() + .5 + Math.sin(a + k * 2.1) * r, 2, .1, .1, .1, .01); if (rising % 20 == 0) l.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 2, .5f + rising / 120f);
            if (rising >= RISES) rise(l);
        }
        private void rise(ServerLevel l) {
            BlockPos at = worldPosition; java.util.UUID id = who; l.setBlock(at, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3); Ship s = launch(l, at.getCenter().add(0, 3, 0), id, 0); l.sendParticles(ParticleTypes.FLASH, s.getX(), s.getY() + 3, s.getZ(), 3, 2, 1, 2, 0); l.playSound(null, at, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1, 1.3f);
            if (id != null && l.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer p) { Yard.award(p, "ship"); Belt.kept(p).putUUID(Yard.LAST, s.getUUID()); p.sendSystemMessage(Component.translatable("ironstar.ship.risen").withColor(0xE2C078)); }
        }
        @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.putIntArray("given", given); t.putInt("rising", rising); if (who != null) t.putUUID("who", who); }
        @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); int[] g = t.getIntArray("given"); for (int k = 0; k < Math.min(6, g.length); k++) given[k] = g[k]; rising = t.contains("rising") ? t.getInt("rising") : -1; if (t.hasUUID("who")) who = t.getUUID("who"); }
    }
    /** a new ship: Moon, Star and Rings, and a quarter of its power */
    public static Ship launch(ServerLevel l, net.minecraft.world.phys.Vec3 to, java.util.UUID owner, float yaw) { Ship s = new Ship(Reg11.SHIP_ENTITY.get(), l); s.owner = owner; s.moveTo(to.x, to.y, to.z, yaw, 0); net.minecraft.world.phys.Vec3 f = Yard.free(l, s, to); s.moveTo(f.x, f.y, f.z, yaw, 0); s.charge(Ship.ROOM / 4); l.addFreshEntity(s); Yard.saw(s); return s; }

    /** out of the cabin */
    public static class Hatch extends Block {
        public Hatch(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(HeatBlock.FACING, net.minecraft.core.Direction.SOUTH)); }
        @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> b) { b.add(HeatBlock.FACING); }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player pl, BlockHitResult hit) { if (pl instanceof ServerPlayer sp && l.dimension() == Yard.CABINS) Yard.leave(sp); return InteractionResult.sidedSuccess(l.isClientSide); }
    }

    // ---- what is asked from the window of the ship
    public static final int OUT = 4, CABIN = 3, CRAFT = 5, BENCH = 6, LOCK = 7, KEEP = 8, LEAP = 100, FORGET = 200;
    public static void asked(ServerPlayer p, int ship, int what, String text) {
        if (!(p.level().getEntity(ship) instanceof Ship s) || s.isRemoved() || !(p.getVehicle() == s || s.may(p) && p.distanceToSqr(s) < 200)) return;
        if (what >= 0 && what < s.pages()) { var c = s.hold[what]; p.openMenu(new SimpleMenuProvider((id, inv, q) -> ChestMenu.sixRows(id, inv, c), Component.translatable("ironstar.ship.hold", what + 1))); return; } if (what < 3) return;
        switch (what) {
            case OUT -> Yard.getOut(p); case CABIN -> { if (s.may(p)) Yard.enter(p, s); } case CRAFT -> { if (s.has(Part.WORKSHOP)) p.openMenu(new SimpleMenuProvider((id, inv, q) -> new CraftingMenu(id, inv), Component.translatable("container.crafting"))); }
            case BENCH -> { if (s.has(Part.WORKSHOP)) p.openMenu(new SimpleMenuProvider((id, inv, q) -> new BenchMenu(id, inv, s.blockPosition()) { @Override public boolean stillValid(Player x) { return !s.isRemoved() && s.has(Part.WORKSHOP) && x.getVehicle() == s; } }, Reg.BENCH.get().getName()), s.blockPosition()); }
            case LOCK -> { if (Friends.of(s.owner, p)) { s.open(!s.is(Ship.OPEN)); Ship.say(p, s.is(Ship.OPEN) ? "open" : "team", 0x9CC8FF); } }
            case KEEP -> { String n = DockBE.tidy(text); if (Belt.here(s.level()) && Places.add(p, n.isEmpty() ? "?" : n, s.blockPosition())) Ship.say(p, "kept", 0x6EFFA8); else Ship.say(p, "not_kept", 0xF2A33A); s.openCustomInventoryScreen(p); }
            default -> { if (what >= FORGET) { Places.forget(p, what - FORGET); s.openCustomInventoryScreen(p); } else if (what >= LEAP) { BlockPos to = Places.at(p, what - LEAP); if (to == null || s.getFirstPassenger() != p) return; String no = s.leap(net.minecraft.world.phys.Vec3.atBottomCenterOf(to)); Ship.say(p, no == null ? "leaping" : no, no == null ? 0xC9B8FF : 0xF2A33A); } }
        }
    }
    private Dock() { }
}
