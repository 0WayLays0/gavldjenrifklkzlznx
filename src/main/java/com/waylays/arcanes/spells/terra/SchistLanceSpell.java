package com.waylays.arcanes.spells.terra;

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

import java.util.List;
import java.util.Optional;

/**
 * Schist Lance: slabs of schist leave the ground and lock together over the caster's shoulder into a great lance, which flies at
 * what they look at, through glass, leaves and the like. Cast again before it lands to break it into seven.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class SchistLanceSpell extends TerraSpell {
    public SchistLanceSpell() {
        super("schist_lance", SpellRarity.RARE, 8, 18, CastType.INSTANT, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 6;
        this.baseSpellPower = 14;
        this.spellPowerPerLevel = 3;
        this.castTime = 0;
        this.baseManaCost = 45;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        TerraScene lance = TerraScene.of(entity, TerraScene.Kind.LANCE, 90);
        if (lance != null && lance.state() < 2 && again(this, entity)) {
            lance.shatter(entity);
            closeRecast(this, entity);
        } else {
            raise(level, entity, this, spellLevel, getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, 1, TerraScene.LANCE_FORM + TerraScene.LANCE_FLIGHT);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The lance begins to come together. */
    public static TerraScene raise(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        return TerraScene.spawn(level, caster, spell, spellLevel, TerraScene.Kind.LANCE, TerraScene.shoulder(caster, 1), caster.getLookAngle(), 1, 200, power);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(p, 1)),
                Component.translatable("ui.arcanes_oublies.terra.pieces", TerraScene.PIECES, Utils.stringTruncation(p * TerraScene.PIECE_SHARE, 1)),
                Component.translatable("ui.arcanes_oublies.terra.frail", TerraScene.FRAIL_MAX));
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
