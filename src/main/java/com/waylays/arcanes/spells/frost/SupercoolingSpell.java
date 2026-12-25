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

/** Supercooling: water too cold to stay water, that takes at the first blow, from body to body. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class SupercoolingSpell extends NightmareSpell {
    public SupercoolingSpell() {
        super(ModSchools.FROST_RESOURCE, "supercooling", SpellRarity.EPIC, 4, 40, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 7;
        this.baseSpellPower = 9;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 100;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        FrostScene.supercool(entity, this, getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.frost.zone", Utils.stringTruncation(FrostScene.ZONE, 1), Utils.timeFromTicks(FrostScene.ARMED, 1)),
                Component.translatable("ui.arcanes_oublies.frost.takes", Utils.timeFromTicks(FrostScene.GRIPS, 1), Utils.stringTruncation(p * .5f, 1)),
                Component.translatable("ui.arcanes_oublies.frost.hops", Utils.stringTruncation(FrostScene.HOP, 1)));
    }
}
