package com.waylays.arcanes.compat.epicfight;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.item.RingChakramItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.registry.entries.EpicFightParticles;
import yesman.epicfight.registry.entries.EpicFightSounds;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.capabilities.item.WeaponCapability;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * The three weapon types, given to Epic Fight by name; data/arcanes_oublies/capabilities/weapons/ binds each item to
 * its type. Epic Fight 21.17 asks for weapon types through its own event hooks ({@link EfPresetHook}); 21.12 through a
 * NeoForge event of a package that is gone since, reached here by name.
 */
public final class EfWeapons {
    public static final ResourceLocation LONGSWORD_TYPE = ArcanesOublies.id("soldiers_longsword");
    public static final ResourceLocation GLITCH_TYPE = ArcanesOublies.id("glitch_blade");
    public static final ResourceLocation CHAKRAM_TYPE = ArcanesOublies.id("ring_chakram");

    private EfWeapons() {}

    static void listen(IEventBus modBus) {
        if (exists("yesman.epicfight.api.event.EpicFightEventHooks")) {
            EfPresetHook.listen();
        } else {
            listenTo21_12(modBus);
        }
    }

    private static boolean exists(String name) {
        try {
            Class.forName(name, false, EfWeapons.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void listenTo21_12(IEventBus modBus) {
        try {
            Class type = Class.forName("yesman.epicfight.api.neoevent.WeaponCapabilityPresetRegistryEvent");
            Method entries = type.getMethod("getTypeEntry");
            Consumer<Event> listener = event -> {
                try {
                    addTypes((Map<ResourceLocation, Function<Item, ? extends CapabilityItem.Builder<?>>>) entries.invoke(event));
                } catch (ReflectiveOperationException e) {
                    ArcanesOublies.LOGGER.warn("Could not give Epic Fight the weapons' types", e);
                }
            };
            modBus.addListener(EventPriority.NORMAL, false, type, listener);
        } catch (ClassNotFoundException | NoSuchMethodException e) {
            ArcanesOublies.LOGGER.warn("This version of Epic Fight has no way known here to add weapon types; the movesets are off", e);
        }
    }

    /** Called with Epic Fight's table of weapon types, whichever version asks. */
    static void addTypes(Map<ResourceLocation, Function<Item, ? extends CapabilityItem.Builder<?>>> types) {
        types.put(LONGSWORD_TYPE, item -> longsword());
        types.put(GLITCH_TYPE, item -> glitchBlade());
        types.put(CHAKRAM_TYPE, item -> chakram());
    }

    /** The Soldier's Longsword: always in both hands. */
    static WeaponCapability.Builder longsword() {
        CapabilityItem.Styles two = CapabilityItem.Styles.TWO_HAND;
        return WeaponCapability.builder()
                .category(CapabilityItem.WeaponCategories.LONGSWORD)
                .styleProvider(patch -> two)
                .collider(EfAnimations.LONGSWORD)
                .swingSound(EpicFightSounds.WHOOSH_BIG.get())
                .hitSound(EpicFightSounds.BLADE_HIT.get())
                .hitParticle(EpicFightParticles.HIT_BLADE.get())
                .canBePlacedOffhand(false)
                .newStyleCombo(two, EfAnimations.LONGSWORD_AUTO1, EfAnimations.LONGSWORD_AUTO2, EfAnimations.LONGSWORD_AUTO3,
                        EfAnimations.LONGSWORD_AUTO4, EfAnimations.LONGSWORD_DASH, EfAnimations.LONGSWORD_AIR)
                .innateSkill(two, stack -> EfSkills.MURDER_STROKE.get())
                .livingMotionModifier(two, LivingMotions.IDLE, EfAnimations.LONGSWORD_IDLE)
                .livingMotionModifier(two, LivingMotions.WALK, Animations.BIPED_WALK_LONGSWORD)
                .livingMotionModifier(two, LivingMotions.CHASE, Animations.BIPED_WALK_LONGSWORD)
                .livingMotionModifier(two, LivingMotions.RUN, Animations.BIPED_RUN_LONGSWORD)
                .livingMotionModifier(two, LivingMotions.BLOCK, Animations.LONGSWORD_GUARD);
    }

    /** The Glitch Blade: in one hand. */
    static WeaponCapability.Builder glitchBlade() {
        CapabilityItem.Styles one = CapabilityItem.Styles.ONE_HAND;
        return WeaponCapability.builder()
                .category(CapabilityItem.WeaponCategories.SWORD)
                .styleProvider(patch -> one)
                .collider(EfAnimations.GLITCH)
                .swingSound(EpicFightSounds.WHOOSH_SHARP.get())
                .hitSound(EpicFightSounds.BLADE_HIT.get())
                .hitParticle(EpicFightParticles.HIT_BLADE.get())
                .canBePlacedOffhand(false)
                .newStyleCombo(one, EfAnimations.GLITCH_AUTO1, EfAnimations.GLITCH_AUTO2, EfAnimations.GLITCH_AUTO3, EfAnimations.GLITCH_AUTO4,
                        EfAnimations.GLITCH_DASH, EfAnimations.GLITCH_AIR)
                .innateSkill(one, stack -> EfSkills.DESYNC.get())
                .livingMotionModifier(one, LivingMotions.IDLE, EfAnimations.GLITCH_IDLE);
    }

    /** The Ring Chakrams: one in each hand (both styles' moves), or a single ring (a shorter combo). */
    static WeaponCapability.Builder chakram() {
        CapabilityItem.Styles one = CapabilityItem.Styles.ONE_HAND, two = CapabilityItem.Styles.TWO_HAND;
        return WeaponCapability.builder()
                .category(CapabilityItem.WeaponCategories.DAGGER)
                .styleProvider(patch -> dual(patch) ? two : one)
                .weaponCombinationPredicator(EfWeapons::dual)
                .collider(EfAnimations.RING)
                .swingSound(EpicFightSounds.WHOOSH_SMALL.get())
                .hitSound(EpicFightSounds.BLADE_HIT.get())
                .hitParticle(EpicFightParticles.HIT_BLADE.get())
                .canBePlacedOffhand(true)
                .newStyleCombo(one, EfAnimations.CHAKRAM_AUTO1, EfAnimations.CHAKRAM_SOLO2, EfAnimations.CHAKRAM_AUTO5, EfAnimations.CHAKRAM_DASH,
                        EfAnimations.CHAKRAM_AIR)
                .newStyleCombo(two, EfAnimations.CHAKRAM_AUTO1, EfAnimations.CHAKRAM_AUTO2, EfAnimations.CHAKRAM_AUTO3, EfAnimations.CHAKRAM_AUTO4,
                        EfAnimations.CHAKRAM_AUTO5, EfAnimations.CHAKRAM_DASH, EfAnimations.CHAKRAM_AIR)
                .innateSkill(one, stack -> EfSkills.ORBIT.get())
                .innateSkill(two, stack -> EfSkills.ORBIT.get())
                .livingMotionModifier(one, LivingMotions.IDLE, EfAnimations.CHAKRAM_IDLE)
                .livingMotionModifier(two, LivingMotions.IDLE, EfAnimations.CHAKRAM_IDLE)
                .livingMotionModifier(two, LivingMotions.RUN, Animations.BIPED_RUN_DUAL)
                .livingMotionModifier(two, LivingMotions.BLOCK, Animations.SWORD_DUAL_GUARD);
    }

    /** A Ring Chakram in the other hand too. */
    static boolean dual(LivingEntityPatch<?> patch) {
        return patch.getOriginal().getOffhandItem().getItem() instanceof RingChakramItem;
    }
}
