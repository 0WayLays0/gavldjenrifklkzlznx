package com.waylays.arcanes.spells.rune;

import com.waylays.arcanes.ArcanesConfig;
import com.waylays.arcanes.entity.rune.RuneArt;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Philosopher's Rune (alchemy): for the experience levels it takes, the ally the caster looks at (or the caster) is made
 * whole: healed in full, cleansed, and for a minute kept from dying once. It also takes some of the caster's maximum
 * health, for an hour (ArcanesConfig, rune_alchemy).
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class PhilosophersRuneSpell extends RuneSpell {
    public PhilosophersRuneSpell() {
        super("philosophers_rune", SpellRarity.LEGENDARY, 1, 300, CastType.INSTANT, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 0;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 0;
        this.baseManaCost = 80;
    }

    @Override
    public RuneCategory category() {
        return RuneCategory.ALCHEMY;
    }

    /** How long its bearer is kept from dying. */
    public static final int WARD_TIME = 1200;

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.rune.philosopher_levels", ArcanesConfig.philosopherLevels()),
                Component.translatable("ui.arcanes_oublies.rune.philosopher_ward", Utils.timeFromTicks(WARD_TIME, 1)),
                Component.translatable("ui.arcanes_oublies.rune.philosopher_price", ArcanesConfig.philosopherHealthLoss() / 2f,
                        ArcanesConfig.philosopherHours()));
    }

    private static boolean pays(LivingEntity entity) {
        return entity instanceof net.minecraft.world.entity.player.Player p && !p.getAbilities().instabuild;
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        if (pays(entity) && ((net.minecraft.world.entity.player.Player) entity).experienceLevel < ArcanesConfig.philosopherLevels()) {
            refuse(entity, "levels", ArcanesConfig.philosopherLevels());
            return false;
        }
        return true;
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.TOTEM_USE);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        LivingEntity ally = aimedAlly(entity, 16);
        LivingEntity target = ally != null ? ally : entity;
        if (pays(entity)) {
            ((net.minecraft.world.entity.player.Player) entity).giveExperienceLevels(-ArcanesConfig.philosopherLevels());
            if (entity instanceof ServerPlayer p) {
                RuneDebts.charge(p, "philosophers_rune", ArcanesConfig.philosopherHealthLoss(), ArcanesConfig.philosopherHours(), 0);
            }
        }
        target.setHealth(target.getMaxHealth());
        EquivalentExchangeSpell.cleanse(target);
        target.getPersistentData().putLong(RuneDebts.WARD, level.getGameTime() + WARD_TIME);
        RuneArt.spawn(level, entity, this, RuneArt.Kind.PHILOSOPHER, target.position(), direction(entity.getYRot()), 1, 60, 1).setTarget(target);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
