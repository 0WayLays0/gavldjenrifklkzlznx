package com.waylays.arcanes.spells.rings;

import com.waylays.arcanes.entity.rings.RingScene;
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

/** Ring Volley: the rings thrown one after another where the caster looks, each bending towards the nearest foe near its way and coming back. */
@AutoSpellConfig
public class RingVolleySpell extends ElementSpell {
    public RingVolleySpell() {
        super("ring_volley", ModSchools.RINGS_RESOURCE, SpellRarity.UNCOMMON, 8, 7, CastType.INSTANT, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 3;
        this.baseSpellPower = 4;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 25;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster) * RingScene.VOLLEY_FORCE, 1)),
                Component.translatable("ui.arcanes_oublies.rings.ring_volley", RingScene.VOLLEY_RINGS));
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (level instanceof ServerLevel server) {
            RingScene.spawn(server, entity, this, RingScene.Kind.VOLLEY, entity.getEyePosition(), entity.getLookAngle(), 0,
                    RingScene.VOLLEY_RINGS * RingScene.VOLLEY_EVERY + 4, getPower(spellLevel, entity) * RingScene.VOLLEY_FORCE);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
