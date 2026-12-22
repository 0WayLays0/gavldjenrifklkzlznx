package com.waylays.arcanes.spells.illusion;

import com.waylays.arcanes.entity.illusion.Figment;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.spells.SpellUtil;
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
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Doppelgänger: an image of the caster steps out of them, in all points like them, and goes its own way: it runs at foes and
 * strikes at the air. There is nothing there: a blow undoes it, and leaves whoever struck it seeing everything beside where it
 * is. Cast again to send it where one looks.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class DoppelgangerSpell extends IllusionSpell {
    public DoppelgangerSpell() {
        super("doppelganger", SpellRarity.COMMON, 8, 18, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 5;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 0;
        this.baseManaCost = 35;
    }

    public static int duration(int spellLevel) {
        return 400 + 60 * spellLevel;
    }

    /** How many blows it takes before it comes apart. */
    public static int blows(int spellLevel) {
        return 1 + spellLevel / 3;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        List<Figment> out = Figment.of(entity, Figment.Role.DOUBLE, 64);
        if (recasting(this, entity) && !out.isEmpty()) {
            out.getFirst().sendTo(SpellUtil.aimedGround(level, entity, 40));
        } else {
            stepOut(level, entity, this, spellLevel);
            openRecast(this, spellLevel, entity, castSource, playerMagicData, 3, duration(spellLevel));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The image steps out of {@code caster}, to their side, and those after them go after it. */
    public static Figment stepOut(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel) {
        for (Figment old : Figment.of(caster, Figment.Role.DOUBLE, 64)) {
            old.fade(false);
        }
        Figment f = Figment.spawn(level, caster, spell, Figment.Role.DOUBLE, caster.position(), duration(spellLevel), blows(spellLevel));
        Vec3 way = facing(caster);
        f.stepAside(new Vec3(-way.z, 0, way.x).scale(1.6), 8);
        Figment.lure(caster, List.of(f), 24);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), ModSounds.ILLUSION_DOUBLE.get(), SoundSource.PLAYERS, 1.2f, 1);
        return f;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.illusion.blows", blows(spellLevel)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.illusion.bursts"),
                Component.translatable("ui.arcanes_oublies.illusion.again_send"));
    }
}
