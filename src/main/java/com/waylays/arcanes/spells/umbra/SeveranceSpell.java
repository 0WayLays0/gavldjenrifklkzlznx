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
 * Severance: a line drawn through the world, thin as nothing, without a sound; then the world falls apart along it, and all
 * it went through is cut: walls do not stop it. Two more cuts can follow, each on another slant, the last the hardest.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class SeveranceSpell extends UmbraSpell {
    /** How many cuts, and how long after one another can follow. */
    public static final int CUTS = 3, AGAIN = 100;

    public SeveranceSpell() {
        super("severance", SpellRarity.LEGENDARY, 5, 10, CastType.INSTANT, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 20;
        this.spellPowerPerLevel = 5;
        this.castTime = 0;
        this.baseManaCost = 70;
    }

    public static float range(int spellLevel) {
        return 16 + 2 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        // The next cut of the same casting, while its line is still there
        HollowScene last = HollowScene.lastCut(entity);
        int which = last != null && last.state() < CUTS - 1 && last.age(0) <= AGAIN ? last.state() + 1 : 0;
        HollowScene.cut(level, entity, this, spellLevel, which, range(spellLevel), getPower(spellLevel, entity));
        if (which == 0) {
            openRecast(this, spellLevel, entity, castSource, playerMagicData, CUTS - 1, AGAIN);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(p, 1)),
                Component.translatable("ui.arcanes_oublies.umbra.cuts", CUTS, Utils.stringTruncation(p * HollowScene.LAST_CUT, 1)),
                Component.translatable("ui.arcanes_oublies.umbra.through_walls"),
                Component.translatable("ui.irons_spellbooks.distance", Utils.stringTruncation(range(spellLevel), 1)));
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
