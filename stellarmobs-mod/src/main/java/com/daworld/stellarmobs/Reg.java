package com.daworld.stellarmobs;

import com.daworld.stellarmobs.mob.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.*;

/** The five creatures, their eggs and what a whale eats. */
public final class Reg {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, StellarMobs.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(StellarMobs.MODID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, StellarMobs.MODID);
    public static final TagKey<Item> WHALE_FOOD = TagKey.create(Registries.ITEM, StellarMobs.rl("whale_food"));
    public static final Map<String, DeferredItem<DeferredSpawnEggItem>> EGGS = new LinkedHashMap<>();
    public static final DeferredHolder<EntityType<?>, EntityType<Whale>> WHALE = mob("drift_whale", EntityType.Builder.of(Whale::new, MobCategory.AMBIENT).sized(3.6f, 2.35f).eyeHeight(1.4f).clientTrackingRange(14).updateInterval(2), 0x4A4F78, 0x8CF3FF);
    public static final DeferredHolder<EntityType<?>, EntityType<Breather>> BREATHER = mob("breather", EntityType.Builder.of(Breather::new, MobCategory.AMBIENT).sized(2, 3).eyeHeight(2.1f).clientTrackingRange(8), 0x37877E, 0xC8FFF0);
    public static final DeferredHolder<EntityType<?>, EntityType<Moth>> MOTH = mob("lumen_moth", EntityType.Builder.of(Moth::new, MobCategory.AMBIENT).sized(.7f, .6f).clientTrackingRange(6), 0x7A5FC0, 0xFFD86B);
    public static final DeferredHolder<EntityType<?>, EntityType<Stalker>> STALKER = mob("rift_stalker", EntityType.Builder.of(Stalker::new, MobCategory.MONSTER).sized(.9f, 3.4f).eyeHeight(2.75f).clientTrackingRange(8), 0x16121F, 0xFF6BE0);
    public static final DeferredHolder<EntityType<?>, EntityType<Mite>> MITE = mob("leech_mite", EntityType.Builder.of(Mite::new, MobCategory.MONSTER).sized(.9f, .7f).clientTrackingRange(8), 0x443449, 0xFFB03A);

    private static <T extends Mob> DeferredHolder<EntityType<?>, EntityType<T>> mob(String id, EntityType.Builder<T> b, int back, int spots) {
        DeferredHolder<EntityType<?>, EntityType<T>> t = ENTITIES.register(id, () -> b.fireImmune().build(StellarMobs.MODID + ":" + id));
        EGGS.put(id, ITEMS.registerItem(id + "_spawn_egg", p -> new DeferredSpawnEggItem(t, back, spots, p))); return t;
    }
    static { TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.stellarmobs")).icon(() -> EGGS.get("drift_whale").toStack()).displayItems((p, o) -> EGGS.values().forEach(o::accept)).build()); }

    static void init(IEventBus bus) {
        ENTITIES.register(bus); ITEMS.register(bus); TABS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> { e.put(WHALE.get(), Whale.stats().build()); e.put(BREATHER.get(), Breather.stats().build()); e.put(MOTH.get(), Moth.stats().build()); e.put(STALKER.get(), Stalker.stats().build()); e.put(MITE.get(), Mite.stats().build()); });
        bus.addListener(Spawns::register);
    }
}
