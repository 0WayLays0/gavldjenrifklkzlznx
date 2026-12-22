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
 * Magnetic Pull: all the metal about the caster comes to them: what lies on the ground into their hands, carts along with it,
 * and foes in iron dragged to their feet, whatever they do to stand. Nothing happens to one who carries none.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class MagneticPullSpell extends MagnetSpell {
    public MagneticPullSpell() {
        super("magnetic_pull", SpellRarity.COMMON, 8, 12, CastType.INSTANT, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 5;
        this.baseSpellPower = 5;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 25;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        MagnetScene.pull(level, entity, this, spellLevel, getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(MagnetScene.pullRange(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.magnet.dragged", Utils.stringTruncation(p, 1)),
                Component.translatable("ui.arcanes_oublies.magnet.in_the_way", Utils.stringTruncation(p * .5f, 1)),
                Component.translatable("ui.arcanes_oublies.magnet.metal_only"));
    }
}
