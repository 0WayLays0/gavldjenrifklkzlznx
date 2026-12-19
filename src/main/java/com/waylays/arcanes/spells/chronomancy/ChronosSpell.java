package com.waylays.arcanes.spells.chronomancy;

import com.waylays.arcanes.entity.chronomancy.ChronomancyScene;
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

import java.util.List;
import java.util.Optional;

/**
 * Chronos: a dial of time drawn on the ground under the caster's target; inside it time flows far slower: foes are slowed
 * to a crawl (Slowness IV) and their reactions come late (Mining Fatigue III), what is thrown through it creeps.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class ChronosSpell extends ChronomancySpell {
    public ChronosSpell() {
        super("chronos", SpellRarity.UNCOMMON, 6, 18, SpellAnimations.TOUCH_GROUND_ANIMATION);
        this.manaCostPerLevel = 6;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 0;
        this.baseManaCost = 40;
    }

    public static float radius(int spellLevel) {
        return 4f + .4f * spellLevel;
    }

    public static int duration(int spellLevel) {
        return 120 + 20 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        ChronomancyScene.chronos(level, entity, this, SpellUtil.aimedSpot(level, entity, 24), radius(spellLevel), duration(spellLevel));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(radius(spellLevel), 1)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.chronomancy.chronos"));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.AMETHYST_BLOCK_CHIME);
    }
}
