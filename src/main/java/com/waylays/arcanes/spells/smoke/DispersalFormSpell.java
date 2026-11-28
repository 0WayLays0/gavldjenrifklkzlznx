package com.waylays.arcanes.spells.smoke;

import com.waylays.arcanes.entity.smoke.SmokeScene;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.spells.ElementSpell;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

/** Dispersal Form: the caster becomes smoke for a while: hard to see and to hurt, quicker, and all who touch it are blinded and hurt. */
@AutoSpellConfig
public class DispersalFormSpell extends ElementSpell {
    public DispersalFormSpell() {
        super("dispersal_form", ModSchools.DISPERSEMENT_RESOURCE, SpellRarity.LEGENDARY, 3, 90, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 20;
        this.baseSpellPower = 4;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
        this.baseManaCost = 100;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster) * .5f, 1)),
                Component.translatable("ui.arcanes_oublies.dispersement.dispersal_form", Utils.timeFromTicks(SmokeScene.FORM_TIME + spellLevel * 30, 1)));
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (level instanceof ServerLevel server) {
            SmokeScene.spawn(server, entity, this, SmokeScene.Kind.FORM, entity.position(), entity.getLookAngle(), SmokeScene.FORM_TIME + spellLevel * 30,
                    getPower(spellLevel, entity));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
