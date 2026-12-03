package com.waylays.arcanes.spells.errethys;

import com.waylays.arcanes.entity.errethys.ManaSheep;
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
 * Mana Sheep: a woolly decoy of mana that stays by the caster and, with its bleats, turns the monsters around that go
 * for the caster (or their creatures) on itself. It never fights, but it takes a beating.
 */
@AutoSpellConfig
public class ManaSheepSpell extends ManaSummonSpell {
    public ManaSheepSpell() {
        super("mana_sheep", SpellRarity.UNCOMMON, 5, 35);
        this.manaCostPerLevel = 6;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 20;
        this.baseManaCost = 45;
    }

    @Override
    protected EntityType<? extends ManaSummon> summonType() {
        return ModEntities.MANA_SHEEP.get();
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(getLifetime(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.sheep_taunt", Utils.stringTruncation(ManaSheep.TAUNT_RANGE, 0)),
                Component.translatable("ui.irons_spellbooks.hp", (int) getHealth(spellLevel))
        );
    }

    /** 30 s at level 1, +5 s per level. */
    @Override
    public int getLifetime(int spellLevel) {
        return 500 + spellLevel * 100;
    }

    @Override
    public double getHealth(int spellLevel) {
        return 24 + spellLevel * 6;
    }
}
