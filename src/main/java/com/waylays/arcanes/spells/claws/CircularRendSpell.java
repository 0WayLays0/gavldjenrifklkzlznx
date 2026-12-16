package com.waylays.arcanes.spells.claws;

import com.waylays.arcanes.entity.claws.ClawScene;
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
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Circular Rend: claws appear round the caster and whirl at great speed, a ring of magic blades that strikes and throws back whoever comes near; it goes with the caster.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class CircularRendSpell extends ClawSpell {
    public CircularRendSpell() {
        super("circular_rend", SpellRarity.UNCOMMON, 5, 20, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 6;
        this.baseSpellPower = 3;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 40;
    }

    public static int duration(int spellLevel) {
        return 120 + 20 * spellLevel;
    }

    public static int claws(int spellLevel) {
        return 4 + spellLevel / 2;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        ClawScene.spawn(level, entity, this, ClawScene.Kind.REND, entity.position(), facing(entity), ClawScene.REND_R, duration(spellLevel),
                getPower(spellLevel, entity), claws(spellLevel));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.arcanes_oublies.claws.whirl", claws(spellLevel), Utils.stringTruncation(ClawScene.REND_REACH, 1)),
                Component.translatable("ui.irons_spellbooks.effect_length", Utils.timeFromTicks(duration(spellLevel), 1)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.PLAYER_ATTACK_SWEEP);
    }
}
