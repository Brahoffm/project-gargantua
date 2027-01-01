package com.daworld.ironstar.ship;

import com.daworld.ironstar.IronStar;
import com.daworld.ironstar.net.Net;
import com.daworld.ironstar.world.Belt;
import com.daworld.ironstar.world.Ruin;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;

import java.util.*;

/** The places in the Sundered Belt that a player has been to: every ruin they set foot near, and whatever they told their ship to remember. */
public final class Places {
    private static final String KEY = "ironstar_places"; public static final int MOST = 60;
    private static ListTag all(ServerPlayer p) { CompoundTag k = Belt.kept(p); if (!k.contains(KEY)) k.put(KEY, new ListTag()); return k.getList(KEY, Tag.TAG_COMPOUND); }
    public static List<Net.Place> shown(ServerPlayer p) { List<Net.Place> o = new ArrayList<>(); for (Tag t : all(p)) { CompoundTag c = (CompoundTag) t; o.add(new Net.Place(c.getString("name"), BlockPos.of(c.getLong("at")))); } return o; }
    public static BlockPos at(ServerPlayer p, int n) { ListTag a = all(p); return n < 0 || n >= a.size() ? null : BlockPos.of(a.getCompound(n).getLong("at")); }
    public static void forget(ServerPlayer p, int n) { ListTag a = all(p); if (n >= 0 && n < a.size()) a.remove(n); }
    public static boolean add(ServerPlayer p, String name, BlockPos at) { ListTag a = all(p); if (a.size() >= MOST) return false; for (Tag t : a) if (BlockPos.of(((CompoundTag) t).getLong("at")).closerThan(at, 24)) return false; CompoundTag c = new CompoundTag(); c.putString("name", name); c.putLong("at", at.asLong()); a.add(c); return true; }
    /** every two seconds: which ruin is this? */
    static void look(ServerPlayer p) {
        ServerLevel l = p.serverLevel(); BlockPos at = p.blockPosition(); var reg = l.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (var e : l.structureManager().getAllStructuresAt(at).entrySet()) { if (!(e.getKey() instanceof Ruin)) continue; var id = reg.getKey(e.getKey()); if (id == null || e.getValue().isEmpty()) continue; var first = new net.minecraft.world.level.ChunkPos(e.getValue().iterator().nextLong()); ListTag a = all(p); long mark = first.toLong(); boolean known = false; for (Tag t : a) known |= ((CompoundTag) t).contains("ruin") && ((CompoundTag) t).getLong("ruin") == mark; if (known || a.size() >= MOST) continue;
            CompoundTag c = new CompoundTag(); c.putString("name", "structure.ironstar." + id.getPath()); c.putLong("at", at.asLong()); c.putLong("ruin", mark); a.add(c); p.displayClientMessage(Component.translatable("ironstar.place.found", Component.translatable("structure.ironstar." + id.getPath())).withColor(0xE2C078), true); }
    }
    private Places() { }
}
