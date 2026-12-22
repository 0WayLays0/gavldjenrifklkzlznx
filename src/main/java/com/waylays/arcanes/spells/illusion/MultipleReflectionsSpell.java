package com.waylays.arcanes.spells.illusion;

import com.waylays.arcanes.entity.illusion.Figment;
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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Multiple Reflections: the caster is several, side by side, each doing what they do at the very moment they do it. Nothing
 * tells them apart but a blow, that undoes one: whoever is after the caster goes for one or another.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class MultipleReflectionsSpell extends IllusionSpell {
    public MultipleReflectionsSpell() {
        super("multiple_reflections", SpellRarity.RARE, 6, 30, CastType.LONG, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 10;
        this.baseManaCost = 70;
    }

    public static int duration(int spellLevel) {
        return 300 + 40 * spellLevel;
    }

    public static int count(int spellLevel) {
        return 4 + spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        reflect(level, entity, this, spellLevel);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** {@code caster} is several, in a ring; they themself no longer in its middle, but one of it. */
    public static List<Figment> reflect(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel) {
        for (Figment old : Figment.of(caster, Figment.Role.REFLECTION, 64)) {
            old.fade(false);
        }
        List<Figment> all = new ArrayList<>();
        int n = count(spellLevel);
        float turn = level.random.nextFloat() * Mth.TWO_PI, r = 2.1f + n * .16f;
        // Where the caster stands on the ring: the middle of it is elsewhere
        Vec3 middle = new Vec3(-Mth.cos(turn) * r, 0, -Mth.sin(turn) * r);
        for (int i = 1; i <= n; i++) {
            float a = turn + i * Mth.TWO_PI / (n + 1);
            Figment f = Figment.spawn(level, caster, spell, Figment.Role.REFLECTION, caster.position(), duration(spellLevel) - level.random.nextInt(30), 1);
            f.stepAside(middle.add(Mth.cos(a) * r, 0, Mth.sin(a) * r), 9);
            all.add(f);
        }
        Figment.lure(caster, all, 32);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), ModSounds.ILLUSION_DOUBLE.get(), SoundSource.PLAYERS, 1.6f, .85f);
        return all;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.illusion.reflections", count(spellLevel)),
                Component.translatable("ui.arcanes_oublies.illusion.same_time"),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)));
    }
}
