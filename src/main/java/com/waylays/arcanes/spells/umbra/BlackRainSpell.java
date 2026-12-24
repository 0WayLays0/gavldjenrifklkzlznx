package com.waylays.arcanes.spells.umbra;

import com.waylays.arcanes.entity.umbra.HollowScene;
import com.waylays.arcanes.spells.SpellUtil;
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
 * Black Rain: a hole opens in the sky, perfectly round, and needles of black fall straight out of it, hundreds of them, and
 * stand where they strike. Each one that goes through a foe pins them a little more.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class BlackRainSpell extends UmbraSpell {
    public static final float RANGE = 30;

    public BlackRainSpell() {
        super("black_rain", SpellRarity.LEGENDARY, 5, 16, CastType.LONG, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 12;
        this.baseSpellPower = 18;
        this.spellPowerPerLevel = 4;
        this.castTime = 18;
        this.baseManaCost = 85;
    }

    /** How long needles fall. */
    public static int falls(int spellLevel) {
        return 80 + 12 * spellLevel;
    }

    public static float radius(int spellLevel) {
        return 5.5f + .35f * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        HollowScene.rain(level, entity, this, spellLevel, SpellUtil.aimedSpot(level, entity, RANGE), radius(spellLevel), falls(spellLevel), getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.umbra.needles", falls(spellLevel) * HollowScene.NEEDLES, Utils.stringTruncation(p * HollowScene.NEEDLE_SHARE, 1)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(falls(spellLevel), 1)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(radius(spellLevel), 1)),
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
