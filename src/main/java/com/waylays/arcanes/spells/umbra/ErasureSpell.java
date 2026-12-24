package com.waylays.arcanes.spells.umbra;

import com.waylays.arcanes.entity.umbra.UmbraScene;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Erasure: a black crack runs from the raised hand to the foe it points at, and they are smashed out of the world: nothing
 * left of them but their shadow, burned on the ground. The blow weighs more the more they were already hurt (up to three
 * times), and spares no one under a fifth of their life but a boss. If they live, they rise out of their shadow after a
 * while, hurt once more; if not, the shadow stays where they stood.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class ErasureSpell extends UmbraSpell {
    public static final float RANGE = 24;

    public ErasureSpell() {
        super("erasure", SpellRarity.LEGENDARY, 5, 8, CastType.INSTANT, SpellAnimations.ANIMATION_INSTANT_CAST);
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 30;
        this.spellPowerPerLevel = 8;
        this.castTime = 0;
        this.baseManaCost = 60;
    }

    /** How long they stay a shadow. */
    public static int hold(int spellLevel) {
        return 50 + 6 * spellLevel;
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        return Utils.preCastTargetHelper(level, entity, playerMagicData, this, (int) RANGE, .35f);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (playerMagicData.getAdditionalCastData() instanceof TargetEntityCastData data && level instanceof ServerLevel sl) {
            LivingEntity target = data.getTarget(sl);
            if (target != null) {
                erase(level, entity, this, spellLevel, target, getPower(spellLevel, entity));
            }
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** {@code target} turned to their shadow, which falls away from the caster (a boss is hardly down before it rises). */
    public static UmbraScene erase(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, LivingEntity target, float power) {
        Vec3 away = target.position().subtract(caster.position()).multiply(1, 0, 1);
        int hold = UmbraScene.tooVast(target) ? UmbraScene.FLAT + 8 : hold(spellLevel);
        UmbraScene s = UmbraScene.spawn(level, caster, spell, spellLevel, UmbraScene.Kind.ERASURE, target.position(),
                away.lengthSqr() < 1.0E-3 ? facing(caster) : away, hold, 100000, power);
        s.setTarget(target);
        return s;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.umbra.erasure", Utils.stringTruncation(p, 1), Utils.stringTruncation(p * 3, 1)),
                Component.translatable("ui.arcanes_oublies.umbra.for_good", Math.round(UmbraScene.FOR_GOOD * 100)),
                Component.translatable("ui.arcanes_oublies.umbra.shadow", Utils.timeFromTicks(hold(spellLevel), 1)),
                Component.translatable("ui.irons_spellbooks.distance", Utils.stringTruncation(RANGE, 1)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
    }
}
