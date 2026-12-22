package com.waylays.arcanes.spells.alphard;

import com.waylays.arcanes.entity.alphard.AlphardScene;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.TargetEntityCastData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Malleable Flesh: a mass of flesh wraps the foe Hydra looks at and twists their limbs: they can neither walk, nor
 * jump, nor strike, nor cast while it holds, and it squeezes them. A player caught tears at it (the keys shown on their
 * screen, left and right in turn) and gets free once they have torn at it enough; otherwise it lets go at the end.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class MalleableFleshSpell extends AlphardSpell {
    public MalleableFleshSpell() {
        super("malleable_flesh", SpellRarity.RARE, 5, 18, CastType.INSTANT, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 6;
        this.baseSpellPower = 4;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 45;
    }

    public static int holdTime(int spellLevel) {
        return 60 + 20 * spellLevel;
    }

    /** How many times a player must tear at it to get free. */
    public static int struggles(int spellLevel) {
        return 8 + 2 * spellLevel;
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        return Utils.preCastTargetHelper(level, entity, playerMagicData, this, 16, .35f);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (playerMagicData.getAdditionalCastData() instanceof TargetEntityCastData data && level instanceof ServerLevel sl) {
            LivingEntity target = data.getTarget(sl);
            if (target != null) {
                engulf(level, entity, this, spellLevel, target, getPower(spellLevel, entity));
            }
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The flesh wraps {@code target} (any earlier flesh on them goes). */
    public static AlphardScene engulf(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, LivingEntity target, float power) {
        for (AlphardScene old : level.getEntitiesOfClass(AlphardScene.class, target.getBoundingBox().inflate(3),
                s -> s.getKind() == AlphardScene.Kind.FLESH && s.target() == target)) {
            old.discard();
        }
        AlphardScene s = AlphardScene.spawn(level, caster, spell, spellLevel, AlphardScene.Kind.FLESH, target.position(), new Vec3(0, 1, 0),
                struggles(spellLevel), holdTime(spellLevel), power);
        s.setTarget(target);
        return s;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(holdTime(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.alphard.flesh", struggles(spellLevel)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.SLIME_BLOCK_PLACE);
    }
}
