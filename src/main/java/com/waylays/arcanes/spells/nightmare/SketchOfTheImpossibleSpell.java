package com.waylays.arcanes.spells.nightmare;

import com.waylays.arcanes.entity.nightmare.NightmareScene;
import com.waylays.arcanes.entity.nightmare.SketchForm;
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

/** Sketch of the Impossible: lines of light drawn in the air that grow solid: swords, a shield, a platform or a wall, chosen by casting crouched. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class SketchOfTheImpossibleSpell extends NightmareSpell {
    public SketchOfTheImpossibleSpell() {
        super("sketch_of_the_impossible", SpellRarity.UNCOMMON, 8, 12, CastType.INSTANT, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 5;
        this.baseSpellPower = 10;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 30;
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        return !choose(entity, "sketch", SketchForm.values().length, "ui.arcanes_oublies.nightmare.form") && super.checkPreCastConditions(level, spellLevel, entity, playerMagicData);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        SketchForm form = SketchForm.of(chosen(entity, "sketch", SketchForm.values().length));
        if (castSource.consumesMana() && playerMagicData != null) {
            playerMagicData.addMana(-Math.min(playerMagicData.getMana(), form.mana));
        }
        NightmareScene.sketch(level, entity, this, spellLevel, getPower(spellLevel, entity), form);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.nightmare.swords", NightmareScene.SWORDS, Utils.stringTruncation(p * .55f, 1)),
                Component.translatable("ui.arcanes_oublies.nightmare.shield", Utils.stringTruncation(p * 4, 1)),
                Component.translatable("ui.arcanes_oublies.nightmare.stands", Utils.timeFromTicks(NightmareScene.SKETCH_STANDS, 1)),
                Component.translatable("ui.arcanes_oublies.nightmare.choose"));
    }
}
