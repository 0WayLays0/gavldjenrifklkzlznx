package com.waylays.arcanes.spells.terra;

import com.waylays.arcanes.entity.terra.Ground;
import com.waylays.arcanes.entity.terra.TerraScene;
import com.waylays.arcanes.registry.ModSounds;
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
 * Titan's Judgment, the school's last word: the land cracks, a hand of rock as big as a house tears itself out of it, veins of
 * gold in its stone, rises over the field, and comes down. It is as strong as the ground it is made of is rich in rock and
 * soil. It leaves its caster spent.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class TitanJudgmentSpell extends TerraSpell {
    public TitanJudgmentSpell() {
        super("titan_judgment", SpellRarity.LEGENDARY, 5, 150, CastType.LONG, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 35;
        this.baseSpellPower = 24;
        this.spellPowerPerLevel = 5;
        this.castTime = 36;
        this.baseManaCost = 260;
    }

    public static final int RANGE = 40;

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        summon(level, entity, this, spellLevel, SpellUtil.aimedSpot(level, entity, RANGE), getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** What the ground gives the blow: over poor ground little more than half of it, over solid rock half as much again. */
    public static float share(float matter) {
        return .6f + .9f * matter;
    }

    /** The hand rises out of the ground at {@code at}. */
    public static TerraScene summon(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, Vec3 at, float power) {
        float matter = Ground.matter(level, at);
        Vec3 way = at.subtract(caster.position()).multiply(1, 0, 1);
        return TerraScene.spawn(level, caster, spell, spellLevel, TerraScene.Kind.JUDGMENT, at, way.lengthSqr() < 4 ? facing(caster) : way,
                .8f + .35f * matter + .03f * spellLevel, TerraScene.HAND_END, power * share(matter));
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.terra.titan", Utils.stringTruncation(p * share(0), 1), Utils.stringTruncation(p * share(1), 1)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(TerraScene.slamRadius(1), 1)),
                Component.translatable("ui.arcanes_oublies.terra.fatigue", Utils.timeFromTicks(FATIGUE, 1)));
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return Optional.of(ModSounds.TERRA_QUAKE.get());
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
    }
}
