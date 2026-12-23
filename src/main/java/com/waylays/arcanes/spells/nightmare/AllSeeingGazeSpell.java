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

/** All-Seeing Gaze: eyes open all about the caster, more and more of them: they see what hides, what is invisible, traps and chests, further and further; so many that it makes one sick. Cast again to shut them. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class AllSeeingGazeSpell extends NightmareSpell {
    public AllSeeingGazeSpell() {
        super("all_seeing_gaze", SpellRarity.RARE, 4, 60, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 4;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 60;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        NightmareScene eyes = NightmareScene.of(entity, NightmareScene.Kind.GAZE);
        if (eyes != null) {
            eyes.shut();
        } else {
            NightmareScene.gaze(level, entity, this, spellLevel, getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, 1, NightmareScene.GAZE_LIFE);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.nightmare.eyes", NightmareScene.GAZE_MOST),
                Component.translatable("ui.arcanes_oublies.nightmare.finds"),
                Component.translatable("ui.arcanes_oublies.nightmare.too_many"),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(NightmareScene.GAZE_LIFE, 1)));
    }
}
