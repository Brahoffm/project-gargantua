package com.daworld.nexus.build;

import it.unimi.dsi.fastutil.objects.Object2IntLinkedOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;

import java.util.*;

/** A scanned building: only what it looks like. Nothing that lay in its chests, and nothing that would be worth more than the blocks it is paid with. */
public final class Plan {
    public final String id; public String name; public final int w, h, d; public final List<BlockState> palette; /** 0 is air */ public final short[] cells; public boolean dirty = true; private int blocks = -1;
    public Plan(String id, String name, int w, int h, int d, List<BlockState> palette, short[] cells) { this.id = id; this.name = name; this.w = w; this.h = h; this.d = d; this.palette = palette; this.cells = cells; }
    public int at(int x, int y, int z) { return (y * d + z) * w + x; }
    public BlockPos pos(int i) { return new BlockPos(i % w, i / (w * d), i / w % d); }
    public BlockState state(int i) { return palette.get(cells[i]); }
    public int blocks() { if (blocks < 0) { int n = 0; for (short c : cells) if (c != 0) n++; blocks = n; } return blocks; }

    private static final Set<String> KEPT = Set.of("facing", "axis", "half", "type", "shape", "rotation", "north", "east", "south", "west", "up", "down", "hinge", "open", "face", "attachment", "hanging", "layers", "candles", "pickles", "part", "orientation", "vertical_direction", "thickness", "in_wall", "flower_amount");
    @SuppressWarnings({"unchecked", "rawtypes"}) private static BlockState copy(BlockState from, BlockState to) { for (Property p : from.getProperties()) if (KEPT.contains(p.getName()) && to.hasProperty(p)) to = to.setValue(p, from.getValue(p)); return to; }
    /** what may be built of this block, or air: it needs an item that places just this block */
    public static BlockState clean(BlockState s) {
        if (s.isAir() || s.getBlock() instanceof LiquidBlock) return Blocks.AIR.defaultBlockState(); Item i = s.getBlock().asItem(); if (!(i instanceof BlockItem b)) return Blocks.AIR.defaultBlockState();
        boolean wall = b instanceof StandingAndWallBlockItem && s.getBlock() != b.getBlock(); return copy(s, wall ? s.getBlock().defaultBlockState() : b.getBlock().defaultBlockState());
    }
    /** how many of its item one block costs; the other halves of doors, beds and tall plants come with the first */
    public static int cost(BlockState s) {
        if (s.isAir()) return 0; if (s.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && s.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) return 0; if (s.hasProperty(BlockStateProperties.BED_PART) && s.getValue(BlockStateProperties.BED_PART) == BedPart.HEAD) return 0;
        if (s.hasProperty(BlockStateProperties.SLAB_TYPE) && s.getValue(BlockStateProperties.SLAB_TYPE) == SlabType.DOUBLE) return 2; for (IntegerProperty p : new IntegerProperty[]{BlockStateProperties.LAYERS, BlockStateProperties.CANDLES, BlockStateProperties.PICKLES, BlockStateProperties.FLOWER_AMOUNT}) if (s.hasProperty(p)) return s.getValue(p); return 1;
    }
    private Map<Item, Integer> needs;
    /** all it takes, most of all first */ public Map<Item, Integer> needs() { if (needs != null) return needs; var m = new Object2IntLinkedOpenHashMap<Item>(); for (short c : cells) if (c != 0) { BlockState s = palette.get(c); int n = cost(s); if (n > 0) m.addTo(s.getBlock().asItem(), n); } List<Map.Entry<Item, Integer>> l = new ArrayList<>(m.entrySet()); l.sort(Map.Entry.<Item, Integer>comparingByValue().reversed()); Map<Item, Integer> r = new LinkedHashMap<>(); l.forEach(e -> r.put(e.getKey(), e.getValue())); return needs = r; }
    public static Plan scan(Level l, BlockPos a, BlockPos b, String id, String name) {
        BlockPos lo = BlockPos.min(a, b), hi = BlockPos.max(a, b); int w = hi.getX() - lo.getX() + 1, h = hi.getY() - lo.getY() + 1, d = hi.getZ() - lo.getZ() + 1; List<BlockState> pal = new ArrayList<>(List.of(Blocks.AIR.defaultBlockState())); Map<BlockState, Short> at = new HashMap<>(); at.put(pal.getFirst(), (short) 0); short[] c = new short[w * h * d]; BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(); int i = 0;
        for (int y = 0; y < h; y++) for (int z = 0; z < d; z++) for (int x = 0; x < w; x++, i++) { BlockState s = clean(l.getBlockState(p.set(lo.getX() + x, lo.getY() + y, lo.getZ() + z))); Short k = at.get(s); if (k == null) { if (pal.size() > 30_000) continue; k = (short) pal.size(); pal.add(s); at.put(s, k); } c[i] = k; }
        return new Plan(id, name, w, h, d, pal, c);
    }
    public CompoundTag save() {
        CompoundTag t = new CompoundTag(); t.putString("id", id); t.putString("name", name); t.putIntArray("size", new int[]{w, h, d}); ListTag l = new ListTag(); palette.forEach(s -> l.add(NbtUtils.writeBlockState(s))); t.put("palette", l); byte[] b = new byte[cells.length * 2]; for (int i = 0; i < cells.length; i++) { b[i * 2] = (byte) (cells[i] >> 8); b[i * 2 + 1] = (byte) cells[i]; } t.putByteArray("cells", b); return t;
    }
    public static Plan load(CompoundTag t) {
        int[] s = t.getIntArray("size"); List<BlockState> l = new ArrayList<>(); var g = BuiltInRegistries.BLOCK.asLookup(); for (Tag x : t.getList("palette", 10)) l.add(NbtUtils.readBlockState(g, (CompoundTag) x)); byte[] b = t.getByteArray("cells"); short[] c = new short[b.length / 2]; for (int i = 0; i < c.length; i++) { c[i] = (short) (b[i * 2] << 8 | b[i * 2 + 1] & 255); if (c[i] != 0 && l.get(c[i]).isAir()) c[i] = 0; }
        Plan p = new Plan(t.getString("id"), t.getString("name"), s[0], s[1], s[2], l, c); p.dirty = false; return p;
    }
}
