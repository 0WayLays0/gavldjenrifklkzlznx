package com.waylays.arcanes.spells.polluted;

import com.waylays.arcanes.entity.polluted.PollutedScene;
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
 * Red Miasma: the lasting one. A cloud of thick black and crimson smoke billows out where the caster aims and stays:
 * everyone in it breathes it (poison, nausea, slowness the longer they stay), and now and then red lightning out of it
 * strikes one of them.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class RedMiasmaSpell extends PollutedSpell {
    public RedMiasmaSpell() {
        super("red_miasma", SpellRarity.UNCOMMON, 5, 18, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 5;
        this.baseSpellPower = 4;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 35;
    }

    public static float radius(int spellLevel) {
        return 4 + .5f * spellLevel;
    }

    public static int duration(int spellLevel) {
        return 160 + 20 * spellLevel;
    }

    /** Poison II from level 4. */
    public static int poison(int spellLevel) {
        return spellLevel >= 4 ? 1 : 0;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.polluted.strike", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(radius(spellLevel), 1)),
                Component.translatable("ui.irons_spellbooks.effect_length", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.polluted.poison", poison(spellLevel) + 1));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.BLAZE_SHOOT);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        Vec3 at = SpellUtil.aimedGround(level, entity, 24);
        PollutedScene.spawn(level, entity, this, PollutedScene.Kind.MIASMA, at, radius(spellLevel), duration(spellLevel), getPower(spellLevel, entity),
                poison(spellLevel));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
