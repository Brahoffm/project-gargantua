package com.daworld.vault.bank;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Hires a banker: Nyx or Orion comes to where it is signed. Whoever signed it sends them off again by sneaking and clicking with an empty hand, and gets it back. */
public final class ContractItem extends Item {
    static final String OWNER = "dw_hired_by";
    public final boolean personal;
    public ContractItem(Properties p, boolean personal) { super(p); this.personal = personal; }

    @Override public InteractionResult useOn(UseOnContext c) {
        if (c.getClickedFace() != Direction.UP || c.getPlayer() == null) return InteractionResult.PASS;
        if (!(c.getLevel() instanceof ServerLevel l)) return InteractionResult.SUCCESS;
        Vec3 at = Vec3.upFromBottomCenterOf(c.getClickedPos().above(), 0);
        var type = (personal ? com.daworld.vault.ModRegistry.NYX : com.daworld.vault.ModRegistry.ORION).get();
        if (!l.noCollision(type.getSpawnAABB(at.x, at.y, at.z))) { c.getPlayer().displayClientMessage(Component.translatable("dwvault.contract.room").withStyle(ChatFormatting.GRAY), true); return InteractionResult.FAIL; }
        Banker b = BankerEvents.summon(l, personal, at, c.getPlayer().getYRot() + 180);
        b.getPersistentData().putUUID(OWNER, c.getPlayer().getUUID());
        l.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + 1, at.z, 60, .4, 1, .4, .05); l.playSound(null, c.getClickedPos(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, .7f, 1.3f);
        c.getItemInHand().consume(1, c.getPlayer());
        return InteractionResult.CONSUME;
    }
    @Override public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
        out.add(Component.translatable(getDescriptionId() + ".tip").withStyle(ChatFormatting.GRAY)); out.add(Component.translatable("dwvault.contract.tip").withStyle(ChatFormatting.DARK_GRAY));
    }
}
