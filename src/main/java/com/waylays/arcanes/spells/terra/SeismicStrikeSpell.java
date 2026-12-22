package com.waylays.arcanes.spells.terra;

import com.waylays.arcanes.entity.terra.Ground;
import com.waylays.arcanes.entity.terra.TerraScene;
import com.waylays.arcanes.spells.physical.PhysicalAnimations;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Seismic Strike: a blow to the ground that splits it open before the caster: a wave runs along the crack, throws up whoever
 * stands on it, and spends itself as it goes.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class SeismicStrikeSpell extends TerraSpell {
    public SeismicStrikeSpell() {
        super("seismic_strike", SpellRarity.UNCOMMON, 8, 14, CastType.LONG, PhysicalAnimations.HAMMER_QUAKE);
        this.manaCostPerLevel = 5;
        this.baseSpellPower = 9;
        this.spellPowerPerLevel = 2;
        this.castTime = 10;
        this.baseManaCost = 35;
    }

    public static int range(int spellLevel) {
        return 13 + spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        strike(level, entity, this, spellLevel, getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The wave leaves from before the caster's feet. */
    public static TerraScene strike(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        Vec3 f = facing(caster);
        int range = range(spellLevel);
        return TerraScene.spawn(level, caster, spell, spellLevel, TerraScene.Kind.STRIKE, Ground.near(level, caster.position().add(f.scale(.6)), 1, 4), f, range,
                (int) (range / TerraScene.WAVE_SPEED) + TerraScene.CRACKS_STAY, power);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(p, 1)),
                Component.translatable("ui.arcanes_oublies.terra.wave_end", Utils.stringTruncation(p * (1 - TerraScene.WAVE_LOSS), 1)),
                Component.translatable("ui.irons_spellbooks.distance", range(spellLevel)));
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return Optional.of(SoundEvents.DEEPSLATE_PLACE);
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
    }
}
