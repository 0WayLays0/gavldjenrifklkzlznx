package com.waylays.arcanes.spells.umbra;

import com.waylays.arcanes.entity.umbra.DarkDouble;
import com.waylays.arcanes.entity.umbra.ReflectScene;
import com.waylays.arcanes.entity.umbra.UmbraScene;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Thousand Faces: the caster goes black, and there are ten, twenty of them, going off every way. One in three has a body
 * and fights; the others are lies, that a blow undoes. Nothing tells the caster from them: they are as black as they
 * are. Cast again, up to three times, to change places with the one they look at.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class ThousandFacesSpell extends UmbraSpell {
    /** How many times the caster can change places with one of them. */
    public static final int TRADES = 3;

    public ThousandFacesSpell() {
        super("thousand_faces", SpellRarity.LEGENDARY, 5, 120, CastType.LONG, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 30;
        this.baseSpellPower = 5;
        this.spellPowerPerLevel = 1;
        this.castTime = 20;
        this.baseManaCost = 220;
    }

    public static int duration(int spellLevel) {
        return 260 + 40 * spellLevel;
    }

    public static int faces(int spellLevel) {
        return 10 + 2 * spellLevel;
    }

    /** Changing places takes no time. */
    @Override
    public int getEffectiveCastTime(int spellLevel, @Nullable LivingEntity entity) {
        return entity instanceof ServerPlayer player && MagicData.getPlayerMagicData(player).getPlayerRecasts().hasRecastForSpell(getSpellId()) ? 0
                : super.getEffectiveCastTime(spellLevel, entity);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        List<DarkDouble> out = DarkDouble.of(entity, DarkDouble.Role.FACE);
        if (out.isEmpty()) {
            scatter(level, entity, this, spellLevel, getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, TRADES, duration(spellLevel) + 5);
        } else {
            DarkDouble to = DarkDouble.lookedAt(entity, out);
            if (to != null) {
                to.trade(entity);
            }
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The caster is a crowd. */
    public static List<DarkDouble> scatter(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        List<DarkDouble> all = new ArrayList<>();
        int n = faces(spellLevel), real = level.random.nextInt(3);
        float turn = level.random.nextFloat() * Mth.TWO_PI;
        for (int i = 0; i < n; i++) {
            float a = turn + i * Mth.TWO_PI / n, r = i % 2 == 0 ? 3 : 5.5f;
            DarkDouble d = DarkDouble.spawn(level, caster, spell, DarkDouble.Role.FACE, i % 3 == real, caster.position(), duration(spellLevel) - level.random.nextInt(30), power);
            d.stepAside(new Vec3(Mth.cos(a) * r, 0, Mth.sin(a) * r), 9);
            all.add(d);
        }
        ReflectScene.faceless(level, caster, spell, spellLevel, duration(spellLevel));
        UmbraScene.spawn(level, caster, null, spellLevel, UmbraScene.Kind.BURST, caster.position().add(0, 1, 0), new Vec3(0, 1, 0), 2.6f, 18, 0);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), ModSounds.VOID_FACES.get(), SoundSource.PLAYERS, 2.4f, 1);
        SpellUtil.cameraShake(level, caster.position(), 8, 12);
        DarkDouble.lure(caster, all);
        return all;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.umbra.faces", faces(spellLevel)),
                Component.translatable("ui.arcanes_oublies.umbra.one_in_three"),
                Component.translatable("ui.arcanes_oublies.umbra.double_blow", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.umbra.again_faces", TRADES));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
    }
}
