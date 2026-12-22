package com.waylays.arcanes.spells.umbra;

import com.waylays.arcanes.entity.umbra.UmbraScene;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/**
 * River of Stars: the caster closes their hand on a torrent of light that runs through the sky, galaxies turning round
 * them, and holds on to it: it pours where they look, its end trailing behind like a whip's, burning and carrying off all
 * it passes over, for as long as they hold the spell.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class RiverOfStarsSpell extends UmbraSpell {
    public RiverOfStarsSpell() {
        super("river_of_stars", SpellRarity.RARE, 8, 16, CastType.CONTINUOUS, null);
        this.manaCostPerLevel = 1;
        this.baseSpellPower = 5;
        this.spellPowerPerLevel = 1;
        this.castTime = 100;
        this.baseManaCost = 12;
    }

    public float damage(int spellLevel, @Nullable LivingEntity caster) {
        return getPower(spellLevel, caster) * .45f;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        UmbraScene.holdRiver(level, entity, this, spellLevel, damage(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    public void onServerCastTick(Level level, int spellLevel, LivingEntity entity, @Nullable MagicData playerMagicData) {
        UmbraScene.holdRiver(level, entity, this, spellLevel, damage(spellLevel, entity));
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.damage_per_second",
                        Utils.stringTruncation(damage(spellLevel, caster) * 20f / UmbraScene.RIVER_EVERY, 1)),
                Component.translatable("ui.irons_spellbooks.distance", Utils.stringTruncation(UmbraScene.RIVER_RANGE, 1)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
    }
}
