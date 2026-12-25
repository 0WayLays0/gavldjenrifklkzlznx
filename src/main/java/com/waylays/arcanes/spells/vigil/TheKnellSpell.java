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

/** The Knell: a bell over a foe, that gives back a part of the harm they do while it tolls. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class TheKnellSpell extends NightmareSpell {
    public TheKnellSpell() {
        super(ModSchools.VIGIL_RESOURCE, "the_knell", SpellRarity.UNCOMMON, 6, 20, CastType.INSTANT, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 5;
        this.baseSpellPower = 8;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 60;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (VigilScene.knell(entity, this, getPower(spellLevel, entity)) == null) {
            tell(entity, "ui.arcanes_oublies.teleport.no_one");
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.vigil.knell", 3, Utils.timeFromTicks(VigilScene.KNELL_LIFE, 1)),
                Component.translatable("ui.arcanes_oublies.vigil.gives_back", 35, Utils.stringTruncation(p * .5f, 1)),
                Component.translatable("ui.arcanes_oublies.vigil.one_bell"));
    }
}
