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
 * Master of Illusions: a great ring of golden runes opens over the caster, and all their illusions come together: they
 * vanish, and there are many of them; those round them strike beside; voices, blasts, steps behind their backs; beasts, fires,
 * walls and chasms that are not there. No one is touched: they do all the harm themselves.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class MasterOfIllusionsSpell extends IllusionSpell {
    public MasterOfIllusionsSpell() {
        super("master_of_illusions", SpellRarity.LEGENDARY, 3, 180, CastType.LONG, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 40;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 40;
        this.baseManaCost = 220;
    }

    public static int duration(int spellLevel) {
        return 300 + 60 * spellLevel;
    }

    public static float radius(int spellLevel) {
        return 12 + 2 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        open(level, entity, this, spellLevel);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The ring opens over {@code caster}: the rest is its own work (see IllusionScene). */
    public static IllusionScene open(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel) {
        IllusionScene old = IllusionScene.of(caster, IllusionScene.Kind.RING, 64);
        if (old != null) {
            old.end();
        }
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), ModSounds.ILLUSION_MASTER.get(), SoundSource.PLAYERS, 3.5f, 1);
        return IllusionScene.spawn(level, caster, spell, spellLevel, IllusionScene.Kind.RING, caster.position(), radius(spellLevel), duration(spellLevel));
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.illusion.all_together"),
                Component.translatable("ui.arcanes_oublies.illusion.many", 4 + spellLevel),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(radius(spellLevel), 1)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)));
    }
}
