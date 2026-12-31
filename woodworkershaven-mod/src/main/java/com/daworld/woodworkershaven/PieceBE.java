package com.daworld.woodworkershaven;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Every block of a piece knows how the piece looks. The first block alone holds what is kept inside. */
public final class PieceBE extends BlockEntity {
    /** everything the model has to know besides the state of the block */
    public record Look(List<String> looks, boolean done, List<Integer> got) { }
    public static final ModelProperty<Look> LOOK = new ModelProperty<>();

    public final Piece piece; private List<String> looks; private boolean done = true; private int[] got;
    int taps, strokes; boolean held, gone, free; private int viewers; private ItemStack load = ItemStack.EMPTY; private Inside inside;
    public PieceBE(BlockPos at, BlockState s) { super(WoodworkersHaven.PIECE_BE.get(), at, s); piece = ((PieceBlock) s.getBlock()).piece; looks = piece.looks(); got = new int[piece.needs().size()]; }

    public List<String> looks() { return looks; }
    public boolean done() { return done; }
    public int got(int i) { return got[i]; }
    public ItemStack load() { return load; }
    void load(ItemStack s) { load = s; strokes = 0; send(); }
    boolean complete() { for (int i = 0; i < got.length; i++) if (got[i] < piece.needs().get(i).count()) return false; return true; }
    /** the block that holds the inside */
    public PieceBE first() { PieceBlock b = (PieceBlock) getBlockState().getBlock(); return level != null && level.getBlockEntity(b.first(getBlockState(), worldPosition)) instanceof PieceBE e && e.piece == piece ? e : null; }

    void start(List<String> l, boolean d) { looks = List.copyOf(l); done = d; got = new int[piece.needs().size()]; taps = 0; send(); }
    /** changes the whole piece, in all its blocks */
    void all(List<String> l, boolean d, int[] g) {
        PieceBlock b = (PieceBlock) getBlockState().getBlock(); List<String> to = List.copyOf(l); int[] n = g.clone();
        b.each(level, getBlockState(), worldPosition, (at, s) -> { if (level.getBlockEntity(at) instanceof PieceBE e) { e.looks = to; e.done = d; e.got = n.clone(); e.send(); } });
    }
    private void send() { setChanged(); if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3); }

    // ---------- building it
    /** which need this part goes to, or -1 */
    int fits(ItemStack s) {
        String part = s.getItem() instanceof PartItem p ? p.kind : s.is(WoodworkersHaven.PANES) ? "glass" : null; if (part == null) return -1; String f = Finish.of(s);
        for (int i = 0; i < got.length; i++) { Piece.Need n = piece.needs().get(i); if (got[i] < n.count() && n.part().equals(part) && (n.slot() < 0 || !begun(n.slot()) || looks.get(n.slot()).equals(f))) return i; }
        return -1;
    }
    boolean begun(int slot) { for (int i = 0; i < got.length; i++) if (piece.needs().get(i).slot() == slot && got[i] > 0) return true; return false; }
    /** puts in as many as it needs and says how many */
    int add(ItemStack s) {
        int i = fits(s); if (i < 0) return 0; Piece.Need n = piece.needs().get(i); int k = Math.min(s.getCount(), n.count() - got[i]); int[] g = got.clone(); g[i] += k; List<String> l = looks;
        if (n.slot() >= 0) { l = new ArrayList<>(looks); l.set(n.slot(), Finish.of(s)); } all(l, false, g); return k;
    }
    /** gives back the part that was put in last, or nothing */
    List<ItemStack> undo() { for (int i = got.length - 1; i >= 0; i--) if (got[i] > 0) { List<ItemStack> r = parts(i); int[] g = got.clone(); g[i] = 0; all(looks, false, g); return r; } return List.of(); }
    private List<ItemStack> parts(int i) {
        if (got[i] == 0) return List.of(); Piece.Need n = piece.needs().get(i);
        return List.of(n.part().equals("glass") ? new ItemStack(net.minecraft.world.item.Items.GLASS_PANE, got[i]) : WoodworkersHaven.part(n.part()).of(n.slot() < 0 ? "" : looks.get(n.slot()), got[i]));
    }
    void finish() { all(looks, true, new int[got.length]); }
    void restyle(int slot, String f) { List<String> l = new ArrayList<>(looks); l.set(slot, f); all(l, true, got); }
    /** the piece as an item, or the parts that were in it */
    public List<ItemStack> drops() {
        if (!done) { List<ItemStack> r = new ArrayList<>(); for (int i = 0; i < got.length; i++) r.addAll(parts(i)); return r; }
        return List.of(asItem());
    }
    public ItemStack asItem() { ItemStack s = new ItemStack(getBlockState().getBlock()); if (!piece.slots().isEmpty() && !looks.equals(piece.looks())) s.set(WoodworkersHaven.FINISH.get(), looks); return s; }

    // ---------- what is kept in it
    public final class Inside extends SimpleContainer {
        Inside() { super(piece.rows * 9); }
        @Override public void setChanged() { super.setChanged(); PieceBE.this.setChanged(); }
        @Override public boolean stillValid(Player p) { return !gone && !isRemoved() && done && p.level() == level && p.distanceToSqr(worldPosition.getX() + piece.w() / 2d, worldPosition.getY() + .5, worldPosition.getZ() + piece.w() / 2d) < 100; }
        @Override public void startOpen(Player p) { if (!p.isSpectator() && viewers++ == 0) doors(true); }
        @Override public void stopOpen(Player p) { if (!p.isSpectator() && viewers > 0 && --viewers == 0 && !held) doors(false); }
        NonNullList<ItemStack> list() { return getItems(); }
    }
    public Inside inside() { if (inside == null && piece.rows > 0) inside = new Inside(); return inside; }
    public IItemHandler handler() { PieceBE f = done && piece.rows > 0 ? first() : null; return f == null ? null : new InvWrapper(f.inside()); }
    void doors(boolean open) {
        if (gone || level == null || !(getBlockState().getBlock() instanceof PieceBlock b) || !piece.doors || getBlockState().getValue(PieceBlock.OPEN) == open) return;
        b.each(level, getBlockState(), worldPosition, (at, s) -> level.setBlock(at, s.setValue(PieceBlock.OPEN, open), 3));
        level.playSound(null, worldPosition, open ? net.minecraft.sounds.SoundEvents.BARREL_OPEN : net.minecraft.sounds.SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, .5f, 1.1f);
    }

    // ---------- saving and sending
    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); look(t, r); if (held) t.putBoolean("held", true); if (inside != null) ContainerHelper.saveAllItems(t, inside.list(), r); }
    private void look(CompoundTag t, HolderLookup.Provider r) { ListTag l = new ListTag(); looks.forEach(s -> l.add(StringTag.valueOf(s))); t.put("looks", l); t.putBoolean("done", done); t.putIntArray("got", got); t.putInt("taps", taps); if (!load.isEmpty()) t.put("load", load.save(r)); t.putInt("strokes", strokes); }
    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.loadAdditional(t, r); List<String> l = t.getList("looks", Tag.TAG_STRING).stream().map(Tag::getAsString).toList(); looks = l.size() == piece.slots().size() ? l : piece.looks(); done = !t.contains("done") || t.getBoolean("done"); got = Arrays.copyOf(t.getIntArray("got"), piece.needs().size()); taps = t.getInt("taps");
        load = ItemStack.parseOptional(r, t.getCompound("load")); strokes = t.getInt("strokes"); held = t.getBoolean("held"); if (t.contains("Items") && inside() != null) { inside.list().clear(); ContainerHelper.loadAllItems(t, inside.list(), r); }
        if (level != null && level.isClientSide) { requestModelDataUpdate(); level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 8); }
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { CompoundTag t = new CompoundTag(); look(t, r); return t; }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public ModelData getModelData() { return ModelData.builder().with(LOOK, new Look(looks, done, Arrays.stream(got).boxed().toList())).build(); }
}
