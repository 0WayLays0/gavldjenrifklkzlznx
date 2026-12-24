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
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/**
 * The Other: a black shape stands behind the caster, taller than they are, cloaked, two points of white for eyes; they do not
 * change. It does in their stead: whom they strike it strikes too; cast again, it holds out a hand, and those before them are
 * lifted by the throat; once more, it closes its fist, and they are dashed down. Creatures run from it.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class TheOtherSpell extends UmbraSpell {
    /** How many times it can be told what to do. */
    public static final int ORDERS = 8;

    public TheOtherSpell() {
        super("the_other", SpellRarity.LEGENDARY, 5, 60, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 30;
        this.baseSpellPower = 24;
        this.spellPowerPerLevel = 6;
        this.castTime = 0;
        this.baseManaCost = 220;
    }

    public static int duration(int spellLevel) {
        return 600 + 100 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        HollowScene there = HollowScene.on(entity, HollowScene.Kind.OTHER);
        if (there == null) {
            HollowScene.other(level, entity, this, spellLevel, duration(spellLevel), getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, ORDERS, duration(spellLevel));
        } else if (there.state() == 2) {
            there.crush(entity);
        } else {
            there.grip(entity);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.umbra.with_yours", Utils.stringTruncation(p * HollowScene.WITH_THEIRS, 1)),
                Component.translatable("ui.arcanes_oublies.umbra.lifts", HollowScene.OTHER_MOST),
                Component.translatable("ui.arcanes_oublies.umbra.crushes", Utils.stringTruncation(p * HollowScene.CRUSHES, 1)));
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return Optional.empty();
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
    }
}
