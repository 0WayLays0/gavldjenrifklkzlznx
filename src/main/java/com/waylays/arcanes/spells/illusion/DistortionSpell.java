package com.waylays.arcanes.spells.illusion;

import com.waylays.arcanes.entity.illusion.Deceptions;
import com.waylays.arcanes.entity.illusion.IllusionScene;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.magic.MagicData;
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
 * Distortion: a ripple goes through the air where the caster aims, and those it takes no longer know how far things are nor
 * where: creatures strike and shoot beside, players see everyone elsewhere than they stand. Space itself does not move.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class DistortionSpell extends IllusionSpell {
    public static final double RANGE = 28;
    public static final float RADIUS = 7;

    public DistortionSpell() {
        super("distortion", SpellRarity.UNCOMMON, 8, 16, CastType.INSTANT, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 5;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 0;
        this.baseManaCost = 40;
    }

    public static int duration(int spellLevel) {
        return 120 + 20 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        Vec3 at = SpellUtil.aimedSpot(level, entity, RANGE);
        level.playSound(null, at.x, at.y, at.z, ModSounds.ILLUSION_WARP.get(), SoundSource.PLAYERS, 1.6f, 1);
        IllusionScene.warp(level, entity, this, spellLevel, at, RADIUS, duration(spellLevel));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.illusion.misses", Math.round(Deceptions.MISSES * 100)),
                Component.translatable("ui.arcanes_oublies.illusion.beside"),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(RADIUS, 1)),
                Component.translatable("ui.irons_spellbooks.distance", Utils.stringTruncation(RANGE, 1)));
    }
}
