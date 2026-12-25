package com.waylays.arcanes.spells.frost;

import com.waylays.arcanes.entity.frost.FrostScene;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.spells.nightmare.NightmareSpell;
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

/** Hexagonal Seed: a crystal on a foe that shows them, lays them open, grows, and is harvested. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class HexagonalSeedSpell extends NightmareSpell {
    public HexagonalSeedSpell() {
        super(ModSchools.FROST_RESOURCE, "hexagonal_seed", SpellRarity.UNCOMMON, 6, 18, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 5;
        this.baseSpellPower = 8;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 55;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        FrostScene s = FrostScene.of(entity, FrostScene.Kind.SEED);
        if (s != null && s.state() == 0 && s.count() > 0) {
            s.burst();
        } else if (FrostScene.seed(entity, this, getPower(spellLevel, entity)) != null) {
            openRecast(this, spellLevel, entity, castSource, playerMagicData, 1, FrostScene.SEED_LIFE);
        } else {
            tell(entity, "ui.arcanes_oublies.teleport.no_one");
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.frost.facets", Utils.stringTruncation(p * .42f, 1), FrostScene.FACETS),
                Component.translatable("ui.arcanes_oublies.frost.feeds", Utils.timeFromTicks(FrostScene.SEED_GROWS, 1)),
                Component.translatable("ui.arcanes_oublies.frost.bares", Math.round(FrostScene.SEED_BARES * 100)),
                Component.translatable("ui.arcanes_oublies.frost.again_burst", FrostScene.SEED_MANA),
                Component.translatable("ui.arcanes_oublies.frost.blooms", FrostScene.FACETS, Utils.timeFromTicks(FrostScene.SEED_HOLDS, 1)),
                Component.translatable("ui.arcanes_oublies.frost.leaps"));
    }
}
