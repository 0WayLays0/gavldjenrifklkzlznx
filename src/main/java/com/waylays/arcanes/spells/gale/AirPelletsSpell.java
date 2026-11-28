package com.waylays.arcanes.spells.gale;

import com.waylays.arcanes.entity.gale.GaleScene;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.spells.ElementSpell;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Air Pellets: little balls of crushed air shot one after another, fast, where the caster looks as they shoot. */
@AutoSpellConfig
public class AirPelletsSpell extends ElementSpell {
    public AirPelletsSpell() {
        super("air_pellets", ModSchools.GALE_RESOURCE, SpellRarity.UNCOMMON, 8, 6, CastType.INSTANT, SpellAnimations.ANIMATION_INSTANT_CAST);
        this.manaCostPerLevel = 3;
        this.baseSpellPower = 4;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 20;
    }

    /** What each pellet strikes for. */
    private float perPellet(int spellLevel, LivingEntity caster) {
        return getPower(spellLevel, caster) * .25f;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(perPellet(spellLevel, caster), 1)),
                Component.translatable("ui.arcanes_oublies.gale.air_pellets", GaleScene.VOLLEY_SHOTS));
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (level instanceof ServerLevel server) {
            GaleScene.spawn(server, entity, this, GaleScene.Kind.VOLLEY, entity.getEyePosition(), entity.getLookAngle(), 0,
                    GaleScene.VOLLEY_SHOTS * GaleScene.VOLLEY_EVERY + 4, perPellet(spellLevel, entity));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
