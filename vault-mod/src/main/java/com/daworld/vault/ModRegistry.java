package com.daworld.vault;

import com.daworld.vault.bank.BankMenu;
import com.daworld.vault.bank.Banker;
import com.daworld.vault.bank.BankerEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, DaVault.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, DaVault.MODID);

    static DeferredHolder<EntityType<?>, EntityType<Banker>> banker(String id, float w) {
        return ENTITIES.register(id, () -> EntityType.Builder.<Banker>of(Banker::new, MobCategory.MISC).sized(w, 2.5f).eyeHeight(2.1f).clientTrackingRange(10).fireImmune().build(id));
    }
    public static final DeferredHolder<EntityType<?>, EntityType<Banker>> NYX = banker("nyx", 0.8f), ORION = banker("orion", 1f);
    public static final DeferredHolder<MenuType<?>, MenuType<BankMenu>> BANK_MENU = MENUS.register("bank", () -> IMenuTypeExtension.create((id, inv, buf) -> new BankMenu(id, inv, buf.readBoolean())));

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DaVault.MODID);
    static net.neoforged.neoforge.registries.DeferredItem<com.daworld.vault.bank.ContractItem> contract(String id, boolean personal) {
        return ITEMS.registerItem(id, p -> new com.daworld.vault.bank.ContractItem(p, personal), new net.minecraft.world.item.Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE));
    }
    public static final net.neoforged.neoforge.registries.DeferredItem<com.daworld.vault.bank.ContractItem> NYX_CONTRACT = contract("nyx_contract", true), ORION_CONTRACT = contract("orion_contract", false);

    static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        modBus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() != net.minecraft.world.item.CreativeModeTabs.FUNCTIONAL_BLOCKS) return;
            e.accept(NYX_CONTRACT.get()); if (net.neoforged.fml.ModList.get().isLoaded("ftbteams")) e.accept(ORION_CONTRACT.get());      // factions are FTB Teams parties
        });
        ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(BankerEvents::attributes);
    }
}