package com.daworld.ironstar.ship;

import com.daworld.ironstar.Reg;
import com.daworld.ironstar.Reg11;
import com.daworld.ironstar.item.Goliath;
import com.daworld.ironstar.net.Net;
import com.daworld.ironstar.world.Belt;
import com.daworld.ironstar.world.Friends;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

/** The ship from the wreck in the Sundered Belt. It hovers where it is left and never lands; whoever sits in the first seat flies it on their own computer, as with a boat. Everything that costs or gives something happens on the server. */
public class Ship extends Entity implements HasCustomInventoryScreen, Belt.Air {
    private static EntityDataAccessor<Integer> num() { return SynchedEntityData.defineId(Ship.class, EntityDataSerializers.INT); }
    /** prow, heart, around: two bits each; then the two extras, three bits each (0 none); then the drive, and how many of its sockets are filled */
    private static final EntityDataAccessor<Integer> BUILD = num(), COLORS = num(), POWER = num(), STATE = num();
    public static final int SEATS = 6, PAGE = 54, AIR = 20, ROOM = 4_000_000, BIGGER = 8_000_000, JUMP = 1_500_000, FULL = 4;
    /** bits of STATE: everybody may board, the lamps are failing, the lamps are out, it turns by itself, it is about to jump */
    public static final int OPEN = 1, FLICKER = 2, DARK = 4, TURNS = 8, LEAPS = 16;
    /** where people sit, as blocks forward and to the left, from the two in front to the two at the back */
    private static final double[][] SEAT = {{2, .8}, {2, -.8}, {.6, .8}, {.6, -.8}, {-.8, .8}, {-.8, -.8}}; public static final double SIT = 4.25, TILTS = 3.5;
    public UUID owner; private int power; public final SimpleContainer[] hold = new SimpleContainer[3]; public Vec3 from; private double flown, caught; private long called; private boolean radio; private int turning, leap; private Vec3 leapTo; private Vec3 was = Vec3.ZERO;
    // what the pilot's own computer knows
    private float ahead, aside; private boolean rise, sink; private int steps; private double lx, ly, lz, lyaw, lpitch; public float spin, spinO, roll, rollO, pace;
    public Ship(EntityType<? extends Ship> t, Level l) { super(t, l); setNoGravity(true); blocksBuilding = true; for (int k = 0; k < 3; k++) { int n = k; hold[k] = new SimpleContainer(PAGE) { @Override public boolean stillValid(Player p) { return pages() > n && isAlive() && (p.getVehicle() == Ship.this || p.distanceToSqr(Ship.this) < 200 || Yard.aboard(p, Ship.this)); } }; } }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(BUILD, 0).define(COLORS, -1).define(POWER, 0).define(STATE, 0); }

    // ---- what it is made of
    private int bits(int at, int n) { return entityData.get(BUILD) >> at & (1 << n) - 1; }
    private void bits(int at, int n, int v) { int m = (1 << n) - 1; entityData.set(BUILD, entityData.get(BUILD) & ~(m << at) | (v & m) << at); }
    public int part(int kind) { return Math.min(2, bits(kind * 2, 2)); }
    public void part(int kind, int k) { bits(kind * 2, 2, k); }
    public Part prow() { return Part.of(0, part(0)); } public Part heart() { return Part.of(1, part(1)); } public Part around() { return Part.of(2, part(2)); }
    /** what is in this one of the two places in the hold, or null */
    public Part extra(int place) { int v = bits(6 + place * 3, 3); return v == 0 || v > 5 ? null : Part.of(3, v - 1); }
    public void extra(int place, Part p) { bits(6 + place * 3, 3, p == null ? 0 : p.nth() + 1); power = Math.min(power, room()); }
    public boolean has(Part p) { return p.kind == 3 ? extra(0) == p || extra(1) == p : part(p.kind) == p.nth(); }
    public boolean drive() { return bits(12, 1) == 1; } public void drive(boolean on) { bits(12, 1, on ? 1 : 0); }
    public int sockets() { return Math.min(FULL, bits(13, 3)); } public void sockets(int n) { bits(13, 3, n); }
    /** the dye of the hull (0), the metal (1) or the glow (2), or -1 */
    public int dye(int what) { int v = entityData.get(COLORS) >> what * 5 & 31; return v > 15 ? -1 : v; }
    public void dye(int what, int c) { entityData.set(COLORS, entityData.get(COLORS) & ~(31 << what * 5) | (c < 0 ? 31 : c) << what * 5); }
    public boolean is(int bit) { return (entityData.get(STATE) & bit) != 0; }
    private void state(int bit, boolean on) { int s = entityData.get(STATE); entityData.set(STATE, on ? s | bit : s & ~bit); }
    public int pages() { return 1 + (has(Part.STONES) ? 1 : 0) + (has(Part.STORAGE) ? 1 : 0); }
    /** the page of the hold that goes when this part does */
    public boolean wouldSpill(Part p) { return (p == Part.STONES || p == Part.STORAGE) && has(p) && !hold[pages() - 1].isEmpty(); }

    // ---- power
    public int room() { return ROOM + (has(Part.BATTERY) ? BIGGER : 0); }
    /** in FE. On the client it is exact to a thousand */
    public int power() { return level().isClientSide ? entityData.get(POWER) * 1000 : power; }
    public int charge(int n) { int in = Math.clamp(n, 0, room() - power); power += in; if (in > 0) tell(); return in; }
    public boolean pay(int n) { if (power < n) return false; power -= n; tell(); return true; }
    private void tell() { int k = power <= 0 ? 0 : Math.max(1, power / 1000); if (k != entityData.get(POWER)) entityData.set(POWER, k); }
    /** blocks in a tick, at most */
    public double top() { return power() <= 0 ? .12 : .85 * (prow() == Part.MOON ? 1.25 : 1) * (around() == Part.RINGS ? 1.25 : around() == Part.STONES ? .85 : 1) * (heart() == Part.HOLE ? 1.35 : heart() == Part.MOONS ? .9 : 1); }
    /** FE for one block of way */
    public int cost() { return heart() == Part.HOLE ? 900 : heart() == Part.MOONS ? 350 : 300; }

    // ---- who is in it
    @Override protected boolean canAddPassenger(Entity e) { return e instanceof Player && getPassengers().size() < SEATS; }
    @Override public LivingEntity getControllingPassenger() { return getFirstPassenger() instanceof Player p ? p : super.getControllingPassenger(); }
    public boolean may(Player p) { return is(OPEN) || Friends.of(owner, p); }
    /** from the ship to a place on it */
    public Vec3 on(double forward, double left, double up) { return new Vec3(left, up - TILTS, forward).xRot(-getXRot() * Mth.DEG_TO_RAD).add(0, TILTS, 0).yRot(-getYRot() * Mth.DEG_TO_RAD); }
    @Override protected Vec3 getPassengerAttachmentPoint(Entity e, EntityDimensions d, float s) { int k = Math.clamp(getPassengers().indexOf(e), 0, SEATS - 1); return on(SEAT[k][0], SEAT[k][1], SIT); }
    @Override protected void positionRider(Entity e, MoveFunction f) { super.positionRider(e, f); if (e != getFirstPassenger()) { float d = Mth.wrapDegrees(getYRot() - yRotO); e.setYRot(e.getYRot() + d); e.setYHeadRot(e.getYHeadRot() + d); } }
    @Override public Vec3 getDismountLocationForPassenger(LivingEntity e) {
        for (int r = 4; r < 8; r += 3) for (int k = 0; k < 8; k++) { double a = Math.toRadians(getYRot() + 90 + k * 45); int x = Mth.floor(getX() + Math.cos(a) * r), z = Mth.floor(getZ() + Math.sin(a) * r); for (int y = Mth.floor(getY() + 2); y > getY() - 6; y--) { BlockPos q = new BlockPos(x, y, z); if (level().getBlockState(q.below()).isFaceSturdy(level(), q.below(), Direction.UP) && level().noCollision(e, e.getDimensions(Pose.STANDING).makeBoundingBox(Vec3.atBottomCenterOf(q)))) return Vec3.atBottomCenterOf(q); } }
        return new Vec3(getX(), getBoundingBox().maxY + .05, getZ());
    }
    @Override public InteractionResult interact(Player p, InteractionHand h) {
        if (p.getVehicle() == this) return InteractionResult.PASS; ItemStack i = p.getItemInHand(h); if (i.is(Reg11.BEACON.get())) { if (!level().isClientSide) ShipItems.Beacon.bind(i, p, this); return InteractionResult.sidedSuccess(level().isClientSide); } if (level().isClientSide) return InteractionResult.SUCCESS;
        if (!may(p)) { say(p, "not_yours", 0xFF7460); return InteractionResult.CONSUME; } if (p.isSecondaryUseActive()) { openCustomInventoryScreen(p); return InteractionResult.CONSUME; }
        if (!p.startRiding(this)) { say(p, "full", 0xF2A33A); return InteractionResult.CONSUME; } return InteractionResult.CONSUME;
    }
    @Override protected void addPassenger(Entity e) {
        super.addPassenger(e); if (!(e instanceof ServerPlayer p) || level().isClientSide) return; if (getFirstPassenger() == p) { from = position(); flown = 0; radio = false; } Belt.kept(p).putUUID(Yard.LAST, getUUID()); say(p, Belt.here(level()) ? "hello" : "only_belt", Belt.here(level()) ? 0xE2C078 : 0xF2A33A); Yard.award(p, "aboard");
    }
    public static void say(Player p, String k, int color, Object... a) { p.displayClientMessage(Component.translatable("ironstar.ship." + k, a).withColor(color), true); }
    @Override public void openCustomInventoryScreen(Player p) { if (p instanceof ServerPlayer sp && may(p) && sp.connection.hasChannel(Net.ShipInfo.TYPE)) PacketDistributor.sendToPlayer(sp, new Net.ShipInfo(getId(), Places.shown(sp))); }

    // ---- air
    @Override public boolean covers(double x, double y, double z) { return power > 0 && getBoundingBox().inflate(.4).contains(x, y, z); }
    @Override public boolean weighs() { return true; }
    @Override public boolean calms(BlockPos p) { return power > 0 && p.distToCenterSqr(position()) < 256; }
    @Override public void onAddedToLevel() { super.onAddedToLevel(); Belt.air(level(), this); }
    @Override public void onRemovedFromLevel() { super.onRemovedFromLevel(); Belt.noAir(level(), this); if (level() instanceof ServerLevel) Yard.saw(this); }

    // ---- flying
    public void steer(float ahead, float aside, boolean rise, boolean sink) { this.ahead = ahead; this.aside = aside; this.rise = rise; this.sink = sink; }
    private Vec3 nose() { return Vec3.directionFromRotation(getXRot(), getYRot()); }
    /** one tick of the pilot's wishes. Also called by the tests */
    public void fly(float look, float up) {
        boolean turns = is(TURNS), any = ahead != 0 || aside != 0; double top = turns ? Math.max(.8, top()) : top(); float rate = turns ? 5 : heart() == Part.MOONS ? 14 : heart() == Part.HOLE ? 5 : 4; if (turns) { look = Yard.AWAY; up = 0; any = true; }
        float off = Mth.wrapDegrees(look - getYRot()); if (any) { float d = Mth.clamp(off * .35f, -rate, rate); setYRot(getYRot() + d); setXRot(Mth.approachDegrees(getXRot(), Mth.clamp(up, -50, 50), rate * .8f)); off -= d; } else setXRot(Mth.approachDegrees(getXRot(), 0, 1.5f));
        float f = turns ? 1 : ahead; Vec3 nose = nose(), left = Vec3.directionFromRotation(0, getYRot() - 90); Vec3 want = nose.scale(f * top * (f < 0 ? .35 : Math.max(0, Math.cos(off * Mth.DEG_TO_RAD)))).add(left.scale(turns ? 0 : aside * top * .4)).add(0, turns ? 0 : ((rise ? 1 : 0) - (sink ? 1 : 0)) * top * .55, 0);
        boolean idle = !any && !rise && !sink; double grip = around() == Part.STONES ? idle ? .2 : .12 : idle ? .05 : heart() == Part.HOLE ? .12 : heart() == Part.MOONS ? .1 : .06; Vec3 v = getDeltaMovement().lerp(want, grip);
        if (getY() < level().getMinBuildHeight() + 6) v = new Vec3(v.x, Math.max(.3, v.y), v.z); if (getY() > level().getMaxBuildHeight() + 20) v = new Vec3(v.x, Math.min(-.2, v.y), v.z); if (v.lengthSqr() < 1e-6) v = Vec3.ZERO; if (!Belt.here(level())) v = Vec3.ZERO;
        setDeltaMovement(v); move(MoverType.SELF, v); if (horizontalCollision || verticalCollision) setDeltaMovement(getDeltaMovement().scale(.5));
    }
    @Override public void tick() {
        super.tick(); Vec3 before = position();
        if (isControlledByLocalInstance() && level().isClientSide) { steps = 0; syncPacketPositionCodec(getX(), getY(), getZ()); if (getFirstPassenger() instanceof Player p) fly(p.getYRot(), p.getXRot()); }
        else if (level().isClientSide && steps > 0) { lerpPositionAndRotationStep(steps, lx, ly, lz, lyaw, lpitch); steps--; }
        else if (!level().isClientSide && getFirstPassenger() == null) { if (!level().isClientSide && (is(TURNS) || is(DARK) || is(FLICKER))) { state(TURNS, false); lamps(0); } Vec3 v = getDeltaMovement().scale(.9); setDeltaMovement(v.lengthSqr() < 1e-4 ? Vec3.ZERO : v); if (v.lengthSqr() > 1e-4) move(MoverType.SELF, v); if (getXRot() != 0) setXRot(Mth.approachDegrees(getXRot(), 0, 1.5f)); }
        if (level().isClientSide) { double d = position().distanceTo(before) + (steps > 0 || !isControlledByLocalInstance() ? new Vec3(getX() - xo, getY() - yo, getZ() - zo).length() : 0); pace += ((float) Math.min(2, d) - pace) * .15f; spinO = spin; spin += is(DARK) ? .1f : power() > 0 ? .6f + pace * 9 : .05f; rollO = roll; roll += (Mth.clamp(Mth.wrapDegrees(getYRot() - yRotO) * 4, -16, 16) - roll) * .12f; }
        else serve((ServerLevel) level());
    }
    @Override public void lerpTo(double x, double y, double z, float yaw, float pitch, int n) { lx = x; ly = y; lz = z; lyaw = yaw; lpitch = pitch; steps = 10; }
    @Override public double lerpTargetX() { return steps > 0 ? lx : getX(); } @Override public double lerpTargetY() { return steps > 0 ? ly : getY(); } @Override public double lerpTargetZ() { return steps > 0 ? lz : getZ(); }
    @Override public float lerpTargetXRot() { return steps > 0 ? (float) lpitch : getXRot(); } @Override public float lerpTargetYRot() { return steps > 0 ? (float) lyaw : getYRot(); }

    // ---- what the server looks after
    private void serve(ServerLevel l) {
        double way = was == Vec3.ZERO ? 0 : Math.min(4, position().distanceTo(was)); was = position(); boolean belt = Belt.here(l); long t = tickCount; if (way > .01 && power > 0) { power = Math.max(0, power - (int) (way * cost())); tell(); } if (isVehicle() && power > 0) { power = Math.max(0, power - AIR); tell(); }
        if (has(Part.SAILS) && belt) charge(150); if (t % 10 == 0 && way < .05) plug(l); if (t % 40 == 0) Yard.saw(this);
        if (t % 20 == 0 && power > 0) for (Entity e : getPassengers()) if (e instanceof Player p) { if (has(Part.OXYGEN)) { Goliath.breatheIn(Goliath.core(p), 1200); int in = Goliath.fill(Goliath.core(p), Math.min(20_000, power)); if (in > 0) pay(in); } if (has(Part.BUNKS)) { p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, false)); if (p.getFoodData().needsFood() && t % 200 == 0) p.getFoodData().eat(1, .5f); } }
        if (leap > 0) leaping(l); if (!(getFirstPassenger() instanceof ServerPlayer p) || !belt) return; flown += way; caught += way;
        if (has(Part.HORNS) && caught > 90) { caught = 0; if (power > 0) rocks(l, p); } if (has(Part.LANTERN)) lantern(l, p, t);
        if (!radio && flown > 300) { radio = true; Hints.radio(p); } Hints.edge(this, p);
    }
    /** it drinks from any battery or other store of power it floats over */
    private void plug(ServerLevel l) { int want = Math.min(200_000, room() - power); if (want <= 0) return; BlockPos c = blockPosition(); for (BlockPos q : BlockPos.betweenClosed(c.offset(-2, -5, -2), c.offset(2, -1, 2))) { if (l.getBlockEntity(q) == null) continue; var s = l.getCapability(Capabilities.EnergyStorage.BLOCK, q, Direction.UP); if (s == null || !s.canExtract()) continue; int in = s.extractEnergy(want, false); if (in > 0) { charge(in); l.sendParticles(ParticleTypes.ELECTRIC_SPARK, q.getX() + .5, q.getY() + 1.2, q.getZ() + .5, 3, .2, .4, .2, .05); return; } } }
    /** stows something in the hold; gives back what did not fit */
    public ItemStack stow(ItemStack i) { for (int k = 0; k < pages() && !i.isEmpty(); k++) i = hold[k].addItem(i); return i; }
    private void rocks(ServerLevel l, ServerPlayer p) {
        var table = l.getServer().reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, com.daworld.ironstar.IronStar.rl("gameplay/loose_rocks"))); int n = 0; ItemStack one = ItemStack.EMPTY;
        for (ItemStack i : table.getRandomItems(new LootParams.Builder(l).create(LootContextParamSets.EMPTY))) { one = i.copy(); n += i.getCount() - stow(i).getCount(); } if (n == 0) return; Vec3 h = position().add(on(11, 0, 4)); l.sendParticles(ParticleTypes.CRIT, h.x, h.y, h.z, 20, 1, 1, 1, .2); l.playSound(null, blockPosition(), SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 1, .7f); say(p, "caught", 0xC8B890, n, one.getHoverName());
    }
    private void lantern(ServerLevel l, ServerPlayer p, long t) {
        if (is(DARK)) return; if (t % 4 == 0) for (int k = 8; k <= 24; k += 8) { BlockPos q = BlockPos.containing(position().add(0, 3, 0).add(nose().scale(k))); BlockState s = l.getBlockState(q); if (s.isAir() && !s.is(Reg.GLOW.get())) { l.setBlock(q, Reg.GLOW.get().defaultBlockState(), Block.UPDATE_CLIENTS); l.scheduleTick(q, Reg.GLOW.get(), 12); } }
        if (t % 60 != 0 || power < 2000) return; pay(2000); List<Net.Ore> all = new ArrayList<>(); Vec3 c = position().add(nose().scale(24)); BlockPos m = BlockPos.containing(c); for (BlockPos q : BlockPos.betweenClosed(m.offset(-16, -14, -16), m.offset(16, 14, 16))) { if (!l.isLoaded(q)) continue; BlockState s = l.getBlockState(q); if (s.is(Tags.Blocks.ORES) && all.size() < 300) all.add(new Net.Ore(q.immutable(), BuiltInRegistries.BLOCK.getId(s.getBlock()))); }
        if (!all.isEmpty() && p.connection.hasChannel(Net.Ores.TYPE)) PacketDistributor.sendToPlayer(p, new Net.Ores(all));
    }
    public void lamps(int how) { state(FLICKER, how == 1); state(DARK, how == 2); }
    public void turns(boolean on) { state(TURNS, on); }

    // ---- the Star Drive
    /** begins a jump; says why not, or null */
    public String leap(Vec3 to) { if (!drive() || sockets() < FULL) return "no_drive"; if (!Belt.here(level())) return "only_belt"; if (leap > 0) return "leaps"; if (power < JUMP) return "no_power"; leapTo = to; leap = 80; state(LEAPS, true); level().playSound(null, blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2, .6f); return null; }
    private void leaping(ServerLevel l) {
        leap--; Vec3 c = position().add(on(-9, 0, 3.4)); if (leap % 2 == 0) l.sendParticles(ParticleTypes.REVERSE_PORTAL, c.x, c.y, c.z, 30, 3, 3, 3, .3); if (leap > 0) return; state(LEAPS, false); if (!pay(JUMP)) return;
        l.playSound(null, blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, .6f, 1.6f); Yard.move(this, l, leapTo); l.playSound(null, blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, .6f, 1.9f); if (getFirstPassenger() instanceof ServerPlayer p) Yard.award(p, "leap");
    }

    // ---- it can't be broken, and it doesn't get lost
    @Override public boolean hurt(DamageSource s, float n) { if (s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && s.getEntity() == null) { spill(); discard(); return true; } return false; }
    @Override public void kill() { spill(); super.kill(); }
    private void spill() { if (!level().isClientSide) for (SimpleContainer c : hold) { Containers.dropContents(level(), this, c); c.clearContent(); } }
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean canBeCollidedWith() { return true; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean canUsePortal(boolean b) { return false; }
    @Override public boolean ignoreExplosion(net.minecraft.world.level.Explosion e) { return true; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 320 * 320; }
    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(13, 8, 13); }
    @Override protected MovementEmission getMovementEmission() { return MovementEmission.NONE; }
    @Override public ItemStack getPickResult() { return ItemStack.EMPTY; }
    @Override protected void checkFallDamage(double y, boolean g, BlockState s, BlockPos p) { }
    @Override protected void onBelowWorld() { setDeltaMovement(0, .5, 0); setPos(getX(), level().getMinBuildHeight() + 8, getZ()); }
    @Override protected void addAdditionalSaveData(CompoundTag t) { if (owner != null) t.putUUID("owner", owner); t.putInt("build", entityData.get(BUILD)); t.putInt("colors", entityData.get(COLORS)); t.putInt("power", power); t.putBoolean("open", is(OPEN)); for (int k = 0; k < 3; k++) t.put("hold" + k, save(hold[k])); }
    private CompoundTag save(SimpleContainer c) { CompoundTag t = new CompoundTag(); net.minecraft.world.ContainerHelper.saveAllItems(t, c.getItems(), registryAccess()); return t; }
    @Override protected void readAdditionalSaveData(CompoundTag t) { owner = t.hasUUID("owner") ? t.getUUID("owner") : null; entityData.set(BUILD, t.getInt("build")); entityData.set(COLORS, t.contains("colors") ? t.getInt("colors") : -1); power = Math.clamp(t.getInt("power"), 0, room()); tell(); state(OPEN, t.getBoolean("open")); for (int k = 0; k < 3; k++) { hold[k].clearContent(); net.minecraft.world.ContainerHelper.loadAllItems(t.getCompound("hold" + k), hold[k].getItems(), registryAccess()); } }
    public void open(boolean on) { state(OPEN, on); }
}
