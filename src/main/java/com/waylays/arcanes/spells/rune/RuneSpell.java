package com.waylays.arcanes.spells.rune;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Base of the Rune Magic spells: the school, the config, the caster's gesture and the spell's kind ({@link RuneCategory}),
 * shown first in its tooltip, before the lines of its own ({@link #info}).
 */
public abstract class RuneSpell extends AbstractSpell {
    private final ResourceLocation spellId;
    private final DefaultConfig defaultConfig;
    private final CastType castType;
    @Nullable
    private final AnimationHolder animation;

    /** {@code animation} null: Iron's own for the cast type. */
    protected RuneSpell(String name, SpellRarity minRarity, int maxLevel, int cooldownSeconds, CastType castType, @Nullable AnimationHolder animation) {
        this.spellId = ArcanesOublies.id(name);
        this.defaultConfig = new DefaultConfig()
                .setMinRarity(minRarity)
                .setSchoolResource(ModSchools.RUNE_RESOURCE)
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
        return animation != null ? AnimationHolder.pass() : super.getCastFinishAnimation();
    }

    /** The ground under {@code entity}. */
    protected static Vec3 feet(LivingEntity entity) {
        return SpellUtil.groundAt(entity.level(), entity.position(), 3, 1);
    }

    /** The horizontal direction of a yaw. */
    public static Vec3 direction(float yaw) {
        float r = yaw * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(r), 0, Mth.cos(r));
    }

    public float getPower(int spellLevel, @Nullable LivingEntity caster) {
        return getSpellPower(spellLevel, caster);
    }

    /**
     * The one {@code caster} looks at within {@code range} who may be helped: another player, or one of the caster's
     * allies (a tamed creature, a team-mate); null if none.
     */
    @Nullable
    protected static LivingEntity aimedAlly(LivingEntity caster, double range) {
        Vec3 eye = caster.getEyePosition(), end = eye.add(caster.getLookAngle().scale(range));
        LivingEntity best = null;
        double bestD = range * range;
        for (LivingEntity e : caster.level().getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(range),
                e -> e != caster && e.isAlive() && (e instanceof net.minecraft.world.entity.player.Player || SpellUtil.isAlly(caster, e)))) {
            if (e.getBoundingBox().inflate(.4).clip(eye, end).isPresent()) {
                double d = e.distanceToSqr(caster);
                if (d < bestD) {
                    bestD = d;
                    best = e;
                }
            }
        }
        return best;
    }

    /** Tells {@code entity} (a player) why the rune will not take, on their action bar. */
    protected static void refuse(LivingEntity entity, String key, Object... args) {
        if (entity instanceof net.minecraft.server.level.ServerPlayer p) {
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket(
                    Component.translatable("ui.arcanes_oublies.rune." + key, args).withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE)));
        }
    }

    /** Which of the four kinds it is. */
    public abstract RuneCategory category();

    /**
     * Cast at {@code target} by {@code caster}'s Arcane Dome, from inside it (the offensive runes do it, each its own
     * way, aimed at the one inside rather than where the caster looks). False if it cannot be cast at them.
     */
    public boolean domeStrike(Level level, int spellLevel, LivingEntity caster, LivingEntity target) {
        return false;
    }

    @Nullable
    private static List<RuneSpell> domeRunes;

    /** The runes an Arcane Dome casts: every offensive one. */
    public static List<RuneSpell> domeRunes() {
        if (domeRunes == null) {
            List<RuneSpell> out = new ArrayList<>();
            for (var entry : com.waylays.arcanes.registry.ModSpells.SPELLS.getEntries()) {
                if (entry.get() instanceof RuneSpell r && r.category() == RuneCategory.OFFENSIVE) {
                    out.add(r);
                }
            }
            domeRunes = List.copyOf(out);
        }
        return domeRunes;
    }

    /** The ground under {@code target}. */
    protected static Vec3 groundUnder(LivingEntity target) {
        return SpellUtil.groundAt(target.level(), target.position(), 3, 1);
    }

    /** Its own lines in the tooltip (under its kind). */
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of();
    }

    @Override
    public final List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        List<MutableComponent> lines = new ArrayList<>();
        RuneCategory c = category();
        lines.add(Component.translatable("gui.arcanes_oublies.rune.category", c.title())
                .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(c.color))));
        lines.addAll(info(spellLevel, caster));
        return lines;
    }
}
