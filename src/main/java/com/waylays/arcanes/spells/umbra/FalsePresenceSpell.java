package com.waylays.arcanes.spells.umbra;

import com.waylays.arcanes.entity.umbra.DarkDouble;
import com.waylays.arcanes.registry.ModSounds;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * False Presence: black shapes of the caster rise out of the ground round each of their foes, and close in, walking
 * round them. One in three has a body, and falls on them; the others are lies, that go through them and are gone.
 * Nothing tells which is which.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class FalsePresenceSpell extends UmbraSpell {
    public static final float RANGE = 16;

    public FalsePresenceSpell() {
        super("false_presence", SpellRarity.RARE, 5, 25, CastType.INSTANT, SpellAnimations.ANIMATION_INSTANT_CAST);
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 5;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 80;
    }

    public static int duration(int spellLevel) {
        return 160 + 20 * spellLevel;
    }

    /** How many foes they come round, and how many come round each. */
    public static int foes(int spellLevel) {
        return 2 + (spellLevel + 1) / 2;
    }

    public static int each(int spellLevel) {
        return 4 + spellLevel / 2;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (surround(level, entity, this, spellLevel, getPower(spellLevel, entity)).isEmpty() && entity instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable("ui.arcanes_oublies.umbra.no_one"), true);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** They rise round the foes nearest to where the caster looks. */
    public static List<DarkDouble> surround(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        Vec3 look = caster.getLookAngle();
        List<LivingEntity> near = SpellUtil.enemiesAround(level, caster.position().add(look.scale(RANGE * .5)), RANGE * .85, caster, e -> !e.isSpectator() && !(e instanceof ArmorStand));
        near.sort(Comparator.comparingDouble(e -> e.distanceToSqr(caster)));
        List<DarkDouble> all = new ArrayList<>();
        for (LivingEntity foe : near.subList(0, Math.min(near.size(), foes(spellLevel)))) {
            int n = each(spellLevel), real = level.random.nextInt(3);
            float turn = level.random.nextFloat() * Mth.TWO_PI, r = DarkDouble.RING + foe.getBbWidth() * .5f;
            for (int i = 0; i < n; i++) {
                float a = turn + i * Mth.TWO_PI / n;
                Vec3 at = SpellUtil.groundAt(level, foe.position().add(Mth.cos(a) * r, 0, Mth.sin(a) * r), 3, 2);
                DarkDouble d = DarkDouble.spawn(level, caster, spell, DarkDouble.Role.PRESENCE, i % 3 == real, at, duration(spellLevel), power);
                d.haunt(foe, a, 16 + i * 9 + level.random.nextInt(8));
                all.add(d);
            }
            level.playSound(null, foe.getX(), foe.getY(), foe.getZ(), ModSounds.VOID_DOUBLE.get(), SoundSource.PLAYERS, 1.4f, .8f);
        }
        DarkDouble.lure(caster, all);
        return all;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.umbra.presences", each(spellLevel), foes(spellLevel)),
                Component.translatable("ui.arcanes_oublies.umbra.double_blow", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.arcanes_oublies.umbra.one_in_three"),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
    }
}
