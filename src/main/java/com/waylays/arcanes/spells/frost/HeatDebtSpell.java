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

/** Heat Debt: warmth drawn out of a foe into the palm, then given, to a friend or back. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class HeatDebtSpell extends NightmareSpell {
    public HeatDebtSpell() {
        super(ModSchools.FROST_RESOURCE, "heat_debt", SpellRarity.COMMON, 6, 12, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 4;
        this.baseSpellPower = 7;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 40;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        FrostScene s = FrostScene.of(entity, FrostScene.Kind.EMBER);
        if (s != null && s.state() < 2 && s.count() >= 10) {
            s.give(entity);
        } else if (FrostScene.draw(entity, this, getPower(spellLevel, entity)) != null) {
            openRecast(this, spellLevel, entity, castSource, playerMagicData, 1, FrostScene.EMBER_DRAWS + FrostScene.EMBER_KEEPS);
        } else {
            tell(entity, "ui.arcanes_oublies.teleport.no_one");
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.frost.draws", Utils.stringTruncation(p * 2, 1), Utils.timeFromTicks(FrostScene.EMBER_DRAWS, 1)),
                Component.translatable("ui.arcanes_oublies.frost.shock", Utils.stringTruncation(p * 3.4f, 1)),
                Component.translatable("ui.arcanes_oublies.frost.warms"),
                Component.translatable("ui.arcanes_oublies.frost.again_give"));
    }
}
