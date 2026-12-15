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
 * Blood Price (alchemy): the caster pays two fifths of the life they have left, and the runes give it back as a field of
 * crimson crystal bursting out of the ground all round them: each foe it reaches is dealt more than was paid.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class BloodPriceSpell extends RuneSpell {
    public BloodPriceSpell() {
        super("blood_price", SpellRarity.EPIC, 3, 40, CastType.INSTANT, SpellAnimations.TOUCH_GROUND_ANIMATION);
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 0;
        this.baseManaCost = 20;
    }

    @Override
    public RuneCategory category() {
        return RuneCategory.ALCHEMY;
    }

    /** What a foe is dealt for each point of life paid. */
    static float rate(int spellLevel) {
        return 1.5f + .25f * (spellLevel - 1);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.rune.blood_paid"),
                Component.translatable("ui.arcanes_oublies.rune.blood_rate", Utils.stringTruncation(rate(spellLevel), 2)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(RuneArt.BLOOD_R, 1)));
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        if (entity.getHealth() <= 4) {
            refuse(entity, "too_weak");
            return false;
        }
        return true;
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.AMETHYST_CLUSTER_BREAK);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        float paid = entity.getHealth() * .4f;
        entity.setHealth(entity.getHealth() - paid);
        level.playSound(null, entity.blockPosition(), SoundEvents.PLAYER_HURT, net.minecraft.sounds.SoundSource.PLAYERS, 1, .7f);
        RuneArt.spawn(level, entity, this, RuneArt.Kind.BLOOD, feet(entity), direction(entity.getYRot()), RuneArt.BLOOD_R, RuneArt.BLOOD_TIME,
                paid * rate(spellLevel));
        SpellUtil.cameraShake(level, entity.position(), 12, 14);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
