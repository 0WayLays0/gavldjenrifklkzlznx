package com.waylays.arcanes.spells.obsidian;

import com.waylays.arcanes.entity.obsidian.ObsidianScene;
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
 * Obsidian Eruption: spikes of obsidian burst out of the ground under the caster's target into a cluster of sharp points, striking and throwing up everyone over them, slowing them.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class ObsidianEruptionSpell extends ObsidianSpell {
    public ObsidianEruptionSpell() {
        super("obsidian_eruption", SpellRarity.UNCOMMON, 5, 8, SpellAnimations.TOUCH_GROUND_ANIMATION);
        this.manaCostPerLevel = 6;
        this.baseSpellPower = 7;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
        this.baseManaCost = 30;
    }

    public static float radius(int spellLevel) {
        return 2.5f + .25f * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        Vec3 at = SpellUtil.aimedSpot(level, entity, 24);
        ObsidianScene.spawn(level, entity, this, ObsidianScene.Kind.ERUPTION, at, facing(entity), radius(spellLevel), ObsidianScene.ERUPTION_TIME,
                getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(radius(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.obsidian.slows", Utils.timeFromTicks(60, 1)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.BASALT_BREAK);
    }
}
