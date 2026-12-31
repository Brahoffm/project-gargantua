package com.daworld.woodworkershaven;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.util.List;

/** Finds the room for a piece and puts it there. The block that was clicked is in the front row; if there is no room, the piece moves over until it fits. */
public final class Placing {
    /** ok: there is room for all of it */
    public record Spot(BlockPos first, Direction back, boolean ok) { }
    private Placing() { }

    public static Spot find(BlockPlaceContext c, PieceBlock b) {
        Piece p = b.piece; Level l = c.getLevel(); BlockPos at = c.getClickedPos(); Direction back = c.getHorizontalDirection();
        if (p.mount.equals("wall") && c.getClickedFace().getAxis().isHorizontal()) back = c.getClickedFace().getOpposite();
        int mid = (p.w() - 1) / 2; Spot no = null;
        for (int y = 0; y < p.h(); y++) { int cy = p.mount.equals("ceiling") ? p.h() - 1 - y : y;
            for (int z = p.d() - 1; z >= 0; z--) for (int i = 0; i < p.w(); i++) {
                int x = mid + ((i & 1) == 1 ? (i + 1) / 2 : -i / 2); if (x < 0 || x >= p.w()) x = p.w() - 1 - i; BlockPos first = p.first(at, p.cell(x, cy, z), back); boolean ok = fits(l, b, first, back, c); if (ok) return new Spot(first, back, true); if (no == null) no = new Spot(first, back, false); }
            if (p.mount.equals("floor")) break; }
        return no;
    }
    private static boolean fits(Level l, PieceBlock b, BlockPos first, Direction back, BlockPlaceContext c) {
        Player who = c.getPlayer(); CollisionContext eyes = who == null ? CollisionContext.empty() : CollisionContext.of(who);
        for (int i = 0; i < b.piece.count(); i++) { BlockPos at = b.piece.at(first, i, back); BlockState s = l.getBlockState(at); if (l.isOutsideBuildHeight(at) || !l.isLoaded(at) || !l.getWorldBorder().isWithinBounds(at) || !(at.equals(c.getClickedPos()) ? s.canBeReplaced(c) : s.canBeReplaced()) || !s.getFluidState().isEmpty() && s.getFluidState().isSource() && !s.canBeReplaced() || who != null && !l.mayInteract(who, at) || !l.isUnobstructed(b.state(back, i, false), at, eyes)) return false; }
        return true;
    }
    static boolean put(BlockPlaceContext c, PieceBlock b, List<String> looks, boolean done) {
        Spot s = c.canPlace() ? find(c, b) : null; if (s == null || !s.ok) return false; Level l = c.getLevel();
        set(l, b, s.first, s.back, looks, done);
        var st = l.getBlockState(s.first); l.playSound(c.getPlayer(), c.getClickedPos(), st.getSoundType(l, s.first, c.getPlayer()).getPlaceSound(), SoundSource.BLOCKS, 1, .9f); return true;
    }
    public static void set(Level l, PieceBlock b, BlockPos first, Direction back, List<String> looks, boolean done) {
        for (int i = 0; i < b.piece.count(); i++) l.setBlock(b.piece.at(first, i, back), b.state(back, i, done), 3);
        for (int i = 0; i < b.piece.count(); i++) if (l.getBlockEntity(b.piece.at(first, i, back)) instanceof PieceBE e) e.start(looks, done);
    }
}
