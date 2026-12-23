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

/** Endless Drop: a gate opens under a foe and another over them: they fall out of the sky into the first, again and again. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class EndlessDropSpell extends NightmareSpell {
    public EndlessDropSpell() {
        super(ModSchools.TELEPORT_RESOURCE, "endless_drop", SpellRarity.EPIC, 6, 35, CastType.LONG, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 12;
        this.baseSpellPower = 10;
        this.spellPowerPerLevel = 2;
        this.castTime = 16;
        this.baseManaCost = 85;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (TeleportScene.drop(level, entity, this, spellLevel, getPower(spellLevel, entity)) == null) {
            tell(entity, "ui.arcanes_oublies.teleport.no_one");
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.teleport.drop", TeleportScene.DROPS, Utils.stringTruncation(p * .45f, 1)),
                Component.translatable("ui.arcanes_oublies.teleport.drop_last", Utils.stringTruncation(p * .9f, 1)));
    }
}
