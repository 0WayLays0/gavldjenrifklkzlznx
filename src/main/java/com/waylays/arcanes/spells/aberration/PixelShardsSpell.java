package com.waylays.arcanes.spells.aberration;

import com.waylays.arcanes.entity.aberration.AberrationScene;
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

/** Pixel Shards: shards of black glass, their edges split into colours, thrown in a fan like wings; each strikes the first one it meets and shatters. */
@AutoSpellConfig
public class PixelShardsSpell extends ElementSpell {
    public PixelShardsSpell() {
        super("pixel_shards", ModSchools.ABERRATION_RESOURCE, SpellRarity.COMMON, 10, 3, CastType.INSTANT, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 2;
        this.baseSpellPower = 5;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 18;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster) * .45f, 1)),
                Component.translatable("ui.arcanes_oublies.aberration.pixel_shards", 7));
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (level instanceof ServerLevel server) {
            Vec3 look = entity.getLookAngle();
            Vec3 from = entity.getEyePosition().add(0, -.3, 0).add(look.scale(.8));
            // A fan of seven, spread like wings, a little higher at the tips
            for (int i = 0; i < 7; i++) {
                float t = i / 6f - .5f;
                Vec3 aim = look.yRot(-t * 1.0f).add(0, Math.abs(t) * .12, 0);
                AberrationScene.spawn(server, entity, this, AberrationScene.Kind.SHARD, from, aim, AberrationScene.SHARD_TIME + AberrationScene.SHARD_AFTER,
                        getPower(spellLevel, entity) * .45f);
            }
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
