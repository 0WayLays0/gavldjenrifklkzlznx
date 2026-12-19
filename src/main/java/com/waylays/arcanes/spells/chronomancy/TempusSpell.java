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
 * Tempus: the caster quickens their own flow of time: they run, strike and dig far faster (Speed, Haste, quicker blows,
 * a lighter jump), and to their eyes the world seems almost still.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class TempusSpell extends ChronomancySpell {
    public TempusSpell() {
        super("tempus", SpellRarity.RARE, 5, 30, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 8;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 0;
        this.baseManaCost = 50;
    }

    public static int duration(int spellLevel) {
        return 120 + 40 * spellLevel;
    }

    /** The Speed's level (0 = I). */
    public static int speed(int spellLevel) {
        return Math.min(4, 1 + spellLevel / 2);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        ChronomancyScene.tempus(level, entity, this, duration(spellLevel), speed(spellLevel));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.chronomancy.tempus", speed(spellLevel) + 1));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.BEACON_ACTIVATE);
    }
}
