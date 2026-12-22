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
 * Total Eclipse, the school's last word: the sun goes out. A night full of stars falls round the caster, a black sun
 * burning in it; in it every foe is slowed and weakened, and the sun marks them and throws lances of the void down at them,
 * over and over. When day comes back, the night closes on all it holds.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class TotalEclipseSpell extends UmbraSpell {
    public TotalEclipseSpell() {
        super("total_eclipse", SpellRarity.LEGENDARY, 5, 180, CastType.LONG, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 35;
        this.baseSpellPower = 10;
        this.spellPowerPerLevel = 3;
        this.castTime = 40;
        this.baseManaCost = 280;
    }

    public static int duration(int spellLevel) {
        return 260 + 40 * spellLevel;
    }

    public static float radius(int spellLevel) {
        return 20 + 2 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        darken(level, entity, this, spellLevel, getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The night falls round the caster (an earlier one of theirs goes). */
    public static UmbraScene darken(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        for (UmbraScene old : level.getEntitiesOfClass(UmbraScene.class, caster.getBoundingBox().inflate(64),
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
                Component.translatable("ui.arcanes_oublies.umbra.lances", Utils.stringTruncation(p * .5f, 1), UmbraScene.STRIKES),
                Component.translatable("ui.arcanes_oublies.umbra.dawn", Utils.stringTruncation(p * 1.5f, 1)));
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
