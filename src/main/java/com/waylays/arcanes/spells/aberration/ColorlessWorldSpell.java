package com.waylays.arcanes.spells.aberration;

import com.waylays.arcanes.entity.aberration.AberrationScene;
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

/** Colorless World: the colour drains out of the world round the caster; foes in it glitch, thrown about and losing their aim, slowed and weakened. */
@AutoSpellConfig
public class ColorlessWorldSpell extends ElementSpell {
    public ColorlessWorldSpell() {
        super("colorless_world", ModSchools.ABERRATION_RESOURCE, SpellRarity.RARE, 6, 25, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 6;
        this.baseSpellPower = 3;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 55;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster) * .5f, 1)),
                Component.translatable("ui.arcanes_oublies.aberration.colorless_world", Math.round(AberrationScene.COLORLESS_R),
                        Utils.timeFromTicks(AberrationScene.COLORLESS_TIME + spellLevel * 10, 1)));
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (level instanceof ServerLevel server) {
            AberrationScene.spawn(server, entity, this, AberrationScene.Kind.COLORLESS, entity.position(), entity.getLookAngle(),
                    AberrationScene.COLORLESS_TIME + spellLevel * 10, getPower(spellLevel, entity));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
