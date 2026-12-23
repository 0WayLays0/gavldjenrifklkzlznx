package com.waylays.arcanes.spells.teleport;

import com.waylays.arcanes.entity.teleport.TeleportScene;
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

/** Reaching Hand: the caster's arm goes into a small gate and comes out beside a foe, whom it drags back through. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class ReachingHandSpell extends NightmareSpell {
    public ReachingHandSpell() {
        super(ModSchools.TELEPORT_RESOURCE, "reaching_hand", SpellRarity.UNCOMMON, 8, 14, CastType.INSTANT, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 6;
        this.baseSpellPower = 9;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 35;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (TeleportScene.hand(level, entity, this, spellLevel, getPower(spellLevel, entity)) == null) {
            tell(entity, "ui.arcanes_oublies.teleport.no_one");
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.teleport.hand", Utils.stringTruncation(p * .9f, 1)),
                Component.translatable("ui.arcanes_oublies.teleport.hand_far", Utils.stringTruncation(TeleportScene.HAND_FAR, 1)));
    }
}
