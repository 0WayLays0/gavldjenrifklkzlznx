package com.waylays.arcanes.spells.magnet;

import com.waylays.arcanes.entity.magnet.MagnetScene;
import com.waylays.arcanes.spells.SpellUtil;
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
 * Magnetic Chains: chains of iron come out of the ground about a foe and close on them: they can neither walk, jump nor fly.
 * Cast again to draw the chains tight and haul them to the caster's feet.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class MagneticChainsSpell extends MagnetSpell {
    public MagneticChainsSpell() {
        super("magnetic_chains", SpellRarity.UNCOMMON, 8, 24, CastType.INSTANT, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 8;
        this.baseSpellPower = 7;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 50;
    }

    public static final float RANGE = 24;

    public static int duration(int spellLevel) {
        return 80 + 10 * spellLevel;
    }

    /** Someone to chain; and, once chained, not before the chains have closed. */
    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        MagnetScene chains = MagnetScene.of(entity, MagnetScene.Kind.CHAINS);
        if (chains != null) {
            return chains.age(0) >= MagnetScene.CHAINS_CLOSE;
        }
        if (SpellUtil.aimedEnemy(level, entity, RANGE) == null) {
            tell(entity, "ui.arcanes_oublies.magnet.no_foe");
            return false;
        }
        return true;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        MagnetScene chains = MagnetScene.of(entity, MagnetScene.Kind.CHAINS);
        LivingEntity foe = chains != null ? null : SpellUtil.aimedEnemy(level, entity, RANGE);
        if (chains != null) {
            chains.haul();
        } else if (foe != null) {
            MagnetScene.chains(level, entity, this, spellLevel, foe, duration(spellLevel), getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, 1, duration(spellLevel));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(p * .6f, 1)),
                Component.translatable("ui.arcanes_oublies.magnet.held", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.magnet.hauled", Utils.stringTruncation(p * 1.1f, 1), Utils.stringTruncation(p * 1.6f, 1)));
    }
}
