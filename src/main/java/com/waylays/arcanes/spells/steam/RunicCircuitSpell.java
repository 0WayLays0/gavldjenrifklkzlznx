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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Runic Circuit: a brass pylon planted where the caster looks, up to three of them, the power running from each to the next:
 * whoever crosses its lines is struck. The third closes the circuit, and all within it are in its power: foes struck again and
 * again, friends fed.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class RunicCircuitSpell extends SteamSpell {
    public RunicCircuitSpell() {
        super("runic_circuit", SpellRarity.RARE, 6, 30, CastType.INSTANT, SpellAnimations.ANIMATION_INSTANT_CAST);
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 8;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
        this.baseManaCost = 70;
    }

    public static final float RANGE = 24;

    public static int duration(int spellLevel) {
        return 240 + 20 * spellLevel;
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        if (entity instanceof ServerPlayer player && playerMagicData.getPlayerRecasts().hasRecastForSpell(getSpellId())
                && SteamScene.openCircuit(entity, SpellUtil.aimedSpot(level, entity, RANGE)) == null) {
            player.displayClientMessage(Component.translatable("ui.arcanes_oublies.steam.too_far", (int) SteamScene.PYLON_APART), true);
            return false;
        }
        return true;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        SteamScene circuit = plant(level, entity, this, spellLevel, SpellUtil.aimedSpot(level, entity, RANGE), getPower(spellLevel, entity));
        if (circuit.pylons().size() < SteamScene.PYLONS) {
            openRecast(this, spellLevel, entity, castSource, playerMagicData, SteamScene.PYLONS - 1, duration(spellLevel));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** One more pylon of the circuit the caster has begun, or the first of a new one. */
    public static SteamScene plant(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, Vec3 at, float power) {
        SteamScene circuit = SteamScene.openCircuit(caster, at);
        if (circuit == null) {
            circuit = SteamScene.spawn(level, caster, spell, spellLevel, SteamScene.Kind.CIRCUIT, at, facing(caster), duration(spellLevel), power);
        }
        circuit.plant(at, duration(spellLevel));
        return circuit;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.steam.lines", Utils.stringTruncation(p * .4f, 1)),
                Component.translatable("ui.arcanes_oublies.steam.within", Utils.stringTruncation(p * .55f, 1)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.steam.again_pylon", Utils.stringTruncation(SteamScene.PYLON_APART, 1)));
    }
}
