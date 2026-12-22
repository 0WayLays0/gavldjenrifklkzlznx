package com.waylays.arcanes.spells.umbra;

import com.waylays.arcanes.entity.umbra.ReflectScene;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/**
 * Void Grasp: black arms burst out of the ground, the walls and the ceiling where the caster looks. They seize foes and
 * whatever lies about, hold them in the air and crush them. Cast again: they carry all they hold where the caster looks,
 * and dash them down there. Left alone, they throw what they have picked up to the caster.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class VoidGraspSpell extends UmbraSpell {
    public static final float RANGE = 26;

    public VoidGraspSpell() {
        super("void_grasp", SpellRarity.RARE, 5, 22, CastType.INSTANT, SpellAnimations.TOUCH_GROUND_ANIMATION);
        this.manaCostPerLevel = 12;
        this.baseSpellPower = 8;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
        this.baseManaCost = 80;
    }

    public static int duration(int spellLevel) {
        return 90 + 10 * spellLevel;
    }

    public static float radius(int spellLevel) {
        return 4.5f + .3f * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        ReflectScene out = ReflectScene.graspOf(entity);
        if (out != null) {
            out.carry(entity);
        } else {
            ReflectScene.grasp(level, entity, this, spellLevel, SpellUtil.aimedSpot(level, entity, RANGE), radius(spellLevel), duration(spellLevel), getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, duration(spellLevel) + 5);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.umbra.grasps", ReflectScene.most(spellLevel), Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.umbra.dashes", Utils.stringTruncation(p, 1)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(radius(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.umbra.again_carry"));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
    }
}
