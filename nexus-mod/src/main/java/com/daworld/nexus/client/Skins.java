package com.daworld.nexus.client;

import com.daworld.nexus.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Which part of which tower each of its blocks shows. It is part of the land like any other block, so a big tower costs no more than a house. */
final class Skins {
    record Seen(BlockPos centre, Direction facing, String mesh, List<Towers.Cell> cells, int wide, int high, int light) { }
    private record Part(Seen of, long rel) { }
    private static final Map<Long, Part> PARTS = new ConcurrentHashMap<>(); private static final Map<BlockPos, Seen> KNOWN = new HashMap<>(); static final Set<ControllerBE> HERE = Collections.newSetFromMap(new IdentityHashMap<>()); static final Set<HallBE> HALLS = Collections.newSetFromMap(new IdentityHashMap<>());

    static void seen(ControllerBE b, boolean here) {
        BlockPos at = b.getBlockPos(); if (here) { HERE.removeIf(x -> x != b && x.getBlockPos().equals(at)); HERE.add(b); } else HERE.remove(b);
        skin(at, here && b.level > 0 ? new Seen(b.centre(), b.facing(), "tower_" + b.level + "_" + b.style, Towers.of(b.level, b.style).cells(), Tier.values()[b.level - 1].r + 2, Towers.of(b.level, b.style).high(), b.light) : null);
    }
    static void seen(HallBE b, boolean here) {
        BlockPos at = b.getBlockPos(); if (here) { HALLS.removeIf(x -> x != b && x.getBlockPos().equals(at)); HALLS.add(b); } else HALLS.remove(b); if (!here) Crew.gone(b);
        skin(at, here && b.level > 0 ? new Seen(b.centre(b.level), b.facing(), "hall_" + b.level, Halls.of(b.level).cells(), Halls.of(b.level).wide(), Halls.of(b.level).high(), 0) : null);
        // the Rune Pod at its side is a drawing of its own
        skin(at.above(5000), here && b.level > 0 && b.pod > 0 ? new Seen(b.centre(b.level).offset(Towers.turn(Halls.pod(b.level).getX(), 0, Halls.pod(b.level).getZ(), b.facing())), b.facing(), "pod", Halls.LONE, 3, Halls.POD_HIGH, 0) : null);
    }
    private static void skin(BlockPos at, Seen now) {
        Seen was = KNOWN.get(at); if (Objects.equals(was, now)) return;
        if (was != null) { KNOWN.remove(at); PARTS.values().removeIf(p -> p.of == was); fresh(was); }
        if (now != null) { KNOWN.put(at.immutable(), now); for (Towers.Cell c : now.cells) { var r = Towers.turn(c.x(), c.y(), c.z(), now.facing); PARTS.put(now.centre.offset(r).asLong(), new Part(now, BlockPos.asLong(r.getX(), r.getY(), r.getZ()))); } fresh(now); }
    }
    static void clear() { PARTS.clear(); KNOWN.clear(); HERE.clear(); HALLS.clear(); Crew.clear(); }
    private static void fresh(Seen s) { var r = Minecraft.getInstance().levelRenderer; if (Minecraft.getInstance().level == null || r == null) return; int w = s.wide; BlockPos c = s.centre; r.setBlocksDirty(c.getX() - w, c.getY(), c.getZ() - w, c.getX() + w, c.getY() + s.high, c.getZ() + w); }
    static int color(BlockState s, BlockAndTintGetter l, BlockPos p, int i) { Part q = p == null ? null : PARTS.get(p.asLong()); return i != 2 || q == null ? -1 : 0xFF000000 | Look.LIGHT[q.of.light]; }

    static final class Model extends BakedModelWrapper<BakedModel> {
        private static final ModelProperty<Part> PART = new ModelProperty<>(); private static final ChunkRenderTypeSet CUT = ChunkRenderTypeSet.of(RenderType.cutout());
        Model(BakedModel m) { super(m); }
        @Override public ModelData getModelData(BlockAndTintGetter l, BlockPos p, BlockState s, ModelData d) { Part q = PARTS.get(p.asLong()); return q == null ? d : ModelData.builder().with(PART, q).build(); }
        @Override public ChunkRenderTypeSet getRenderTypes(BlockState s, RandomSource r, ModelData d) { return CUT; }
        @Override public List<BakedQuad> getQuads(BlockState s, Direction side, RandomSource r, ModelData d, RenderType t) { Part q = d.get(PART); return side != null || q == null || t != null && t != RenderType.cutout() ? List.of() : Mesh.parts(q.of.mesh, q.of.facing).getOrDefault(q.rel, List.of()); }
        @Override public List<BakedQuad> getQuads(BlockState s, Direction side, RandomSource r) { return List.of(); }
        @Override public boolean useAmbientOcclusion() { return false; }
    }
}
