package com.waylays.arcanes.spells.alphard;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.alphard.AlphardScene;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.SummoningSpell;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/**
 * Monstrous Bloom: a great growth of flesh swells out of the ground in front of Hydra, beating, for three seconds, then
 * splits open: an aberrant beast comes out of it and fights at Hydra's side. Casting it again sends the beast away.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class MonstrousBloomSpell extends SummoningSpell {
    private final ResourceLocation spellId = ArcanesOublies.id("monstrous_bloom");
    private final DefaultConfig defaultConfig = AlphardSpell.config(SpellRarity.EPIC, 5, 75);

    public MonstrousBloomSpell() {
        this.manaCostPerLevel = 15;
        this.baseSpellPower = 7;
        this.spellPowerPerLevel = 2;
        this.castTime = 20;
        this.baseManaCost = 100;
    }

    public static double health(int spellLevel) {
        return 40 + 12 * spellLevel;
    }

    @Override
    public int getLifetime(int spellLevel) {
        return 600 + 120 * spellLevel;
    }

    public float getDamage(int spellLevel, @Nullable LivingEntity caster) {
        return getSpellPower(spellLevel, caster);
    }

    @Override
    protected boolean summon(Level level, int spellLevel, LivingEntity caster) {
        if (level instanceof ServerLevel serverLevel) {
            dismissSummons(serverLevel, caster);
        }
        Vec3 at = SpellUtil.groundAt(level, caster.position().add(AlphardSpell.facing(caster).scale(3.5)), 4, 2);
        // The bloom carries the beast's lifetime as its size; it hatches it after AlphardScene.BLOOM_GROW
        AlphardScene.spawn(level, caster, this, spellLevel, AlphardScene.Kind.BLOOM, at, new Vec3(0, 1, 0), getLifetime(spellLevel),
                AlphardScene.BLOOM_GROW + 40, getDamage(spellLevel, caster));
        return true;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(getLifetime(spellLevel), 1)),
                Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getDamage(spellLevel, caster), 1)),
                Component.translatable("ui.irons_spellbooks.hp", (int) health(spellLevel)));
    }

    @Override
    public CastType getCastType() {
        return CastType.LONG;
    }

    @Override
    public DefaultConfig getDefaultConfig() {
        return defaultConfig;
    }

    @Override
    public ResourceLocation getSpellResource() {
        return spellId;
    }

    @Override
    public AnimationHolder getCastStartAnimation() {
        return SpellAnimations.CHARGE_RAISED_HAND;
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return Optional.of(SoundEvents.SCULK_BLOCK_SPREAD);
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.WARDEN_HEARTBEAT);
    }
}
