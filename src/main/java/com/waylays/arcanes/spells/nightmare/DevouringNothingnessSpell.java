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

/** Devouring Nothingness: a globe of nothing that opens where it lands, draws foes in, grows on the magic shot into it, then bursts. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class DevouringNothingnessSpell extends NightmareSpell {
    public DevouringNothingnessSpell() {
        super("devouring_nothingness", SpellRarity.EPIC, 5, 40, CastType.LONG, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 15;
        this.baseSpellPower = 14;
        this.spellPowerPerLevel = 3;
        this.castTime = 24;
        this.baseManaCost = 110;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        NightmareScene.naught(level, entity, this, spellLevel, getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.nightmare.draws", Utils.stringTruncation(NightmareScene.NAUGHT_R, 1)),
                Component.translatable("ui.arcanes_oublies.nightmare.swallows"),
                Component.translatable("ui.arcanes_oublies.nightmare.bursts", Utils.stringTruncation(p * .9f, 1), Utils.stringTruncation(p * 1.94f, 1)));
    }
}
