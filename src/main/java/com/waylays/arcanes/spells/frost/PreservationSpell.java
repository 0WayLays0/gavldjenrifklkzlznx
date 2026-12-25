package com.waylays.arcanes.spells.frost;

import com.waylays.arcanes.entity.KindScene;
import com.waylays.arcanes.entity.frost.FrostScene;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.nightmare.NightmareSpell;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

/** Preservation: time stopped for what an ally bears, not for them. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class PreservationSpell extends NightmareSpell {
    public PreservationSpell() {
        super(ModSchools.FROST_RESOURCE, "preservation", SpellRarity.RARE, 4, 45, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 6;
        this.baseSpellPower = 5;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 85;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        LivingEntity to = KindScene.looked(entity, 15, e -> SpellUtil.isAlly(entity, e));
        if (FrostScene.keep(entity, this, getPower(spellLevel, entity), to == null ? entity : to) == null) {
            tell(entity, "ui.arcanes_oublies.frost.kept");
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.frost.keep", Utils.timeFromTicks(FrostScene.KEEP_LIFE, 1)),
                Component.translatable("ui.arcanes_oublies.frost.keep_ill"),
                Component.translatable("ui.arcanes_oublies.frost.keep_again", Utils.timeFromTicks(FrostScene.KEEP_AGAIN, 1)));
    }
}
