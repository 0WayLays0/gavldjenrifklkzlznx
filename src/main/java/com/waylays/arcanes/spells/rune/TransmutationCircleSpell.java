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
 * Transmutation Circle (alchemy): a circle of transmutation burns into the ground where the caster looks; the powers the
 * caster's foes carry inside it (strength, speed, regeneration...) are taken from them and pass to the caster, each one
 * paid for with two points of the caster's life. Foes inside are slowed.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class TransmutationCircleSpell extends RuneSpell {
    public TransmutationCircleSpell() {
        super("transmutation_circle", SpellRarity.EPIC, 3, 45, CastType.INSTANT, SpellAnimations.TOUCH_GROUND_ANIMATION);
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 0;
        this.baseManaCost = 55;
    }

    @Override
    public RuneCategory category() {
        return RuneCategory.ALCHEMY;
    }

    private static int duration(int spellLevel) {
        return 160 + 40 * spellLevel;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(RuneArt.TRANSMUTE_R, 1)),
                Component.translatable("ui.irons_spellbooks.effect_length", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.rune.transmute_price"));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.ENCHANTMENT_TABLE_USE);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        Vec3 at = SpellUtil.aimedGround(level, entity, 16);
        RuneArt.spawn(level, entity, this, RuneArt.Kind.TRANSMUTE, at, direction(entity.getYRot()), RuneArt.TRANSMUTE_R, duration(spellLevel), 1);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
