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
 * Spectral Chains (offensive): a circle of runes opens where the caster looks and chains of violet light burst out of
 * it, whipping up round every foe inside and holding them where they stand (no step, no jump), biting each second.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class SpectralChainsSpell extends RuneSpell {
    public SpectralChainsSpell() {
        super("spectral_chains", SpellRarity.RARE, 5, 18, CastType.INSTANT, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 8;
        this.baseSpellPower = 4;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 45;
    }

    @Override
    public RuneCategory category() {
        return RuneCategory.OFFENSIVE;
    }

    private static int hold(int spellLevel) {
        return RuneArt.CHAINS_HOLD + 10 * spellLevel;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.rune.chains_bite", Utils.stringTruncation(getPower(spellLevel, caster) * .5f, 1)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(RuneArt.CHAINS_R, 1)),
                Component.translatable("ui.irons_spellbooks.effect_length", Utils.timeFromTicks(hold(spellLevel), 1)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.CHAIN_PLACE);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        Vec3 at = SpellUtil.aimedGround(level, entity, 20);
        RuneArt.spawn(level, entity, this, RuneArt.Kind.CHAINS, at, direction(entity.getYRot()), RuneArt.CHAINS_R, RuneArt.CHAINS_RISE + hold(spellLevel),
                getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** In an Arcane Dome: the chains rise round the one inside. */
    @Override
    public boolean domeStrike(net.minecraft.world.level.Level level, int spellLevel, LivingEntity caster, LivingEntity target) {
        RuneArt.spawn(level, caster, this, RuneArt.Kind.CHAINS, groundUnder(target), direction(level.random.nextFloat() * 360), RuneArt.CHAINS_R * .7f,
                RuneArt.CHAINS_RISE + hold(spellLevel), getPower(spellLevel, caster));
        return true;
    }
}
