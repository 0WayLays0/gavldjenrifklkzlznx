package com.waylays.arcanes.spells.magnet;

import com.waylays.arcanes.entity.magnet.MagnetScene;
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

/**
 * Magnetic Flight: the field takes the caster's weight: they fly at will for a time, iron turning about them. Cast again to be
 * thrown on the way they look. They are set down softly at the end.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class MagneticFlightSpell extends MagnetSpell {
    public MagneticFlightSpell() {
        super("magnetic_flight", SpellRarity.RARE, 6, 60, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 15;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 0;
        this.baseManaCost = 100;
    }

    public static final int THRUSTS = 5;

    public static int duration(int spellLevel) {
        return 300 + 60 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        MagnetScene flight = MagnetScene.of(entity, MagnetScene.Kind.FLIGHT);
        if (flight != null) {
            flight.thrust();
        } else {
            MagnetScene.flight(level, entity, this, spellLevel, duration(spellLevel));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, THRUSTS, duration(spellLevel));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.magnet.flies"),
                Component.translatable("ui.arcanes_oublies.magnet.thrusts", THRUSTS));
    }
}
