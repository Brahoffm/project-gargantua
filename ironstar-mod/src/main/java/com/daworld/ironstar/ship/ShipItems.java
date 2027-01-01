package com.daworld.ironstar.ship;

import com.daworld.ironstar.Reg11;
import com.daworld.ironstar.world.Belt;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public final class ShipItems {
    /** calls a ship: the one it was shown, or the one its owner flew last */
    public static class Beacon extends Item {
        public Beacon(Properties p) { super(p); }
        @Override public boolean isFoil(ItemStack s) { return s.has(Reg11.SHIP.get()); }
        static void bind(ItemStack i, Player p, Ship s) { if (!s.may(p)) { Ship.say(p, "not_yours", 0xFF7460); return; } i.set(Reg11.SHIP.get(), s.getUUID()); Ship.say(p, "bound", 0x6EFFA8, s.getDisplayName()); p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, .7f, 1.3f); }
        @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
            ItemStack i = p.getItemInHand(h); if (!(p instanceof ServerPlayer sp) || !(l instanceof ServerLevel sl)) return InteractionResultHolder.success(i); if (!Belt.here(l)) { Ship.say(p, "only_belt", 0xF2A33A); return InteractionResultHolder.fail(i); }
            UUID id = i.get(Reg11.SHIP.get()); if (id == null && Belt.kept(p).hasUUID(Yard.LAST)) id = Belt.kept(p).getUUID(Yard.LAST); if (id == null) { Ship.say(p, "no_ship", 0xF2A33A); return InteractionResultHolder.fail(i); }
            p.getCooldowns().addCooldown(this, 100); l.playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, .7f, 1.5f); Vec3 to = p.position().add(Vec3.directionFromRotation(0, p.getYRot()).scale(13)).add(0, 2, 0);
            Yard.fetch(sp.server, id, s -> { if (!s.may(p)) Ship.say(p, "not_yours", 0xFF7460); else if (s.isVehicle()) Ship.say(p, "taken", 0xF2A33A); else if (s.level() != l) Ship.say(p, "away", 0xF2A33A); else if (s.distanceToSqr(p) < 400) Ship.say(p, "here", 0x9CC8FF); else { Yard.move(s, sl, to); Ship.say(p, "comes", 0x6EFFA8); l.playSound(null, BlockPos.containing(to), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, .4f, 1.8f); } }, () -> Ship.say(p, "away", 0xF2A33A)); return InteractionResultHolder.consume(i);
        }
    }
    private ShipItems() { }
}
