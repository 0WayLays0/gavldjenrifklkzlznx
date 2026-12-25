package com.waylays.arcanes.entity.vigil;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.monster.SpellcasterIllager;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * What a Trace remembers of who left it: who they were, who killed them and with what, the way they came in their last ten seconds, what they could do.
 */
public record Dead(EntityType<?> type, Component name, boolean player, float tall, Role role, Limbs limbs, @Nullable UUID killer, @Nullable Component killerName, Vec3 killerAt, boolean burnt, List<Vec3> path) {
    /** What the dead did when they lived. */
    public enum Role { BEAST, GUARD, ARTISAN, MAGE, MONSTER }

    /** What their bones are good for. */
    public enum Limbs { WOLF, BEAR, BIRD, SERPENT, OTHER }

    /** How often a step is remembered (ticks), and how many are: ten seconds. */
    static final int EVERY = 5, KEPT = 40;
    /** Server: where each has been of late. */
    private static final Map<LivingEntity, ArrayDeque<Vec3>> STEPS = new WeakHashMap<>();

    /** Server, each tick: {@code e} goes on their way. */
    static void walks(LivingEntity e) {
        if ((e.tickCount + e.getId()) % EVERY != 0) {
            return;
        }
        ArrayDeque<Vec3> steps = STEPS.computeIfAbsent(e, x -> new ArrayDeque<>());
        steps.addLast(e.position());
        // One who was moved elsewhere at once left no way to follow
        if (steps.size() > 1) {
            Vec3[] all = steps.toArray(new Vec3[0]);
            if (all[all.length - 1].distanceTo(all[all.length - 2]) > 12) {
                steps.clear();
                steps.addLast(e.position());
            }
        }
        while (steps.size() > KEPT) {
            steps.removeFirst();
        }
    }

    public static Dead of(LivingEntity e, DamageSource by) {
        Entity k = by.getEntity();
        List<Vec3> path = new ArrayList<>(STEPS.getOrDefault(e, new ArrayDeque<>()));
        path.add(e.position());
        return new Dead(e.getType(), e.getName().copy(), e instanceof Player, e.getBbHeight(), role(e), limbs(e), k instanceof LivingEntity && k != e ? k.getUUID() : null, k == null || k == e ? null : k.getName().copy(),
                k == null || k instanceof AreaEffectCloud ? e.position() : k.position(), by.is(DamageTypeTags.IS_FIRE), path);
    }

    private static Role role(LivingEntity e) {
        if (e instanceof AbstractVillager) {
            return Role.ARTISAN;
        }
        if (e instanceof Witch || e instanceof SpellcasterIllager || e instanceof io.redspace.ironsspellbooks.entity.mobs.abstract_spell_casting_mob.AbstractSpellCastingMob) {
            return Role.MAGE;
        }
        if (e instanceof AbstractIllager || e instanceof AbstractGolem || e instanceof Player) {
            return Role.GUARD;
        }
        return e instanceof Animal || e instanceof WaterAnimal || e instanceof AmbientCreature ? Role.BEAST : Role.MONSTER;
    }

    private static Limbs limbs(LivingEntity e) {
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath().toLowerCase(Locale.ROOT);
        if (e instanceof Parrot || e instanceof Chicken || e instanceof Bee || e instanceof AmbientCreature || e instanceof FlyingMob || id.contains("phantom") || id.contains("bird") || id.contains("falcon")) {
            return Limbs.BIRD;
        }
        if (id.contains("spider") || id.contains("snake") || id.contains("serpent") || id.contains("silverfish") || id.contains("endermite")) {
            return Limbs.SERPENT;
        }
        if (id.contains("bear") || id.contains("ravager") || id.contains("golem") || id.contains("hoglin") || id.contains("zoglin") || id.contains("warden") || e.getMaxHealth() >= 60) {
            return Limbs.BEAR;
        }
        if (id.contains("wolf") || id.contains("fox") || id.contains("horse") || id.contains("cat") || id.contains("ocelot") || id.contains("goat") || id.contains("camel") || id.contains("rabbit")
                || id.contains("strider") || id.contains("dog")) {
            return Limbs.WOLF;
        }
        return Limbs.OTHER;
    }
}
