package com.waylays.arcanes.spells.arithmancy;

import com.waylays.arcanes.entity.arithmancy.ArithmancyScene;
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
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Optional;

/**
 * Euclid's Theorem: an immense figure of triangles, circles and polygons drawn round the caster, assembling into a
 * barrier that follows them, takes the blows meant for them and stops what is thrown at them; it adapts, each blow of a
 * kind it has already taken costing it less. Multiplied: two layers (twice as strong); divided: a small barrier on the
 * caster and on each ally near; rooted: one tight round the caster, stronger still, sending back what is thrown.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class EuclidSpell extends ArithmancySpell {
    /** How many allies a divided barrier reaches, how far. */
    public static final int DIV_MAX = 6;
    public static final double DIV_REACH = 10;

    public EuclidSpell() {
        super("euclid_theorem", SpellRarity.RARE, 5, 25, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 8;
        this.baseSpellPower = 20;
        this.spellPowerPerLevel = 8;
        this.castTime = 0;
        this.baseManaCost = 50;
    }

    public static int duration(int spellLevel) {
        return 160 + 30 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        Operator op = operator(spellLevel, entity, castSource, playerMagicData);
        cast(level, entity, this, getPower(spellLevel, entity), duration(spellLevel), op);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The barriers an operator makes of one (for the spell and the tests); {@code health}: what the plain one takes. */
    public static void cast(Level level, LivingEntity caster, ArithmancySpell spell, float health, int life, Operator op) {
        switch (op) {
            case MUL -> ArithmancyScene.barrier(level, caster, spell, caster, 4, health * 2, life, 2, op);
            case DIV -> {
                ArithmancyScene.barrier(level, caster, spell, caster, 1.6f, health * .45f, life, 1, op);
                int n = 0;
                for (LivingEntity a : level.getEntitiesOfClass(LivingEntity.class, new AABB(caster.position(), caster.position()).inflate(DIV_REACH),
                        e -> e != caster && e.isAlive() && SpellUtil.isAlly(caster, e))) {
                    if (n++ >= DIV_MAX) {
                        break;
                    }
                    ArithmancyScene.barrier(level, caster, spell, a, 1.6f, health * .45f, life, 1, op);
                }
            }
            case ROOT -> ArithmancyScene.barrier(level, caster, spell, caster, 2, health * 2.2f, life, 1, op);
            default -> ArithmancyScene.barrier(level, caster, spell, caster, 4, health, life, 1, op);
        }
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.arithmancy.euclid.absorbs", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.arithmancy.euclid.adapts"));
    }

    @Override
    protected List<MutableComponent> operators(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.arithmancy.euclid.mul"),
                Component.translatable("ui.arcanes_oublies.arithmancy.euclid.div"),
                Component.translatable("ui.arcanes_oublies.arithmancy.euclid.root"));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.AMETHYST_BLOCK_CHIME);
    }
}
