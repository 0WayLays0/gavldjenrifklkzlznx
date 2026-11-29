package com.waylays.arcanes.spells.aberration;

import com.waylays.arcanes.entity.aberration.AberrationScene;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.spells.ElementSpell;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Eyes Beyond: eyes open in the air round the foe the caster looks at and stare at it: it shows through walls, cannot hide, and their gaze strikes it again and again. */
@AutoSpellConfig
public class EyesBeyondSpell extends ElementSpell {
    public EyesBeyondSpell() {
        super("eyes_beyond", ModSchools.ABERRATION_RESOURCE, SpellRarity.RARE, 6, 16, CastType.INSTANT, SpellAnimations.ANIMATION_INSTANT_CAST);
        this.manaCostPerLevel = 5;
        this.baseSpellPower = 4;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 40;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.arcanes_oublies.aberration.eyes_beyond", AberrationScene.GAZE_EYES, Utils.timeFromTicks(AberrationScene.GAZE_TIME, 1)));
    }

    /** The foe the caster looks at, if any is near enough and in sight: the nearest along the look. */
    static LivingEntity looked(LivingEntity caster, double range) {
        Vec3 eye = caster.getEyePosition(), look = caster.getLookAngle();
        LivingEntity best = null;
        double bestD = range * range;
        for (LivingEntity e : caster.level().getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(range),
                x -> x != caster && x.isAlive() && !x.isSpectator() && !SpellUtil.isAlly(caster, x))) {
            Vec3 to = e.position().add(0, e.getBbHeight() * .5, 0).subtract(eye);
            double d = to.length();
            if (d > range || d < .1) {
                continue;
            }
            double angle = Math.acos(Mth.clamp(to.dot(look) / d, -1, 1));
            if (angle > .15 + 1 / (d + 2) * .3 || !caster.hasLineOfSight(e)) {
                continue;
            }
            if (d * d < bestD) {
                bestD = d * d;
                best = e;
            }
        }
        return best;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (level instanceof ServerLevel server) {
            LivingEntity foe = looked(entity, 32);
            Vec3 at = foe != null ? foe.position() : SpellUtil.aimedSpot(level, entity, 20);
            AberrationScene.gaze(server, entity, this, foe, at, AberrationScene.GAZE_TIME + spellLevel * 10, getPower(spellLevel, entity));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
