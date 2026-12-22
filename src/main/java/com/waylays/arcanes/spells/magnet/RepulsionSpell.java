package com.waylays.arcanes.spells.magnet;

import com.waylays.arcanes.entity.magnet.MagnetScene;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Repulsion: the field turned round: all the metal before the caster is thrown away from them, foes in iron with it (and into
 * a wall, if one is there), and arrows go back where the caster looks.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class RepulsionSpell extends MagnetSpell {
    public RepulsionSpell() {
        super("repulsion", SpellRarity.COMMON, 8, 14, CastType.INSTANT, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 5;
        this.baseSpellPower = 6;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 30;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        MagnetScene.push(level, entity, this, spellLevel, getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(p * .8f, 1)),
                Component.translatable("ui.arcanes_oublies.magnet.slammed", Utils.stringTruncation(p * 1.2f, 1)),
                Component.translatable("ui.arcanes_oublies.magnet.in_the_way", Utils.stringTruncation(p * .7f, 1)),
                Component.translatable("ui.arcanes_oublies.magnet.arrows_back"),
                Component.translatable("ui.arcanes_oublies.magnet.metal_only"));
    }
}
