package com.daworld.ironstar.world;

import com.daworld.ironstar.IronStar;
import com.daworld.ironstar.Reg10;
import com.daworld.ironstar.Reg9;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** A ruin: one template, drawn by tools/ruins.py, set down in a place that suits it. The Long Stair is the only one made of several. */
public final class Ruin extends Structure {
    /** adrift beside an island of the belt; on the floor of a hall; down from a hall to the lake; in the lake; anywhere in the Hollow */
    public enum Spot implements StringRepresentable { DRIFT, HALL, SHAFT, LAKE, HOLLOW; static final Codec<Spot> CODEC = StringRepresentable.fromEnum(Spot::values); @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); } }
    /** "ground" is the layer of the template that people walk on */
    public static final MapCodec<Ruin> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i), ResourceLocation.CODEC.fieldOf("template").forGetter(s -> s.template), Spot.CODEC.fieldOf("spot").forGetter(s -> s.spot), Codec.INT.fieldOf("ground").forGetter(s -> s.ground)).apply(i, Ruin::new));
    public final ResourceLocation template; public final Spot spot; public final int ground;
    public Ruin(StructureSettings s, ResourceLocation template, Spot spot, int ground) { super(s); this.template = template; this.spot = spot; this.ground = ground; }
    /** how high a turn of the stair is */
    public static final int TURN = 16;

    private static boolean open(BlockState s) { return s.isAir(); }
    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        var all = c.structureTemplateManager(); Vec3i size = all.getOrCreate(spot == Spot.SHAFT ? template.withSuffix("_turn") : template).getSize(); int hx = size.getX() / 2, hz = size.getZ() / 2; RandomSource r = c.random(); Rotation turn = Rotation.getRandom(r);
        BlockPos at = switch (spot) { case DRIFT -> drift(c, Math.max(hx, hz), size.getY()); case HALL -> hall(c); case SHAFT -> shaft(c); case LAKE -> lake(c); case HOLLOW -> { BlockPos m = new BlockPos(c.chunkPos().getMiddleBlockX(), 80 + r.nextInt(36), c.chunkPos().getMiddleBlockZ()); yield Math.max(Math.abs(m.getX()), Math.abs(m.getZ())) < Weight.ARENA + 60 ? null : m; } };
        if (at == null) return Optional.empty();
        return Optional.of(new GenerationStub(at, b -> {
            if (spot != Spot.SHAFT) { b.addPiece(new Piece(all, template, at.offset(-hx, -ground, -hz), turn)); return; }
            int y = at.getY(); b.addPiece(new Piece(all, template.withSuffix("_top"), new BlockPos(at.getX() - hx, y, at.getZ() - hz), turn)); for (y -= TURN; y >= Deep.SHORE + 1; y -= TURN) b.addPiece(new Piece(all, template.withSuffix("_turn"), new BlockPos(at.getX() - hx, y, at.getZ() - hz), turn));
            b.addPiece(new Piece(all, template.withSuffix("_foot"), new BlockPos(at.getX() - hx, y, at.getZ() - hz), turn));
        }));
    }
    private static NoiseColumn column(GenerationContext c, int x, int z) { return c.chunkGenerator().getBaseColumn(x, z, c.heightAccessor(), c.randomState()); }
    /** near an island and level with it, but touching nothing */
    private BlockPos drift(GenerationContext c, int half, int high) {
        int mx = c.chunkPos().getMiddleBlockX(), mz = c.chunkPos().getMiddleBlockZ(); List<Integer> tops = new ArrayList<>();
        for (int k = 0; k < 12; k++) { double a = k * Math.PI / 6; int d = half + 6 + k % 3 * 5, h = c.chunkGenerator().getFirstOccupiedHeight(mx + (int) (Math.cos(a) * d), mz + (int) (Math.sin(a) * d), Heightmap.Types.WORLD_SURFACE_WG, c.heightAccessor(), c.randomState()); if (h > 50 && h < 190) tops.add(h); }
        if (tops.isEmpty()) return null; java.util.Collections.shuffle(tops, new java.util.Random(c.random().nextLong())); List<NoiseColumn> in = new ArrayList<>(); for (int x = -half; x <= half; x += 6) for (int z = -half; z <= half; z += 6) if (x * x + z * z <= (half + 2) * (half + 2)) in.add(column(c, mx + x, mz + z));
        for (int n = 0; n < Math.min(4, tops.size()); n++) for (int up : new int[]{1, 7, -6}) { int y = tops.get(n) + up, low = y - ground; if (low < 8 || low + high > 250) continue; boolean free = true; for (NoiseColumn q : in) { for (int k = low - 1; k <= low + high && free; k += 2) free = open(q.getBlock(k)); if (!free) break; } if (free) return new BlockPos(mx, y, mz); }
        return null;
    }
    private static final int[][] TRIES = {{0, 0}, {-7, -7}, {7, 7}, {-7, 7}, {7, -7}};
    /** the floor of a hall with room above it, or 0 */
    private static int floor(NoiseColumn q, int room) { int y = Deep.TOP - 10; while (y > Deep.NARROWS + 2 && !open(q.getBlock(y))) y--; int top = y; while (y > Deep.NARROWS + 2 && open(q.getBlock(y))) y--; return !open(q.getBlock(y)) && y > Deep.NARROWS + 2 && top - y >= room ? y : 0; }
    private BlockPos hall(GenerationContext c) { for (int[] t : TRIES) { int x = c.chunkPos().getMiddleBlockX() + t[0], z = c.chunkPos().getMiddleBlockZ() + t[1], y = floor(column(c, x, z), 14); if (y > 0) return new BlockPos(x, y, z); } return null; }
    /** where a hall lies over the Narrows, and the lake or its cave lies under them */
    private BlockPos shaft(GenerationContext c) {
        for (int[] t : TRIES) { int x = c.chunkPos().getMiddleBlockX() + t[0], z = c.chunkPos().getMiddleBlockZ() + t[1]; NoiseColumn q = column(c, x, z); int y = floor(q, 8); if (y == 0) continue; int free = 0; for (int k = Deep.SHORE; k < Deep.LAKE; k++) if (open(q.getBlock(k))) free++; if (free >= 10) return new BlockPos(x, y, z); } return null;
    }
    private BlockPos lake(GenerationContext c) {
        for (int[] t : TRIES) { int x = c.chunkPos().getMiddleBlockX() + t[0], z = c.chunkPos().getMiddleBlockZ() + t[1]; boolean ok = true; for (int k = 0; k < 5 && ok; k++) { NoiseColumn q = column(c, x + (k % 3 - 1) * 8 * (k < 3 ? 1 : 0), z + (k > 2 ? (k * 2 - 7) * 8 : 0)); ok = q.getBlock(Deep.SHORE - 1).is(Reg9.LIGHT.get()); for (int y = Deep.SHORE; y < Deep.SHORE + 16 && ok; y += 2) ok = open(q.getBlock(y)); } if (ok) return new BlockPos(x, Deep.SHORE, z); } return null;
    }
    @Override public StructureType<?> type() { return Reg10.RUIN.get(); }

    public static final class Piece extends TemplateStructurePiece {
        private static StructurePlaceSettings how(StructureTemplateManager m, ResourceLocation t, Rotation r) { Vec3i s = m.getOrCreate(t).getSize(); return new StructurePlaceSettings().setRotation(r).setRotationPivot(new BlockPos(s.getX() / 2, 0, s.getZ() / 2)).addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK).setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING); }
        public Piece(StructureTemplateManager m, ResourceLocation t, BlockPos at, Rotation r) { super(Reg10.RUIN_PIECE.get(), 0, m, t, t.toString(), how(m, t, r), at); }
        public Piece(StructureTemplateManager m, CompoundTag t) { super(Reg10.RUIN_PIECE.get(), t, m, id -> how(m, id, Rotation.values()[t.getByte("turn") & 3])); }
        @Override protected void addAdditionalSaveData(net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext c, CompoundTag t) { super.addAdditionalSaveData(c, t); t.putByte("turn", (byte) placeSettings.getRotation().ordinal()); }
        @Override protected void handleDataMarker(String n, BlockPos p, ServerLevelAccessor l, RandomSource r, BoundingBox b) { }
    }
    public static ResourceLocation id(String n) { return IronStar.rl("ruins/" + n); }
}
