package com.waylays.arcanes.spells.chronomancy;

import com.waylays.arcanes.entity.chronomancy.ChronomancyScene;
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
 * Ruptura: a rift in time tears open in front of the caster and lets out a wave that runs straight ahead, distorting
 * time in its way: the foes it strikes are hurt and caught in a loop, put back where it struck them again and again.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class RupturaSpell extends ChronomancySpell {
    public RupturaSpell() {
        super("ruptura", SpellRarity.RARE, 5, 14, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 7;
        this.baseSpellPower = 9;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
        this.baseManaCost = 45;
    }

    public static float range(int spellLevel) {
        return 18 + 2 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        ChronomancyScene.ruptura(level, entity, this, entity.position().add(facing(entity).scale(2.2)).add(0, .1, 0), facing(entity), range(spellLevel),
                getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.arcanes_oublies.chronomancy.ruptura", Utils.stringTruncation(range(spellLevel), 0),
                        Utils.timeFromTicks(ChronomancyScene.LOOP_TIME, 1)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.AMETHYST_CLUSTER_BREAK);
    }
}
