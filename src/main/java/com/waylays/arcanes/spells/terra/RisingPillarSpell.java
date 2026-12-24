package com.waylays.arcanes.spells.terra;

import com.waylays.arcanes.entity.terra.LandScene;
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
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/**
 * Rising Pillar: a pillar of the ground's own blocks shoots up under the foe looked at and throws them into the sky; cast
 * crouching, or at no one near, it comes up under the caster, and throws them up and on. Three in a row.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class RisingPillarSpell extends TerraSpell {
    public static final int PILLARS = 3;
    public static final float RANGE = 20;

    public RisingPillarSpell() {
        super("rising_pillar", SpellRarity.UNCOMMON, 6, 14, CastType.INSTANT, SpellAnimations.TOUCH_GROUND_ANIMATION);
        this.manaCostPerLevel = 5;
        this.baseSpellPower = 6;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 35;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        LivingEntity foe = entity.isShiftKeyDown() ? null : SpellUtil.aimedEnemy(level, entity, RANGE);
        LandScene.pillar(level, entity, this, spellLevel, foe == null ? entity.position() : foe.position(), foe == null ? entity : foe, getPower(spellLevel, entity));
        openRecast(this, spellLevel, entity, castSource, playerMagicData, PILLARS - 1, 120);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.arcanes_oublies.terra.launches"),
                Component.translatable("ui.arcanes_oublies.terra.in_a_row", PILLARS),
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
