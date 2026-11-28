package com.waylays.arcanes.spells.smoke;

import com.waylays.arcanes.entity.smoke.SmokeScene;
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

/** Smoke Cyclone: a whirl of smoke over the spot looked at drags all round it in, lifting them, blinding and grinding them. */
@AutoSpellConfig
public class SmokeCycloneSpell extends ElementSpell {
    public SmokeCycloneSpell() {
        super("smoke_cyclone", ModSchools.DISPERSEMENT_RESOURCE, SpellRarity.RARE, 6, 20, CastType.INSTANT, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 5;
        this.baseSpellPower = 4;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 50;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster) * .5f, 1)),
                Component.translatable("ui.arcanes_oublies.dispersement.smoke_cyclone", Utils.stringTruncation(SmokeScene.CYCLONE_R, 1),
                        Utils.timeFromTicks(SmokeScene.CYCLONE_TIME + spellLevel * 10, 1)));
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (level instanceof ServerLevel server) {
            Vec3 at = SpellUtil.aimedSpot(level, entity, 22);
            SmokeScene.spawn(server, entity, this, SmokeScene.Kind.CYCLONE, at, entity.getLookAngle(), SmokeScene.CYCLONE_TIME + spellLevel * 10,
                    getPower(spellLevel, entity));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
