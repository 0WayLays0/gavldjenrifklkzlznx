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

/** Abyss of a Thousand Shadows: the ground becomes a pit without a floor; wide, it hampers all on it; cast again, it gathers under one and holds them, or spreads again. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class AbyssOfAThousandShadowsSpell extends NightmareSpell {
    public AbyssOfAThousandShadowsSpell() {
        super("abyss_of_a_thousand_shadows", SpellRarity.RARE, 6, 32, CastType.INSTANT, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 12;
        this.baseSpellPower = 9;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
        this.baseManaCost = 80;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        NightmareScene pit = NightmareScene.of(entity, NightmareScene.Kind.ABYSS);
        if (pit != null) {
            pit.narrow(entity);
        } else {
            NightmareScene.abyss(level, entity, this, spellLevel, getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, NightmareScene.ABYSS_TURNS, NightmareScene.ABYSS_LIFE);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.nightmare.pit", Utils.stringTruncation(NightmareScene.ABYSS_WIDE, 1), Utils.timeFromTicks(NightmareScene.ABYSS_LIFE, 1)),
                Component.translatable("ui.arcanes_oublies.nightmare.gives_way", Utils.stringTruncation(p * .24f, 1), Utils.stringTruncation(p * .42f, 1)),
                Component.translatable("ui.arcanes_oublies.nightmare.narrow"));
    }
}
