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
 * Passing Shadow: one step, and the caster is elsewhere, through whoever was in the way; on that way their shadows are still
 * passing, blurred. Four more can follow at once. When they stop, all the shadows strike together those they went through.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class PassingShadowSpell extends UmbraSpell {
    /** How many steps in a row, and how long after one another can follow. */
    public static final int STEPS = 5, AGAIN = 60;

    public PassingShadowSpell() {
        super("passing_shadow", SpellRarity.LEGENDARY, 5, 10, CastType.INSTANT, SpellAnimations.ANIMATION_INSTANT_CAST);
        this.manaCostPerLevel = 8;
        this.baseSpellPower = 20;
        this.spellPowerPerLevel = 5;
        this.castTime = 0;
        this.baseManaCost = 70;
    }

    public static float range(int spellLevel) {
        return 13 + 2 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (HollowScene.pass(level, entity, this, spellLevel, range(spellLevel), getPower(spellLevel, entity)) != null) {
            openRecast(this, spellLevel, entity, castSource, playerMagicData, STEPS - 1, AGAIN);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.umbra.steps", STEPS, Utils.stringTruncation(range(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.umbra.together", Utils.stringTruncation(p, 1)),
                Component.translatable("ui.arcanes_oublies.umbra.with_blade", Math.round((HollowScene.WITH_BLADE - 1) * 100)));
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
