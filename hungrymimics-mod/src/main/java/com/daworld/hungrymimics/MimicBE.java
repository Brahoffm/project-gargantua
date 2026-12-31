package com.daworld.hungrymimics;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** The belly and the mood of a mimic. */
public abstract class MimicBE extends BlockEntity {
    public final SimpleContainer box;
    /** only for the picture: never saved */
    public float awake, awakeBefore; public int act, actAge, actInfo; protected boolean known;
    MimicBE(BlockEntityType<?> t, BlockPos p, BlockState s, int slots) {
        super(t, p, s); box = new SimpleContainer(slots) { @Override public void setChanged() { super.setChanged(); changed(); } @Override public boolean stillValid(Player p) { return !isRemoved(); } };
    }
    public Direction facing() { return getBlockState().getValue(MimicBlock.FACING); }
    public List<ItemStack> all() { return box.getItems(); }
    void changed() { setChanged(); if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3); }
    void show(int act, int info) { if (level != null) level.blockEvent(worldPosition, getBlockState().getBlock(), act, info); }
    void sound(SoundEvent s, float loud, float high) { level.playSound(null, worldPosition, s, SoundSource.BLOCKS, loud, high); }
    void hear(SoundEvent s, float loud, float high) { level.playLocalSound(worldPosition, s, SoundSource.BLOCKS, loud, high, false); }
    static void give(Player p, ItemStack s) { if (!s.isEmpty() && !p.getInventory().add(s)) p.drop(s, false); }

    @Override public boolean triggerEvent(int id, int n) { if (id <= 0) return false; if (level.isClientSide) start(id, n); return true; }
    protected void start(int id, int n) { act = id; actAge = 0; actInfo = n; }
    void wake(Level l, BlockPos p, boolean up) { awakeBefore = awake; boolean near = up || act != 0 || l.hasNearbyAlivePlayer(p.getX() + .5, p.getY() + .5, p.getZ() + .5, 6); awake = Mth.clamp(awake + (near ? .1f : -.07f), 0, 1); }

    /** a slot has something else in it than before; only on the player's side, and not when the block is first seen */
    protected void arrived(int slot, ItemStack s) { }
    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) { super.saveAdditional(t, p); CompoundTag c = new CompoundTag(); ContainerHelper.saveAllItems(c, box.getItems(), p); t.put("box", c); }
    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.loadAdditional(t, p); NonNullList<ItemStack> now = NonNullList.withSize(box.getContainerSize(), ItemStack.EMPTY); ContainerHelper.loadAllItems(t.getCompound("box"), now, p);
        for (int i = 0; i < now.size(); i++) { ItemStack old = box.getItem(i), s = now.get(i); box.getItems().set(i, s); if (known && level != null && level.isClientSide && !s.isEmpty() && !ItemStack.isSameItem(old, s)) arrived(i, s.copy()); } known = true;
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider p) { return saveCustomOnly(p); }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
