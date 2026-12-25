package com.waylays.arcanes.spells.nexus;

import com.waylays.arcanes.entity.nexus.NexusScene;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.spells.nightmare.NightmareSpell;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

/** Appropriation of the Nexus: not an attack, a film: two minutes played by whoever casts it, where they stand, and seen by all those near. It harms no one. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class NexusAppropriationSpell extends NightmareSpell {
    public NexusAppropriationSpell() {
        super(ModSchools.OTHER_RESOURCE, "nexus_appropriation", SpellRarity.LEGENDARY, 1, 120, CastType.INSTANT, null);
        this.manaCostPerLevel = 0;
        this.baseSpellPower = 0;
        this.spellPowerPerLevel = 0;
        this.castTime = 0;
        this.baseManaCost = 50;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        NexusScene.begin(entity, this);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.nexus.film", 120), Component.translatable("ui.arcanes_oublies.nexus.harmless"), Component.translatable("ui.arcanes_oublies.nexus.shared", Math.round(NexusScene.CREW)),
                Component.translatable("ui.arcanes_oublies.nexus.light", Math.round(NexusScene.LIGHT)),
                Component.translatable("ui.arcanes_oublies.nexus.leave"));
    }
}
