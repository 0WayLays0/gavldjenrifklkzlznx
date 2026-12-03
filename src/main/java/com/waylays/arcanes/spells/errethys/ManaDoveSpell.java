package com.waylays.arcanes.spells.errethys;

import com.waylays.arcanes.entity.errethys.ManaDove;
import com.waylays.arcanes.entity.errethys.ManaSummon;
import com.waylays.arcanes.registry.ModEntities;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/**
 * Mana Dove: a dove of mana that wheels above the caster and, every eight seconds, washes every harmful effect off them
 * (them only). It never fights.
 */
@AutoSpellConfig
public class ManaDoveSpell extends ManaSummonSpell {
    public ManaDoveSpell() {
        super("mana_dove", SpellRarity.UNCOMMON, 5, 40);
        this.manaCostPerLevel = 8;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 20;
        this.baseManaCost = 50;
    }

    @Override
    protected EntityType<? extends ManaSummon> summonType() {
        return ModEntities.MANA_DOVE.get();
    }

    @Override
    protected boolean airborne() {
        return true;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(getLifetime(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.cleanses_summoner", Utils.timeFromTicks(ManaDove.CLEANSE_EVERY, 1)),
                Component.translatable("ui.irons_spellbooks.hp", (int) getHealth(spellLevel))
        );
    }

    /** 40 s at level 1, +20 s per level. */
    @Override
    public int getLifetime(int spellLevel) {
        return 400 + spellLevel * 400;
    }

    @Override
    public double getHealth(int spellLevel) {
        return 6;
    }
}
