package com.waylays.arcanes.spells.terra;

import com.waylays.arcanes.entity.terra.LandScene;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/**
 * Uproot: a piece of the ground, as big as a cart, is torn out before the caster and hangs over their head. Cast again to throw
 * it where they look: it goes to pieces on whoever is there. Held too long, it goes by itself. The ground is whole again after.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class UprootSpell extends TerraSpell {
    public UprootSpell() {
        super("uproot", SpellRarity.RARE, 6, 20, CastType.INSTANT, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 8;
        this.baseSpellPower = 11;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
        this.baseManaCost = 60;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        LandScene held = LandScene.on(entity, LandScene.Kind.BOULDER);
        if (held != null) {
            held.hurl(entity);
        } else {
            LandScene.uproot(level, entity, this, spellLevel, getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, 1, LandScene.HOLD + 2);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(LandScene.CRASH_R, 1)),
                Component.translatable("ui.arcanes_oublies.terra.throw_it", Utils.timeFromTicks(LandScene.HOLD, 1)));
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return Optional.empty();
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
    }
}
