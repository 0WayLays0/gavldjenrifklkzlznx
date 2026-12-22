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
 * Shrapnel: a cone of iron splinters flung the way the caster looks. They stay in whatever stopped them: cast again, and all of
 * them come back through whoever stands between. Whoever they touch is magnetised.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class ShrapnelSpell extends MagnetSpell {
    public ShrapnelSpell() {
        super("shrapnel", SpellRarity.COMMON, 10, 9, CastType.INSTANT, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 5;
        this.baseSpellPower = 6;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 30;
    }

    /** Not back before they have left. */
    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        MagnetScene shards = MagnetScene.of(entity, MagnetScene.Kind.SHRAPNEL);
        return shards == null || shards.age(0) >= 6;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        MagnetScene shards = MagnetScene.of(entity, MagnetScene.Kind.SHRAPNEL);
        if (shards != null) {
            shards.recall();
        } else {
            MagnetScene.shrapnel(level, entity, this, spellLevel, entity.getLookAngle(), getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, 1, MagnetScene.SHARDS_WAIT);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.magnet.splinters", MagnetScene.shards(spellLevel), Utils.stringTruncation(p * .25f, 1)),
                Component.translatable("ui.arcanes_oublies.magnet.called_back", Utils.stringTruncation(p * .15f, 1)),
                Component.translatable("ui.arcanes_oublies.magnet.magnetises"));
    }
}
