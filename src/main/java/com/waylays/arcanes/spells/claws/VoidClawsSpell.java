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
 * Void Claws: the caster gathers a great deal of magic and calls up five giant claws round them; they converge all at once on the spot aimed at and burst there in a huge discharge of energy, striking, throwing back and poisoning everyone round it.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class VoidClawsSpell extends ClawSpell {
    public VoidClawsSpell() {
        super("void_claws", SpellRarity.LEGENDARY, 3, 70, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 20;
        this.baseSpellPower = 20;
        this.spellPowerPerLevel = 5;
        this.castTime = 0;
        this.baseManaCost = 120;
    }

    public static float radius(int spellLevel) {
        return ClawScene.VOID_R + .5f * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        Vec3 target = SpellUtil.aimedSpot(level, entity, 26).add(0, 1, 0);
        ClawScene.spawn(level, entity, this, ClawScene.Kind.VOID, entity.position(), target.subtract(entity.position()), radius(spellLevel),
                ClawScene.VOID_GATHER + ClawScene.VOID_CONVERGE + ClawScene.VOID_AFTER, getPower(spellLevel, entity), 5);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(radius(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.claws.converge", Utils.timeFromTicks(ClawScene.VOID_GATHER + ClawScene.VOID_CONVERGE, 1)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.WARDEN_SONIC_CHARGE);
    }
}
