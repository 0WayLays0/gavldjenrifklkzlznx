package com.waylays.arcanes.spells.nightmare;

import com.waylays.arcanes.entity.nightmare.NightmareScene;
import com.waylays.arcanes.entity.nightmare.Dreamt;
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

/** Oneiric World: foes in a place see another in its stead (a maze, a passage without end, isles adrift), though nothing has moved; they see through it little by little. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class OneiricWorldSpell extends NightmareSpell {
    public OneiricWorldSpell() {
        super("oneiric_world", SpellRarity.EPIC, 4, 55, CastType.LONG, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 20;
        this.baseSpellPower = 6;
        this.spellPowerPerLevel = 1;
        this.castTime = 25;
        this.baseManaCost = 120;
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        return !choose(entity, "dream", Dreamt.values().length, "ui.arcanes_oublies.nightmare.dreamt") && super.checkPreCastConditions(level, spellLevel, entity, playerMagicData);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        NightmareScene.dream(level, entity, this, spellLevel, getPower(spellLevel, entity), Dreamt.of(chosen(entity, "dream", Dreamt.values().length)));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.nightmare.dreams", Utils.stringTruncation(NightmareScene.DREAM_R, 1), Utils.timeFromTicks(NightmareScene.DREAM_LIFE, 1)),
                Component.translatable("ui.arcanes_oublies.nightmare.see_through"),
                Component.translatable("ui.arcanes_oublies.nightmare.choose"));
    }
}
