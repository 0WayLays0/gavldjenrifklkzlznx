package com.waylays.arcanes.spells.illusion;

import com.waylays.arcanes.entity.illusion.IllusionScene;
import com.waylays.arcanes.registry.ModSounds;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Vanishing Act: the caster is no longer seen, not their armour nor what they hold, nor heard walking; what was after them
 * loses them. They are still there: a blow, or a spell that hurts, and they are seen again. Cast again to come back.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class VanishingActSpell extends IllusionSpell {
    public VanishingActSpell() {
        super("vanishing_act", SpellRarity.RARE, 6, 30, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 8;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 0;
        this.baseManaCost = 60;
    }

    public static int duration(int spellLevel) {
        return 160 + 40 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        IllusionScene veil = IllusionScene.of(entity, IllusionScene.Kind.VEIL, 4);
        if (veil != null) {
            veil.end();
        } else if (!recasting(this, entity)) {
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), ModSounds.ILLUSION_VANISH.get(), SoundSource.PLAYERS, 1, 1);
            IllusionScene.veil(level, entity, this, spellLevel, duration(spellLevel));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, duration(spellLevel));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.illusion.unseen"),
                Component.translatable("ui.arcanes_oublies.illusion.loses"),
                Component.translatable("ui.arcanes_oublies.illusion.given_away"),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.illusion.again_back"));
    }
}
