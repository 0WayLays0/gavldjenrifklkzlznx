package com.waylays.arcanes.spells.nightmare;

import com.waylays.arcanes.entity.nightmare.NightmareScene;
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

/** Requiem of the Departed: a mass for the dead said over the ground: the longer foes stay in it the weaker they are, till its last bell throws them all out. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class RequiemOfTheDepartedSpell extends NightmareSpell {
    public RequiemOfTheDepartedSpell() {
        super("requiem_of_the_departed", SpellRarity.RARE, 6, 45, CastType.LONG, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 12;
        this.baseSpellPower = 10;
        this.spellPowerPerLevel = 2;
        this.castTime = 20;
        this.baseManaCost = 90;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        NightmareScene.requiem(level, entity, this, spellLevel, getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.nightmare.mass", Utils.stringTruncation(NightmareScene.REQUIEM_R, 1), Utils.timeFromTicks(NightmareScene.REQUIEM_LIFE, 1)),
                Component.translatable("ui.arcanes_oublies.nightmare.fades"),
                Component.translatable("ui.arcanes_oublies.nightmare.knell", Utils.stringTruncation(p * .9f, 1)));
    }
}
