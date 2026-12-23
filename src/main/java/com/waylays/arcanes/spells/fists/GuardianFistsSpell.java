package com.waylays.arcanes.spells.fists;

import com.waylays.arcanes.entity.fists.FistScene;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.spells.ElementSpell;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Guardian Fists: two fists of ghostly spirit hover at the caster's shoulders and punch whoever comes near. */
@AutoSpellConfig
public class GuardianFistsSpell extends ElementSpell {
    public GuardianFistsSpell() {
        super("guardian_fists", ModSchools.SPIRIT_FISTS_RESOURCE, SpellRarity.RARE, 6, 30, CastType.INSTANT, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 6;
        this.baseSpellPower = 5;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 60;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster) * .8f, 1)),
                Component.translatable("ui.arcanes_oublies.spirit_fists.guardian_fists", Math.round(FistScene.GUARD_REACH),
                        Utils.timeFromTicks(FistScene.GUARD_TIME + spellLevel * 20, 1)));
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (level instanceof ServerLevel server) {
            FistScene.spawn(server, entity, this, FistScene.Kind.GUARDIANS, entity.position(), entity.getLookAngle(),
                    FistScene.GUARD_TIME + spellLevel * 20, getPower(spellLevel, entity));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
