package com.waylays.arcanes.spells.umbra;

import com.waylays.arcanes.entity.umbra.HollowScene;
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
 * Black Halo: a black sun stands at the caster's back, rays of it all round, its rim a thread of light. By itself, again and
 * again, one of its rays goes through the nearest foe before them. Cast again to throw it: it lies flat, wide as a cart, and
 * goes where they look, cutting all it meets, then comes home and cuts them again.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class BlackHaloSpell extends UmbraSpell {
    /** How many times it can be thrown. */
    public static final int THROWS = 5;

    public BlackHaloSpell() {
        super("black_halo", SpellRarity.LEGENDARY, 5, 45, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 22;
        this.baseSpellPower = 24;
        this.spellPowerPerLevel = 6;
        this.castTime = 0;
        this.baseManaCost = 160;
    }

    public static int duration(int spellLevel) {
        return 360 + 50 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        HollowScene worn = HollowScene.on(entity, HollowScene.Kind.HALO);
        if (worn != null) {
            worn.hurl(entity);
        } else {
            HollowScene.crown(level, entity, this, spellLevel, duration(spellLevel), getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, THROWS, duration(spellLevel));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.umbra.rays", Utils.stringTruncation(p * HollowScene.RAY_SHARE, 1), Utils.stringTruncation(HollowScene.RAY_EVERY / 20f, 1)),
                Component.translatable("ui.arcanes_oublies.umbra.thrown", THROWS, Utils.stringTruncation(p, 1)));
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
