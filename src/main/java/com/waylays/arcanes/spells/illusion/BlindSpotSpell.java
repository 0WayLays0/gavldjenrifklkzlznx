package com.waylays.arcanes.spells.illusion;

import com.waylays.arcanes.entity.illusion.IllusionScene;
import com.waylays.arcanes.registry.ModSounds;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.TargetEntityCastData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Blind Spot: the one the caster points at no longer notices them, though all others do: their eyes slide off. A player
 * does not see the caster at all; a creature will not go after them, whatever they do near it, till the caster strikes it.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class BlindSpotSpell extends IllusionSpell {
    public static final float RANGE = 28;

    public BlindSpotSpell() {
        super("blind_spot", SpellRarity.UNCOMMON, 8, 18, CastType.INSTANT, SpellAnimations.ANIMATION_INSTANT_CAST);
        this.manaCostPerLevel = 5;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 0;
        this.baseManaCost = 35;
    }

    public static int duration(int spellLevel) {
        return 160 + 40 * spellLevel;
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        return Utils.preCastTargetHelper(level, entity, playerMagicData, this, (int) RANGE, .35f);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (playerMagicData.getAdditionalCastData() instanceof TargetEntityCastData data && level instanceof ServerLevel sl) {
            LivingEntity target = data.getTarget(sl);
            if (target != null) {
                turnAway(level, entity, this, spellLevel, target);
            }
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** {@code target} does not notice {@code caster} any more. */
    public static IllusionScene turnAway(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, LivingEntity target) {
        level.playSound(null, target.getX(), target.getEyeY(), target.getZ(), ModSounds.ILLUSION_BLIND.get(), SoundSource.PLAYERS, .9f, 1);
        return IllusionScene.blind(level, caster, spell, spellLevel, target, duration(spellLevel));
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.illusion.unnoticed"),
                Component.translatable("ui.arcanes_oublies.illusion.till_struck"),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.irons_spellbooks.distance", Utils.stringTruncation(RANGE, 1)));
    }
}
