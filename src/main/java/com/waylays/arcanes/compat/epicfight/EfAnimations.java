package com.waylays.arcanes.compat.epicfight;

import net.minecraft.world.InteractionHand;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationManager.AnimationBuilder;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.animation.property.AnimationEvent;
import yesman.epicfight.api.animation.property.AnimationProperty;
import yesman.epicfight.api.animation.types.AirSlashAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.api.animation.types.DashAttackAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.collider.Collider;
import yesman.epicfight.api.collider.MultiOBBCollider;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.world.damagesource.StunType;

/**
 * The movesets' animations, all new (tools/moveset_animations.py keys them; their files are under
 * assets/arcanes_oublies/animmodels/animations/biped/combat/). The times given here (when a blow starts, lands, stops
 * landing, when the next one can follow) are the ones the animations were keyed with: change both together.
 * <p>
 * Each animation plays at its keyed speed for the weapon's own attack speed ({@code BASIS_ATTACK_SPEED}); faster
 * attack speeds play it faster. The holds and guards loop over Epic Fight's own living animations, as its own do (their
 * data files say on which layer): a hold over the whole body when standing still and over the arms when walking,
 * jumping or sneaking; a guard over the hips and the upper body while blocking. Events: the Glitch Blade's blinks hurt
 * all on the way they skip ({@link EfActions#blink}), the Ring Chakrams fling rings of light ({@link EfActions#ringCast}).
 */
public final class EfAnimations {
    /** The longsword's blade, from the hilt to past the point. */
    static final Collider LONGSWORD = new MultiOBBCollider(3, 0.4, 0.4, 0.78, 0, 0, -0.78);
    /** The Murder-Stroke's hammer: the cross-guard and pommel, where the sword is gripped from now on. */
    static final Collider HILT = new MultiOBBCollider(3, 0.5, 0.5, 0.42, 0, 0, 0.1);
    static final Collider GLITCH = new MultiOBBCollider(3, 0.4, 0.4, 0.62, 0, 0, -0.52);
    static final Collider RING = new MultiOBBCollider(3, 0.34, 0.34, 0.34, 0, 0, -0.24);

    static final float LONGSWORD_SPEED = 1.2F, GLITCH_SPEED = 1.8F, CHAKRAM_SPEED = 2.2F;

    public static AnimationAccessor<ComboAttackAnimation> LONGSWORD_AUTO1, LONGSWORD_AUTO2, LONGSWORD_AUTO3, LONGSWORD_AUTO4;
    public static AnimationAccessor<DashAttackAnimation> LONGSWORD_DASH;
    public static AnimationAccessor<AirSlashAnimation> LONGSWORD_AIR;
    public static AnimationAccessor<AttackAnimation> LONGSWORD_MURDER_STROKE;
    public static AnimationAccessor<StaticAnimation> LONGSWORD_HOLD, LONGSWORD_GUARD;

    public static AnimationAccessor<ComboAttackAnimation> GLITCH_AUTO1, GLITCH_AUTO2, GLITCH_AUTO3, GLITCH_AUTO4;
    public static AnimationAccessor<DashAttackAnimation> GLITCH_DASH;
    public static AnimationAccessor<AirSlashAnimation> GLITCH_AIR;
    public static AnimationAccessor<AttackAnimation> GLITCH_DESYNC;
    public static AnimationAccessor<StaticAnimation> GLITCH_HOLD, GLITCH_GUARD;

    public static AnimationAccessor<ComboAttackAnimation> CHAKRAM_AUTO1, CHAKRAM_AUTO2, CHAKRAM_AUTO3, CHAKRAM_AUTO4, CHAKRAM_AUTO5,
            CHAKRAM_SOLO2;
    public static AnimationAccessor<DashAttackAnimation> CHAKRAM_DASH;
    public static AnimationAccessor<AirSlashAnimation> CHAKRAM_AIR;
    public static AnimationAccessor<AttackAnimation> CHAKRAM_ORBIT;
    public static AnimationAccessor<StaticAnimation> CHAKRAM_HOLD, CHAKRAM_GUARD;

    private EfAnimations() {}

    private static Joint right() {
        return Armatures.BIPED.get().toolR;
    }

    private static Joint left() {
        return Armatures.BIPED.get().toolL;
    }

    private static String path(String name) {
        return "biped/combat/" + name;
    }

    /** One blow with the right hand: hurting from {@code antic} to {@code contact}, the next one from {@code recovery}. */
    private static ComboAttackAnimation combo(AnimationAccessor<ComboAttackAnimation> a, float convert, float antic, float contact,
                                              float recovery, Collider collider, float speed) {
        return new ComboAttackAnimation(convert, antic, contact, recovery, collider, right(), a, Armatures.BIPED)
                .addProperty(AnimationProperty.AttackAnimationProperty.BASIS_ATTACK_SPEED, speed);
    }

    /** A blow from {@code start} to {@code end}: hurting from {@code antic} to {@code contact}, the next from {@code recovery}. */
    private static AttackAnimation.Phase phase(float start, float antic, float contact, float recovery, float end, InteractionHand hand,
                                               Joint joint, Collider collider) {
        return new AttackAnimation.Phase(start, antic, antic, contact, recovery, end, hand, joint, collider);
    }

    /** A blow with both rings at once. */
    private static AttackAnimation.Phase both(float start, float antic, float contact, float recovery, float end) {
        return new AttackAnimation.Phase(start, antic, antic, contact, recovery, end, InteractionHand.MAIN_HAND,
                AttackAnimation.JointColliderPair.of(right(), RING), AttackAnimation.JointColliderPair.of(left(), RING));
    }

    private static AnimationEvent<?, ?> blinkAt(float time, double right, double forward, float damage) {
        return AnimationEvent.InTimeEvent.create(time, (AnimationEvent.E0) (patch, animation, params) ->
                EfActions.blink(patch.getOriginal(), right, forward, damage), AnimationEvent.Side.SERVER);
    }

    private static AnimationEvent<?, ?> ringsAt(float time, int rings) {
        return AnimationEvent.InTimeEvent.create(time, (AnimationEvent.E0) (patch, animation, params) ->
                EfActions.ringCast(patch.getOriginal(), rings), AnimationEvent.Side.SERVER);
    }

    static void build(AnimationBuilder b) {
        float max = Float.MAX_VALUE;

        // The Soldier's Longsword
        LONGSWORD_AUTO1 = b.nextAccessor(path("longsword_auto1"), a -> combo(a, 0.12F, 0.22F, 0.36F, 0.52F, LONGSWORD, LONGSWORD_SPEED));
        LONGSWORD_AUTO2 = b.nextAccessor(path("longsword_auto2"), a -> combo(a, 0.1F, 0.17F, 0.32F, 0.46F, LONGSWORD, LONGSWORD_SPEED));
        LONGSWORD_AUTO3 = b.nextAccessor(path("longsword_auto3"), a -> combo(a, 0.1F, 0.18F, 0.33F, 0.5F, LONGSWORD, LONGSWORD_SPEED));
        LONGSWORD_AUTO4 = b.nextAccessor(path("longsword_auto4"), a -> combo(a, 0.1F, 0.29F, 0.44F, 0.68F, LONGSWORD, LONGSWORD_SPEED)
                .addProperty(AnimationProperty.AttackPhaseProperty.STUN_TYPE, StunType.LONG));
        LONGSWORD_DASH = b.nextAccessor(path("longsword_dash"), a -> new DashAttackAnimation(0.1F, 0.18F, 0.22F, 0.36F, 0.62F, LONGSWORD,
                right(), a, Armatures.BIPED).addProperty(AnimationProperty.AttackAnimationProperty.BASIS_ATTACK_SPEED, LONGSWORD_SPEED));
        LONGSWORD_AIR = b.nextAccessor(path("longsword_air"), a -> new AirSlashAnimation(0.1F, 0.06F, 0.24F, 0.42F, LONGSWORD, right(), a,
                Armatures.BIPED).addProperty(AnimationProperty.AttackAnimationProperty.BASIS_ATTACK_SPEED, LONGSWORD_SPEED));
        LONGSWORD_MURDER_STROKE = b.nextAccessor(path("longsword_murder_stroke"), a -> new AttackAnimation(0.1F, a, Armatures.BIPED,
                phase(0.0F, 0.54F, 0.66F, 1.05F, max, InteractionHand.MAIN_HAND, right(), HILT))
                .addProperty(AnimationProperty.AttackAnimationProperty.BASIS_ATTACK_SPEED, LONGSWORD_SPEED));
        LONGSWORD_HOLD = b.nextAccessor(path("longsword_hold"), a -> new StaticAnimation(true, a, Armatures.BIPED));
        LONGSWORD_GUARD = b.nextAccessor(path("longsword_guard"), a -> new StaticAnimation(0.15F, true, a, Armatures.BIPED));

        // The Glitch Blade
        GLITCH_AUTO1 = b.nextAccessor(path("glitch_auto1"), a -> combo(a, 0.08F, 0.12F, 0.26F, 0.38F, GLITCH, GLITCH_SPEED));
        GLITCH_AUTO2 = b.nextAccessor(path("glitch_auto2"), a -> combo(a, 0.08F, 0.11F, 0.25F, 0.38F, GLITCH, GLITCH_SPEED));
        GLITCH_AUTO3 = b.nextAccessor(path("glitch_auto3"), a -> combo(a, 0.08F, 0.16F, 0.3F, 0.44F, GLITCH, GLITCH_SPEED)
                .addEvents(blinkAt(0.15F, 0.0, 1.6, 0.6F)));
        GLITCH_AUTO4 = b.nextAccessor(path("glitch_auto4"), a -> new ComboAttackAnimation(0.08F, a, Armatures.BIPED,
                phase(0.0F, 0.1F, 0.21F, 0.3F, 0.3F, InteractionHand.MAIN_HAND, right(), GLITCH),
                phase(0.3F, 0.37F, 0.47F, 0.62F, max, InteractionHand.MAIN_HAND, right(), GLITCH))
                .addProperty(AnimationProperty.AttackAnimationProperty.BASIS_ATTACK_SPEED, GLITCH_SPEED));
        GLITCH_DASH = b.nextAccessor(path("glitch_dash"), a -> new DashAttackAnimation(0.1F, 0.12F, 0.13F, 0.27F, 0.48F, GLITCH, right(), a,
                Armatures.BIPED).addProperty(AnimationProperty.AttackAnimationProperty.BASIS_ATTACK_SPEED, GLITCH_SPEED)
                .addEvents(blinkAt(0.12F, 0.0, 2.8, 0.8F)));
        GLITCH_AIR = b.nextAccessor(path("glitch_air"), a -> new AirSlashAnimation(0.08F, 0.06F, 0.22F, 0.36F, GLITCH, right(), a,
                Armatures.BIPED).addProperty(AnimationProperty.AttackAnimationProperty.BASIS_ATTACK_SPEED, GLITCH_SPEED));
        GLITCH_DESYNC = b.nextAccessor(path("glitch_desync"), a -> new AttackAnimation(0.1F, a, Armatures.BIPED,
                phase(0.0F, 0.13F, 0.27F, 0.36F, 0.36F, InteractionHand.MAIN_HAND, right(), GLITCH),
                phase(0.36F, 0.43F, 0.57F, 0.66F, 0.66F, InteractionHand.MAIN_HAND, right(), GLITCH),
                phase(0.66F, 0.73F, 0.88F, 1.1F, max, InteractionHand.MAIN_HAND, right(), GLITCH))
                .addProperty(AnimationProperty.AttackAnimationProperty.BASIS_ATTACK_SPEED, GLITCH_SPEED)
                .addEvents(blinkAt(0.12F, 0.9, 1.2, 0.7F), blinkAt(0.42F, -1.8, 1.2, 0.7F), blinkAt(0.72F, 0.9, 1.0, 0.9F)));
        GLITCH_HOLD = b.nextAccessor(path("glitch_hold"), a -> new StaticAnimation(true, a, Armatures.BIPED));
        GLITCH_GUARD = b.nextAccessor(path("glitch_guard"), a -> new StaticAnimation(0.15F, true, a, Armatures.BIPED));

        // The Ring Chakrams
        CHAKRAM_AUTO1 = b.nextAccessor(path("chakram_auto1"), a -> combo(a, 0.08F, 0.12F, 0.26F, 0.36F, RING, CHAKRAM_SPEED));
        CHAKRAM_AUTO2 = b.nextAccessor(path("chakram_auto2"), a -> new ComboAttackAnimation(0.08F, 0.12F, 0.26F, 0.36F,
                InteractionHand.OFF_HAND, RING, left(), a, Armatures.BIPED)
                .addProperty(AnimationProperty.AttackAnimationProperty.BASIS_ATTACK_SPEED, CHAKRAM_SPEED));
        CHAKRAM_AUTO3 = b.nextAccessor(path("chakram_auto3"), a -> new ComboAttackAnimation(0.08F, a, Armatures.BIPED,
                both(0.0F, 0.17F, 0.32F, 0.44F, max))
                .addProperty(AnimationProperty.AttackAnimationProperty.BASIS_ATTACK_SPEED, CHAKRAM_SPEED));
        CHAKRAM_AUTO4 = b.nextAccessor(path("chakram_auto4"), a -> new ComboAttackAnimation(0.08F, a, Armatures.BIPED,
                phase(0.0F, 0.12F, 0.3F, 0.3F, 0.3F, InteractionHand.MAIN_HAND, right(), RING),
                phase(0.3F, 0.3F, 0.48F, 0.58F, max, InteractionHand.OFF_HAND, left(), RING))
                .addProperty(AnimationProperty.AttackAnimationProperty.BASIS_ATTACK_SPEED, CHAKRAM_SPEED));
        CHAKRAM_AUTO5 = b.nextAccessor(path("chakram_auto5"), a -> new ComboAttackAnimation(0.08F, a, Armatures.BIPED,
                both(0.0F, 0.24F, 0.38F, 0.5F, max))
                .addProperty(AnimationProperty.AttackAnimationProperty.BASIS_ATTACK_SPEED, CHAKRAM_SPEED)
                .addEvents(ringsAt(0.28F, 1)));
        CHAKRAM_SOLO2 = b.nextAccessor(path("chakram_solo2"), a -> combo(a, 0.08F, 0.12F, 0.26F, 0.36F, RING, CHAKRAM_SPEED));
        CHAKRAM_DASH = b.nextAccessor(path("chakram_dash"), a -> new DashAttackAnimation(0.08F, a, Armatures.BIPED,
                both(0.0F, 0.12F, 0.32F, 0.32F, 0.32F), both(0.32F, 0.32F, 0.52F, 0.65F, max))
                .addProperty(AnimationProperty.AttackAnimationProperty.BASIS_ATTACK_SPEED, CHAKRAM_SPEED));
        CHAKRAM_AIR = b.nextAccessor(path("chakram_air"), a -> new AirSlashAnimation(0.08F, a, Armatures.BIPED,
                both(0.0F, 0.1F, 0.42F, 0.55F, max))
                .addProperty(AnimationProperty.AttackAnimationProperty.BASIS_ATTACK_SPEED, CHAKRAM_SPEED));
        CHAKRAM_ORBIT = b.nextAccessor(path("chakram_orbit"), a -> new AttackAnimation(0.1F, a, Armatures.BIPED,
                both(0.0F, 0.2F, 0.5F, 0.5F, 0.5F), both(0.5F, 0.5F, 0.8F, 0.8F, 0.8F), both(0.8F, 0.8F, 1.06F, 1.3F, max))
                .addProperty(AnimationProperty.AttackAnimationProperty.BASIS_ATTACK_SPEED, CHAKRAM_SPEED)
                .addEvents(ringsAt(1.18F, 2)));
        CHAKRAM_HOLD = b.nextAccessor(path("chakram_hold"), a -> new StaticAnimation(true, a, Armatures.BIPED));
        CHAKRAM_GUARD = b.nextAccessor(path("chakram_guard"), a -> new StaticAnimation(0.15F, true, a, Armatures.BIPED));
    }
}
