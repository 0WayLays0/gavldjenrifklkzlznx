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

/** Multi Air Slash: a fan of blades of air thrown at once, each slanted its own way, cutting all they pass through. */
@AutoSpellConfig
public class MultiAirSlashSpell extends ElementSpell {
    public MultiAirSlashSpell() {
        super("multi_air_slash", ModSchools.GALE_RESOURCE, SpellRarity.RARE, 6, 10, CastType.INSTANT, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 4;
        this.baseSpellPower = 6;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 35;
    }

    /** How many blades: five, and one more every two levels. */
    public static int blades(int spellLevel) {
        return 5 + spellLevel / 2;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster) * .7f, 1)),
                Component.translatable("ui.arcanes_oublies.gale.multi_air_slash", blades(spellLevel)));
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (level instanceof ServerLevel server) {
            int n = blades(spellLevel);
            Vec3 look = entity.getLookAngle();
            float spread = 0.6f;
            for (int i = 0; i < n; i++) {
                float t = n == 1 ? 0 : (float) i / (n - 1) - .5f;
                Vec3 aim = look.yRot(-t * spread * 2);
                // Each slanted its own way, crossing one another
                float tilt = (i % 2 == 0 ? 1 : -1) * (.35f + .5f * entity.getRandom().nextFloat());
                GaleScene.spawn(server, entity, this, GaleScene.Kind.SLASH, entity.getEyePosition().add(0, -.25, 0).add(aim.scale(.8)), aim, tilt,
                        GaleScene.SLASH_TIME + 10, getPower(spellLevel, entity) * .7f);
            }
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
