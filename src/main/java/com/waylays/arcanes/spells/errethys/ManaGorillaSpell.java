package com.waylays.arcanes.spells.errethys;

import com.waylays.arcanes.entity.errethys.ManaGorilla;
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
 * Mana Gorilla: a great ape of mana that takes the blows meant for the caster and punches their enemies hard; every
 * five seconds it pounds the ground, hurting and throwing up the caster's enemies around it.
 */
@AutoSpellConfig
public class ManaGorillaSpell extends ManaSummonSpell {
    public ManaGorillaSpell() {
        super("mana_gorilla", SpellRarity.EPIC, 5, 45);
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 6;
        this.spellPowerPerLevel = 1;
        this.castTime = 30;
        this.baseManaCost = 70;
    }

    @Override
    protected EntityType<? extends ManaSummon> summonType() {
        return ModEntities.MANA_GORILLA.get();
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        List<MutableComponent> info = new ArrayList<>(super.getUniqueInfo(spellLevel, caster));
        info.add(Component.translatable("ui.arcanes_oublies.ground_pound", Utils.timeFromTicks(ManaGorilla.POUND_EVERY, 1),
                Utils.stringTruncation(ManaGorilla.POUND_RADIUS, 0)));
        return info;
    }

    /** 35 s at level 1, +5 s per level. */
    @Override
    public int getLifetime(int spellLevel) {
        return 600 + spellLevel * 100;
    }

    @Override
    public double getHealth(int spellLevel) {
        return 30 + spellLevel * 5;
    }
}
