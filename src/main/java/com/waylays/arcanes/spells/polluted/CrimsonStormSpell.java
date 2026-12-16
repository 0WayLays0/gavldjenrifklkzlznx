package com.waylays.arcanes.spells.polluted;

import com.waylays.arcanes.entity.polluted.PollutedScene;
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
 * Crimson Storm: the close one. A wall of smoke whirls round the caster, who is its eye, and crescents of red lightning
 * lash out of it at the nearest round them, whoever they are, throwing them back; everyone within breathes the smoke.
 * It goes where the caster goes.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class CrimsonStormSpell extends PollutedSpell {
    public CrimsonStormSpell() {
        super("crimson_storm", SpellRarity.EPIC, 3, 40, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 15;
        this.baseSpellPower = 5;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
        this.baseManaCost = 70;
    }

    public static int duration(int spellLevel) {
        return 100 + 20 * spellLevel;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.polluted.strike", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(PollutedScene.STORM_R, 1)),
                Component.translatable("ui.irons_spellbooks.effect_length", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.polluted.crescents", PollutedScene.STORM_TARGETS,
                        Utils.timeFromTicks(PollutedScene.STORM_EVERY, 1)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.LIGHTNING_BOLT_THUNDER);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        PollutedScene.spawn(level, entity, this, PollutedScene.Kind.STORM, entity.position(), PollutedScene.STORM_R, duration(spellLevel),
                getPower(spellLevel, entity), 0);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
