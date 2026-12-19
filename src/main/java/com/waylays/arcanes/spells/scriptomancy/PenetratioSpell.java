package com.waylays.arcanes.spells.scriptomancy;

import com.waylays.arcanes.entity.scriptomancy.ScriptScene;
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
 * Penetratio (TRANSFIGERE): the caster writes a sentence that condenses into a giant spike of tightly packed characters,
 * then hurls it: it pierces every foe in its way until a wall stops it. CREARE written in the codex makes it wider.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class PenetratioSpell extends ScriptomancySpell {
    public PenetratioSpell() {
        super("penetratio", SpellRarity.EPIC, 4, 18, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 14;
        this.spellPowerPerLevel = 3;
        this.castTime = 0;
        this.baseManaCost = 60;
    }

    public static float range(int spellLevel) {
        return 32 + 4 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        ScriptScene.penetratio(level, entity, this, entity.getEyePosition().add(entity.getLookAngle().scale(1.5)).add(0, -.3, 0), entity.getLookAngle(),
                range(spellLevel), getPower(spellLevel, entity), inscription(spellLevel, entity, castSource, playerMagicData));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.arcanes_oublies.scriptomancy.penetratio", Utils.stringTruncation(range(spellLevel), 0)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.ENDER_EYE_LAUNCH);
    }
}
