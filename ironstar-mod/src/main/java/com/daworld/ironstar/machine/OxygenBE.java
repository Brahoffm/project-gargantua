package com.daworld.ironstar.machine;

import com.daworld.ironstar.Reg8;
import com.daworld.ironstar.item.Goliath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

/** The Oxygen Station: with power it pumps oxygen into the Goliath Suit of everyone who stands near, in any world and under water too. Nothing else fills a tank. */
public class OxygenBE extends SmallBE {
    /** blocks around it; ticks of oxygen it gives in a second; power for a minute of oxygen */
    public static final int REACH = 4, GIVES = 1200, COST = 5000; private static final int EVERY = 10;
    public final Cell cell = new Cell(500_000, 20_000, 0, this::setChanged);
    public OxygenBE(BlockPos p, BlockState s) { super(Reg8.OXYGEN_BE.get(), p, s); }
    /** fills a core with up to so many ticks, as far as the power goes; says how many went in */
    private int pump(ItemStack core, int most) {
        int n = Goliath.breatheIn(core, (int) Math.min(most, cell.getEnergyStored() * 1200L / COST)); if (n > 0) { cell.use((int) (n * (long) COST / 1200)); setChanged(); } return n;
    }
    @Override public void tick() {
        if (!(level instanceof ServerLevel l) || l.getGameTime() % EVERY != 0) return; boolean on = cell.getEnergyStored() >= COST && !l.hasNeighborSignal(worldPosition); lit(on); if (!on) return;
        Vec3 c = Vec3.atCenterOf(worldPosition);
        for (Player p : l.getEntitiesOfClass(Player.class, new AABB(worldPosition).inflate(REACH), q -> q.isAlive() && !q.isSpectator() && Goliath.whole(q) != null)) {
            ItemStack core = Goliath.core(p); if (pump(core, GIVES * EVERY / 20) == 0) continue; boolean full = Goliath.used(core) == 0; Vec3 from = c.add(0, .5, 0), way = p.position().add(0, 1.1, 0).subtract(from);
            for (int k = 0; k < 7; k++) { Vec3 at = from.add(way.scale(k / 10.0)).add(0, Math.sin(k / 10.0 * Math.PI) * .3 - .1, 0); l.sendParticles(new DustParticleOptions(new org.joml.Vector3f(.35f, .8f, 1), .55f), at.x, at.y, at.z, 1, .03, .03, .03, 0); }
            l.playSound(null, worldPosition, full ? SoundEvents.BEACON_POWER_SELECT : SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, SoundSource.BLOCKS, full ? .5f : .35f, full ? 1.6f : 1 + Goliath.breath(core) * .5f);
            p.displayClientMessage((full ? Component.translatable("ironstar.oxygen.full") : Component.translatable("ironstar.oxygen.tank", Goliath.time(Goliath.oxygen(core)), Goliath.time(Goliath.tank(core)))).withColor(0x7FD8FF), true);
        }
    }
    /** a core in the hand is filled at once; otherwise it says how it is doing */
    @Override public boolean click(Player p, ItemStack held) {
        if (level.isClientSide) return true; boolean on = cell.getEnergyStored() >= COST;
        if (Goliath.tank(held) > 0 && Goliath.used(held) > 0 && on) { pump(held, Integer.MAX_VALUE); level.playSound(null, worldPosition, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, .5f, 1.6f); p.displayClientMessage(Component.translatable("ironstar.oxygen.tank", Goliath.time(Goliath.oxygen(held)), Goliath.time(Goliath.tank(held))).withColor(0x7FD8FF), true); return true; }
        p.displayClientMessage((on ? Component.translatable("ironstar.oxygen.ready", REACH, String.format("%,d", cell.getEnergyStored())) : Component.translatable("ironstar.oxygen.no_power")).withColor(on ? 0x7FD8FF : 0xF2A33A), true); return true;
    }
    @Override public int signal() { return (int) Math.ceil(15.0 * cell.getEnergyStored() / cell.getMaxEnergyStored()); }
    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.putInt("energy", cell.getEnergyStored()); }
    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); cell.set(t.getInt("energy")); }
}
