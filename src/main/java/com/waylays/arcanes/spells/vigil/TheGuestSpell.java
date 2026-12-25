package com.waylays.arcanes.spells.vigil;

import com.waylays.arcanes.entity.vigil.VigilScene;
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

/** The Guest: a dead one does once more what they knew how to do. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class TheGuestSpell extends NightmareSpell {
    public TheGuestSpell() {
        super(ModSchools.VIGIL_RESOURCE, "the_guest", SpellRarity.RARE, 4, 45, CastType.INSTANT, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 5;
        this.baseSpellPower = 5;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 70;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (VigilScene.guest(entity, this, getPower(spellLevel, entity)) == null) {
            tell(entity, "ui.arcanes_oublies.vigil.no_trace");
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.vigil.guest", Utils.timeFromTicks(VigilScene.GUEST_LIFE, 1)),
                Component.translatable("ui.arcanes_oublies.vigil.guest_does"),
                Component.translatable("ui.arcanes_oublies.vigil.spends"));
    }
}
