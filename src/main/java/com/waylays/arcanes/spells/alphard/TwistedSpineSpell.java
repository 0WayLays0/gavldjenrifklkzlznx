package com.waylays.arcanes.spells.alphard;

import com.waylays.arcanes.entity.alphard.AlphardScene;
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
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Twisted Spine, two forms. Crouching: a bone spine bursts up from the ground under the foe Hydra looks at (or where
 * they point), throwing them up. Standing: the spine is torn out and thrown as an organic lance that goes through the
 * foes in its way (two, three at level 3, four at level 6) and sticks in the wall it meets.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class TwistedSpineSpell extends AlphardSpell {
    public TwistedSpineSpell() {
        super("twisted_spine", SpellRarity.COMMON, 6, 6, CastType.INSTANT, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 5;
        this.baseSpellPower = 6;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
        this.baseManaCost = 25;
    }

    /** Whether this cast bursts from the ground (crouching; a creature does it to a foe close by). */
    public static boolean fromGround(LivingEntity caster) {
        if (caster instanceof Mob mob) {
            return mob.getTarget() != null && mob.distanceTo(mob.getTarget()) < 6;
        }
        return caster.isShiftKeyDown();
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        float power = getPower(spellLevel, entity);
        if (fromGround(entity)) {
            Vec3 at = SpellUtil.aimedSpot(level, entity, 20);
            if (entity instanceof Mob mob && mob.getTarget() != null) {
                at = SpellUtil.groundAt(level, mob.getTarget().position(), 3, 1);
            }
            AlphardScene.spawn(level, entity, this, spellLevel, AlphardScene.Kind.SPINE, at, new Vec3(0, 1, 0), AlphardScene.SPINE_R,
                    AlphardScene.SPINE_DELAY + AlphardScene.SPINE_STAND, power);
        } else {
            Vec3 look = entity.getLookAngle();
            if (entity instanceof Mob mob && mob.getTarget() != null) {
                look = mob.getTarget().getEyePosition().subtract(entity.getEyePosition()).normalize();
            }
            Vec3 from = entity.getEyePosition().add(0, -.25, 0).add(look.scale(.8));
            AlphardScene.spawn(level, entity, this, spellLevel, AlphardScene.Kind.SPEAR, from, look, 1, AlphardScene.SPEAR_LIFE, power * .9f);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.arcanes_oublies.alphard.spine", 2 + spellLevel / 3));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.BONE_BLOCK_BREAK);
    }
}
