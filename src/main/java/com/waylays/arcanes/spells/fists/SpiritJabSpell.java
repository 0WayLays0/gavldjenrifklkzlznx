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

/** Spirit Jab: a fist of ghostly spirit bursts out of a portal beside the caster and punches straight ahead, striking the first creature in its way and throwing it back. */
@AutoSpellConfig
public class SpiritJabSpell extends ElementSpell {
    public SpiritJabSpell() {
        super("spirit_jab", ModSchools.SPIRIT_FISTS_RESOURCE, SpellRarity.COMMON, 10, 2, CastType.INSTANT, SpellAnimations.ANIMATION_INSTANT_CAST);
        this.manaCostPerLevel = 2;
        this.baseSpellPower = 6;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 15;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.arcanes_oublies.spirit_fists.spirit_jab", Math.round(FistScene.JAB_REACH)));
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (level instanceof ServerLevel server) {
            Vec3 look = entity.getLookAngle();
            // Out of a portal at the right shoulder
            Vec3 side = new Vec3(-look.z, 0, look.x);
            side = side.lengthSqr() < 1.0E-4 ? Vec3.ZERO : side.normalize().scale(-.55);
            Vec3 at = entity.getEyePosition().add(0, -.45, 0).add(side).add(look.scale(.5));
            FistScene.spawn(server, entity, this, FistScene.Kind.JAB, at, look, FistScene.JAB_TIME, getPower(spellLevel, entity));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
