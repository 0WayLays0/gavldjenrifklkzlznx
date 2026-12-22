package com.waylays.arcanes.spells.steam;

import com.waylays.arcanes.entity.steam.SteamScene;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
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

/**
 * Clockwork Aegis: meshed wheels of brass turn before the caster, and stop all that comes from ahead. Each blow winds them
 * tighter; cast again, or wound as tight as they go, they are let loose: three saws thrown forward, with all they have taken.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class ClockworkAegisSpell extends SteamSpell {
    public ClockworkAegisSpell() {
        super("clockwork_aegis", SpellRarity.UNCOMMON, 8, 20, CastType.INSTANT, SpellAnimations.ANIMATION_INSTANT_CAST);
        this.manaCostPerLevel = 6;
        this.baseSpellPower = 7;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
        this.baseManaCost = 50;
    }

    public static int duration(int spellLevel) {
        return 120 + 10 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        SteamScene shield = SteamScene.aegisOf(entity);
        if (shield != null) {
            shield.loose();
        } else {
            raise(level, entity, this, spellLevel, getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, 1, duration(spellLevel) + 5);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    public static SteamScene raise(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        return SteamScene.spawn(level, caster, spell, spellLevel, SteamScene.Kind.AEGIS, caster.position().add(0, caster.getBbHeight() * .55, 0), facing(caster),
                duration(spellLevel), power);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.steam.stops", Utils.stringTruncation(p * SteamScene.AEGIS_HOLDS, 1)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.steam.saws", Utils.stringTruncation(p * .5f, 1), Utils.stringTruncation(p * (.5f + .5f * SteamScene.AEGIS_HOLDS), 1)),
                Component.translatable("ui.arcanes_oublies.steam.again_loose"));
    }
}
