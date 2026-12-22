package com.waylays.arcanes.spells.illusion;

import com.waylays.arcanes.entity.illusion.IllusionScene;
import com.waylays.arcanes.registry.ModSounds;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * False Reality: round the caster, the world is not the world any more: a hall without end, a sky under one's feet, a green
 * night of runes. From outside, it is a dome of light no one sees into. Creatures in it lose whom they were after, and wander.
 * Nothing has changed: every block is where it was.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class FalseRealitySpell extends IllusionSpell {
    public FalseRealitySpell() {
        super("false_reality", SpellRarity.EPIC, 5, 75, CastType.LONG, SpellAnimations.TOUCH_GROUND_ANIMATION);
        this.manaCostPerLevel = 20;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 30;
        this.baseManaCost = 120;
    }

    public static int duration(int spellLevel) {
        return 300 + 60 * spellLevel;
    }

    public static float radius(int spellLevel) {
        return 10 + spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        deceive(level, entity, this, spellLevel);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** Another place, round {@code caster}: one of three, each time another. */
    public static IllusionScene deceive(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel) {
        IllusionScene old = IllusionScene.of(caster, IllusionScene.Kind.REALITY, 64);
        int place = old == null ? level.random.nextInt(IllusionScene.PLACES) : (old.form() + 1) % IllusionScene.PLACES;
        if (old != null) {
            old.end();
        }
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), ModSounds.ILLUSION_REALITY.get(), SoundSource.PLAYERS, 2.4f, 1);
        return IllusionScene.reality(level, caster, spell, spellLevel, caster.position(), radius(spellLevel), duration(spellLevel), place);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.illusion.elsewhere"),
                Component.translatable("ui.arcanes_oublies.illusion.wander"),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(radius(spellLevel), 1)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)));
    }
}
