package com.waylays.arcanes.spells.umbra;

import com.waylays.arcanes.entity.umbra.DarkDouble;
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
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Black Doppelgänger: the caster's own copy, all in black, steps out of them, and does all they do as they do it: it
 * walks, turns, crouches, jumps, and strikes where it stands when they strike where they stand. Unlike any illusion it
 * has a body: it hurts and is hurt, works levers and doors. Cast again to set it free: it fights by itself, and fetches
 * what lies about. Cast a third time to change places with it: it is gone.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class BlackDoppelgangerSpell extends UmbraSpell {
    public BlackDoppelgangerSpell() {
        super("black_doppelganger", SpellRarity.LEGENDARY, 5, 30, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 15;
        this.baseSpellPower = 14;
        this.spellPowerPerLevel = 4;
        this.castTime = 0;
        this.baseManaCost = 110;
    }

    /** How long it lasts. */
    public static int duration(int spellLevel) {
        return 600 + 100 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        List<DarkDouble> out = DarkDouble.of(entity, DarkDouble.Role.DOPPEL);
        if (out.isEmpty()) {
            stepOut(level, entity, this, spellLevel, getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, 2, duration(spellLevel) + 10);
        } else if (!out.getFirst().free()) {
            out.getFirst().setFree();
        } else {
            out.getFirst().trade(entity);
            out.getFirst().fade();
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The caster's double steps out of them, to their side. */
    public static DarkDouble stepOut(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        DarkDouble d = DarkDouble.spawn(level, caster, spell, DarkDouble.Role.DOPPEL, true, caster.position(), duration(spellLevel), power);
        Vec3 way = facing(caster);
        d.stepAside(new Vec3(-way.z, 0, way.x).scale(1.7), 8);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), ModSounds.VOID_DOUBLE.get(), SoundSource.PLAYERS, 1.6f, 1);
        return d;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.umbra.double_blow", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.umbra.again_free"),
                Component.translatable("ui.arcanes_oublies.umbra.again_trade"));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
    }
}
