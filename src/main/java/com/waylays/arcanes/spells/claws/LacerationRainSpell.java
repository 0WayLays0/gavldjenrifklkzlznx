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
 * Rain of Lacerations: a swarm of small claws gathers behind the caster, then they are thrown one after another at the nearest foes (straight ahead if there are none), each along its own curved, unforeseeable path.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class LacerationRainSpell extends ClawSpell {
    public LacerationRainSpell() {
        super("laceration_rain", SpellRarity.RARE, 5, 15, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 6;
        this.baseSpellPower = 3;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 50;
    }

    public static int claws(int spellLevel) {
        return 6 + spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        int n = claws(spellLevel);
        ClawScene.spawn(level, entity, this, ClawScene.Kind.RAIN, entity.position(), facing(entity), n,
                ClawScene.RAIN_FIRST + n * ClawScene.RAIN_EVERY + ClawScene.SHARD_FLIGHT + 6, getPower(spellLevel, entity), n);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.claws.each", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.arcanes_oublies.claws.swarm", claws(spellLevel)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.PLAYER_ATTACK_SWEEP);
    }
}
