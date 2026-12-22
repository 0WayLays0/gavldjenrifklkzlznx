package com.waylays.arcanes.effect;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * A mutation left by Alphard's Forced Mutation once its shell lets go, for a while: bloated (bigger, heavier, slower),
 * shrunk (small and weak) or twisted (limbs turned the wrong way: slow blows, clumsy steps). Each changes the body for
 * real (its size too).
 */
public class MutationEffect extends MobEffect {
    public enum Kind { BLOAT, SHRINK, TWIST }

    public MutationEffect(Kind kind) {
        super(MobEffectCategory.HARMFUL, kind == Kind.BLOAT ? 0x8A3A48 : kind == Kind.SHRINK ? 0x6A5A4A : 0x5A2A5A);
        String k = kind.name().toLowerCase(java.util.Locale.ROOT);
        switch (kind) {
            case BLOAT -> {
                addAttributeModifier(Attributes.SCALE, ArcanesOublies.id("effect.mutation_" + k + ".scale"), .4, AttributeModifier.Operation.ADD_VALUE);
                addAttributeModifier(Attributes.MOVEMENT_SPEED, ArcanesOublies.id("effect.mutation_" + k + ".speed"), -.35, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
                addAttributeModifier(Attributes.JUMP_STRENGTH, ArcanesOublies.id("effect.mutation_" + k + ".jump"), -.3, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
            }
            case SHRINK -> {
                addAttributeModifier(Attributes.SCALE, ArcanesOublies.id("effect.mutation_" + k + ".scale"), -.4, AttributeModifier.Operation.ADD_VALUE);
                addAttributeModifier(Attributes.ATTACK_DAMAGE, ArcanesOublies.id("effect.mutation_" + k + ".damage"), -.4, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
                addAttributeModifier(Attributes.MAX_HEALTH, ArcanesOublies.id("effect.mutation_" + k + ".health"), -.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
            }
            case TWIST -> {
                addAttributeModifier(Attributes.ATTACK_SPEED, ArcanesOublies.id("effect.mutation_" + k + ".attack_speed"), -.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
                addAttributeModifier(Attributes.MOVEMENT_SPEED, ArcanesOublies.id("effect.mutation_" + k + ".speed"), -.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
                addAttributeModifier(Attributes.ATTACK_DAMAGE, ArcanesOublies.id("effect.mutation_" + k + ".damage"), -.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
            }
        }
    }
}
