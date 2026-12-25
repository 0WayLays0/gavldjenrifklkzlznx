package com.waylays.arcanes.spells.frost;

import com.waylays.arcanes.entity.frost.FrostScene;
import com.waylays.arcanes.registry.ModSchools;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;

/** Arrested Tide: a wave lifted along the gaze and stopped, to walk on. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class ArrestedTideSpell extends NightmareSpell {
    public ArrestedTideSpell() {
        super(ModSchools.FROST_RESOURCE, "arrested_tide", SpellRarity.RARE, 4, 40, CastType.LONG, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 5;
        this.baseSpellPower = 5;
        this.spellPowerPerLevel = 1;
        this.castTime = 24;
        this.baseManaCost = 70;
    }

    /** What it costs more with no water near. */
    private static final int DRY = 70;
    /** Where each caster looked, tick after tick, as they lifted it. */
    private static final Map<LivingEntity, List<Vec3>> LOOKS = new WeakHashMap<>();

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        LOOKS.remove(entity);
        if (entity instanceof ServerPlayer player && !player.isCreative() && playerMagicData != null && !FrostScene.water(entity) && playerMagicData.getMana() < getManaCost(spellLevel) + DRY) {
            tell(entity, "ui.arcanes_oublies.frost.no_water");
            return false;
        }
        return super.checkPreCastConditions(level, spellLevel, entity, playerMagicData);
    }

    @Override
    public void onServerCastTick(Level level, int spellLevel, LivingEntity entity, @Nullable MagicData playerMagicData) {
        LOOKS.computeIfAbsent(entity, e -> new ArrayList<>()).add(entity.getLookAngle());
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        List<Vec3> looks = LOOKS.remove(entity);
        if (entity instanceof ServerPlayer && castSource.consumesMana() && !FrostScene.water(entity)) {
            playerMagicData.addMana(-Math.min(playerMagicData.getMana(), DRY));
        }
        FrostScene.tide(entity, this, getPower(spellLevel, entity), looks == null || looks.size() < 4 ? List.of() : looks);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.frost.tide", 20, Utils.timeFromTicks(FrostScene.TIDE_LIFE, 1)),
                Component.translatable("ui.arcanes_oublies.frost.tide_gaze"),
                Component.translatable("ui.arcanes_oublies.frost.tide_water", DRY));
    }
}
