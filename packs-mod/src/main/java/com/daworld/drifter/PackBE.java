package com.daworld.drifter;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.energy.ComponentEnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;

/** Holds the pack that was put down. Its inside stays where it always is, so it is the same pack in the world and on the back. */
public final class PackBE extends BlockEntity {
    private ItemStack pack = ItemStack.EMPTY; private Player by;
    public PackBE(BlockPos at, BlockState s) { super(Drifter.PLACED_BE.get(), at, s); }

    public ItemStack pack() { return pack; }
    public void put(ItemStack s) { pack = s; setChanged(); if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3); }
    /** the game gives a creative player back what they used, but there is only one of this pack: a tick later it goes out of their hands */
    void by(Player p) { by = p; }
    private static boolean same(ItemStack a, ItemStack b) { return a.getItem() instanceof PackItem && a.has(Drifter.ID.get()) && a.get(Drifter.ID.get()).equals(b.get(Drifter.ID.get())); }
    /** takes the pack out of the block */
    ItemStack lift() { ItemStack s = pack; Store st = store(); if (st != null) PackMenu.note(s, st); pack = ItemStack.EMPTY; setChanged(); return s; }
    /** what is inside; null on the client */
    public Store store() { return pack.isEmpty() || !(level instanceof ServerLevel l) ? null : Store.of(l.getServer(), pack); }

    static void tick(Level l, BlockPos at, BlockState s, PackBE b) {
        if (b.by != null) { for (InteractionHand h : InteractionHand.values()) if (same(b.by.getItemInHand(h), b.pack)) b.by.setItemInHand(h, ItemStack.EMPTY); b.by = null; }
        Store st = b.store(); if (st == null) return; Tier t = ((PackItem) b.pack.getItem()).tier; int was = PackItem.power(b.pack); long n = l.getGameTime();
        if (st.boost().light() && n % 20 == 0) Powers.give(b.pack, st.boost().power());
        if (t.pull() && st.pull && n % 2 == 0) Powers.pull(l, new AABB(at), Vec3.atCenterOf(at), null, b.pack, st);
        if (PackItem.power(b.pack) != was) b.setChanged();
    }

    // ---------- pipes and cables
    IItemHandler items() { Store s = store(); return s == null ? null : s.slots(); }
    IEnergyStorage power() {
        if (!(pack.getItem() instanceof PackItem i) || i.tier.power == 0) return null;
        return new ComponentEnergyStorage(pack, Drifter.POWER.get(), i.tier.power, i.tier.power, 0) { @Override public int receiveEnergy(int n, boolean sim) { if (isRemoved() || pack.isEmpty()) return 0; int got = super.receiveEnergy(n, sim); if (got > 0 && !sim) setChanged(); return got; } };
    }

    // ---------- saving
    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); if (!pack.isEmpty()) t.put("pack", pack.save(r)); }
    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); pack = ItemStack.parseOptional(r, t.getCompound("pack")); }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { return saveCustomOnly(r); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
