package com.waylays.arcanes.spells.terra;

import com.waylays.arcanes.entity.terra.Ground;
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

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Telluric Prison: a hand on the ground, and pillars burst out under the foe and lean together over them: a cage they cannot
 * leave. Cast crouching, the pillars rise in a wide ring instead, round every foe about the spot aimed at. Either way it
 * comes down on those inside. A boss is only slowed.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class TelluricPrisonSpell extends TerraSpell {
    public TelluricPrisonSpell() {
        super("telluric_prison", SpellRarity.RARE, 6, 30, CastType.LONG, SpellAnimations.TOUCH_GROUND_ANIMATION);
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 6;
        this.spellPowerPerLevel = 1.5;
        this.castTime = 12;
        this.baseManaCost = 60;
    }

    public static final int RANGE = 22;

    public static int cage(int spellLevel) {
        return 90 + 12 * spellLevel;
    }

    public static int pen(int spellLevel) {
        return 70 + 10 * spellLevel;
    }

    /** Who would be shut in: the foe looked at (or the nearest to where one looks), or all those about it. */
    private static List<LivingEntity> foes(Level level, LivingEntity caster, boolean pen) {
        Vec3 at = SpellUtil.aimedSpot(level, caster, RANGE);
        if (pen) {
            return SpellUtil.enemiesAround(level, at, TerraScene.PEN_R - .4, caster, e -> !e.isSpectator());
        }
        LivingEntity aimed = SpellUtil.aimedEnemy(level, caster, RANGE);
        if (aimed != null) {
            return List.of(aimed);
        }
        return SpellUtil.enemiesAround(level, at, 3, caster, e -> !e.isSpectator()).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(at))).map(List::of)
                .orElse(List.of());
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        if (foes(level, entity, entity.isShiftKeyDown()).isEmpty()) {
            tell(entity, "no_foe");
            return false;
        }
        return true;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        boolean pen = entity.isShiftKeyDown();
        List<LivingEntity> foes = foes(level, entity, pen);
        if (!foes.isEmpty()) {
            shut(level, entity, this, spellLevel, pen ? SpellUtil.aimedSpot(level, entity, RANGE) : foes.getFirst().position(), foes, pen, getPower(spellLevel, entity));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The pillars close on {@code foes} round {@code at}: a cage for one, or a ring for all. */
    public static TerraScene shut(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, Vec3 at, List<LivingEntity> foes, boolean pen, float power) {
        TerraScene s = TerraScene.spawn(level, caster, spell, spellLevel, TerraScene.Kind.PRISON, Ground.near(level, at, 3, 6), facing(caster),
                pen ? TerraScene.PEN_R : TerraScene.CAGE_R, pen ? pen(spellLevel) : cage(spellLevel), power);
        s.shutIn(foes);
        return s;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(p * 1.4f, 1)),
                Component.translatable("ui.arcanes_oublies.terra.cage", Utils.timeFromTicks(cage(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.terra.pen", Utils.timeFromTicks(pen(spellLevel), 1), Utils.stringTruncation(TerraScene.PEN_R, 1)));
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return Optional.of(SoundEvents.DEEPSLATE_PLACE);
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
    }
}
