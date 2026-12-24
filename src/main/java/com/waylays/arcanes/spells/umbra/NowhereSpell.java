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
 * Nowhere: the caster is not. Nothing sees them, nothing touches them, they go fast; to their own eyes the world is pale and
 * empty, and only what lives is left in it, black. Only their shadow stays on the ground, for those who look. Cast again
 * (or strike) to be: the place they take back throws off whoever stands there.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class NowhereSpell extends UmbraSpell {
    public NowhereSpell() {
        super("nowhere", SpellRarity.LEGENDARY, 5, 14, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 24;
        this.spellPowerPerLevel = 6;
        this.castTime = 0;
        this.baseManaCost = 90;
    }

    public static int duration(int spellLevel) {
        return 60 + 12 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        HollowScene gone = HollowScene.on(entity, HollowScene.Kind.NOWHERE);
        if (gone != null) {
            gone.takeBack(entity);
        } else {
            HollowScene.leave(level, entity, this, spellLevel, duration(spellLevel), getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, duration(spellLevel) + 2);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.umbra.not_there"),
                Component.translatable("ui.arcanes_oublies.umbra.taken_back", Utils.stringTruncation(getPower(spellLevel, caster), 1), Utils.stringTruncation(HollowScene.TAKEN_BACK, 1)));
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
