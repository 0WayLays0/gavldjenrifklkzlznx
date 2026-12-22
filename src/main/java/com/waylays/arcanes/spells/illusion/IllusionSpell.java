package com.waylays.arcanes.spells.illusion;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.registry.ModSchools;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.ICastDataSerializable;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import io.redspace.ironsspellbooks.capabilities.magic.RecastInstance;
import io.redspace.ironsspellbooks.capabilities.magic.RecastResult;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/**
 * Base of Illusion Magic's spells (the Reflection, before the Nexus): the school, the config and the caster's gesture. None of
 * them touches the world: no harm done, no block laid, no one moved; they only deceive.
 */
public abstract class IllusionSpell extends AbstractSpell {
    private final ResourceLocation spellId;
    private final DefaultConfig defaultConfig;
    @Nullable
    private final AnimationHolder animation;
    private final CastType castType;

    protected IllusionSpell(String name, SpellRarity minRarity, int maxLevel, int cooldownSeconds, CastType castType, @Nullable AnimationHolder animation) {
        this.spellId = ArcanesOublies.id(name);
        this.defaultConfig = config(minRarity, maxLevel, cooldownSeconds);
        this.animation = animation;
        this.castType = castType;
    }

    static DefaultConfig config(SpellRarity minRarity, int maxLevel, int cooldownSeconds) {
        return new DefaultConfig()
                .setMinRarity(minRarity)
                .setSchoolResource(ModSchools.ILLUSION_RESOURCE)
                .setMaxLevel(maxLevel)
                .setCooldownSeconds(cooldownSeconds)
                .build();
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

    /** Each has its own sound, where it takes place. */
    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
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

    /** Whoever {@code caster} looks at within {@code range}, friend or foe, seen (not through a wall). */
    @Nullable
    public static LivingEntity lookedAt(Level level, LivingEntity caster, double range) {
        Vec3 eye = caster.getEyePosition(), end = eye.add(caster.getLookAngle().scale(range));
        HitResult wall = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        end = wall.getLocation();
        LivingEntity best = null;
        double nearest = Double.MAX_VALUE;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(1), e -> e != caster && e.isAlive() && !e.isSpectator())) {
            AABB body = e.getBoundingBox().inflate(.3);
            double d = body.contains(eye) ? 0 : body.clip(eye, end).map(eye::distanceToSqr).orElse(Double.MAX_VALUE);
            if (d < nearest) {
                nearest = d;
                best = e;
            }
        }
        return best;
    }

    /** Tells {@code caster} so, over their hands. */
    static void tell(LivingEntity caster, String key) {
        if (caster instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable(key), true);
        }
    }

    /** Whether {@code caster} is in the middle of this spell's recasts. */
    static boolean recasting(AbstractSpell spell, @Nullable LivingEntity caster) {
        return caster instanceof ServerPlayer player && MagicData.getPlayerMagicData(player).getPlayerRecasts().hasRecastForSpell(spell.getSpellId());
    }

    /** The horizontal direction {@code caster} faces. */
    public static Vec3 facing(LivingEntity caster) {
        float r = caster.getYRot() * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(r), 0, Mth.cos(r));
    }

    /**
     * Opens the second cast of a spell that goes on until it is cast again (Iron's own recast: free, at once), for a player
     * casting it for real (not from a scroll, which has nothing to cast again with).
     */
    static void openRecast(AbstractSpell spell, int spellLevel, LivingEntity caster, CastSource castSource, @Nullable MagicData data, int ticks) {
        openRecast(spell, spellLevel, caster, castSource, data, 1, ticks);
    }

    /** As above, {@code again} more casts. */
    static void openRecast(AbstractSpell spell, int spellLevel, LivingEntity caster, CastSource castSource, @Nullable MagicData data, int again, int ticks) {
        if (caster instanceof ServerPlayer && data != null && castSource != CastSource.SCROLL && !data.getPlayerRecasts().hasRecastForSpell(spell.getSpellId())) {
            data.getPlayerRecasts().addRecast(new RecastInstance(spell.getSpellId(), spellLevel, again + 1, ticks, castSource, null), data);
        }
    }

    /** What the second cast was for is over: it closes. */
    public static void closeRecast(AbstractSpell spell, LivingEntity caster) {
        if (caster instanceof ServerPlayer player) {
            var recasts = MagicData.getPlayerMagicData(player).getPlayerRecasts();
            if (recasts.hasRecastForSpell(spell.getSpellId())) {
                recasts.removeRecast(recasts.getRecastInstance(spell.getSpellId()), RecastResult.TIMEOUT);
            }
        }
    }

    @Override
    public void onRecastFinished(ServerPlayer serverPlayer, RecastInstance recastInstance, RecastResult recastResult, ICastDataSerializable castDataSerializable) {
        // Only players get a recast, but the base would crash on one without
        if (serverPlayer != null) {
            super.onRecastFinished(serverPlayer, recastInstance, recastResult, castDataSerializable);
        }
    }

    protected abstract List<MutableComponent> info(int spellLevel, LivingEntity caster);

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return info(spellLevel, caster);
    }
}
