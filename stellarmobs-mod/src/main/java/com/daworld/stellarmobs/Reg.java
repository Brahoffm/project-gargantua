package com.daworld.stellarmobs;

import com.daworld.stellarmobs.mob.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.*;

/** The creatures, their eggs, what a whale eats and what is made of the Undermaw. */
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

    public static final DeferredHolder<EntityType<?>, EntityType<Delver>> DELVER = mob("delver", EntityType.Builder.of(Delver::new, MobCategory.MONSTER).sized(.9f, 1.75f).eyeHeight(1.45f).clientTrackingRange(8), 0xA9A596, 0xFF8A3C);
    public static final DeferredHolder<EntityType<?>, EntityType<Dripfang>> DRIPFANG = mob("dripfang", EntityType.Builder.of(Dripfang::new, MobCategory.MONSTER).sized(.9f, 2.4f).eyeHeight(1.3f).clientTrackingRange(8), 0x8A8273, 0x8C3A3F);
    public static final DeferredHolder<EntityType<?>, EntityType<Brute>> BRUTE = mob("rubble_brute", EntityType.Builder.of(Brute::new, MobCategory.MONSTER).sized(1.7f, 2.95f).eyeHeight(2.5f).clientTrackingRange(10), 0x3B474B, 0x68EC96);
    public static final DeferredHolder<EntityType<?>, EntityType<Undermaw>> MAW = mob("undermaw", EntityType.Builder.of(Undermaw::new, MobCategory.MONSTER).sized(3.8f, 11).eyeHeight(9.5f).clientTrackingRange(12), 0x212A2D, 0x68EC96);
    public static final DeferredItem<Item> CORE = ITEMS.registerItem("undermaw_core", p -> new Item(p.fireResistant().rarity(Rarity.EPIC))), TOOTH = ITEMS.registerItem("undermaw_tooth", p -> new Item(p.fireResistant().rarity(Rarity.RARE)));
    public static final DeferredItem<Cleaver> CLEAVER = ITEMS.registerItem("umbral_cleaver", p -> new Cleaver(p.stacksTo(1)));

    private static <T extends Mob> DeferredHolder<EntityType<?>, EntityType<T>> mob(String id, EntityType.Builder<T> b, int back, int spots) {
        DeferredHolder<EntityType<?>, EntityType<T>> t = ENTITIES.register(id, () -> b.fireImmune().build(StellarMobs.MODID + ":" + id));
        EGGS.put(id, ITEMS.registerItem(id + "_spawn_egg", p -> new DeferredSpawnEggItem(t, back, spots, p))); return t;
    }
    static { TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.stellarmobs")).icon(() -> EGGS.get("drift_whale").toStack()).displayItems((p, o) -> { EGGS.values().forEach(o::accept); o.accept(CORE); o.accept(TOOTH); o.accept(CLEAVER); }).build()); }

    static void init(IEventBus bus) {
        ENTITIES.register(bus); ITEMS.register(bus); TABS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> { e.put(WHALE.get(), Whale.stats().build()); e.put(BREATHER.get(), Breather.stats().build()); e.put(MOTH.get(), Moth.stats().build()); e.put(STALKER.get(), Stalker.stats().build()); e.put(MITE.get(), Mite.stats().build()); e.put(DELVER.get(), Delver.stats().build()); e.put(DRIPFANG.get(), Dripfang.stats().build()); e.put(BRUTE.get(), Brute.stats().build()); e.put(MAW.get(), Undermaw.stats().build()); });
        bus.addListener(Spawns::register); Noise.init();
    }
}
