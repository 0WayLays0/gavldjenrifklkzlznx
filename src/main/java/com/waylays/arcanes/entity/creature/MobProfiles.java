package com.waylays.arcanes.entity.creature;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * The /arcanes creature profiles on every other creature, the game's and every mod's (the addon's own apply theirs themselves,
 * see CreatureMob): their stats, what they hold and wear, their name, the effects they always carry and those their
 * blows leave, what they drop, whether they attack on sight, only fight back or never fight. And on every creature,
 * the addon's too: the players it spares are never attacked by it.
 * <p>
 * A creature without a profile is never touched. One that had a profile which is then taken away gets its own stats
 * back, and loses what the profile gave it to hold and wear and its name.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class MobProfiles {
    /** What was applied to each creature: the profiles' version, the slots and the name it filled, the goals it added. */
    private static final class Applied {
        int version = -1;
        final Set<EquipmentSlot> slots = EnumSet.noneOf(EquipmentSlot.class);
        boolean named;
        Goal melee, hunt;
    }

    private static final Map<Mob, Applied> APPLIED = new WeakHashMap<>();

    private MobProfiles() {}

    /** The profile of {@code type} (an empty one if it has none). */
    private static CreatureProfile profile(EntityType<?> type) {
        return CreatureProfiles.get(type);
    }

    private static boolean own(Entity e) {
        return e instanceof CreatureMob;
    }

    // ---------------------------------------------------------------- applying it

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide && event.getEntity() instanceof Mob mob && !own(mob)) {
            refresh(mob);
        }
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Mob mob) || own(mob) || mob.level().isClientSide || (mob.tickCount + mob.getId()) % 20 != 0) {
            return;
        }
        refresh(mob);
        CreatureProfile p = profile(mob.getType());
        if (mob.tickCount % 40 < 20) {
            for (CreatureProfile.EffectEntry e : p.permanent) {
                effect(e.id()).ifPresent(h -> mob.addEffect(new MobEffectInstance(h, 120, e.amplifier(), true, false)));
            }
        }
        // Never fighting, or only fighting back: no player set upon who did not strike it first
        if (mob.getTarget() instanceof Player target && !mayTarget(mob, p, target)) {
            mob.setTarget(null);
        }
    }

    /** Applies {@code mob}'s profile again if it changed since (or takes away what an old one gave). */
    private static void refresh(Mob mob) {
        int version = CreatureProfiles.version();
        Applied a = APPLIED.get(mob);
        if (a != null && a.version == version) {
            return;
        }
        CreatureProfile p = profile(mob.getType());
        if (a == null) {
            if (p.isEmpty()) {
                // Never had one: left as it is, and not looked at again until the profiles change
                a = new Applied();
                a.version = version;
                APPLIED.put(mob, a);
                return;
            }
            a = new Applied();
            APPLIED.put(mob, a);
        }
        a.version = version;
        apply(mob, p, a);
    }

    private static void apply(Mob mob, CreatureProfile p, Applied a) {
        @SuppressWarnings("unchecked")
        EntityType<? extends LivingEntity> type = (EntityType<? extends LivingEntity>) mob.getType();
        for (Map.Entry<String, Holder<net.minecraft.world.entity.ai.attributes.Attribute>> e : CreatureMob.ATTRIBUTES.entrySet()) {
            AttributeInstance attr = mob.getAttribute(e.getValue());
            if (attr == null) {
                continue;
            }
            double own = DefaultAttributes.hasSupplier(type) && DefaultAttributes.getSupplier(type).hasAttribute(e.getValue())
                    ? DefaultAttributes.getSupplier(type).getBaseValue(e.getValue()) : attr.getBaseValue();
            attr.setBaseValue(p.stats.getOrDefault(e.getKey(), own));
        }
        if (mob.getHealth() > mob.getMaxHealth()) {
            mob.setHealth(mob.getMaxHealth());
        }
        // What it holds and wears: the profile's; slots the profile filled before and no longer does are emptied
        Set<EquipmentSlot> now = EnumSet.noneOf(EquipmentSlot.class);
        for (Map.Entry<String, CreatureProfile.ItemEntry> e : p.equipment.entrySet()) {
            EquipmentSlot slot = EquipmentSlot.byName(e.getKey());
            ResourceLocation rl = ResourceLocation.tryParse(e.getValue().id());
            Item item = rl == null ? null : BuiltInRegistries.ITEM.getOptional(rl).orElse(null);
            if (item != null) {
                mob.setItemSlot(slot, new ItemStack(item, e.getValue().count()));
                mob.setDropChance(slot, (float) e.getValue().dropChance());
                now.add(slot);
            }
        }
        for (EquipmentSlot slot : a.slots) {
            if (!now.contains(slot)) {
                mob.setItemSlot(slot, ItemStack.EMPTY);
            }
        }
        a.slots.clear();
        a.slots.addAll(now);
        if (!p.name.isEmpty()) {
            mob.setCustomName(Component.literal(p.name));
            a.named = true;
        } else if (a.named) {
            mob.setCustomName(null);
            a.named = false;
        }
        // Attacking on sight: a creature that can strike is given a hunt for players and a blow (taken away again after)
        boolean hunt = p.hostility == CreatureProfile.Hostility.HOSTILE && mob instanceof PathfinderMob && mob.getAttribute(Attributes.ATTACK_DAMAGE) != null;
        if (hunt && a.hunt == null) {
            a.melee = new MeleeAttackGoal((PathfinderMob) mob, 1.15, false);
            a.hunt = new NearestAttackableTargetGoal<>(mob, Player.class, true);
            mob.goalSelector.addGoal(2, a.melee);
            mob.targetSelector.addGoal(2, a.hunt);
        } else if (!hunt && a.hunt != null) {
            mob.goalSelector.removeGoal(a.melee);
            mob.targetSelector.removeGoal(a.hunt);
            a.melee = null;
            a.hunt = null;
        }
    }

    // ---------------------------------------------------------------- whom it may fight

    /** Whether {@code mob} may set upon {@code player}, by its profile (spared, never fighting, only fighting back). */
    private static boolean mayTarget(Mob mob, CreatureProfile p, Player player) {
        if (p.spares(player.getGameProfile().getName())) {
            return false;
        }
        if (own(mob)) {
            // The addon's creatures keep their own hostility (CreatureMob): only the spared ones are left out here
            return true;
        }
        return switch (p.hostility) {
            case PASSIVE -> false;
            case NEUTRAL -> mob.getLastHurtByMob() == player;
            default -> true;
        };
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof Mob mob && !mob.level().isClientSide && event.getNewAboutToBeSetTarget() instanceof Player player
                && !mayTarget(mob, profile(mob.getType()), player)) {
            event.setCanceled(true);
        }
    }

    /** A spared player is not hurt by it either (its arrows, its blows struck without a target). */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncoming(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player player && event.getSource().getEntity() instanceof Mob mob && !mob.level().isClientSide
                && profile(mob.getType()).spares(player.getGameProfile().getName())) {
            event.setCanceled(true);
        }
    }

    // ---------------------------------------------------------------- its blows and its loot

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (event.getNewDamage() <= 0 || !(event.getSource().getEntity() instanceof Mob mob) || own(mob) || mob.level().isClientSide
                || event.getSource().getDirectEntity() != mob) {
            return;
        }
        LivingEntity victim = event.getEntity();
        for (CreatureProfile.EffectEntry e : profile(mob.getType()).onHit) {
            if (mob.getRandom().nextDouble() < e.chance()) {
                effect(e.id()).ifPresent(h -> victim.addEffect(new MobEffectInstance(h, e.seconds() * 20, e.amplifier(), false, false, true), mob));
            }
        }
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || own(mob) || mob.level().isClientSide) {
            return;
        }
        CreatureProfile p = profile(mob.getType());
        if (p.isEmpty()) {
            return;
        }
        if (p.replaceLoot) {
            event.getDrops().clear();
        }
        for (CreatureProfile.DropEntry d : p.drops) {
            ItemStack drop = d.roll(mob.level().registryAccess(), mob.getRandom());
            if (!drop.isEmpty()) {
                ItemEntity item = new ItemEntity(mob.level(), mob.getX(), mob.getY() + .5, mob.getZ(), drop);
                item.setDefaultPickUpDelay();
                event.getDrops().add(item);
            }
        }
    }

    private static Optional<Holder<MobEffect>> effect(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        return rl == null ? Optional.empty() : BuiltInRegistries.MOB_EFFECT.getHolder(rl).map(h -> (Holder<MobEffect>) h);
    }
}
