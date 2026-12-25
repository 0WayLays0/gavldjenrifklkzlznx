package com.waylays.arcanes.spells.vigil;

import com.waylays.arcanes.entity.vigil.VigilScene;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.spells.nightmare.NightmareSpell;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.List;

/** The Vigil: sitting by a dead one, and asking them one thing. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class TheVigilSpell extends NightmareSpell {
    public TheVigilSpell() {
        super(ModSchools.VIGIL_RESOURCE, "the_vigil", SpellRarity.COMMON, 3, 60, CastType.LONG, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 4;
        this.baseSpellPower = 5;
        this.spellPowerPerLevel = 1;
        this.castTime = 100;
        this.baseManaCost = 40;
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        // Crouched, the next of the three questions is chosen instead
        if (choose(entity, "vigil", 3, "ui.arcanes_oublies.vigil.question")) {
            return false;
        }
        if (entity instanceof Player && (entity.getLastHurtByMob() != null && entity.tickCount - entity.getLastHurtByMobTimestamp() < 100
                || entity.getLastHurtMob() != null && entity.tickCount - entity.getLastHurtMobTimestamp() < 100)) {
            tell(entity, "ui.arcanes_oublies.vigil.fighting");
            return false;
        }
        if (entity instanceof Player && VigilScene.beside(entity) == null) {
            tell(entity, "ui.arcanes_oublies.vigil.no_trace");
            return false;
        }
        return super.checkPreCastConditions(level, spellLevel, entity, playerMagicData);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        VigilScene trace = VigilScene.beside(entity);
        if (trace == null) {
            tell(entity, "ui.arcanes_oublies.vigil.no_trace");
        } else {
            VigilScene.ask(entity, this, getPower(spellLevel, entity), trace, chosen(entity, "vigil", 3));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.vigil.asks"),
                Component.translatable("ui.arcanes_oublies.vigil.asks_who"),
                Component.translatable("ui.arcanes_oublies.vigil.asks_what"),
                Component.translatable("ui.arcanes_oublies.vigil.asks_how"),
                Component.translatable("ui.arcanes_oublies.vigil.choose"));
    }
}
