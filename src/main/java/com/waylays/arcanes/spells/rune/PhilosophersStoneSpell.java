package com.waylays.arcanes.spells.rune;

import com.waylays.arcanes.entity.rune.AlchemyRite;
import com.waylays.arcanes.registry.ModEffects;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * Philosopher's Stone (alchemy, charged): a sphere of rune-stones gathers in the caster's hand, red lightning in it
 * growing fiercer until it is thrown. Whoever it strikes is wrapped in red lightning that paralyses them five seconds in
 * every ten, poisoned while they are; it holds until its caster has taken enough blows. The caster pays: for three
 * minutes, now and then, their sight goes for ten seconds. INSPIRED by a villain's dark sphere in a manga (My Hero
 * Academia): an original rune.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class PhilosophersStoneSpell extends RuneSpell {
    /** How long its price lasts on the caster. */
    public static final int PRICE_TIME = 3600;

    public PhilosophersStoneSpell() {
        super("philosophers_stone", SpellRarity.LEGENDARY, 5, 25, CastType.LONG, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 5;
        this.spellPowerPerLevel = 2;
        this.castTime = 40;
        this.baseManaCost = 70;
    }

    @Override
    public RuneCategory category() {
        return RuneCategory.ALCHEMY;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.arcanes_oublies.rune.stone_hold", AlchemyRite.holdBlows(spellLevel)),
                Component.translatable("ui.arcanes_oublies.rune.stone_price", Utils.timeFromTicks(PRICE_TIME, 1)));
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return Optional.of(SoundEvents.AMETHYST_BLOCK_RESONATE);
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.WARDEN_SONIC_CHARGE);
    }

    /** The sphere gathers in the caster's hand while the cast is charged. */
    @Override
    public void onServerCastTick(Level level, int spellLevel, LivingEntity entity, @Nullable MagicData playerMagicData) {
        if (AlchemyRite.chargeOf(entity) == null) {
            charge(level, spellLevel, entity);
        }
    }

    /** The sphere starting to gather in {@code entity}'s hand. */
    public AlchemyRite charge(Level level, int spellLevel, LivingEntity entity) {
        return AlchemyRite.spawn(level, entity, this, spellLevel, AlchemyRite.Kind.CHARGE, entity.getEyePosition(), entity.getLookAngle(), 1,
                getCastTime(spellLevel) + 20, getPower(spellLevel, entity));
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        AlchemyRite c = AlchemyRite.chargeOf(entity);
        if (c != null) {
            c.discard();
        }
        throwStone(level, spellLevel, entity, entity.getLookAngle());
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The stone thrown along {@code dir}; its price taken from the caster. */
    public AlchemyRite throwStone(Level level, int spellLevel, LivingEntity entity, Vec3 dir) {
        Vec3 from = entity.getEyePosition().add(0, -.2, 0).add(dir.scale(.9));
        AlchemyRite stone = AlchemyRite.spawn(level, entity, this, spellLevel, AlchemyRite.Kind.STONE, from, dir, 1, AlchemyRite.STONE_TIME,
                getPower(spellLevel, entity));
        entity.addEffect(new MobEffectInstance(ModEffects.STONE_PRICE, PRICE_TIME, 0, false, true, true));
        return stone;
    }
}
