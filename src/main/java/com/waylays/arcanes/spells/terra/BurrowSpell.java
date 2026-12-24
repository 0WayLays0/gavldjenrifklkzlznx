package com.waylays.arcanes.spells.terra;

import com.waylays.arcanes.entity.terra.LandScene;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/**
 * Burrow: the caster goes under the ground they stand on (soil or rock) and runs there, faster than on it, out of all reach,
 * nothing to be seen of them but the mound that goes with them. Cast again, or strike, to burst out: whoever stands there goes
 * up with the ground. They come out by themselves where there is no more ground to run in.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class BurrowSpell extends TerraSpell {
    public BurrowSpell() {
        super("burrow", SpellRarity.RARE, 6, 28, CastType.INSTANT, SpellAnimations.TOUCH_GROUND_ANIMATION);
        this.manaCostPerLevel = 8;
        this.baseSpellPower = 8;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
        this.baseManaCost = 65;
    }

    public static int duration(int spellLevel) {
        return 90 + 14 * spellLevel;
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        if (LandScene.on(entity, LandScene.Kind.BURROW) == null && !LandScene.diggable(entity)) {
            tell(entity, "no_ground");
            return false;
        }
        return true;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        LandScene under = LandScene.on(entity, LandScene.Kind.BURROW);
        if (under != null) {
            under.erupt(entity);
        } else {
            LandScene.burrow(level, entity, this, spellLevel, duration(spellLevel), getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, 1, duration(spellLevel) + 2);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.terra.under"),
                Component.translatable("ui.arcanes_oublies.terra.erupt", Utils.stringTruncation(getPower(spellLevel, caster), 1), Utils.stringTruncation(LandScene.ERUPT_R, 1)));
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return Optional.empty();
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
    }
}
