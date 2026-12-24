package com.waylays.arcanes.spells.umbra;

import com.waylays.arcanes.entity.umbra.UmbraScene;
import com.waylays.arcanes.registry.ModSpells;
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
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Black Rift: a hand closed on nothing, and the world tears where the caster looks: a cut of pure black stands there, foes
 * dragged towards it, whatever is shot past it swallowed. Cast again to step out of it: it snaps shut on all those near.
 * Left alone, it snaps shut by itself.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class BlackRiftSpell extends UmbraSpell {
    public static final float RANGE = 26;

    public BlackRiftSpell() {
        super("black_rift", SpellRarity.LEGENDARY, 5, 14, CastType.INSTANT, SpellAnimations.ANIMATION_INSTANT_CAST);
        this.manaCostPerLevel = 14;
        this.baseSpellPower = 24;
        this.spellPowerPerLevel = 6;
        this.castTime = 0;
        this.baseManaCost = 90;
    }

    /** How long it stands open. */
    public static int duration(int spellLevel) {
        return 80 + 10 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        UmbraScene open = UmbraScene.riftOf(entity);
        if (open != null) {
            open.stepThrough(entity);
        } else {
            tear(level, entity, this, spellLevel, SpellUtil.aimedSpot(level, entity, RANGE), getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, duration(spellLevel) + 5);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The world torn open over the ground at {@code ground}, its face towards the caster. */
    public static UmbraScene tear(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, Vec3 ground, float power) {
        Vec3 to = caster.position().subtract(ground).multiply(1, 0, 1);
        return UmbraScene.spawn(level, caster, spell, spellLevel, UmbraScene.Kind.RIFT, ground.add(0, UmbraScene.RIFT_HALF + .1, 0),
                to.lengthSqr() < .25 ? facing(caster) : to, UmbraScene.RIFT_HALF, duration(spellLevel), power);
    }

    /** It snapped shut on its own (its time ran out, the caster died): the cast that would have stepped through it closes. */
    public static void closeRecast(LivingEntity caster) {
        closeRecast(ModSpells.BLACK_RIFT.get(), caster);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.umbra.snap", Utils.stringTruncation(p, 1), Utils.stringTruncation(UmbraScene.RIFT_SNAP, 1)),
                Component.translatable("ui.arcanes_oublies.umbra.draws", Utils.stringTruncation(UmbraScene.RIFT_PULL, 1), Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.irons_spellbooks.distance", Utils.stringTruncation(RANGE, 1)),
                Component.translatable("ui.arcanes_oublies.umbra.again_step"));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
    }
}
