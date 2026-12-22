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
 * Aberrant Carapace: plates, bone and growths cover Hydra. It takes part of every blow (35%, 5% more a level), and
 * every two seconds it shoots spines at the foes too near, hurting them and throwing them back.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class AberrantCarapaceSpell extends AlphardSpell {
    public AberrantCarapaceSpell() {
        super("aberrant_carapace", SpellRarity.RARE, 5, 40, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 8;
        this.baseSpellPower = 4;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 60;
    }

    public static int duration(int spellLevel) {
        return 300 + 60 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        cover(level, entity, this, spellLevel, getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The carapace covers {@code caster} (a fresh one replaces the old). */
    public static AlphardScene cover(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        AlphardScene old = AlphardScene.carapaceOf(caster);
        if (old != null) {
            old.discard();
        }
        return AlphardScene.spawn(level, caster, spell, spellLevel, AlphardScene.Kind.CARAPACE, caster.position(), new Vec3(0, 1, 0), 1,
                duration(spellLevel), power);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.alphard.carapace", (int) (100 * Math.min(.65f, .35f + .05f * (spellLevel - 1)))),
                Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster) * .5f, 1)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.BONE_BLOCK_PLACE);
    }
}
