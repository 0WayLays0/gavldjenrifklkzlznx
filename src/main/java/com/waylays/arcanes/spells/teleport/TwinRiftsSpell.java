package com.waylays.arcanes.spells.teleport;

import com.waylays.arcanes.entity.teleport.TeleportScene;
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

/** Twin Rifts: two torn gates, each the way out of the other, for whatever goes in. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class TwinRiftsSpell extends NightmareSpell {
    public TwinRiftsSpell() {
        super(ModSchools.TELEPORT_RESOURCE, "twin_rifts", SpellRarity.RARE, 5, 30, CastType.INSTANT, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 5;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 60;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        TeleportScene first = TeleportScene.open(entity);
        if (first == null) {
            openRecast(this, spellLevel, entity, castSource, playerMagicData, 1, TeleportScene.RIFT_WAITS);
        }
        TeleportScene.rift(level, entity, this, spellLevel, first);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.teleport.rifts", Utils.timeFromTicks(TeleportScene.riftLife(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.teleport.rifts_again"));
    }
}
