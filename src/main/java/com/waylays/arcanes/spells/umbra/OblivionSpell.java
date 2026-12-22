package com.waylays.arcanes.spells.umbra;

import com.waylays.arcanes.entity.umbra.ReflectScene;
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

import java.util.List;
import java.util.Optional;

/**
 * Oblivion: a globe of black opens where the caster looks. Magic does not outlast it: shots, spells at work and summoned
 * creatures that are in it are gone, foes in it cannot cast, their blessings are drunk one after another for the
 * caster's mana. Things that go into it are no longer in the world: they are given back, where they were, when it
 * closes.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class OblivionSpell extends UmbraSpell {
    public static final float RANGE = 28;

    public OblivionSpell() {
        super("oblivion", SpellRarity.EPIC, 5, 60, CastType.LONG, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 18;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 18;
        this.baseManaCost = 140;
    }

    public static int duration(int spellLevel) {
        return 160 + 20 * spellLevel;
    }

    public static float radius(int spellLevel) {
        return 5 + .5f * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        ReflectScene.oblivion(level, entity, this, spellLevel, SpellUtil.aimedSpot(level, entity, RANGE).add(0, radius(spellLevel) * .4, 0), radius(spellLevel), duration(spellLevel));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.umbra.absorbs"),
                Component.translatable("ui.arcanes_oublies.umbra.keeps"),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(radius(spellLevel), 1)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)));
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return Optional.of(SoundEvents.WARDEN_HEARTBEAT);
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
    }
}
