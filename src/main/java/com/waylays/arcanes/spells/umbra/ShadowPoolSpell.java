package com.waylays.arcanes.spells.umbra;

import com.waylays.arcanes.entity.umbra.ShadeScene;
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
 * Shadow Pool: the caster spills on the ground, no more than a pool of black with two points of white in it. So they run, faster
 * than anyone on foot, over the land and up walls; nothing touches them; those they go under are taken by the ankles, and what
 * they leave smeared behind them holds the feet of whoever steps in it. Cast again to get up, and throw off all those there.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class ShadowPoolSpell extends UmbraSpell {
    public ShadowPoolSpell() {
        super("shadow_pool", SpellRarity.LEGENDARY, 5, 8, CastType.INSTANT, SpellAnimations.TOUCH_GROUND_ANIMATION);
        this.manaCostPerLevel = 8;
        this.baseSpellPower = 14;
        this.spellPowerPerLevel = 4;
        this.castTime = 0;
        this.baseManaCost = 60;
    }

    public static int duration(int spellLevel) {
        return 130 + 30 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        ShadeScene there = ShadeScene.of(entity, ShadeScene.Kind.POOL);
        if (there != null) {
            there.rise(entity);
        } else {
            ShadeScene.pool(level, entity, this, spellLevel, duration(spellLevel), getPower(spellLevel, entity), false);
            openRecast(this, spellLevel, entity, castSource, playerMagicData, duration(spellLevel));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.umbra.spilt"),
                Component.translatable("ui.arcanes_oublies.umbra.under", Utils.stringTruncation(p * .5f, 1)),
                Component.translatable("ui.arcanes_oublies.umbra.rises", Utils.stringTruncation(p, 1), Utils.stringTruncation(ShadeScene.RISEN, 1)));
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
