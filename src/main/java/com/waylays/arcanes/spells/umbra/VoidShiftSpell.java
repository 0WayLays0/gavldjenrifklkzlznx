package com.waylays.arcanes.spells.umbra;

import com.waylays.arcanes.entity.umbra.ReflectScene;
import io.redspace.ironsspellbooks.api.magic.MagicData;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/**
 * Void Shift: the distance between the caster and where they look folds away: one step, and they are there. A black
 * doorway stays at each end, and they are one: whoever goes in at one comes out at the other, foes facing the wrong way.
 * For as long as it lasts, no way leads to the caster: foes who come near them go by, shots turn aside. Cast again to be
 * back where they came from.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class VoidShiftSpell extends UmbraSpell {
    public VoidShiftSpell() {
        super("void_shift", SpellRarity.EPIC, 5, 28, CastType.INSTANT, SpellAnimations.ANIMATION_INSTANT_CAST);
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 18;
        this.spellPowerPerLevel = 3;
        this.castTime = 0;
        this.baseManaCost = 90;
    }

    public static int duration(int spellLevel) {
        return 240 + 20 * spellLevel;
    }

    /** How long a distance it folds. */
    public float range(int spellLevel, LivingEntity caster) {
        return Math.min(60, getPower(spellLevel, caster));
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        ReflectScene open = ReflectScene.foldOf(entity);
        if (open != null) {
            open.goBack(entity);
        } else if (ReflectScene.fold(level, entity, this, spellLevel, range(spellLevel, entity), duration(spellLevel)) != null) {
            openRecast(this, spellLevel, entity, castSource, playerMagicData, duration(spellLevel) + 5);
        } else if (entity instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable("ui.arcanes_oublies.umbra.no_way"), true);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.umbra.folds", Utils.stringTruncation(range(spellLevel, caster), 1)),
                Component.translatable("ui.arcanes_oublies.umbra.misleads", Utils.stringTruncation(ReflectScene.FIELD, 1)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.umbra.again_back"));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
    }
}
