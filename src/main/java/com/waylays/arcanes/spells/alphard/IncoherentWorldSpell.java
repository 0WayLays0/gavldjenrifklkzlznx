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
 * Incoherent World, Alphard's ultimate: Hydra lets loose the Authority of Alphard and an open stretch of the world round
 * them turns living (9 by 9 blocks at level 1, 3 more each level: 21 by 21 at level 5). Worse at each level:
 * <ol>
 * <li>the living ground slows and gnaws at the foes on it;</li>
 * <li>bone spines burst under them;</li>
 * <li>growths seize them all at once;</li>
 * <li>aberrant limbs push out of the ground among them;</li>
 * <li>the world rots them (withering, darkness).</li>
 * </ol>
 * It has no wall: every blow Hydra takes shortens it (half a second a point), so the way out is to strike Hydra.
 * The blocks themselves are not changed: the flesh and the twisted shapes are only seen.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class IncoherentWorldSpell extends AlphardSpell {
    public IncoherentWorldSpell() {
        super("incoherent_world", SpellRarity.LEGENDARY, 5, 180, CastType.LONG, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 30;
        this.baseSpellPower = 8;
        this.spellPowerPerLevel = 2;
        this.castTime = 40;
        this.baseManaCost = 250;
    }

    /** The side of the world turned, in blocks. */
    public static int side(int spellLevel) {
        return 9 + 3 * (spellLevel - 1);
    }

    public static int duration(int spellLevel) {
        return 300 + 60 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        unleash(level, entity, this, spellLevel, getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The world round {@code caster} turns (any earlier one of theirs comes undone). */
    public static AlphardScene unleash(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        AlphardScene old = AlphardScene.worldOf(caster);
        if (old != null) {
            old.discard();
        }
        AlphardScene w = AlphardScene.spawn(level, caster, spell, spellLevel, AlphardScene.Kind.WORLD, caster.position(), new Vec3(0, 1, 0),
                side(spellLevel), duration(spellLevel), power);
        w.setState(spellLevel);
        return w;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        int s = side(spellLevel);
        return List.of(Component.translatable("ui.arcanes_oublies.alphard.world", s, s),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.alphard.world_tier", spellLevel));
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return Optional.of(SoundEvents.WARDEN_HEARTBEAT);
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.WARDEN_ROAR);
    }
}
