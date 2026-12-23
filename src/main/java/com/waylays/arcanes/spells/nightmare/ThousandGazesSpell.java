package com.waylays.arcanes.spells.nightmare;

import com.waylays.arcanes.entity.nightmare.NightmareScene;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

/** Thousand Gazes, the Seer's Sentence: eyes open in the sky and all about one foe and learn how they move: where they will be, when they are open to a blow. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class ThousandGazesSpell extends NightmareSpell {
    public ThousandGazesSpell() {
        super("thousand_gazes", SpellRarity.LEGENDARY, 4, 50, CastType.INSTANT, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 15;
        this.baseSpellPower = 6;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 100;
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        if (SpellUtil.aimedEnemy(level, entity, 32) == null) {
            tell(entity, "ui.arcanes_oublies.nightmare.no_one");
            return false;
        }
        return super.checkPreCastConditions(level, spellLevel, entity, playerMagicData);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        LivingEntity foe = SpellUtil.aimedEnemy(level, entity, 32);
        if (foe != null) {
            NightmareScene.sentence(level, entity, this, spellLevel, getPower(spellLevel, entity), foe);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.nightmare.learns", Utils.timeFromTicks(NightmareScene.SENTENCE_LIFE, 1)),
                Component.translatable("ui.arcanes_oublies.nightmare.insight", "25", "50"),
                Component.translatable("ui.arcanes_oublies.nightmare.foresees"));
    }
}
