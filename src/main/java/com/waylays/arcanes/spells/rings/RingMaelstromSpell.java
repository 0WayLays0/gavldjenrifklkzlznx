package com.waylays.arcanes.spells.rings;

import com.waylays.arcanes.entity.rings.RingScene;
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

/** Ring Maelstrom: the rings grow huge and spin in a column over the spot looked at, dragging all round it into the middle and grinding them, then slam down together. */
@AutoSpellConfig
public class RingMaelstromSpell extends ElementSpell {
    public RingMaelstromSpell() {
        super("ring_maelstrom", ModSchools.RINGS_RESOURCE, SpellRarity.LEGENDARY, 3, 90, CastType.INSTANT, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 20;
        this.baseSpellPower = 8;
        this.spellPowerPerLevel = 3;
        this.castTime = 0;
        this.baseManaCost = 120;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster) * .4f, 1)),
                Component.translatable("ui.arcanes_oublies.rings.ring_maelstrom", Utils.stringTruncation(RingScene.MAELSTROM_R, 1),
                        Utils.timeFromTicks(RingScene.MAELSTROM_TIME + spellLevel * 20, 1)));
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (level instanceof ServerLevel server) {
            Vec3 at = SpellUtil.aimedSpot(level, entity, 24);
            RingScene.spawn(server, entity, this, RingScene.Kind.MAELSTROM, at, entity.getLookAngle(), 0, RingScene.MAELSTROM_TIME + spellLevel * 20,
                    getPower(spellLevel, entity));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
