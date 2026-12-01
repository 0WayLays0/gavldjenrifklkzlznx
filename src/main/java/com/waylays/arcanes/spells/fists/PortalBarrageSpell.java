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

/** Portal Barrage: portals open all round the spot looked at, and fists punch in from them one after another at whoever is there. */
@AutoSpellConfig
public class PortalBarrageSpell extends ElementSpell {
    public PortalBarrageSpell() {
        super("portal_barrage", ModSchools.SPIRIT_FISTS_RESOURCE, SpellRarity.UNCOMMON, 8, 10, CastType.INSTANT, SpellAnimations.ANIMATION_INSTANT_CAST);
        this.manaCostPerLevel = 4;
        this.baseSpellPower = 5;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 30;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster) * FistScene.BARRAGE_SHARE, 1)),
                Component.translatable("ui.arcanes_oublies.spirit_fists.portal_barrage", FistScene.BARRAGE_PUNCHES));
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (level instanceof ServerLevel server) {
            Vec3 at = SpellUtil.aimedSpot(level, entity, 24);
            FistScene.spawn(server, entity, this, FistScene.Kind.BARRAGE, at, entity.getLookAngle(),
                    1 + FistScene.BARRAGE_PUNCHES * FistScene.BARRAGE_EVERY + FistScene.BARRAGE_PUNCH + 10, getPower(spellLevel, entity));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
