package com.daworld.hungrymimics;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.LinkedHashMap;
import java.util.Map;

/** Two Perfect potions in the brewer can become something that no recipe gives. Each has an effect of its own, on top of the two it is made from. */
public final class Mixtures {
    /** name of the bottle, the two brews in it, its own effect */
    public record Mixture(String name, String one, String two, DeferredHolder<MobEffect, Own> effect) { }
    public static final Map<String, Mixture> ALL = new LinkedHashMap<>();
    static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, HungryMimics.MODID);
    public static final int REACH = 12, STEP = 20 * 60 * 5;
    public static final DeferredHolder<MobEffect, Own> SIGHT = own("miners_brew", "haste", "night_vision", 0x5ad7ff), BLAZE = own("blazeblood", "fire_resistance", "strength", 0xff6a1a), HUNGER = own("mimics_hunger", "strength", "regeneration", 0xc8325a), WIND = own("second_wind", "golden_heart", "healing", 0xffd84a),
            MAGNET = own("magnet_brew", "luck", "haste", 0xd0464a), GHOST = own("ghost_step", "invisibility", "swiftness", 0xb8c8dc), FEATHER = own("feather_boots", "leaping", "slow_falling", 0xf2eee0), GUTS = own("stone_guts", "stone_skin", "weakness", 0x8a8480);
    private static DeferredHolder<MobEffect, Own> own(String name, String one, String two, int color) { var e = EFFECTS.register(name, () -> new Own(name, color)); ALL.put(name, new Mixture(name, one, two, e)); return e; }
    /** what two brews become together, or null */
    public static Mixture of(String a, String b) { for (Mixture m : ALL.values()) if (m.one.equals(a) && m.two.equals(b) || m.one.equals(b) && m.two.equals(a)) return m; return null; }

    public static final class Own extends MobEffect {
        private final String name;
        Own(String name, int color) { super(MobEffectCategory.BENEFICIAL, color); this.name = name; if (name.equals("stone_guts")) addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, HungryMimics.rl("stone_guts"), 1, AttributeModifier.Operation.ADD_VALUE); }
        @Override public boolean shouldApplyEffectTickThisTick(int left, int level) { return switch (name) { case "magnet_brew" -> true; case "ghost_step" -> left % 10 == 0; case "blazeblood" -> left % 20 == 0; default -> false; }; }
        @Override public boolean applyEffectTick(LivingEntity who, int level) {
            switch (name) {
                case "magnet_brew" -> { if (who instanceof Player p && !p.isSpectator() && !p.isShiftKeyDown()) for (ItemEntity i : p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(REACH), i -> !i.hasPickUpDelay() && !i.getPersistentData().getBoolean("PreventRemoteMovement"))) { Vec3 to = p.position().add(0, .5, 0).subtract(i.position()); if (to.lengthSqr() > 1) { i.setDeltaMovement(to.normalize().scale(.5)); i.hasImpulse = true; } } }
                case "ghost_step" -> { for (Mob m : who.level().getEntitiesOfClass(Mob.class, who.getBoundingBox().inflate(24), m -> m.getTarget() == who && blind(m, who))) { m.setTarget(null); m.getBrain().eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET); } }
                case "blazeblood" -> { if (who.isInLava()) who.heal(2); }
                default -> { }
            }
            return true;
        }
    }
    /** a boss is not fooled, nor is a mob that was just hit */
    private static boolean blind(Mob m, LivingEntity who) { return !m.getType().is(Tags.EntityTypes.BOSSES) && m.getLastHurtByMob() != who; }
    private static boolean has(LivingEntity e, Holder<MobEffect> h) { return e != null && e.hasEffect(h); }

    static void init(IEventBus bus) {
        EFFECTS.register(bus); var game = NeoForge.EVENT_BUS;
        game.addListener((LivingDamageEvent.Post e) -> { if (e.getSource().getEntity() instanceof LivingEntity a && e.getSource().getDirectEntity() == a && a != e.getEntity() && has(a, BLAZE)) e.getEntity().igniteForSeconds(4); });
        game.addListener(EventPriority.HIGH, (LivingDeathEvent e) -> {
            LivingEntity v = e.getEntity(); if (v.level().isClientSide) return;
            if (has(v, WIND) && !e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) { e.setCanceled(true); v.removeEffect(WIND); v.setHealth(v.getMaxHealth() / 2); v.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1)); v.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1)); v.level().playSound(null, v.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, .7f, 1.4f); ((ServerLevel) v.level()).sendParticles(ParticleTypes.CLOUD, v.getX(), v.getY() + 1, v.getZ(), 30, .4, .6, .4, .1); return; }
            if (e.getSource().getEntity() instanceof Player p && p != v && has(p, HUNGER)) { p.getFoodData().eat(3, .6f); p.heal(3); p.level().playSound(null, p.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, .6f, .7f); }
        });
        game.addListener((LivingChangeTargetEvent e) -> { if (e.getEntity() instanceof Mob m && has(e.getNewAboutToBeSetTarget(), GHOST) && blind(m, e.getNewAboutToBeSetTarget())) e.setCanceled(true); });
        game.addListener((LivingFallEvent e) -> { if (has(e.getEntity(), FEATHER)) e.setCanceled(true); });
    }

    /** the second jump: the player's own game does it, this only tells the others */
    public record Jump() implements CustomPacketPayload {
        public static final Type<Jump> TYPE = new Type<>(HungryMimics.rl("jump")); static final StreamCodec<RegistryFriendlyByteBuf, Jump> CODEC = StreamCodec.unit(new Jump());
        @Override public Type<Jump> type() { return TYPE; }
        static void handle(Jump j, IPayloadContext c) { Player p = c.player(); if (has(p, FEATHER) && !p.onGround()) { p.resetFallDistance(); p.level().playSound(p, p.blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, .4f, 1.6f); if (p.level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY(), p.getZ(), 6, .25, .02, .25, .02); } }
    }
    static boolean perfect(ItemStack s, String brew) { return brew.equals(s.get(HungryMimics.BREW.get())) && s.getOrDefault(HungryMimics.QUALITY.get(), 0) == Kitchen.PERFECT; }
    private Mixtures() { }
}
