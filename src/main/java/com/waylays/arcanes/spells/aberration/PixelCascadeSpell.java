package com.waylays.arcanes.spells.aberration;

import com.waylays.arcanes.entity.aberration.AberrationScene;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.spells.ElementSpell;
import com.waylays.arcanes.spells.SpellUtil;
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
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Pixel Cascade: a vast spread of prismatic pixels opens like wings over the spot looked at and pours down in columns that strike where they fall; then a beam of white light bursts a black sun open, and a wave of colour runs out. */
@AutoSpellConfig
public class PixelCascadeSpell extends ElementSpell {
    public PixelCascadeSpell() {
        super("pixel_cascade", ModSchools.ABERRATION_RESOURCE, SpellRarity.LEGENDARY, 3, 90, CastType.INSTANT, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 20;
        this.baseSpellPower = 8;
        this.spellPowerPerLevel = 3;
        this.castTime = 0;
        this.baseManaCost = 110;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster) * .5f, 1)),
                Component.translatable("ui.arcanes_oublies.aberration.pixel_cascade", Math.round(AberrationScene.CASCADE_R)));
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (level instanceof ServerLevel server) {
            Vec3 at = SpellUtil.aimedSpot(level, entity, 26);
            AberrationScene.spawn(server, entity, this, AberrationScene.Kind.CASCADE, at, entity.getLookAngle(), AberrationScene.CASCADE_TIME + spellLevel * 10,
                    getPower(spellLevel, entity));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
