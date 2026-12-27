package com.daworld.stellarmobs.mob;

import com.daworld.stellarmobs.Reg;
import com.daworld.ironstar.world.Belt;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

/** Where and how often the creatures appear. In the Belt there are never many: it is a lonely place. The Deep Fault is not. */
public final class Spawns {
    private static boolean room(ServerLevelAccessor l, Class<? extends Entity> c, BlockPos p, int far, int most) { return l.getEntitiesOfClass(c, new AABB(p).inflate(far)).size() < most; }
    /** the game asks again and again, every tick; most of the time the answer is no */
    private static boolean luck(MobSpawnType t, RandomSource r, int one) { return t != MobSpawnType.NATURAL || r.nextInt(one) == 0; }

    public static boolean whale(EntityType<?> t, ServerLevelAccessor l, MobSpawnType how, BlockPos p, RandomSource r) { return luck(how, r, 6) && room(l, Whale.class, p, 128, 1); }
    public static boolean breather(EntityType<?> t, ServerLevelAccessor l, MobSpawnType how, BlockPos p, RandomSource r) { return luck(how, r, 3) && room(l, Breather.class, p, 48, 2); }
    /** only near Star Shards, so moths always mean something */
    public static boolean moth(EntityType<?> t, ServerLevelAccessor l, MobSpawnType how, BlockPos p, RandomSource r) { return room(l, Moth.class, p, 128, 6) && l.getLevel() instanceof ServerLevel s && Moth.seek(s, p, 1) != null; }
    private static boolean dark(ServerLevelAccessor l, BlockPos p) { return l.getDifficulty() != Difficulty.PEACEFUL && l.getBrightness(LightLayer.BLOCK, p) == 0 && !Belt.calm(l.getLevel(), p); }
    public static boolean stalker(EntityType<?> t, ServerLevelAccessor l, MobSpawnType how, BlockPos p, RandomSource r) { return luck(how, r, 3) && dark(l, p) && room(l, Stalker.class, p, 72, 1); }
    public static boolean mite(EntityType<?> t, ServerLevelAccessor l, MobSpawnType how, BlockPos p, RandomSource r) { return dark(l, p) && room(l, Mite.class, p, 80, 4); }

    // ---- the Deep Fault: more of them, and nearer to each other
    public static boolean delver(EntityType<?> t, ServerLevelAccessor l, MobSpawnType how, BlockPos p, RandomSource r) { return dark(l, p) && room(l, Delver.class, p, 56, 4); }
    public static boolean brute(EntityType<?> t, ServerLevelAccessor l, MobSpawnType how, BlockPos p, RandomSource r) { return luck(how, r, 3) && dark(l, p) && room(l, Brute.class, p, 72, 1); }
    /** only under a ceiling it can hang from, high enough to be a surprise */
    public static boolean dripfang(EntityType<?> t, ServerLevelAccessor l, MobSpawnType how, BlockPos p, RandomSource r) { return dark(l, p) && room(l, Dripfang.class, p, 40, 6) && l.getBlockState(p).isAir() && Dripfang.roof(l, p, 40) != null; }

    public static void register(RegisterSpawnPlacementsEvent e) {
        var on = SpawnPlacementTypes.ON_GROUND; var top = Heightmap.Types.MOTION_BLOCKING_NO_LEAVES; var set = RegisterSpawnPlacementsEvent.Operation.REPLACE;
        e.register(Reg.WHALE.get(), SpawnPlacementTypes.NO_RESTRICTIONS, top, Spawns::whale, set); e.register(Reg.BREATHER.get(), on, top, Spawns::breather, set); e.register(Reg.MOTH.get(), on, top, Spawns::moth, set);
        e.register(Reg.STALKER.get(), on, top, Spawns::stalker, set); e.register(Reg.MITE.get(), on, top, Spawns::mite, set);
        e.register(Reg.DELVER.get(), on, top, Spawns::delver, set); e.register(Reg.BRUTE.get(), on, top, Spawns::brute, set); e.register(Reg.DRIPFANG.get(), on, top, Spawns::dripfang, set);
    }
    private Spawns() { }
}
