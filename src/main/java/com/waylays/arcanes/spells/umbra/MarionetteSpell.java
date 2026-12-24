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
 * Marionette: the caster takes hold of a foe's shadow, by five threads. Where it is pulled they go, where the caster looks, as
 * hard as the caster looks away; dashed against a wall, the ground, or their own. Cast again: up, and down.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class MarionetteSpell extends UmbraSpell {
    public static final int RANGE = 26;
    /** How many times it can be brought down. */
    public static final int PULLS = 5;

    public MarionetteSpell() {
        super("marionette", SpellRarity.LEGENDARY, 5, 16, CastType.INSTANT, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 12;
        this.baseSpellPower = 18;
        this.spellPowerPerLevel = 5;
        this.castTime = 0;
        this.baseManaCost = 90;
    }

    public static int duration(int spellLevel) {
        return 160 + 20 * spellLevel;
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        return ShadeScene.of(entity, ShadeScene.Kind.PUPPET) != null || aimed(this, level, entity, playerMagicData, RANGE);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        ShadeScene there = ShadeScene.of(entity, ShadeScene.Kind.PUPPET);
        LivingEntity target = there == null ? target(level, playerMagicData) : null;
        if (there != null) {
            there.bringDown();
        } else if (target != null) {
            ShadeScene.puppet(level, entity, target, this, spellLevel, duration(spellLevel), getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, PULLS, duration(spellLevel));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.umbra.dashed", Utils.stringTruncation(p * ShadeScene.DASHED * 1.4f, 1)),
                Component.translatable("ui.arcanes_oublies.umbra.brought_down", PULLS, Utils.stringTruncation(p * ShadeScene.BROUGHT_DOWN, 1)));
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
