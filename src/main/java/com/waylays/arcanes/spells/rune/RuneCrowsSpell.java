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
 * Rune Crows (offensive): a flock of crows of dark rune-light bursts from the caster's hand and streaks straight ahead,
 * 14 blocks, slashing through everything in its way (damage, weakness, slowness).
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class RuneCrowsSpell extends RuneSpell {
    public RuneCrowsSpell() {
        super("rune_crows", SpellRarity.UNCOMMON, 5, 12, CastType.INSTANT, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 6;
        this.baseSpellPower = 6;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
        this.baseManaCost = 35;
    }

    @Override
    public RuneCategory category() {
        return RuneCategory.OFFENSIVE;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.irons_spellbooks.distance", Utils.stringTruncation(RuneArt.CROWS_REACH, 0)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.PHANTOM_FLAP);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        Vec3 look = entity.getLookAngle();
        Vec3 from = entity.getEyePosition().add(0, -.35, 0).add(look.scale(.6));
        RuneArt.spawn(level, entity, this, RuneArt.Kind.CROWS, from, look, 1, RuneArt.CROWS_FLIGHT + RuneArt.CROWS_AFTER, getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** In an Arcane Dome: the crows sweep in from the dome's side, through the one inside. */
    @Override
    public boolean domeStrike(net.minecraft.world.level.Level level, int spellLevel, LivingEntity caster, LivingEntity target) {
        float a = level.random.nextFloat() * net.minecraft.util.Mth.TWO_PI;
        Vec3 chest = target.position().add(0, target.getBbHeight() * .6, 0);
        Vec3 from = chest.add(net.minecraft.util.Mth.cos(a) * 8, 1.5, net.minecraft.util.Mth.sin(a) * 8);
        RuneArt.spawn(level, caster, this, RuneArt.Kind.CROWS, from, chest.subtract(from), 1, RuneArt.CROWS_FLIGHT + RuneArt.CROWS_AFTER,
                getPower(spellLevel, caster));
        return true;
    }
}
