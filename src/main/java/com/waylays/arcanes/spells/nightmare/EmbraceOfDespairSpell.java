package com.waylays.arcanes.spells.nightmare;

import com.waylays.arcanes.entity.nightmare.NightmareScene;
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

/** Embrace of Despair: a wave that takes the heart out of foes: they strike softer, falter, turn away; the angrier they are, the harder it takes them. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class EmbraceOfDespairSpell extends NightmareSpell {
    public EmbraceOfDespairSpell() {
        super("embrace_of_despair", SpellRarity.UNCOMMON, 8, 28, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 8;
        this.baseSpellPower = 6;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 55;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        NightmareScene.despair(level, entity, this, spellLevel, getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.nightmare.spreads", Utils.stringTruncation(NightmareScene.DESPAIR_R, 1)),
                Component.translatable("ui.arcanes_oublies.nightmare.falter"),
                Component.translatable("ui.arcanes_oublies.nightmare.angry"));
    }
}
