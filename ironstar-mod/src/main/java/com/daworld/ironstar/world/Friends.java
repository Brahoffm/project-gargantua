package com.daworld.ironstar.world;

import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

import java.util.UUID;

/** Who may use what belongs to somebody: they themselves, their FTB Teams party, and their scoreboard team. FTB Teams is read by reflection, so that the mod runs without it. */
public final class Friends {
    private static boolean broken;
    public static boolean of(UUID owner, Player p) {
        if (owner == null || owner.equals(p.getUUID())) return true; if (p.level().isClientSide) return false;
        Player o = p.level().getServer() == null ? null : p.level().getServer().getPlayerList().getPlayer(owner); if (o != null && o.getTeam() != null && o.isAlliedTo(p)) return true;
        if (broken || !ModList.get().isLoaded("ftbteams")) return false;
        try {
            String n = "dev.ftb.mods.ftbteams.api."; Object api = Class.forName(n + "FTBTeamsAPI").getMethod("api").invoke(null); if (!(boolean) Class.forName(n + "FTBTeamsAPI$API").getMethod("isManagerLoaded").invoke(api)) return false;
            Object all = Class.forName(n + "FTBTeamsAPI$API").getMethod("getManager").invoke(api); return (boolean) Class.forName(n + "TeamManager").getMethod("arePlayersInSameTeam", UUID.class, UUID.class).invoke(all, owner, p.getUUID());
        } catch (ReflectiveOperationException | LinkageError e) { broken = true; com.mojang.logging.LogUtils.getLogger().warn("[ironstar] FTB Teams can't be read; doors and ships open for their owner only", e); return false; }
    }
    private Friends() { }
}
