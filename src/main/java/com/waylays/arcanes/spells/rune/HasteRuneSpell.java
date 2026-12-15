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
 * Haste Rune (support): runes of speed light up round the caster's and close allies' feet and hands: Speed and Haste for a
 * while.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class HasteRuneSpell extends RuneSpell {
    public HasteRuneSpell() {
        super("haste_rune", SpellRarity.UNCOMMON, 5, 30, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 5;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 0;
        this.baseManaCost = 35;
    }

    @Override
    public RuneCategory category() {
        return RuneCategory.SUPPORT;
    }

    private static int duration(int spellLevel) {
        return 200 + 40 * spellLevel;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.radius", "6"),
                Component.translatable("ui.irons_spellbooks.effect_length", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.rune.haste", spellLevel >= 3 ? "II" : "I"));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.AMETHYST_BLOCK_RESONATE);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        List<LivingEntity> hastened = level.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(6),
                e -> e == entity || e.isAlive() && SpellUtil.isAlly(entity, e) && e.distanceTo(entity) <= 6);
        int amp = spellLevel >= 3 ? 1 : 0;
        for (LivingEntity e : hastened) {
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, duration(spellLevel), amp, false, true, true));
            e.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, duration(spellLevel), amp, false, true, true));
        }
        RuneArt.spawn(level, entity, this, RuneArt.Kind.HASTE, entity.position(), direction(entity.getYRot()), 1, RuneArt.HASTE_TIME, 1).hold(hastened);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
