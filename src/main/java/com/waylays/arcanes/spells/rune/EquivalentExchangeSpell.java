package com.waylays.arcanes.spells.rune;

import com.waylays.arcanes.ArcanesConfig;
import com.waylays.arcanes.entity.rune.RuneArt;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Equivalent Exchange (alchemy): the caster gives half of the life they have left to the ally they look at, and the runes
 * add to it: the ally gets back more than was given, and is cleansed of every harmful effect.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class EquivalentExchangeSpell extends RuneSpell {
    public EquivalentExchangeSpell() {
        super("equivalent_exchange", SpellRarity.RARE, 5, 30, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 5;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 0;
        this.baseManaCost = 30;
    }

    /** Takes away every harmful effect {@code e} carries. */
    static void cleanse(LivingEntity e) {
        for (MobEffectInstance fx : List.copyOf(e.getActiveEffects())) {
            if (!fx.getEffect().value().isBeneficial()) {
                e.removeEffect(fx.getEffect());
            }
        }
    }

    @Override
    public RuneCategory category() {
        return RuneCategory.ALCHEMY;
    }

    /** What the ally gets back for each point given. */
    static float rate(int spellLevel) {
        return 1.5f + .1f * spellLevel;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.rune.exchange_given"),
                Component.translatable("ui.arcanes_oublies.rune.exchange_rate", Utils.stringTruncation(rate(spellLevel), 2)));
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        if (entity.getHealth() <= 2) {
            refuse(entity, "too_weak");
            return false;
        }
        if (aimedAlly(entity, 16) == null) {
            refuse(entity, "no_ally");
            return false;
        }
        return true;
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.ENCHANTMENT_TABLE_USE);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        LivingEntity ally = aimedAlly(entity, 16);
        if (ally != null) {
            exchange(level, spellLevel, entity, ally);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** {@code entity} gives half of its life left to {@code ally}, who gets more back and is cleansed; what was given. */
    public float exchange(Level level, int spellLevel, LivingEntity entity, LivingEntity ally) {
        float given = Math.min(entity.getHealth() - 1, entity.getHealth() * .5f);
        entity.setHealth(entity.getHealth() - given);
        ally.heal(given * rate(spellLevel));
        cleanse(ally);
        RuneArt.spawn(level, entity, this, RuneArt.Kind.EXCHANGE, feet(entity), direction(entity.getYRot()), 1, 40, given).setTarget(ally);
        return given;
    }
}
