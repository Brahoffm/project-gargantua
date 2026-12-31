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
    record Seen(BlockPos centre, Direction facing, int level, int style, int light) { }
    private record Part(Seen of, long rel) { }
    private static final Map<Long, Part> PARTS = new ConcurrentHashMap<>(); private static final Map<BlockPos, Seen> KNOWN = new HashMap<>(); static final Set<ControllerBE> HERE = Collections.newSetFromMap(new IdentityHashMap<>());

    static void seen(ControllerBE b, boolean here) {
        BlockPos at = b.getBlockPos(); if (here) { HERE.removeIf(x -> x != b && x.getBlockPos().equals(at)); HERE.add(b); } else HERE.remove(b); Seen was = KNOWN.get(at), now = here && b.level > 0 ? new Seen(b.centre(), b.facing(), b.level, b.style, b.light) : null; if (Objects.equals(was, now)) return;
        if (was != null) { KNOWN.remove(at); PARTS.values().removeIf(p -> p.of == was); fresh(was); }
        if (now != null) { KNOWN.put(at.immutable(), now); for (Towers.Cell c : Towers.of(now.level, now.style).cells()) { var r = Towers.turn(c.x(), c.y(), c.z(), now.facing); PARTS.put(now.centre.offset(r).asLong(), new Part(now, BlockPos.asLong(r.getX(), r.getY(), r.getZ()))); } fresh(now); }
    }
    static void clear() { PARTS.clear(); KNOWN.clear(); HERE.clear(); }
    private static void fresh(Seen s) { var r = Minecraft.getInstance().levelRenderer; if (Minecraft.getInstance().level == null || r == null) return; int w = Tier.values()[s.level - 1].r + 2; BlockPos c = s.centre; r.setBlocksDirty(c.getX() - w, c.getY(), c.getZ() - w, c.getX() + w, c.getY() + Towers.of(s.level, s.style).high(), c.getZ() + w); }
    static int color(BlockState s, BlockAndTintGetter l, BlockPos p, int i) { Part q = p == null ? null : PARTS.get(p.asLong()); return i != 2 || q == null ? -1 : 0xFF000000 | Look.LIGHT[q.of.light]; }

    static final class Model extends BakedModelWrapper<BakedModel> {
        private static final ModelProperty<Part> PART = new ModelProperty<>(); private static final ChunkRenderTypeSet CUT = ChunkRenderTypeSet.of(RenderType.cutout());
        Model(BakedModel m) { super(m); }
        @Override public ModelData getModelData(BlockAndTintGetter l, BlockPos p, BlockState s, ModelData d) { Part q = PARTS.get(p.asLong()); return q == null ? d : ModelData.builder().with(PART, q).build(); }
        @Override public ChunkRenderTypeSet getRenderTypes(BlockState s, RandomSource r, ModelData d) { return CUT; }
        @Override public List<BakedQuad> getQuads(BlockState s, Direction side, RandomSource r, ModelData d, RenderType t) { Part q = d.get(PART); return side != null || q == null || t != null && t != RenderType.cutout() ? List.of() : Mesh.tower(q.of.level, q.of.style, q.of.facing).getOrDefault(q.rel, List.of()); }
        @Override public List<BakedQuad> getQuads(BlockState s, Direction side, RandomSource r) { return List.of(); }
        @Override public boolean useAmbientOcclusion() { return false; }
    }
}
