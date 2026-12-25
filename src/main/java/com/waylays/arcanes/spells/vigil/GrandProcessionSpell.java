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

/** The Grand Procession (ultimate): the gate between two worlds, for as long as they go by. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class GrandProcessionSpell extends NightmareSpell {
    public GrandProcessionSpell() {
        super(ModSchools.VIGIL_RESOURCE, "grand_procession", SpellRarity.LEGENDARY, 3, 480, CastType.INSTANT, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 10;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 270;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        VigilScene.procession(entity, this, getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.vigil.procession", Utils.stringTruncation(VigilScene.LONG, 1), Utils.timeFromTicks(VigilScene.GATE_LIFE, 1)),
                Component.translatable("ui.arcanes_oublies.vigil.drains", 30),
                Component.translatable("ui.arcanes_oublies.vigil.gives_life"),
                Component.translatable("ui.arcanes_oublies.vigil.raises", 25),
                Component.translatable("ui.arcanes_oublies.vigil.spends_three"));
    }
}
