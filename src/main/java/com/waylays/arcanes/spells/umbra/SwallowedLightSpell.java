package com.waylays.arcanes.spells.umbra;

import com.waylays.arcanes.entity.umbra.HollowScene;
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
 * Swallowed Light: a perfect disc of black hangs before the caster's hand. What is shot at them from there goes into it and is
 * gone; blows and spells from that side lose most of their harm to it. Cast again: all of it given back at once, in one
 * straight line of black.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class SwallowedLightSpell extends UmbraSpell {
    public SwallowedLightSpell() {
        super("swallowed_light", SpellRarity.LEGENDARY, 5, 12, CastType.INSTANT, SpellAnimations.ANIMATION_INSTANT_CAST);
        this.manaCostPerLevel = 8;
        this.baseSpellPower = 24;
        this.spellPowerPerLevel = 6;
        this.castTime = 0;
        this.baseManaCost = 60;
    }

    public static int lasts(int spellLevel) {
        return 120 + 14 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        HollowScene disc = HollowScene.on(entity, HollowScene.Kind.DISC);
        if (disc != null) {
            disc.giveBack(entity);
        } else {
            HollowScene.open(level, entity, this, spellLevel, lasts(spellLevel), getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, lasts(spellLevel));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(lasts(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.umbra.swallows", Math.round((1 - HollowScene.LET_THROUGH) * 100)),
                Component.translatable("ui.arcanes_oublies.umbra.given_back", Utils.stringTruncation(p, 1), Utils.stringTruncation(p * (1 + HollowScene.RAY_MOST), 1)));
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
