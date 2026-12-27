package com.daworld.hollowvoid.menu;

import com.daworld.hollowvoid.merchant.MerchantData;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Whether this world has our spawn island (the SpawnHub data pack). The Gargantua Menu, its Esc screen and a few of the Merchant's wares
 * only make sense there; in any other world they stay away and the rest of the mod works without them. Each game is told when it joins.
 */
public final class Hub {
    private static final ResourceLocation ISLAND = ResourceLocation.fromNamespaceAndPath("spawnhub", "enter");
    /** what the server said when this game joined (client) */
    public static boolean here; public static List<String> wares = List.of();
    /** whether a ware is for sale in this world */
    public static java.util.function.BiPredicate<MinecraftServer, String> seller = Hub::works;

    public static boolean on(MinecraftServer s) { return s.getFunctions().get(ISLAND).isPresent(); }

    /** a ware is only sold where it does something: some need another mod or our server's own settings */
    private static boolean works(MinecraftServer s, String ware) {
        return switch (ware) {
            case "room", "title" -> on(s) && ModList.get().isLoaded("ftbranks");
            case "pearl" -> on(s) && ModList.get().isLoaded("gateways");
            case "mantle" -> on(s);
            case "hourglass" -> ModList.get().isLoaded("tiab");
            case "voidrend" -> s.registryAccess().registryOrThrow(Registries.ENCHANTMENT).containsKey(ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath("dwquests", "voidrend")));
            default -> true;
        };
    }
    public static List<MerchantData.Ware> shop(MinecraftServer s) { return MerchantData.SHOP.stream().filter(w -> seller.test(s, w.id())).toList(); }
    /** the same list in the game itself, for the guide */
    public static List<MerchantData.Ware> clientShop() { return MerchantData.SHOP.stream().filter(w -> wares.contains(w.id())).toList(); }

    @SubscribeEvent
    public static void joined(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.connection == null || !p.connection.hasChannel(MenuNet.Show.TYPE)) return;
        CompoundTag t = new CompoundTag(); t.putString("for", "hub"); t.putBoolean("here", on(p.server));
        ListTag l = new ListTag(); for (var w : shop(p.server)) l.add(StringTag.valueOf(w.id())); t.put("wares", l);
        PacketDistributor.sendToPlayer(p, new MenuNet.Show(t));
    }
    /** client */
    public static void told(CompoundTag t) { here = t.getBoolean("here"); wares = t.getList("wares", Tag.TAG_STRING).stream().map(Tag::getAsString).toList(); }
}
