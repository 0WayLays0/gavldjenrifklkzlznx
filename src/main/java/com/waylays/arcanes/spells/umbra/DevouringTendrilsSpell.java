package com.waylays.arcanes.spells.umbra;

import com.waylays.arcanes.entity.umbra.UmbraScene;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/**
 * Devouring Tendrils: the darkness at the caster's feet rises over their shoulders and pours out of their hand, a torrent
 * of black tendrils that goes where they look. It crushes those it runs over, seizes a few of them, swings them about in
 * the air for as long as the spell is held, and dashes them down when it is let go.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class DevouringTendrilsSpell extends UmbraSpell {
    public DevouringTendrilsSpell() {
        super("devouring_tendrils", SpellRarity.LEGENDARY, 5, 8, CastType.CONTINUOUS, null);
        this.manaCostPerLevel = 1;
        this.baseSpellPower = 14;
        this.spellPowerPerLevel = 3;
        this.castTime = 100;
        this.baseManaCost = 12;
    }

    public float damage(int spellLevel, @Nullable LivingEntity caster) {
        return getPower(spellLevel, caster) * .6f;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        UmbraScene.holdTendrils(level, entity, this, spellLevel, damage(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    public void onServerCastTick(Level level, int spellLevel, LivingEntity entity, @Nullable MagicData playerMagicData) {
        UmbraScene.holdTendrils(level, entity, this, spellLevel, damage(spellLevel, entity));
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float d = damage(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.damage_per_second", Utils.stringTruncation(d * 20f / UmbraScene.TENDRILS_EVERY, 1)),
                Component.translatable("ui.arcanes_oublies.umbra.seizes", UmbraScene.SEIZED, Utils.stringTruncation(d * 2.5f, 1)),
                Component.translatable("ui.irons_spellbooks.distance", Utils.stringTruncation(UmbraScene.TENDRILS_RANGE, 1)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
    }
}
