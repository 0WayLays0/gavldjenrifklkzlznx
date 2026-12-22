package com.waylays.arcanes.spells.terra;

import com.waylays.arcanes.effect.ColossusEffect;
import com.waylays.arcanes.entity.terra.TerraScene;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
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
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/**
 * Colossus Stride: stone takes the caster's arms and legs, veins of ore light up in their skin. They hit harder, take less, step
 * over what is in their way, and the ground shakes where they land. The longer they stand still, the deeper they are rooted:
 * in the end nothing moves them. Cast again to be done with it.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class ColossusStrideSpell extends TerraSpell {
    public ColossusStrideSpell() {
        super("colossus_stride", SpellRarity.EPIC, 5, 60, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 12;
        this.baseSpellPower = 5;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 80;
    }

    public static int duration(int spellLevel) {
        return 20 * (20 + 4 * spellLevel);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (toggle(level, entity, this, spellLevel, getPower(spellLevel, entity)) != null) {
            openRecast(this, spellLevel, entity, castSource, playerMagicData, 1, duration(spellLevel) - TerraScene.FALL_APART);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The stone taken on, or left if it is worn (null then). */
    @Nullable
    public static TerraScene toggle(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        TerraScene worn = TerraScene.of(caster, TerraScene.Kind.STRIDE, 4);
        if (worn != null) {
            worn.sentAway();
            return null;
        }
        return TerraScene.spawn(level, caster, spell, spellLevel, TerraScene.Kind.STRIDE, caster.position(), new Vec3(0, 0, 1), 1, duration(spellLevel), power);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.terra.stride", ColossusEffect.damage(Math.min(4, spellLevel - 1))),
                Component.translatable("ui.arcanes_oublies.terra.stomp", Utils.stringTruncation(p * .7f, 1)),
                Component.translatable("ui.arcanes_oublies.terra.anchor"));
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
