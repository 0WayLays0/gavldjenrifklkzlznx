package com.waylays.arcanes.spells.terra;

import com.waylays.arcanes.entity.terra.LandScene;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/**
 * Quicksand: the ground aimed at turns to sand that goes round and round, and whoever walks on it sinks: slowed, then held,
 * hurt the more the deeper they are. It gives them back when it is over.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class QuicksandSpell extends TerraSpell {
    public static final float RANGE = 24;

    public QuicksandSpell() {
        super("quicksand", SpellRarity.UNCOMMON, 6, 26, CastType.LONG, SpellAnimations.TOUCH_GROUND_ANIMATION);
        this.manaCostPerLevel = 7;
        this.baseSpellPower = 6;
        this.spellPowerPerLevel = 1;
        this.castTime = 14;
        this.baseManaCost = 50;
    }

    public static int lasts(int spellLevel) {
        return 120 + 14 * spellLevel;
    }

    public static float radius(int spellLevel) {
        return 3.6f + .3f * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        LandScene.quicksand(level, entity, this, spellLevel, SpellUtil.aimedSpot(level, entity, RANGE), radius(spellLevel), lasts(spellLevel), getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(lasts(spellLevel), 1)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(radius(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.terra.sinks", Utils.stringTruncation(p * .35f, 1), Utils.stringTruncation(p * (.25f + .5f * LandScene.DEEP), 1)),
                Component.translatable("ui.irons_spellbooks.distance", Utils.stringTruncation(RANGE, 1)));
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
