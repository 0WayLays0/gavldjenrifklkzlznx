package com.waylays.arcanes.spells.umbra;

import com.waylays.arcanes.entity.umbra.ShadeScene;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/**
 * Possession: the caster goes into a foe's shadow, and is not to be seen any more. The foe's eyes are white; their body walks
 * as the caster walks, looks where they look, strikes whom they strike, their own friends first. What is done to it is done to
 * the foe. Cast again to come out, through their back.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class PossessionSpell extends UmbraSpell {
    public static final int RANGE = 22;

    public PossessionSpell() {
        super("possession", SpellRarity.LEGENDARY, 5, 20, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 15;
        this.baseSpellPower = 22;
        this.spellPowerPerLevel = 6;
        this.castTime = 0;
        this.baseManaCost = 120;
    }

    public static int duration(int spellLevel) {
        return 160 + 30 * spellLevel;
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        return ShadeScene.of(entity, ShadeScene.Kind.POSSESS) != null || aimed(this, level, entity, playerMagicData, RANGE);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        ShadeScene there = ShadeScene.of(entity, ShadeScene.Kind.POSSESS);
        LivingEntity target = there == null ? target(level, playerMagicData) : null;
        if (there != null) {
            there.leave(entity);
        } else if (target != null) {
            ShadeScene.possess(level, entity, target, this, spellLevel, duration(spellLevel), getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, duration(spellLevel) + ShadeScene.GOES_IN);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.umbra.their_hand", Utils.stringTruncation(p * ShadeScene.THEIR_BLOW, 1)),
                Component.translatable("ui.arcanes_oublies.umbra.in_their_place"),
                Component.translatable("ui.arcanes_oublies.umbra.out_of", Utils.stringTruncation(p * ShadeScene.OUT_OF, 1)));
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return Optional.empty();
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
    }
}
