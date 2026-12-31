package com.daworld.woodworkershaven.client;

import com.daworld.woodworkershaven.PatternBookItem;
import com.daworld.woodworkershaven.Piece;
import com.daworld.woodworkershaven.PieceBE;
import com.daworld.woodworkershaven.PieceBlock;
import com.daworld.woodworkershaven.PieceItem;
import com.daworld.woodworkershaven.Placing;
import com.daworld.woodworkershaven.WoodworkersHaven;
import com.daworld.woodworkershaven.WorkBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;

/** What is still missing from a piece one looks at, and where a piece in the hand would stand. */
final class Hud {
    private Hud() { }
    static void parts(GuiGraphics g, DeltaTracker t) {
        Minecraft mc = Minecraft.getInstance(); if (mc.options.hideGui || mc.level == null || mc.screen != null || !(mc.hitResult instanceof BlockHitResult h) || h.getType() != HitResult.Type.BLOCK || !(mc.level.getBlockEntity(h.getBlockPos()) instanceof PieceBE b) || b.done()) return;
        Piece p = b.piece; int n = p.needs().size(), w = 0, x = g.guiWidth() / 2 + 14, y = g.guiHeight() / 2 - n * 9 - 6; Component title = b.getBlockState().getBlock().getName(); String[] s = new String[n]; boolean all = true;
        for (int i = 0; i < n; i++) { Piece.Need q = p.needs().get(i); all &= b.got(i) >= q.count(); boolean set = q.slot() >= 0 && b.got(i) > 0; s[i] = b.got(i) + "/" + q.count() + "  " + (q.part().equals("glass") ? Component.translatable("part.woodworkershaven.glass") : set ? BookScreen.icon(p, q, b.looks()).getHoverName() : Component.translatable("item.woodworkershaven." + q.part())).getString(); w = Math.max(w, mc.font.width(s[i])); }
        Component foot = Component.translatable(all ? "woodworkershaven.ready" : "woodworkershaven.fit"); w = Math.max(Math.max(w + 22, mc.font.width(title)), mc.font.width(foot)); int hh = n * 18 + 30; y = Math.clamp(y, 4, Math.max(4, g.guiHeight() - hh - 50));
        g.fill(x, y, x + w + 12, y + hh, 0xE0FCF4F0); g.renderOutline(x, y, w + 12, hh, 0xFFD67898); g.drawString(mc.font, title, x + 6, y + 5, 0x5A3A48, false);
        for (int i = 0; i < n; i++) { Piece.Need q = p.needs().get(i); boolean ok = b.got(i) >= q.count(); g.renderItem(BookScreen.icon(p, q, b.looks()), x + 5, y + 16 + i * 18); g.drawString(mc.font, s[i], x + 25, y + 20 + i * 18, ok ? 0x4E8A46 : 0x7A5866, false); }
        g.drawString(mc.font, foot, x + 6, y + hh - 11, 0xC0587C, false);
    }
    static void outline(RenderHighlightEvent.Block e) {
        Minecraft mc = Minecraft.getInstance(); if (mc.player == null || mc.level == null) return; ItemStack s = mc.player.getMainHandItem(); InteractionHand hand = InteractionHand.MAIN_HAND;
        PieceBlock b = s.getItem() instanceof PieceItem i && !(i.getBlock() instanceof WorkBlock) ? (PieceBlock) i.getBlock() : s.is(WoodworkersHaven.BOOK.get()) ? PatternBookItem.chosen(s) : null; if (b == null) return;
        BlockPlaceContext c = new BlockPlaceContext(mc.player, hand, s, e.getTarget()); if (!c.canPlace()) return; Placing.Spot q = Placing.find(c, b); if (q == null) return; PoseStack p = e.getPoseStack(); var v = e.getCamera().getPosition();
        AABB box = new AABB(q.first()).minmax(new AABB(b.piece.at(q.first(), b.piece.count() - 1, q.back()))).move(-v.x, -v.y, -v.z).deflate(.01); LevelRenderer.renderLineBox(p, e.getMultiBufferSource().getBuffer(RenderType.lines()), box, q.ok() ? .95f : .9f, q.ok() ? .55f : .15f, q.ok() ? .72f : .15f, .9f);
        // a line on the floor where the front is
        AABB f = new AABB(b.piece.at(q.first(), b.piece.cell(0, 0, b.piece.d() - 1), q.back())).minmax(new AABB(b.piece.at(q.first(), b.piece.cell(b.piece.w() - 1, 0, b.piece.d() - 1), q.back()))).move(-v.x, -v.y, -v.z); var d = q.back().getOpposite();
        f = d.getStepX() != 0 ? new AABB(d.getStepX() > 0 ? f.maxX - .15 : f.minX, f.minY, f.minZ, d.getStepX() > 0 ? f.maxX : f.minX + .15, f.minY + .03, f.maxZ) : new AABB(f.minX, f.minY, d.getStepZ() > 0 ? f.maxZ - .15 : f.minZ, f.maxX, f.minY + .03, d.getStepZ() > 0 ? f.maxZ : f.minZ + .15);
        LevelRenderer.renderLineBox(p, e.getMultiBufferSource().getBuffer(RenderType.lines()), f, 1, .85f, .4f, .9f);
    }
}
