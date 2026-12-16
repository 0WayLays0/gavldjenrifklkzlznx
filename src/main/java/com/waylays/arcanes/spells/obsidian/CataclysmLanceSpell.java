package com.waylays.arcanes.spells.obsidian;

import com.waylays.arcanes.entity.obsidian.ObsidianScene;
import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Cataclysm Lance: the caster gathers obsidian into a giant pointed crystal in front of them, then hurls it straight ahead; at the first thing it strikes it bursts into a blast of fragments, striking and throwing back everyone round it.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class CataclysmLanceSpell extends ObsidianSpell {
    public CataclysmLanceSpell() {
        super("cataclysm_lance", SpellRarity.LEGENDARY, 3, 45, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 20;
        this.baseSpellPower = 18;
        this.spellPowerPerLevel = 5;
        this.castTime = 0;
        this.baseManaCost = 110;
    }

    public static float radius(int spellLevel) {
        return 4.5f + .5f * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        Vec3 look = entity.getLookAngle();
        ObsidianScene.spawn(level, entity, this, ObsidianScene.Kind.LANCE, entity.getEyePosition().add(look.scale(2)), look, radius(spellLevel),
                ObsidianScene.LANCE_FORM + ObsidianScene.LANCE_FLIGHT + ObsidianScene.LANCE_AFTER + 4, getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(radius(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.obsidian.lance", Utils.timeFromTicks(ObsidianScene.LANCE_FORM, 1),
                        Utils.stringTruncation(ObsidianScene.LANCE_SPEED * ObsidianScene.LANCE_FLIGHT, 0)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.RESPAWN_ANCHOR_CHARGE);
    }
}
