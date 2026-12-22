package com.waylays.arcanes.spells.illusion;

import com.waylays.arcanes.entity.illusion.Echoes;
import com.waylays.arcanes.entity.illusion.Figment;
import com.waylays.arcanes.registry.ModSounds;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Echo: what the caster did in the last three seconds is seen again, in the same place: they are seen coming, turning,
 * striking, over and over, while they are already elsewhere.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class EchoSpell extends IllusionSpell {
    public EchoSpell() {
        super("echo", SpellRarity.UNCOMMON, 6, 14, CastType.INSTANT, SpellAnimations.ANIMATION_INSTANT_CAST);
        this.manaCostPerLevel = 4;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 0;
        this.baseManaCost = 30;
    }

    /** How many times it is seen again. */
    public static int times(int spellLevel) {
        return 2 + spellLevel / 2;
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        return true;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        repeat(level, entity, this, spellLevel);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** What {@code caster} did, again: null if they have only just come. */
    @Nullable
    public static Figment repeat(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel) {
        List<Echoes.Frame> past = Echoes.of(caster);
        if (past.isEmpty()) {
            return null;
        }
        Figment f = Figment.spawn(level, caster, spell, Figment.Role.ECHO, past.getFirst().at(), past.size() * times(spellLevel) + 40, 2);
        f.replay(past, times(spellLevel));
        Figment.lure(caster, List.of(f), 16);
        level.playSound(null, f.getX(), f.getY(), f.getZ(), ModSounds.ILLUSION_ECHO.get(), SoundSource.PLAYERS, 1.2f, 1);
        return f;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.illusion.seen_again", Echoes.KEPT / 20),
                Component.translatable("ui.arcanes_oublies.illusion.times", times(spellLevel)));
    }
}
