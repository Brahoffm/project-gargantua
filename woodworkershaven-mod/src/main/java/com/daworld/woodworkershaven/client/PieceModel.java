package com.daworld.woodworkershaven.client;

import com.daworld.woodworkershaven.Piece;
import com.daworld.woodworkershaven.PieceBE;
import com.daworld.woodworkershaven.PieceBlock;
import com.daworld.woodworkershaven.PartItem;
import com.daworld.woodworkershaven.Finish;
import com.daworld.woodworkershaven.PieceItem;
import com.daworld.woodworkershaven.WoodworkersHaven;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.IDynamicBakedModel;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The model of a piece in the world, and of a piece, a part or a tool as an item. */
final class PieceModel implements IDynamicBakedModel {
    private static final ChunkRenderTypeSet TYPES = ChunkRenderTypeSet.of(RenderType.solid(), RenderType.translucent());
    private static final ModelProperty<Integer> DROP = new ModelProperty<>();
    private final Piece piece; private final boolean flat; private final ItemTransforms hand;
    private final ItemOverrides choose = new ItemOverrides() { @Override public BakedModel resolve(BakedModel m, ItemStack s, @Nullable ClientLevel l, @Nullable LivingEntity e, int seed) { return item(s); } };
    PieceModel(Piece piece, boolean flat, ItemTransforms hand) { this.piece = piece; this.flat = flat; this.hand = hand; }

    @Override public List<BakedQuad> getQuads(@Nullable BlockState s, @Nullable Direction side, RandomSource r, ModelData data, @Nullable RenderType t) {
        if (side != null || s == null || !(s.getBlock() instanceof PieceBlock b)) return List.of(); PieceBE.Look l = data.get(PieceBE.LOOK); if (l == null) l = new PieceBE.Look(piece.looks(), true, List.of());
        Integer d = data.get(DROP); var q = Baker.of(piece, b.cell(s), l, d == null ? 0 : d, s.hasProperty(PieceBlock.OPEN) && s.getValue(PieceBlock.OPEN), !s.hasProperty(PieceBlock.LIT) || s.getValue(PieceBlock.LIT), s.getValue(PieceBlock.FACING)); return t == null ? q.both() : t == RenderType.translucent() ? q.clear() : t == RenderType.solid() ? q.solid() : List.of();
    }
    @Override public ModelData getModelData(BlockAndTintGetter l, BlockPos at, BlockState s, ModelData d) { int n = s.getBlock() instanceof PieceBlock b ? b.drop(l, at) : 0; return n == 0 ? d : d.derive().with(DROP, n).build(); }
    @Override public ChunkRenderTypeSet getRenderTypes(BlockState s, RandomSource r, ModelData d) { return TYPES; }
    @Override public boolean useAmbientOcclusion() { return true; }
    @Override public boolean isGui3d() { return true; }
    @Override public boolean usesBlockLight() { return !flat; }
    @Override public boolean isCustomRenderer() { return false; }
    @Override public TextureAtlasSprite getParticleIcon() { return Baker.icon(piece, piece.looks()); }
    @Override public TextureAtlasSprite getParticleIcon(ModelData d) { PieceBE.Look l = d.get(PieceBE.LOOK); return Baker.icon(piece, l == null ? piece.looks() : l.looks()); }
    @Override public ItemTransforms getTransforms() { return hand; }
    @Override public ItemOverrides getOverrides() { return choose; }

    // ---------- as an item, one for each finish that was seen lately
    private final Map<List<String>, AsItem> seen = new LinkedHashMap<>(64, .75f, true) { @Override protected boolean removeEldestEntry(Map.Entry<List<String>, AsItem> e) { return size() > 400; } };
    private synchronized BakedModel item(ItemStack s) {
        List<String> l = s.getItem() instanceof PieceItem ? PieceItem.looks(s, piece) : s.getItem() instanceof PartItem && !piece.slots().isEmpty() ? List.of(Finish.of(s)) : piece.looks();
        return seen.computeIfAbsent(l, k -> { var q = Baker.item(piece, k, flat || Piece.PROPS.contains(piece)); return new AsItem(this, Baker.icon(piece, k), new Pass(this, q.solid(), Sheets.cutoutBlockSheet()), new Pass(this, q.clear(), Sheets.translucentItemSheet())); });
    }
    private record AsItem(PieceModel m, TextureAtlasSprite icon, Pass solid, Pass clear) implements Plain {
        @Override public PieceModel model() { return m; }
        @Override public TextureAtlasSprite getParticleIcon() { return icon; }
        @Override public List<BakedQuad> getQuads(@Nullable BlockState s, @Nullable Direction side, RandomSource r, ModelData d, @Nullable RenderType t) { return side != null ? List.of() : solid.quads; }
        @Override public List<BakedModel> getRenderPasses(ItemStack s, boolean fabulous) { return clear.quads.isEmpty() ? List.of(solid) : List.of(solid, clear); }
    }
    private record Pass(PieceModel model, List<BakedQuad> quads, RenderType type) implements Plain {
        @Override public TextureAtlasSprite getParticleIcon() { return model.getParticleIcon(); }
        @Override public List<BakedQuad> getQuads(@Nullable BlockState s, @Nullable Direction side, RandomSource r, ModelData d, @Nullable RenderType t) { return side != null ? List.of() : quads; }
        @Override public List<RenderType> getRenderTypes(ItemStack s, boolean fabulous) { return List.of(type); }
    }
    private interface Plain extends IDynamicBakedModel {
        PieceModel model();
        @Override default boolean useAmbientOcclusion() { return false; }
        @Override default boolean isGui3d() { return true; }
        @Override default boolean usesBlockLight() { return model().usesBlockLight(); }
        @Override default boolean isCustomRenderer() { return false; }
        @Override default ItemTransforms getTransforms() { return model().getTransforms(); }
        @Override default ItemOverrides getOverrides() { return ItemOverrides.EMPTY; }
    }
}
