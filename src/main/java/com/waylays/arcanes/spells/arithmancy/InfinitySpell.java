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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Infinity: a gigantic circle unfolds in the sky over the target, hundreds of symbols and equations turning round it;
 * points of energy strike one after another, closer and closer to one place, then a great discharge of light falls
 * there. Multiplied: twice the impacts, a stronger discharge; divided: the impacts spread twice as wide, weaker, no
 * discharge; rooted: no impacts, all of it in one colossal discharge on a small spot.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class InfinitySpell extends ArithmancySpell {
    public InfinitySpell() {
        super("infinity", SpellRarity.EPIC, 3, 45, CastType.LONG, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 20;
        this.baseSpellPower = 10;
        this.spellPowerPerLevel = 4;
        this.castTime = 30;
        this.baseManaCost = 120;
    }

    public static int impacts(int spellLevel) {
        return 10 + 4 * spellLevel;
    }

    public static float radius(int spellLevel) {
        return 5 + spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        Operator op = operator(spellLevel, entity, castSource, playerMagicData);
        cast(level, entity, this, SpellUtil.aimedSpot(level, entity, 40), radius(spellLevel), getPower(spellLevel, entity), impacts(spellLevel), op);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The Infinity an operator makes (for the spell and the tests). */
    public static ArithmancyScene cast(Level level, LivingEntity caster, ArithmancySpell spell, Vec3 at, float r, float power, int impacts, Operator op) {
        return switch (op) {
            case MUL -> ArithmancyScene.infinity(level, caster, spell, at, r * 1.15f, power, impacts * 2, 9, 2, 3.9f, op);
            case DIV -> ArithmancyScene.infinity(level, caster, spell, at, r, power, impacts, 18, 4, 0, op);
            case ROOT -> ArithmancyScene.infinity(level, caster, spell, at, 3, power, 0, 0, 4, 7.5f, op);
            default -> ArithmancyScene.infinity(level, caster, spell, at, r, power, impacts, 9, 4, 3, op);
        };
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.arithmancy.infinity.impacts", impacts(spellLevel), Utils.stringTruncation(p * .5f, 1)),
                Component.translatable("ui.arcanes_oublies.arithmancy.infinity.discharge", Utils.stringTruncation(p * 3, 1)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(radius(spellLevel), 1)));
    }

    @Override
    protected List<MutableComponent> operators(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.arithmancy.infinity.mul"),
                Component.translatable("ui.arcanes_oublies.arithmancy.infinity.div"),
                Component.translatable("ui.arcanes_oublies.arithmancy.infinity.root"));
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return Optional.of(SoundEvents.BEACON_POWER_SELECT);
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.BEACON_ACTIVATE);
    }
}
