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

/** Cast Out: a gate that swallows foes about the caster and spits them out far ahead, with all the wind of the place between. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class CastOutSpell extends NightmareSpell {
    public CastOutSpell() {
        super(ModSchools.TELEPORT_RESOURCE, "cast_out", SpellRarity.UNCOMMON, 8, 18, CastType.INSTANT, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 8;
        this.baseSpellPower = 8;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 45;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        TeleportScene.castOut(level, entity, this, spellLevel, getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.teleport.out", Utils.stringTruncation(p * .9f, 1)),
                Component.translatable("ui.arcanes_oublies.teleport.gale", Utils.stringTruncation(p * .16f, 1), Utils.stringTruncation(TeleportScene.GALE_FAR, 1)));
    }
}
