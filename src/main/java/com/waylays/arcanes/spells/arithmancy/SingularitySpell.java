package com.waylays.arcanes.spells.arithmancy;

import com.waylays.arcanes.entity.arithmancy.ArithmancyScene;
import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Singularity: a mathematical circle drawn in the air round the target; a singularity of light compresses at its heart,
 * drawing foes in, then is released in a wave striking and throwing out all round. Multiplied: three of them in a row;
 * divided: seven small ones scattered; rooted: one, small and very strong.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class SingularitySpell extends ArithmancySpell {
    public SingularitySpell() {
        super("singularity", SpellRarity.UNCOMMON, 6, 10, CastType.INSTANT, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 5;
        this.baseSpellPower = 8;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
        this.baseManaCost = 35;
    }

    public static float radius(int spellLevel) {
        return 3f + .3f * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        Operator op = operator(spellLevel, entity, castSource, playerMagicData);
        cast(level, entity, this, SpellUtil.aimedSpot(level, entity, 24), facing(entity), radius(spellLevel), getPower(spellLevel, entity), op);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The singularities an operator makes of one (for the spell and the tests). */
    public static void cast(Level level, LivingEntity caster, ArithmancySpell spell, Vec3 at, Vec3 facing, float r, float power, Operator op) {
        Vec3 side = new Vec3(-facing.z, 0, facing.x);
        switch (op) {
            case MUL -> {
                for (int k = -1; k <= 1; k++) {
                    ArithmancyScene.singularity(level, caster, spell, at.add(side.scale(k * r * 1.7)), r * .85f, power * .8f, op);
                }
            }
            case DIV -> {
                ArithmancyScene.singularity(level, caster, spell, at, r * .5f, power * .4f, op);
                for (int k = 0; k < 6; k++) {
                    float a = k * Mth.TWO_PI / 6;
                    Vec3 p = SpellUtil.groundAt(level, at.add(Mth.cos(a) * r * 1.6, 0, Mth.sin(a) * r * 1.6), 3, 1);
                    ArithmancyScene.singularity(level, caster, spell, p, r * .5f, power * .4f, op);
                }
            }
            case ROOT -> ArithmancyScene.singularity(level, caster, spell, at, r * .6f, power * 2.2f, op);
            default -> ArithmancyScene.singularity(level, caster, spell, at, r, power, op);
        }
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(radius(spellLevel), 1)));
    }

    @Override
    protected List<MutableComponent> operators(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.arithmancy.singularity.mul"),
                Component.translatable("ui.arcanes_oublies.arithmancy.singularity.div"),
                Component.translatable("ui.arcanes_oublies.arithmancy.singularity.root"));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.AMETHYST_BLOCK_RESONATE);
    }
}
