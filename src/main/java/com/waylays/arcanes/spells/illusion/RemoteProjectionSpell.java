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

import javax.annotation.Nullable;
import java.util.List;

/**
 * Remote Projection: an image of the caster appears where they aim, far off, and does all they do as they do it: it turns,
 * walks, gestures, crouches. It is light: a blow goes through it, and undoes it. Cast again to send it somewhere else.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class RemoteProjectionSpell extends IllusionSpell {
    public RemoteProjectionSpell() {
        super("remote_projection", SpellRarity.RARE, 5, 28, CastType.LONG, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 8;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 15;
        this.baseManaCost = 50;
    }

    public static int duration(int spellLevel) {
        return 600 + 200 * spellLevel;
    }

    public static double reach(int spellLevel) {
        return 48 + 8 * spellLevel;
    }

    /** Sending it elsewhere takes no time. */
    @Override
    public int getEffectiveCastTime(int spellLevel, @Nullable LivingEntity entity) {
        return recasting(this, entity) ? 0 : super.getEffectiveCastTime(spellLevel, entity);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        boolean again = recasting(this, entity);
        project(level, entity, this, spellLevel, SpellUtil.aimedGround(level, entity, reach(spellLevel)));
        if (!again) {
            openRecast(this, spellLevel, entity, castSource, playerMagicData, 4, duration(spellLevel));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The image of {@code caster} is at {@code at} (and nowhere else any more), turned to them. */
    public static Figment project(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, Vec3 at) {
        for (Figment old : Figment.of(caster, Figment.Role.PROJECTION, 160)) {
            old.fade(false);
        }
        level.playSound(null, at.x, at.y, at.z, ModSounds.ILLUSION_PROJECT.get(), SoundSource.PLAYERS, 1.3f, 1);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), ModSounds.ILLUSION_PROJECT.get(), SoundSource.PLAYERS, .7f, 1.3f);
        return Figment.spawn(level, caster, spell, Figment.Role.PROJECTION, at, duration(spellLevel), 1);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.illusion.as_you_do"),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.irons_spellbooks.distance", Utils.stringTruncation(reach(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.illusion.again_move"));
    }
}
