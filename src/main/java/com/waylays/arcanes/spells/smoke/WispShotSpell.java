package com.waylays.arcanes.spells.smoke;

import com.waylays.arcanes.entity.smoke.SmokeScene;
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

/** Wisp Shot: a knot of smoke round a cyan flame flies ahead and bursts on the first one it meets, blinding all round it. */
@AutoSpellConfig
public class WispShotSpell extends ElementSpell {
    public WispShotSpell() {
        super("wisp_shot", ModSchools.DISPERSEMENT_RESOURCE, SpellRarity.COMMON, 10, 2, CastType.INSTANT, SpellAnimations.ANIMATION_INSTANT_CAST);
        this.manaCostPerLevel = 2;
        this.baseSpellPower = 6;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 15;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.arcanes_oublies.dispersement.wisp_shot", Utils.stringTruncation(SmokeScene.SHOT_BURST_R, 1)));
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (level instanceof ServerLevel server) {
            Vec3 look = entity.getLookAngle();
            SmokeScene.spawn(server, entity, this, SmokeScene.Kind.SHOT, entity.getEyePosition().add(0, -.3, 0).add(look.scale(.8)), look,
                    SmokeScene.SHOT_TIME + SmokeScene.SHOT_AFTER, getPower(spellLevel, entity));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
