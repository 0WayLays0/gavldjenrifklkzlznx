package com.waylays.arcanes.spells.alphard;

import com.waylays.arcanes.entity.alphard.AlphardScene;
import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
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
 * Carnivorous Ground: Hydra turns the ground where they point into living flesh. Foes crossing it are slowed, and its
 * growths seize them (rooted a moment and gnawed), each again every two and a half seconds.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class CarnivorousGroundSpell extends AlphardSpell {
    public CarnivorousGroundSpell() {
        super("carnivorous_ground", SpellRarity.UNCOMMON, 5, 20, CastType.INSTANT, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 6;
        this.baseSpellPower = 4;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 40;
    }

    public static float radius(int spellLevel) {
        return 3 + .5f * spellLevel;
    }

    public static int duration(int spellLevel) {
        return 160 + 40 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        Vec3 at = SpellUtil.aimedSpot(level, entity, 24);
        AlphardScene.spawn(level, entity, this, spellLevel, AlphardScene.Kind.FIELD, at, new Vec3(0, 1, 0), radius(spellLevel), duration(spellLevel),
                getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(radius(spellLevel), 1)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster) * .25f, 1)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.SCULK_BLOCK_SPREAD);
    }
}
