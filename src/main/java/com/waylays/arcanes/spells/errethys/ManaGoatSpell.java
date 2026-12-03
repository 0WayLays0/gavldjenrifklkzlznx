package com.waylays.arcanes.spells.errethys;

import com.waylays.arcanes.entity.errethys.ManaGoat;
import com.waylays.arcanes.entity.errethys.ManaSummon;
import com.waylays.arcanes.registry.ModEntities;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * Mana Goat: a goat of mana that butts the caster's enemies and, from a few blocks away, charges them head down: a
 * blow half again as heavy that throws them far back.
 */
@AutoSpellConfig
public class ManaGoatSpell extends ManaSummonSpell {
    public ManaGoatSpell() {
        super("mana_goat", SpellRarity.RARE, 5, 30);
        this.manaCostPerLevel = 8;
        this.baseSpellPower = 4;
        this.spellPowerPerLevel = 1;
        this.castTime = 25;
        this.baseManaCost = 55;
    }

    @Override
    protected EntityType<? extends ManaSummon> summonType() {
        return ModEntities.MANA_GOAT.get();
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        List<MutableComponent> info = new ArrayList<>(super.getUniqueInfo(spellLevel, caster));
        info.add(Component.translatable("ui.arcanes_oublies.goat_ram", Utils.stringTruncation(ManaGoat.RAM_MIN, 0),
                Utils.stringTruncation(ManaGoat.RAM_MAX, 0), Utils.stringTruncation(ManaGoat.RAM_DAMAGE, 1)));
        return info;
    }

    /** 35 s at level 1, +5 s per level. */
    @Override
    public int getLifetime(int spellLevel) {
        return 600 + spellLevel * 100;
    }

    @Override
    public double getHealth(int spellLevel) {
        return 22;
    }
}
