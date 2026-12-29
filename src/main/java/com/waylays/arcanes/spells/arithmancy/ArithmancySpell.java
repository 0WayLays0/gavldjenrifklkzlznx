package com.waylays.arcanes.spells.arithmancy;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.registry.ModSchools;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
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
 * Base of the Arithmancy spells: the school, the config, the caster's gesture; the operator they are cast with (see
 * {@link Operator}), its mana (more for multiplied, less for divided, a little more for rooted: taken or given back
 * over the spell's own cost when it is cast; too little mana for it and the spell is cast without it).
 */
public abstract class ArithmancySpell extends AbstractSpell {
    private final ResourceLocation spellId;
    private final DefaultConfig defaultConfig;
    private final CastType castType;
    @Nullable
    private final AnimationHolder animation;

    protected ArithmancySpell(String name, SpellRarity minRarity, int maxLevel, int cooldownSeconds, CastType castType, @Nullable AnimationHolder animation) {
        this.spellId = ArcanesOublies.id(name);
        this.defaultConfig = new DefaultConfig()
                .setMinRarity(minRarity)
                .setSchoolResource(ModSchools.ARITHMANCY_RESOURCE)
                .setMaxLevel(maxLevel)
                .setCooldownSeconds(cooldownSeconds)
                .build();
        this.castType = castType;
        this.animation = animation;
    }

    @Override
    public CastType getCastType() {
        return castType;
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
        return animation != null && castType == CastType.INSTANT ? AnimationHolder.pass() : super.getCastFinishAnimation();
    }

    public float getPower(int spellLevel, @Nullable LivingEntity caster) {
        return getSpellPower(spellLevel, caster);
    }

    /** The horizontal direction the caster faces. */
    protected static Vec3 facing(LivingEntity caster) {
        float r = caster.getYRot() * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(r), 0, Mth.cos(r));
    }

    /**
     * The operator this cast is made with, its mana settled: none from a scroll or without the codex; the extra mana of a
     * dearer one taken (or, if it is lacking, none), the mana saved by a cheaper one given back.
     */
    protected Operator operator(int spellLevel, LivingEntity caster, CastSource source, @Nullable MagicData data) {
        if (source == CastSource.SCROLL) {
            return Operator.NONE;
        }
        Operator op = Operator.active(caster);
        if (op == Operator.NONE || data == null || !(caster instanceof Player player) || player.isCreative()) {
            return op;
        }
        float extra = getManaCost(spellLevel) * (op.mana - 1);
        if (extra > 0) {
            if (data.getMana() < extra) {
                player.displayClientMessage(Component.translatable("gui.arcanes_oublies.arithmancy.no_mana", op.symbol).withStyle(ChatFormatting.GOLD), true);
                return Operator.NONE;
            }
            data.addMana(-extra);
        } else if (extra < 0) {
            float max = (float) caster.getAttributeValue(AttributeRegistry.MAX_MANA);
            data.addMana(Math.max(0, Math.min(-extra, max - data.getMana())));
        }
        return op;
    }

    /** What the spell does (its numbers), without an operator. */
    protected abstract List<MutableComponent> info(int spellLevel, LivingEntity caster);

    /** What each operator changes in it. */
    protected List<MutableComponent> operators(int spellLevel, LivingEntity caster) {
        return List.of();
    }

    /** Whether an operator changes it (the great theorems; the small sums are the same whatever it is). */
    protected boolean operated() {
        return true;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        List<MutableComponent> out = new ArrayList<>(info(spellLevel, caster));
        Operator op = caster == null ? Operator.NONE : Operator.active(caster);
        if (op != Operator.NONE && operated()) {
            out.add(Component.translatable("ui.arcanes_oublies.arithmancy.operator", op.symbol));
        }
        out.addAll(operators(spellLevel, caster));
        out.add(Component.translatable("ui.arcanes_oublies.arithmancy.foresight", Math.round(ArithmancyEvents.foresight(1) * 100),
                Math.round(ArithmancyEvents.foresight(3) * 100)));
        return out;
    }
}
