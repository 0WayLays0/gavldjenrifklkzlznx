package com.waylays.arcanes.spells.vigil;

import com.waylays.arcanes.entity.vigil.VigilScene;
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

/** Perpetual Plot: ground where one does not strike. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class PerpetualPlotSpell extends NightmareSpell {
    public PerpetualPlotSpell() {
        super(ModSchools.VIGIL_RESOURCE, "perpetual_plot", SpellRarity.EPIC, 4, 50, CastType.INSTANT, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 7;
        this.baseSpellPower = 7;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 110;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        VigilScene.plot(entity, this, getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.vigil.plot", Utils.stringTruncation(VigilScene.PLOT_R, 1), Utils.timeFromTicks(VigilScene.PLOT_LIFE, 1)),
                Component.translatable("ui.arcanes_oublies.vigil.stones", VigilScene.STONES, Utils.timeFromTicks(VigilScene.ROOTED, 1)),
                Component.translatable("ui.arcanes_oublies.vigil.kneel"));
    }
}
