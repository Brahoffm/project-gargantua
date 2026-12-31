package com.daworld.woodworkershaven;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What one sits on. It can't be seen and is gone as soon as one gets up. */
public final class SeatEntity extends Entity {
    public SeatEntity(EntityType<?> t, Level l) { super(t, l); noPhysics = true; }

    static void sit(ServerPlayer p, PieceBE b, BlockState s, BlockPos at) {
        PieceBlock k = (PieceBlock) s.getBlock(); Direction back = s.getValue(PieceBlock.FACING), front = back.getOpposite(); int c = k.cell(s); double h = k.piece.seat / 1600d;
        BlockPos low = k.piece.at(b.getBlockPos(), k.piece.cell(k.piece.cx(c), 0, k.piece.cz(c)), back); Vec3 v = Vec3.atBottomCenterOf(low).add(front.getStepX() * .06, h, front.getStepZ() * .06);
        if (!p.level().getEntitiesOfClass(SeatEntity.class, new AABB(low).expandTowards(0, 1, 0), Entity::isVehicle).isEmpty()) return;
        SeatEntity e = new SeatEntity(WoodworkersHaven.SEAT.get(), p.level()); e.moveTo(v.x, v.y, v.z, front.toYRot(), 0); p.level().addFreshEntity(e); p.setYRot(front.toYRot()); p.setYHeadRot(front.toYRot()); p.startRiding(e, true);
    }
    @Override public void tick() {
        super.tick(); if (level().isClientSide) return; BlockPos at = blockPosition(); boolean on = false; for (int i = 0; i < 2; i++) on |= level().getBlockState(at.below(i)).getBlock() instanceof PieceBlock b && b.piece.seat >= 0;
        if (!isVehicle() || !on) discard();
    }
    @Override public Vec3 getDismountLocationForPassenger(LivingEntity e) {
        BlockPos at = blockPosition(); for (int r = 1; r < 3; r++) for (Direction d : PieceBlock.around(Direction.fromYRot(getYRot()))) for (int y : new int[]{0, -1, 1, -2, -3}) { Vec3 v = DismountHelper.findSafeDismountLocation(e.getType(), level(), at.relative(d, r).above(y), false); if (v != null) return v; }
        return new Vec3(getX(), at.getY() + 1.5, getZ());
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { }
    @Override protected void readAdditionalSaveData(CompoundTag t) { }
    @Override protected void addAdditionalSaveData(CompoundTag t) { }
}
