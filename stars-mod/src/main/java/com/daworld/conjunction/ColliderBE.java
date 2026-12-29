package com.daworld.conjunction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/** Two altars and what comes of them: 0 and 1 are thrown at each other, 2 is the star. */
public final class ColliderBE extends BlockEntity {
    public int done, takes = 60; private boolean loading;
    /** client: when the last two met */ public long hit = -1000;
    public final SimpleContainer c = new SimpleContainer(3) {
        @Override public void setChanged() { super.setChanged(); if (!loading) send(); }
        @Override public boolean canPlaceItem(int i, ItemStack s) { return i < 2 && fits(s); }
    };
    public ColliderBE(BlockPos p, BlockState s) { super(Conjunction.COLLIDER_BE.get(), p, s); }
    static boolean fits(ItemStack s) { return Star.of(s) != null || s.getItem() instanceof Catalyst || Kinds.made(s) != null; }

    /** what these two would make, if there is room for it */
    public Collide next() { Collide n = Collide.of(c.getItem(0), c.getItem(1)); if (n == null) return null; ItemStack o = c.getItem(2); return o.isEmpty() || o.getCount() < o.getMaxStackSize() && ItemStack.isSameItemSameComponents(o, Star.stack(n.out())) ? n : null; }
    void tick() {
        if (level == null) return; Collide n = next(); if (n == null) { done = 0; return; } if (level.isClientSide) { if (done < takes) done++; return; }
        takes = Config.COLLIDE.get(); if (done == 0) send(); if (++done < takes) return;
        done = 0; loading = true; use(0, n.useA(), n.hurtA()); use(1, n.useB(), n.hurtB()); ItemStack o = c.getItem(2); if (o.isEmpty()) c.setItem(2, Star.stack(n.out())); else o.grow(1); loading = false; send();
        if (level instanceof ServerLevel l) { double x = worldPosition.getX() + .5, y = worldPosition.getY() + 1.55, z = worldPosition.getZ() + .5; l.sendParticles(ParticleTypes.END_ROD, x, y, z, 24, .05, .05, .05, .12); l.playSound(null, worldPosition, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.BLOCKS, 1, .6f); l.playSound(null, worldPosition, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.BLOCKS, .5f, 1.3f); l.blockEvent(worldPosition, getBlockState().getBlock(), 1, 0); }
    }
    private void use(int i, int n, boolean hurt) { ItemStack s = c.getItem(i); if (hurt) { s.setDamageValue(s.getDamageValue() + 1); if (s.getDamageValue() >= s.getMaxDamage()) c.setItem(i, ItemStack.EMPTY); } else s.shrink(n); }
    @Override public boolean triggerEvent(int id, int a) { if (id != 1) return super.triggerEvent(id, a); if (level != null && level.isClientSide) hit = level.getGameTime(); return true; }

    /** pipes: catalysts to one altar, all else to the other, and only the stars that are done come out */
    public final IItemHandler pipes = new IItemHandler() {
        @Override public int getSlots() { return 3; }
        @Override public ItemStack getStackInSlot(int s) { return c.getItem(s); }
        @Override public ItemStack insertItem(int s, ItemStack st, boolean sim) {
            if (!isItemValid(s, st)) return st; ItemStack at = c.getItem(s); if (!at.isEmpty() && !ItemStack.isSameItemSameComponents(at, st)) return st;
            int n = Math.min(st.getCount(), st.getMaxStackSize() - at.getCount()); if (n <= 0) return st; if (!sim) c.setItem(s, st.copyWithCount(at.getCount() + n)); return st.copyWithCount(st.getCount() - n);
        }
        @Override public ItemStack extractItem(int s, int n, boolean sim) { if (s != 2) return ItemStack.EMPTY; ItemStack o = c.getItem(2); if (sim) return o.copyWithCount(Math.min(n, o.getCount())); ItemStack r = o.split(n); if (!r.isEmpty()) c.setChanged(); return r; }
        @Override public int getSlotLimit(int s) { return 64; }
        @Override public boolean isItemValid(int s, ItemStack st) { return s < 2 && fits(st) && st.getItem() instanceof Catalyst == (s == 1); }
    };

    private void send() { setChanged(); if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS); }
    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); ContainerHelper.saveAllItems(t, c.getItems(), r); t.putInt("done", done); t.putInt("takes", takes); }
    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); loading = true; c.clearContent(); ContainerHelper.loadAllItems(t, c.getItems(), r); loading = false; done = t.getInt("done"); if (t.getInt("takes") > 0) takes = t.getInt("takes"); }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { return saveWithoutMetadata(r); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
