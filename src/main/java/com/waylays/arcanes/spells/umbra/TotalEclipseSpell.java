package com.waylays.arcanes.spells.umbra;

import com.waylays.arcanes.entity.umbra.UmbraScene;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/**
 * Total Eclipse, the school's last word: a black sun slides over the other, and there is no colour left in the world. Under it
 * every shadow is long; again and again those of the caster's foes stand up behind them, and strike. Then totality: nothing
 * but eyes, for as long as three breaths, and a blow few get up from. Cast again, it is totality at once.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class TotalEclipseSpell extends UmbraSpell {
    public TotalEclipseSpell() {
        super("total_eclipse", SpellRarity.LEGENDARY, 5, 120, CastType.LONG, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 35;
        this.baseSpellPower = 26;
        this.spellPowerPerLevel = 8;
        this.castTime = 40;
        this.baseManaCost = 280;
    }

    public static int duration(int spellLevel) {
        return 480 + 60 * spellLevel;
    }

    public static float radius(int spellLevel) {
        return 36 + 3 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        UmbraScene there = UmbraScene.eclipseOf(entity);
        if (there != null && there.state() == 0) {
            there.hasten();
        } else {
            darken(level, entity, this, spellLevel, getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, duration(spellLevel));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The night falls round the caster (an earlier one of theirs goes). */
    public static UmbraScene darken(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        for (UmbraScene old : level.getEntitiesOfClass(UmbraScene.class, caster.getBoundingBox().inflate(96),
                s -> s.getKind() == UmbraScene.Kind.ECLIPSE && caster.getUUID().equals(s.getOwnerUUID()))) {
            old.discard();
        }
        return UmbraScene.spawn(level, caster, spell, spellLevel, UmbraScene.Kind.ECLIPSE, caster.position(), facing(caster), radius(spellLevel),
                duration(spellLevel), power);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(radius(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.umbra.waves", Utils.stringTruncation(p * UmbraScene.SHADOW_BLOW, 1)),
                Component.translatable("ui.arcanes_oublies.umbra.dawn", Utils.stringTruncation(p * UmbraScene.TOTALITY_BLOW, 1)),
                Component.translatable("ui.arcanes_oublies.umbra.again_totality"));
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return Optional.of(SoundEvents.WARDEN_HEARTBEAT);
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
    }
}
