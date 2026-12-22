package com.waylays.arcanes.spells.alphard;

import com.waylays.arcanes.entity.alphard.AlphardScene;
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
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Garden of Aberrations: Hydra's territory. A dome of roots and flesh closes round them; no foe gets out of it (its wall
 * throws them back in), and tentacles and spines burst from its ground at them every two seconds. Three hearts beat
 * inside it: once all three are broken, the garden comes apart at once.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class GardenOfAberrationsSpell extends AlphardSpell {
    public GardenOfAberrationsSpell() {
        super("garden_of_aberrations", SpellRarity.EPIC, 5, 90, CastType.LONG, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 15;
        this.baseSpellPower = 6;
        this.spellPowerPerLevel = 2;
        this.castTime = 20;
        this.baseManaCost = 120;
    }

    public static float radius(int spellLevel) {
        return 8 + spellLevel;
    }

    public static int duration(int spellLevel) {
        return 400 + 60 * spellLevel;
    }

    public static int heartHealth(int spellLevel) {
        return 20 + 10 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        grow(level, entity, this, spellLevel, getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The garden closes round {@code caster}, its hearts set. */
    public static AlphardScene grow(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        AlphardScene g = AlphardScene.spawn(level, caster, spell, spellLevel, AlphardScene.Kind.GARDEN, caster.position(), new Vec3(0, 1, 0),
                radius(spellLevel), duration(spellLevel), power);
        g.plantHearts(heartHealth(spellLevel));
        return g;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(radius(spellLevel), 0)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster) * .7f, 1)),
                Component.translatable("ui.arcanes_oublies.alphard.hearts", heartHealth(spellLevel)));
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return Optional.of(SoundEvents.SCULK_BLOCK_SPREAD);
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.WARDEN_EMERGE);
    }
}
