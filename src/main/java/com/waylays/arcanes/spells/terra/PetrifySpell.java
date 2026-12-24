package com.waylays.arcanes.spells.terra;

import com.waylays.arcanes.entity.terra.LandScene;
import io.redspace.ironsspellbooks.api.magic.MagicData;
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
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/**
 * Petrify: stone climbs over the foe looked at, from their feet to their head, and they are a statue of themselves: no step, no
 * blow, no spell. The first blow anyone gives them breaks the stone, and is worth three quarters more. A boss is only slowed.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class PetrifySpell extends TerraSpell {
    public static final float RANGE = 18;

    public PetrifySpell() {
        super("petrify", SpellRarity.EPIC, 5, 35, CastType.INSTANT, SpellAnimations.ANIMATION_INSTANT_CAST);
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 8;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
        this.baseManaCost = 80;
    }

    public static int holds(int spellLevel) {
        return 60 + 10 * spellLevel;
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
                LandScene.petrify(level, entity, this, spellLevel, target, holds(spellLevel), getPower(spellLevel, entity));
            }
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster) * .4f, 1)),
                Component.translatable("ui.arcanes_oublies.terra.statue", Utils.timeFromTicks(holds(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.terra.breaks", Math.round((LandScene.BREAKING - 1) * 100)),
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
