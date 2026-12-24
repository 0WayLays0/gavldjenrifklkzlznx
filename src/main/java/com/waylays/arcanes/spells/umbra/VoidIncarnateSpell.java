package com.waylays.arcanes.spells.umbra;

import com.waylays.arcanes.entity.umbra.HollowScene;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/**
 * Void Incarnate, the school's other last word: the caster is no longer a body but a hole in the shape of one, cloaked, two
 * points of white for eyes, hanging in the air. What is shot at them meets nothing; blows do them half their harm. Cast
 * again to raise a hand: all those before it are smashed into their shadows at once.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class VoidIncarnateSpell extends UmbraSpell {
    /** How many times the hand can be raised. */
    public static final int GESTURES = 4;

    public VoidIncarnateSpell() {
        super("void_incarnate", SpellRarity.LEGENDARY, 5, 150, CastType.LONG, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 30;
        this.baseSpellPower = 9;
        this.spellPowerPerLevel = 2;
        this.castTime = 30;
        this.baseManaCost = 220;
    }

    public static int duration(int spellLevel) {
        return 360 + 60 * spellLevel;
    }

    /** What follows the first cast is done at once. */
    @Override
    public int getEffectiveCastTime(int spellLevel, @Nullable LivingEntity entity) {
        return entity instanceof ServerPlayer player && MagicData.getPlayerMagicData(player).getPlayerRecasts().hasRecastForSpell(getSpellId()) ? 0
                : super.getEffectiveCastTime(spellLevel, entity);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        HollowScene worn = HollowScene.on(entity, HollowScene.Kind.INCARNATE);
        if (worn != null) {
            worn.gesture(entity);
        } else {
            HollowScene.incarnate(level, entity, this, spellLevel, getPower(spellLevel, entity), duration(spellLevel));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, GESTURES, duration(spellLevel));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.umbra.hollow"),
                Component.translatable("ui.arcanes_oublies.umbra.gesture", GESTURES, HollowScene.GESTURE_MOST, Utils.stringTruncation(p, 1)));
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return Optional.of(SoundEvents.WARDEN_HEARTBEAT);
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
    }
}
