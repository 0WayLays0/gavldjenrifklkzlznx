package com.waylays.arcanes.spells.chronomancy;

import com.waylays.arcanes.entity.chronomancy.ChronomancyScene;
import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/**
 * Vestigium: the caster leaves behind them remnants of time, silhouettes of their last moves replaying their gestures;
 * the foes round them lose track of the caster and go after the remnants.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class VestigiumSpell extends ChronomancySpell {
    public VestigiumSpell() {
        super("vestigium", SpellRarity.EPIC, 4, 35, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 0;
        this.baseManaCost = 70;
    }

    public static int duration(int spellLevel) {
        return 120 + 30 * spellLevel;
    }

    public static int remnants(int spellLevel) {
        return 3 + spellLevel / 2;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        ChronomancyScene.vestigium(level, entity, this, duration(spellLevel), remnants(spellLevel));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.chronomancy.vestigium", remnants(spellLevel)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.ILLUSIONER_MIRROR_MOVE);
    }
}
