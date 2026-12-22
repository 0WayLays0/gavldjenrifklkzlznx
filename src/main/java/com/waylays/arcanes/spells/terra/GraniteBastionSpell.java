package com.waylays.arcanes.spells.terra;

import com.waylays.arcanes.entity.terra.Ground;
import com.waylays.arcanes.entity.terra.TerraScene;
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

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/**
 * Granite Bastion: plates of granite climb over the caster's arms, legs and chest. Blows of the body bite far less, and the
 * caster is heavier for it. Cast again near rocks to draw one more layer from them (three at most, each heavier); cast
 * again crouching to let it fall.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class GraniteBastionSpell extends TerraSpell {
    public GraniteBastionSpell() {
        super("granite_bastion", SpellRarity.RARE, 6, 45, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 0;
        this.baseManaCost = 60;
    }

    public static int duration(int spellLevel) {
        return 20 * (20 + 4 * spellLevel);
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        TerraScene worn = TerraScene.of(entity, TerraScene.Kind.BASTION, 4);
        if (worn == null || !again(this, entity) || entity.isShiftKeyDown()) {
            return true;
        }
        if (worn.state() >= TerraScene.LAYERS) {
            tell(entity, "full");
            return false;
        }
        if (Ground.rocksNear(level, entity.position(), 5, TerraScene.ROCKS_NEEDED) < TerraScene.ROCKS_NEEDED) {
            tell(entity, "no_rock");
            return false;
        }
        return true;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (wear(level, entity, this, spellLevel, getPower(spellLevel, entity)) != null) {
            openRecast(this, spellLevel, entity, castSource, playerMagicData, TerraScene.LAYERS, duration(spellLevel) - TerraScene.FALL_APART);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The plates put on; one more layer of them if they are worn, or, crouching, none any more. The scene if they are new. */
    @Nullable
    public static TerraScene wear(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        TerraScene worn = TerraScene.of(caster, TerraScene.Kind.BASTION, 4);
        if (worn != null && again(spell, caster)) {
            if (caster.isShiftKeyDown()) {
                worn.sentAway();
                closeRecast(spell, caster);
            } else {
                worn.absorb();
            }
            return null;
        }
        if (worn != null) {
            worn.discard();
        }
        return TerraScene.spawn(level, caster, spell, spellLevel, TerraScene.Kind.BASTION, caster.position(), new Vec3(0, 0, 1), 1, duration(spellLevel), power);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.terra.bastion"),
                Component.translatable("ui.arcanes_oublies.terra.bastion_again"),
                Component.translatable("ui.arcanes_oublies.terra.crouch_drop"));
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
