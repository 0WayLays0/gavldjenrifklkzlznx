package com.waylays.arcanes.spells.claws;

import com.waylays.arcanes.entity.claws.ClawScene;
import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Judgment Claw: a huge spectral claw appears in the air over the spot the caster aims at, hangs there a moment, then slams down; its impact bursts in red and green energy, striking, throwing up and poisoning everyone round it.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class JudgmentClawSpell extends ClawSpell {
    public JudgmentClawSpell() {
        super("judgment_claw", SpellRarity.RARE, 5, 18, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 8;
        this.baseSpellPower = 10;
        this.spellPowerPerLevel = 3;
        this.castTime = 0;
        this.baseManaCost = 60;
    }

    public static float radius(int spellLevel) {
        return ClawScene.JUDGMENT_R + .25f * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        Vec3 at = SpellUtil.aimedSpot(level, entity, 28);
        ClawScene.spawn(level, entity, this, ClawScene.Kind.JUDGMENT, at, facing(entity), radius(spellLevel),
                ClawScene.JUDGMENT_HANG + ClawScene.JUDGMENT_FALL + ClawScene.JUDGMENT_AFTER, getPower(spellLevel, entity), 3);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(radius(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.claws.falls", Utils.timeFromTicks(ClawScene.JUDGMENT_HANG + ClawScene.JUDGMENT_FALL, 1)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.WARDEN_SONIC_CHARGE);
    }
}
