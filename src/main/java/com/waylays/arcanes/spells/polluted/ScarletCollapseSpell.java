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
 * Scarlet Collapse: the devastating one. A seed of red mana is cast where the caster aims; for three seconds it draws
 * the smoke and everyone round it in, lightning crawling over it, then it bursts: everyone within is struck hard (less
 * at the edge), thrown out, poisoned, sickened and slowed, and a miasma is left where it was.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class ScarletCollapseSpell extends PollutedSpell {
    public ScarletCollapseSpell() {
        super("scarlet_collapse", SpellRarity.LEGENDARY, 3, 75, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 20;
        this.baseSpellPower = 16;
        this.spellPowerPerLevel = 4;
        this.castTime = 0;
        this.baseManaCost = 120;
    }

    public static float radius(int spellLevel) {
        return 8 + spellLevel;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(radius(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.polluted.gathers", Utils.timeFromTicks(PollutedScene.COLLAPSE_GATHER, 1)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.BEACON_DEACTIVATE);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        Vec3 at = SpellUtil.aimedGround(level, entity, 28);
        PollutedScene.spawn(level, entity, this, PollutedScene.Kind.COLLAPSE, at, radius(spellLevel),
                PollutedScene.COLLAPSE_GATHER + PollutedScene.COLLAPSE_AFTER, getPower(spellLevel, entity), 0);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
