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
 * Predator's Rake: the caster gathers their power in their fingers and throws three claws of scarlet and green energy that rake the foes in front of them along curved arcs (a cone 5.5 blocks deep); the wounds poison.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class PredatorRakeSpell extends ClawSpell {
    public PredatorRakeSpell() {
        super("predator_rake", SpellRarity.COMMON, 5, 6, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 5;
        this.baseSpellPower = 6;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
        this.baseManaCost = 25;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        ClawScene.spawn(level, entity, this, ClawScene.Kind.RAKE, entity.position().add(0, 1.1, 0), facing(entity), ClawScene.RAKE_REACH,
                ClawScene.RAKE_TIME, getPower(spellLevel, entity), 3);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.arcanes_oublies.claws.reach", Utils.stringTruncation(ClawScene.RAKE_REACH, 1)),
                Component.translatable("ui.arcanes_oublies.claws.poison", Utils.timeFromTicks(60, 1)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.PLAYER_ATTACK_SWEEP);
    }
}
