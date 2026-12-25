package com.waylays.arcanes.spells.vigil;

import com.waylays.arcanes.entity.KindScene;
import com.waylays.arcanes.entity.vigil.VigilScene;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.spells.SpellUtil;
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

/** Pallbearers: four veiled men about someone, each of whom takes one blow, whatever its weight. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class PallbearersSpell extends NightmareSpell {
    public PallbearersSpell() {
        super(ModSchools.VIGIL_RESOURCE, "pallbearers", SpellRarity.RARE, 5, 40, CastType.INSTANT, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 6;
        this.baseSpellPower = 5;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 90;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        LivingEntity to = KindScene.looked(entity, 12, e -> SpellUtil.isAlly(entity, e));
        VigilScene.bearers(entity, this, getPower(spellLevel, entity), to == null ? entity : to);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.vigil.bearers", VigilScene.BEARERS),
                Component.translatable("ui.arcanes_oublies.vigil.bearers_last", Utils.timeFromTicks(VigilScene.BEARERS_LIFE, 1)),
                Component.translatable("ui.arcanes_oublies.vigil.reads"));
    }
}
