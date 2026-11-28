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

/** Giga Air Slash: one huge blade of air, slow and wide, that cuts through all in its way, walls included. */
@AutoSpellConfig
public class GigaAirSlashSpell extends ElementSpell {
    public GigaAirSlashSpell() {
        super("giga_air_slash", ModSchools.GALE_RESOURCE, SpellRarity.EPIC, 5, 30, CastType.INSTANT, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 8;
        this.baseSpellPower = 18;
        this.spellPowerPerLevel = 4;
        this.castTime = 0;
        this.baseManaCost = 60;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.arcanes_oublies.gale.giga_air_slash", Math.round(GaleScene.GIGA_WIDTH),
                        Math.round(GaleScene.GIGA_SPEED * GaleScene.GIGA_TIME)));
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (level instanceof ServerLevel server) {
            Vec3 look = entity.getLookAngle();
            Vec3 aim = new Vec3(look.x, Math.max(-.25, Math.min(.25, look.y)), look.z);
            // Slanted, so that it stands up in the air and is seen whole, not as a thin band from behind
            float tilt = (entity.getRandom().nextBoolean() ? 1 : -1) * .5f;
            GaleScene.spawn(server, entity, this, GaleScene.Kind.GIGA, entity.position().add(0, 1.1, 0).add(aim.normalize().scale(1.5)), aim, tilt,
                    GaleScene.GIGA_TIME + 16, getPower(spellLevel, entity));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
