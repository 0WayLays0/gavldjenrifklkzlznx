package com.waylays.arcanes.spells.umbra;

import com.waylays.arcanes.entity.umbra.HollowScene;
import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/**
 * Monolith: a slab of nothing, smooth, taller than a house, comes straight down out of the sky on the spot aimed at. While it
 * stands no foe near it can cast a spell. Cast again: it topples the way the caster looks, on whoever is there.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class MonolithSpell extends UmbraSpell {
    public static final float RANGE = 28;

    public MonolithSpell() {
        super("monolith", SpellRarity.LEGENDARY, 5, 20, CastType.LONG, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 15;
        this.baseSpellPower = 34;
        this.spellPowerPerLevel = 8;
        this.castTime = 16;
        this.baseManaCost = 110;
    }

    public static int stands(int spellLevel) {
        return 160 + 20 * spellLevel;
    }

    /** What follows the first cast is done at once. */
    @Override
    public int getEffectiveCastTime(int spellLevel, @Nullable LivingEntity entity) {
        return entity instanceof ServerPlayer player && MagicData.getPlayerMagicData(player).getPlayerRecasts().hasRecastForSpell(getSpellId()) ? 0
                : super.getEffectiveCastTime(spellLevel, entity);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        HollowScene standing = HollowScene.standing(entity);
        if (standing != null) {
            standing.topple(entity.getLookAngle());
        } else {
            HollowScene.raise(level, entity, this, spellLevel, SpellUtil.aimedSpot(level, entity, RANGE), stands(spellLevel), getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, stands(spellLevel));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(p, 1)),
                Component.translatable("ui.arcanes_oublies.umbra.hush", Utils.stringTruncation(HollowScene.SILENCED, 1), Utils.timeFromTicks(stands(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.umbra.topple", Utils.stringTruncation(p * HollowScene.TOPPLED, 1)),
                Component.translatable("ui.irons_spellbooks.distance", Utils.stringTruncation(RANGE, 1)));
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return Optional.empty();
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
    }
}
