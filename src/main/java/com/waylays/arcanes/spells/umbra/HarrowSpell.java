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
 * Harrow: the caster is on the one they look at before anyone has seen them move, has them by the throat, and flies on with them
 * where they look: along the ground, through whoever is there, up walls. Cast again (or after a while) they are thrown at the
 * sky; the caster is there before them, and drives them down into the earth.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class HarrowSpell extends UmbraSpell {
    public static final int RANGE = 28;

    public HarrowSpell() {
        super("harrow", SpellRarity.LEGENDARY, 5, 14, CastType.INSTANT, SpellAnimations.ANIMATION_INSTANT_CAST);
        this.manaCostPerLevel = 12;
        this.baseSpellPower = 26;
        this.spellPowerPerLevel = 6;
        this.castTime = 0;
        this.baseManaCost = 90;
    }

    public static int duration(int spellLevel) {
        return 44 + 8 * spellLevel;
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        return ShadeScene.of(entity, ShadeScene.Kind.HARROW) != null || aimed(this, level, entity, playerMagicData, RANGE);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        ShadeScene there = ShadeScene.of(entity, ShadeScene.Kind.HARROW);
        LivingEntity target = there == null ? target(level, playerMagicData) : null;
        if (there != null) {
            there.toss(entity);
        } else if (target != null) {
            ShadeScene.harrow(level, entity, target, this, spellLevel, duration(spellLevel), getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, duration(spellLevel) + 2);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.umbra.scrapes", Utils.stringTruncation(p * ShadeScene.SCRAPE * 5, 1), Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.umbra.walls", Utils.stringTruncation(p * ShadeScene.WALLED, 1)),
                Component.translatable("ui.arcanes_oublies.umbra.skyward"),
                Component.translatable("ui.arcanes_oublies.umbra.driven", Utils.stringTruncation(p * ShadeScene.DRIVEN, 1), Utils.stringTruncation(ShadeScene.DRIVEN_R, 1)));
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
