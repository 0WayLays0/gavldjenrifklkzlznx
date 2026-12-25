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

/** Whiteout: a mist that takes the world from the eyes of foes. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class WhiteoutSpell extends NightmareSpell {
    public WhiteoutSpell() {
        super(ModSchools.FROST_RESOURCE, "whiteout", SpellRarity.UNCOMMON, 5, 35, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 5;
        this.baseSpellPower = 5;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 90;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        FrostScene.whiteout(entity, this, getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.frost.mist", Utils.stringTruncation(FrostScene.MIST_R, 1), Utils.timeFromTicks(FrostScene.MIST_LIFE, 1)),
                Component.translatable("ui.arcanes_oublies.frost.mist_sees", Utils.stringTruncation(FrostScene.MIST_SEES, 1)),
                Component.translatable("ui.arcanes_oublies.frost.mist_friends"));
    }
}
