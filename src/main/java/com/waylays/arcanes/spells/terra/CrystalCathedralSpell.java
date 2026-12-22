package com.waylays.arcanes.spells.terra;

import com.waylays.arcanes.entity.terra.TerraScene;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Crystal Cathedral: giant crystals, turquoise and violet, burst out of the ground in the shape of a nave: columns, arches, a
 * crown of spires. They are solid: they cut the field in two and shut in who is between them. Veins run from one to the
 * next; cast again near them to send a vein out and grow a new cluster at its end.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class CrystalCathedralSpell extends TerraSpell {
    public CrystalCathedralSpell() {
        super("crystal_cathedral", SpellRarity.EPIC, 5, 70, CastType.LONG, SpellAnimations.TOUCH_GROUND_ANIMATION);
        this.manaCostPerLevel = 18;
        this.baseSpellPower = 9;
        this.spellPowerPerLevel = 2;
        this.castTime = 26;
        this.baseManaCost = 140;
    }

    public static final int RANGE = 26;

    public static int duration(int spellLevel) {
        return 20 * (14 + 2 * spellLevel);
    }

    public static float size(int spellLevel) {
        return .95f + .05f * spellLevel;
    }

    /** How many clusters can be grown from it. */
    public static int growths(int spellLevel) {
        return 2 + spellLevel;
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        TerraScene church = TerraScene.of(entity, TerraScene.Kind.CATHEDRAL, 64);
        if (church != null && again(this, entity) && church.rootFor(SpellUtil.aimedSpot(level, entity, RANGE)) == null) {
            tell(entity, "no_crystal");
            return false;
        }
        return true;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        TerraScene church = TerraScene.of(entity, TerraScene.Kind.CATHEDRAL, 64);
        if (church != null && again(this, entity)) {
            church.grow(entity, SpellUtil.aimedSpot(level, entity, RANGE));
        } else {
            build(level, entity, this, spellLevel, SpellUtil.aimedSpot(level, entity, RANGE), getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, growths(spellLevel), duration(spellLevel) - 40);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The cathedral grows round {@code at}, its door towards the caster (an earlier one of theirs breaks). */
    public static TerraScene build(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, Vec3 at, float power) {
        TerraScene old = TerraScene.of(caster, TerraScene.Kind.CATHEDRAL, 64);
        if (old != null) {
            old.discard();
        }
        Vec3 way = at.subtract(caster.position()).multiply(1, 0, 1);
        return TerraScene.spawn(level, caster, spell, spellLevel, TerraScene.Kind.CATHEDRAL, at, way.lengthSqr() < 4 ? facing(caster) : way, size(spellLevel),
                duration(spellLevel), power);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(p, 1)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.terra.veins", growths(spellLevel), Utils.stringTruncation(TerraScene.VEIN_REACH, 1)));
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return Optional.of(SoundEvents.AMETHYST_BLOCK_RESONATE);
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
    }
}
