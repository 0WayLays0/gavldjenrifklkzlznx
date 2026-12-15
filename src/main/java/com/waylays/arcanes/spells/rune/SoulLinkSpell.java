package com.waylays.arcanes.spells.rune;

import com.waylays.arcanes.ArcanesConfig;
import com.waylays.arcanes.entity.rune.RuneArt;
import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.magic.MagicData;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Soul Link (support): a chain of light binds the caster to the ally they look at; half of every blow the ally is dealt goes
 * onto the caster instead, and the ally heals a little each second, while they stay within 32 blocks.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class SoulLinkSpell extends RuneSpell {
    public SoulLinkSpell() {
        super("soul_link", SpellRarity.RARE, 5, 30, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 6;
        this.baseSpellPower = 2;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 40;
    }

    @Override
    public RuneCategory category() {
        return RuneCategory.SUPPORT;
    }

    private static int duration(int spellLevel) {
        return 300 + 60 * spellLevel;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.rune.link_heal", Utils.stringTruncation(1 + getPower(spellLevel, caster) * .25f, 1)),
                Component.translatable("ui.irons_spellbooks.effect_length", Utils.timeFromTicks(duration(spellLevel), 1)));
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        if (aimedAlly(entity, 20) == null) {
            refuse(entity, "no_ally");
            return false;
        }
        return true;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        LivingEntity ally = aimedAlly(entity, 20);
        if (ally != null) {
            RuneArt link = RuneArt.spawn(level, entity, this, RuneArt.Kind.LINK, entity.position(), direction(entity.getYRot()), 1, duration(spellLevel),
                    getPower(spellLevel, entity));
            link.setTarget(ally);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }
}
