package com.daworld.drifter;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.Level;
import com.daworld.drifter.compat.Curios;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** What a pack does while someone has it on them. With more than one, only the first works: the one on the back, then the inventory from the hotbar on. */
public final class Powers {
    public static final double REACH = 8; public static final int PULL = 20, BEAM = 100;
    private static final String KEPT = "drifterpacks_bound";

    /** the first pack someone has, or the one with this id */
    public static ItemStack find(Player p, UUID id) {
        if (Drifter.curios()) { ItemStack s = Curios.find(p, q -> is(q, id)); if (!s.isEmpty()) return s; }
        if (is(p.getItemBySlot(EquipmentSlot.CHEST), id)) return p.getItemBySlot(EquipmentSlot.CHEST);
        var inv = p.getInventory(); for (int i = 0; i < inv.getContainerSize(); i++) if (is(inv.getItem(i), id)) return inv.getItem(i); return ItemStack.EMPTY;
    }
    private static boolean is(ItemStack s, UUID id) { return s.getItem() instanceof PackItem && (id == null || id.equals(s.get(Drifter.ID.get()))); }
    /** what is inside the pack that works for someone; null without one, or when it was never opened */
    private static Store active(ServerPlayer p) { ItemStack s = find(p, null); return s.isEmpty() || !s.has(Drifter.ID.get()) ? null : Store.of(p.server, s); }

    // ---------- every tick
    /** what was in the hand a tick ago */
    private record Held(int slot, ItemStack stack) { }
    private static final Map<UUID, Held> HELD = new HashMap<>();
    @SubscribeEvent static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !p.isAlive() || p.isSpectator()) return; ItemStack s = find(p, null); if (s.isEmpty()) { HELD.remove(p.getUUID()); return; } Tier tier = ((PackItem) s.getItem()).tier; if (!s.has(Drifter.ID.get()) && !tier.pull()) return;
        Store st = Store.of(p.server, s); Core c = st.boost(); int t = p.tickCount;
        if (c.light() && t % 20 == 0) charge(p, s, c.power()); if (c.living() && t % c.healing() == 0 && p.getHealth() < p.getMaxHealth()) p.heal(1);
        int feed = st.plug(PlugItem.Kind.FEED); if (feed > 0 && t % (feed == 1 ? 160 : feed == 2 ? 60 : 20) == 0) feed(p, st, feed); refill(p, st); if (tier.pull() && st.pull && t % 2 == 0) pull(p.level(), p.getBoundingBox(), p.position().add(0, p.getBbHeight() * .6, 0), p, s, st);
    }
    @SubscribeEvent static void out(PlayerEvent.PlayerLoggedOutEvent e) { HELD.remove(e.getEntity().getUUID()); if (e.getEntity() instanceof ServerPlayer p && !find(p, null).isEmpty()) p.server.overworld().getDataStorage().save(); }   // the player is saved now, so what they carry has to be as well

    /** Light: first the pack itself, then all that is carried and takes power */
    private static void charge(ServerPlayer p, ItemStack pack, int n) {
        n -= give(pack, n); var inv = p.getInventory(); for (int i = 0; i < inv.getContainerSize() && n > 0; i++) if (inv.getItem(i) != pack) n -= give(inv.getItem(i), n);
    }
    static int give(ItemStack s, int n) { var h = s.isEmpty() ? null : s.getCapability(Capabilities.EnergyStorage.ITEM); return h != null && h.canReceive() ? h.receiveEnergy(n, false) : 0; }

    /** 1: a quick bite when really hungry. 2: whatever fills best without waste. 3: the most nourishing there is, and keeps you full while you are hurt */
    static void feed(ServerPlayer p, Store st, int level) {
        int missing = 20 - p.getFoodData().getFoodLevel(); if (missing <= 0 || p.getAbilities().invulnerable || level == 1 && missing < 8) return; boolean hurt = level == 3 && p.getHealth() < p.getMaxHealth(); int best = -1; float worth = 0;
        for (int i = 0; i < st.getContainerSize(); i++) {
            ItemStack s = st.getItem(i); FoodProperties f = s.isEmpty() ? null : s.getFoodProperties(p); if (f == null || f.canAlwaysEat() || f.nutrition() <= 0 || f.effects().stream().anyMatch(x -> !x.effect().getEffect().value().isBeneficial()) || f.nutrition() > missing && missing < 14 && !hurt) continue;
            float w = level == 1 ? 1 : level == 2 ? f.nutrition() : f.saturation() + f.nutrition(); if (w > worth) { worth = w; best = i; }
        }
        if (best < 0) return; ItemStack one = st.removeItem(best, 1), was = one.copy(); ItemStack left = net.neoforged.neoforge.event.EventHooks.onItemUseFinish(p, was, 0, one.finishUsingItem(p.level(), p));
        if (!left.isEmpty()) { left = st.insert(left); if (!left.isEmpty()) ItemHandlerHelper.giveItemToPlayer(p, left); }
    }

    /** tops up what is used from the hand */
    private static void refill(ServerPlayer p, Store st) {
        Held was = HELD.get(p.getUUID()); int at = p.getInventory().selected; ItemStack now = p.getMainHandItem();
        if (st.plug(PlugItem.Kind.REFILL) > 0 && was != null && was.slot == at && p.containerMenu == p.inventoryMenu && was.stack.getMaxStackSize() > 1 && !p.hasInfiniteMaterials()) {
            boolean same = ItemStack.isSameItemSameComponents(now, was.stack), gone = now.isEmpty() && was.stack.getCount() == 1;
            if (gone || same && now.getCount() < was.stack.getCount()) { int n = st.take(was.stack, was.stack.getMaxStackSize() - now.getCount()); if (n > 0) { if (gone) p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, was.stack.copyWithCount(n)); else now.grow(n); } }
        }
        now = p.getMainHandItem(); if (now.isEmpty() || Store.fits(now)) HELD.put(p.getUUID(), new Held(at, now.copy())); else HELD.remove(p.getUUID());
    }
    @SubscribeEvent static void toss(ItemTossEvent e) { HELD.remove(e.getPlayer().getUUID()); }

    private static boolean trash(Store st, ItemStack s) { ItemStack f = st.plugged(PlugItem.Kind.TRASH); return !f.isEmpty() && s.getComponentsPatch().isEmpty() && PlugItem.filter(f).contains(BuiltInRegistries.ITEM.getKey(s.getItem())); }
    /** loose things fly to whoever wears it, or to where it stands (p is null then), and into the pack */
    static void pull(Level l, AABB from, Vec3 to, ServerPlayer p, ItemStack pack, Store st) {
        for (ItemEntity i : l.getEntitiesOfClass(ItemEntity.class, from.inflate(REACH), i -> i.isAlive() && !i.hasPickUpDelay() && Store.fits(i.getItem()) && !i.getPersistentData().getBoolean("PreventRemoteMovement"))) {
            if (i.getTarget() != null && (p == null || !i.getTarget().equals(p.getUUID()))) continue; Vec3 d = to.subtract(i.position()); double far = d.length();
            if (far > 1.6) { if (!PackItem.spend(pack, 1)) return; Vec3 v = d.scale(Math.min(.9, .25 + 1.2 / far) / far); i.setDeltaMovement(v); i.hurtMarked = true; if (i.horizontalCollision && d.y > 0) i.setPos(i.getX(), i.getY() + .3, i.getZ()); continue; }
            if (trash(st, i.getItem())) { i.discard(); continue; } if (!PackItem.spend(pack, PULL)) return;
            int n = i.getItem().getCount(); ItemStack left = st.insert(i.getItem()); if (left.getCount() == n) continue; if (p != null) { p.take(i, n - left.getCount()); p.awardStat(net.minecraft.stats.Stats.ITEM_PICKED_UP.get(i.getItem().getItem()), n - left.getCount()); }
            l.playSound(null, to.x, to.y, to.z, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, .15f, 1.6f); if (left.isEmpty()) i.discard(); else i.setItem(left);
        }
    }
    @SubscribeEvent static void pickup(ItemEntityPickupEvent.Pre e) {
        if (!(e.getPlayer() instanceof ServerPlayer p) || e.getItemEntity().hasPickUpDelay()) return; Store st = active(p); if (st != null && trash(st, e.getItemEntity().getItem())) { e.setCanPickup(TriState.FALSE); e.getItemEntity().discard(); }
    }

    // ---------- singularities
    @SubscribeEvent static void eaten(LivingEntityUseItemEvent.Finish e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return; FoodProperties f = e.getItem().getFoodProperties(p); if (f == null) return; Store st = active(p); if (st == null || !st.boost().living()) return;
        p.getFoodData().eat(Math.max(1, Math.round(f.nutrition() * st.boost().meals())), .6f);
    }
    @SubscribeEvent static void souls(LivingExperienceDropEvent e) {
        if (!(e.getAttackingPlayer() instanceof ServerPlayer p) || e.getDroppedExperience() <= 0) return; Store st = active(p); if (st == null || !st.boost().soul()) return;
        int n = Math.round(e.getDroppedExperience() * (1 + st.boost().souls())), in = Math.max(0, Math.min(n, PlugItem.xp(st.plug(PlugItem.Kind.XP)) - st.xp)); if (in > 0) { st.xp += in; st.setDirty(); } e.setDroppedExperience(n - in);
    }

    // ---------- experience
    /** points from nothing to the start of a level */
    public static int points(int level) { return level <= 16 ? level * level + 6 * level : level <= 31 ? (int) (2.5 * level * level - 40.5 * level + 360) : (int) (4.5 * level * level - 162.5 * level + 2220); }
    public static int level(int points) { int l = 0, h = 20_000; while (l < h) { int m = (l + h + 1) / 2; if (points(m) <= points) l = m; else h = m - 1; } return l; }
    private static int has(ServerPlayer p) { return points(p.experienceLevel) + Math.round(p.experienceProgress * p.getXpNeededForNextLevel()); }
    private static void set(ServerPlayer p, int points) { int l = level(points); p.setExperienceLevels(l); p.setExperiencePoints(points - points(l)); }
    /** five levels at a time, or all */
    static int save(ServerPlayer p, Store st, int plug, boolean all) { int has = has(p), n = Math.min(has - (all ? 0 : points(Math.max(0, p.experienceLevel - 5))), PlugItem.xp(plug) - st.xp); if (n <= 0) return 0; set(p, has - n); st.xp += n; st.setDirty(); return n; }
    static int take(ServerPlayer p, Store st, boolean all) { int has = has(p), n = Math.min(st.xp, all ? Integer.MAX_VALUE - has : points(p.experienceLevel + 5) - has); if (n <= 0) return 0; set(p, has + n); st.xp -= n; st.setDirty(); return n; }

    // ---------- the linked chest
    /** sends all there is to the chest and says how it went; what Auto Feed eats stays */
    static String beam(ServerPlayer p, ItemStack pack, Store st) {
        if (st.link == null) return "no_link"; ServerLevel l = p.server.getLevel(st.link.dimension()); if (l == null) return "link_gone"; l.getChunkAt(st.link.pos()); var h = l.getCapability(Capabilities.ItemHandler.BLOCK, st.link.pos(), st.side); if (h == null || l.getBlockEntity(st.link.pos()) instanceof PackBE b && b.store() == st) return "link_gone";
        boolean food = st.plug(PlugItem.Kind.FEED) > 0, any = false, full = false;
        for (int i = 0; i < st.getContainerSize(); i++) {
            if (food && !st.getItem(i).isEmpty() && st.getItem(i).getFoodProperties(p) != null) continue;
            // no more than was there at first: the chest may be tied to a pipe or a network that leads back into this pack
            for (int todo = st.getItem(i).getCount(); todo > 0 && !st.getItem(i).isEmpty(); ) {
                if (!PackItem.spend(pack, BEAM)) return "no_power"; ItemStack s = st.getItem(i), one = s.copyWithCount(Math.min(todo, Math.min(s.getCount(), s.getMaxStackSize()))); todo -= one.getCount(); int left = ItemHandlerHelper.insertItemStacked(h, one, false).getCount(), n = one.getCount() - left;
                if (n > 0) { st.removeItem(i, n); any = true; } if (left > 0) { full = true; break; }
            }
        }
        if (any) p.level().playSound(null, p.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, .4f, 1.7f); return full ? "link_full" : any ? "sent" : "nothing";
    }

    // ---------- death
    /** first what falls out of the inventory, before a grave mod gathers it, and last what Curios adds */
    @SubscribeEvent(priority = EventPriority.HIGHEST) static void keep(LivingDropsEvent e) { bind(e); }
    @SubscribeEvent(priority = EventPriority.LOWEST) static void keepLate(LivingDropsEvent e) { bind(e); }
    private static void bind(LivingDropsEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return; ListTag l = new ListTag();
        e.getDrops().removeIf(i -> { if (!(i.getItem().getItem() instanceof PackItem k) || !k.tier.bound()) return false; l.add(i.getItem().save(p.registryAccess())); return true; }); if (l.isEmpty()) return;
        CompoundTag all = p.getPersistentData(), own = all.getCompound(Player.PERSISTED_NBT_TAG); ListTag was = own.getList(KEPT, Tag.TAG_COMPOUND); was.addAll(l); own.put(KEPT, was); all.put(Player.PERSISTED_NBT_TAG, own);
    }
    @SubscribeEvent static void back(PlayerEvent.PlayerRespawnEvent e) { if (e.getEntity() instanceof ServerPlayer p) giveBack(p); }
    @SubscribeEvent static void joined(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p && p.isAlive()) giveBack(p); }
    static void giveBack(ServerPlayer p) {
        CompoundTag own = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG); if (!own.contains(KEPT)) return; ListTag l = own.getList(KEPT, Tag.TAG_COMPOUND); own.remove(KEPT);
        for (Tag t : l) ItemStack.parse(p.registryAccess(), t).ifPresent(s -> { if (!(Drifter.curios() && Curios.wear(p, s))) ItemHandlerHelper.giveItemToPlayer(p, s); });
    }
}
