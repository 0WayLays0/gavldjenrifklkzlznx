package com.waylays.arcanes.spells.steam;

import com.waylays.arcanes.entity.steam.LegScene;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Galvanic Leg: a leg of silver, lacquer and storm glass in the place of the right one. It springs back from any fall, leaps, springs once more in the air, kicks as
 * its bearer turns over, and steps as lightning does. Cast again to fold it away.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class GalvanicLegSpell extends SteamSpell {
    public GalvanicLegSpell() {
        super("galvanic_leg", SpellRarity.RARE, 8, 12, CastType.INSTANT, SpellAnimations.ANIMATION_INSTANT_CAST);
        this.manaCostPerLevel = 8;
        this.baseSpellPower = 8;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 60;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        LegScene leg = LegScene.worn(entity);
        if (leg != null) {
            leg.fold();
        } else {
            LegScene.attach(level, entity, this, getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, 1, LegScene.LIFE + 5);
            if (entity instanceof ServerPlayer player) {
                // Which keys: as this player has set them
                player.displayClientMessage(Component.translatable("ui.arcanes_oublies.leg.keys", Component.keybind("key.arcanes_oublies.leg_dash"), Component.keybind("key.arcanes_oublies.leg_kick")), true);
            }
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.leg.springs", Utils.stringTruncation(p * 1.2f, 1)),
                Component.translatable("ui.arcanes_oublies.leg.leaps", Utils.stringTruncation(LegScene.LEAP, 1)),
                Component.translatable("ui.arcanes_oublies.leg.kicks", Utils.stringTruncation(p * 1.1f, 1), Utils.stringTruncation(p * 1.35f, 1)),
                Component.translatable("ui.arcanes_oublies.leg.dashes", Utils.stringTruncation(LegScene.DASH_RANGE, 1), Utils.stringTruncation(p * .75f, 1)),
                Component.translatable("ui.arcanes_oublies.steam.again_fold"));
    }
}
