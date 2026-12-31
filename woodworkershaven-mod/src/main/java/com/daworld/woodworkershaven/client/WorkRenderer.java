package com.daworld.woodworkershaven.client;

import com.daworld.woodworkershaven.PartItem;
import com.daworld.woodworkershaven.PieceBE;
import com.daworld.woodworkershaven.PieceBlock;
import com.daworld.woodworkershaven.WorkBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/** What lies on the sawhorse and on the carpenter's bench. */
final class WorkRenderer implements BlockEntityRenderer<PieceBE> {
    @Override public void render(PieceBE b, float part, PoseStack p, MultiBufferSource buf, int light, int over) {
        ItemStack s = b.load(); if (s.isEmpty() || !(b.getBlockState().getBlock() instanceof WorkBlock w) || b.getLevel() == null) return; Direction back = b.getBlockState().getValue(PieceBlock.FACING);
        p.pushPose(); p.translate(.5, 0, .5); p.mulPose(Axis.YP.rotationDegrees(180 - back.toYRot())); light = LevelRenderer.getLightColor(b.getLevel(), b.getBlockPos().above()); var r = Minecraft.getInstance().getItemRenderer();
        if (!w.bench) { p.translate(0, 13 / 16f + .24, 0); p.mulPose(Axis.ZP.rotationDegrees(90)); p.scale(.48f, 1.25f, .48f); r.renderStatic(s, ItemDisplayContext.NONE, light, over, p, buf, b.getLevel(), 0); }
        else { boolean plank = s.getItem() instanceof PartItem i && i.kind.equals("plank"); int n = Math.min(6, (s.getCount() + 4) / 5);
            for (int k = 0; k < n; k++) { p.pushPose(); p.translate(.42 + (k % 2) * .06, 1.06 + k / 2 * .1 - .03, (k % 2) * .34 - .17); p.scale(.95f, .8f, .8f); p.mulPose(Axis.YP.rotationDegrees((k * 37 % 9) - 4)); if (!plank && !(s.getItem() instanceof PartItem i && i.kind.equals("board"))) p.mulPose(s.getItem() instanceof PartItem i && i.kind.equals("front") ? Axis.XP.rotationDegrees(-90) : Axis.ZP.rotationDegrees(90)); r.renderStatic(s, ItemDisplayContext.NONE, light, over, p, buf, b.getLevel(), 0); p.popPose(); } }
        p.popPose();
    }
    @Override public AABB getRenderBoundingBox(PieceBE b) { return new AABB(b.getBlockPos()).inflate(1.5); }
}
