package com.waylays.arcanes.spells.frost;

import com.waylays.arcanes.entity.frost.FrostScene;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.spells.nightmare.NightmareSpell;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

/** The Great Silence (ultimate): a snowflake as wide as a field comes down on a battle that has stopped. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class GreatSilenceSpell extends NightmareSpell {
    public GreatSilenceSpell() {
        super(ModSchools.FROST_RESOURCE, "great_silence", SpellRarity.LEGENDARY, 3, 300, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 14;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
        this.baseManaCost = 260;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        FrostScene.silence(entity, this, getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.frost.silence", Utils.stringTruncation(FrostScene.SILENCE_R, 1)),
                Component.translatable("ui.arcanes_oublies.frost.silence_stops"),
                Component.translatable("ui.arcanes_oublies.frost.silence_costs"),
                Component.translatable("ui.arcanes_oublies.frost.silence_lands", Utils.stringTruncation(p * .45f, 1), Utils.stringTruncation(p * 2.1f, 1)),
                Component.translatable("ui.arcanes_oublies.frost.silence_broken"));
    }
}
