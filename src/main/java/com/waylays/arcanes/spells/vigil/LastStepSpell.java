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
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

/** Last Step: the last steps of a dead one, walked again. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class LastStepSpell extends NightmareSpell {
    public LastStepSpell() {
        super(ModSchools.VIGIL_RESOURCE, "last_step", SpellRarity.UNCOMMON, 4, 18, CastType.INSTANT, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 4;
        this.baseSpellPower = 5;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 50;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (VigilScene.step(entity, this, getPower(spellLevel, entity), entity.isShiftKeyDown()) == null) {
            tell(entity, "ui.arcanes_oublies.vigil.no_trace");
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.vigil.step"),
                Component.translatable("ui.arcanes_oublies.vigil.step_back"),
                Component.translatable("ui.arcanes_oublies.vigil.reads"));
    }
}
