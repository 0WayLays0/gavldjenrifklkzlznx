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
 * Rune Rupture (offensive): the ground where the caster looks splits along a star of runes and spikes of magenta crystal
 * burst out of it in a ring running outward, striking and throwing up every foe they reach.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class RuneRuptureSpell extends RuneSpell {
    public RuneRuptureSpell() {
        super("rune_rupture", SpellRarity.UNCOMMON, 5, 10, CastType.INSTANT, SpellAnimations.TOUCH_GROUND_ANIMATION);
        this.manaCostPerLevel = 6;
        this.baseSpellPower = 7;
        this.spellPowerPerLevel = 1.5;
        this.castTime = 0;
        this.baseManaCost = 40;
    }

    @Override
    public RuneCategory category() {
        return RuneCategory.OFFENSIVE;
    }

    static float radius(int spellLevel) {
        return 3.6f + .4f * spellLevel;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(radius(spellLevel), 1)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.AMETHYST_CLUSTER_BREAK);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        Vec3 at = SpellUtil.aimedGround(level, entity, 18);
        RuneArt.spawn(level, entity, this, RuneArt.Kind.RUPTURE, at, direction(entity.getYRot()), radius(spellLevel), RuneArt.RUPTURE_TIME,
                getPower(spellLevel, entity));
        SpellUtil.cameraShake(level, at, 10, 12);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
