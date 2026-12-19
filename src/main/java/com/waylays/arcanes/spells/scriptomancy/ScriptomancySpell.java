package com.waylays.arcanes.spells.scriptomancy;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.registry.ModSchools;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Base of the Scriptomancy spells: the school, the config, the caster's gesture; the sentence they are cast with, read
 * from the caster's Codex of Scriptomancy (see {@link Inscription}), its mana taken over the spell's own (too little,
 * and the spell is cast without the words).
 */
public abstract class ScriptomancySpell extends AbstractSpell {
    private final ResourceLocation spellId;
    private final DefaultConfig defaultConfig;
    @Nullable
    private final AnimationHolder animation;

    protected ScriptomancySpell(String name, SpellRarity minRarity, int maxLevel, int cooldownSeconds, @Nullable AnimationHolder animation) {
        this.spellId = ArcanesOublies.id(name);
        this.defaultConfig = new DefaultConfig()
                .setMinRarity(minRarity)
                .setSchoolResource(ModSchools.SCRIPTOMANCY_RESOURCE)
                .setMaxLevel(maxLevel)
                .setCooldownSeconds(cooldownSeconds)
                .build();
        this.animation = animation;
    }

    @Override
    public CastType getCastType() {
        return CastType.INSTANT;
    }

    @Override
    public DefaultConfig getDefaultConfig() {
        return defaultConfig;
    }

    @Override
    public ResourceLocation getSpellResource() {
        return spellId;
    }

    @Override
    public AnimationHolder getCastStartAnimation() {
        return animation != null ? animation : super.getCastStartAnimation();
    }

    @Override
    public AnimationHolder getCastFinishAnimation() {
        return animation != null ? AnimationHolder.pass() : super.getCastFinishAnimation();
    }

    public float getPower(int spellLevel, @Nullable LivingEntity caster) {
        return getSpellPower(spellLevel, caster);
    }

    protected static Vec3 facing(LivingEntity caster) {
        float r = caster.getYRot() * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(r), 0, Mth.cos(r));
    }

    /** The sentence this cast is made with (its mana taken; at the cast, what the words do to the caster done). */
    protected Inscription inscription(int spellLevel, LivingEntity caster, CastSource source, @Nullable MagicData data) {
        if (source == CastSource.SCROLL) {
            return Inscription.NONE;
        }
        Inscription ins = Inscription.of(caster);
        if (ins.words().isEmpty()) {
            return ins;
        }
        if (data != null && caster instanceof Player p && !p.isCreative()) {
            float extra = getManaCost(spellLevel) * (ins.mana() - 1);
            if (data.getMana() < extra) {
                p.displayClientMessage(Component.translatable("gui.arcanes_oublies.scriptomancy.no_mana").withStyle(ChatFormatting.GOLD), true);
                return Inscription.NONE;
            }
            data.addMana(-extra);
        }
        ins.onCast(caster);
        return ins;
    }

    protected abstract List<MutableComponent> info(int spellLevel, LivingEntity caster);

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        List<MutableComponent> out = new ArrayList<>(info(spellLevel, caster));
        Inscription ins = caster == null ? Inscription.NONE : Inscription.of(caster);
        if (!ins.words().isEmpty()) {
            out.add(Component.translatable("ui.arcanes_oublies.scriptomancy.words", ins.text()));
        }
        return out;
    }
}
