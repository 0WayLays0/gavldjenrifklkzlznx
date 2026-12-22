package com.waylays.arcanes.spells.steam;

import com.waylays.arcanes.entity.steam.SteamScene;
import com.waylays.arcanes.spells.SpellUtil;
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
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The Great Machine: the ground opens on a floor of great meshed wheels, round a heart of violet crystal. They carry foes
 * round into the rams, that slam them into the air; till the heart runs away, and all of it blows apart.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class GreatMachineSpell extends SteamSpell {
    public GreatMachineSpell() {
        super("great_machine", SpellRarity.LEGENDARY, 5, 150, CastType.LONG, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 35;
        this.baseSpellPower = 12;
        this.spellPowerPerLevel = 3;
        this.castTime = 40;
        this.baseManaCost = 260;
    }

    public static final float RANGE = 28;

    public static int duration(int spellLevel) {
        return SteamScene.MACHINE_RISING + 200 + 20 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        raise(level, entity, this, spellLevel, SpellUtil.aimedSpot(level, entity, RANGE), getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    public static SteamScene raise(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, Vec3 at, float power) {
        return SteamScene.spawn(level, caster, spell, spellLevel, SteamScene.Kind.MACHINE, at, facing(caster), duration(spellLevel), power);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.steam.grinds", Utils.stringTruncation(p * .2f, 1)),
                Component.translatable("ui.arcanes_oublies.steam.rams", Utils.stringTruncation(p * .75f, 1)),
                Component.translatable("ui.arcanes_oublies.steam.blows", Utils.stringTruncation(p * 1.8f, 1)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(SteamScene.MACHINE_R, 1)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)));
    }
}
