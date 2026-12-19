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
 * Vinculum (NON MOVERE): the caster writes a sentence that turns into chains of letters, wound round a foe: held where it
 * stands for a while.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class VinculumSpell extends ScriptomancySpell {
    public VinculumSpell() {
        super("vinculum", SpellRarity.RARE, 5, 20, SpellAnimations.ANIMATION_INSTANT_CAST);
        this.manaCostPerLevel = 6;
        this.baseSpellPower = 3;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 45;
    }

    public static int duration(int spellLevel) {
        return 50 + 10 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        LivingEntity foe = SpellUtil.aimedEnemy(level, entity, 24);
        Inscription ins = inscription(spellLevel, entity, castSource, playerMagicData);
        if (foe != null) {
            ScriptScene.vinculum(level, entity, this, foe, duration(spellLevel), getPower(spellLevel, entity), ins);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.arcanes_oublies.scriptomancy.vinculum", Utils.timeFromTicks(duration(spellLevel), 1)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.CHAIN_PLACE);
    }
}
