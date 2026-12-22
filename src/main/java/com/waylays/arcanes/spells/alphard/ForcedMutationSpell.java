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
 * Forced Mutation: Hydra shuts the foe they look at in a shell of flesh for three seconds (held, squeezed). When it
 * splits open the victim comes out changed for a while, one of three ways: bloated (bigger, heavier, slower), shrunk
 * (small and weak) or twisted (slow blows, clumsy steps).
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class ForcedMutationSpell extends AlphardSpell {
    public ForcedMutationSpell() {
        super("forced_mutation", SpellRarity.RARE, 5, 30, CastType.INSTANT, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 8;
        this.baseSpellPower = 4;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 55;
    }

    public static int mutationTime(int spellLevel) {
        return 200 + 40 * spellLevel;
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        return Utils.preCastTargetHelper(level, entity, playerMagicData, this, 14, .35f);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (playerMagicData.getAdditionalCastData() instanceof TargetEntityCastData data && level instanceof ServerLevel sl) {
            LivingEntity target = data.getTarget(sl);
            if (target != null) {
                shell(level, entity, this, spellLevel, target, getPower(spellLevel, entity));
            }
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The shell closes on {@code target}. */
    public static AlphardScene shell(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, LivingEntity target, float power) {
        AlphardScene s = AlphardScene.spawn(level, caster, spell, spellLevel, AlphardScene.Kind.SHELL, target.position(), new Vec3(0, 1, 0),
                Math.max(1, target.getBbHeight()), AlphardScene.SHELL_TIME + 5, power);
        s.setTarget(target);
        return s;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.alphard.mutation", Utils.timeFromTicks(mutationTime(spellLevel), 1)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.SLIME_BLOCK_PLACE);
    }
}
