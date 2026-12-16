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
 * Circle of Torment: obsidian spikes rise in a circle round the caster, then close in on the middle, pulling the foes caught inside along with them, until the ring is a cage of crystal that holds them and bites them every second. The caster is not held.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class TormentCircleSpell extends ObsidianSpell {
    public TormentCircleSpell() {
        super("torment_circle", SpellRarity.EPIC, 3, 35, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 15;
        this.baseSpellPower = 3;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 70;
    }

    public static int duration(int spellLevel) {
        return ObsidianScene.TORMENT_CLOSE + 60 + 20 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        ObsidianScene.spawn(level, entity, this, ObsidianScene.Kind.TORMENT, entity.position(), facing(entity), ObsidianScene.TORMENT_OPEN,
                duration(spellLevel), getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.obsidian.bites", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(ObsidianScene.TORMENT_OPEN, 1)),
                Component.translatable("ui.arcanes_oublies.obsidian.closes", Utils.timeFromTicks(ObsidianScene.TORMENT_CLOSE, 1)),
                Component.translatable("ui.irons_spellbooks.effect_length", Utils.timeFromTicks(duration(spellLevel), 1)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.BASALT_BREAK);
    }
}
