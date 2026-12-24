package com.waylays.arcanes.spells.umbra;

import io.redspace.ironsspellbooks.capabilities.magic.TargetEntityCastData;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import io.redspace.ironsspellbooks.api.util.Utils;
import com.waylays.arcanes.entity.umbra.ShadeScene;
import com.waylays.arcanes.entity.umbra.UmbraScene;
import net.minecraft.world.entity.player.Player;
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
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Base of the Void's spells (the school of the Eclipse): the school, the config and the caster's gesture. Stronger than any
 * other, they are the staff's and those they name (see {@link com.waylays.arcanes.umbra.VoidBearers}): not to be made, nor found.
 */
public abstract class UmbraSpell extends AbstractSpell {
    private final ResourceLocation spellId;
    private final DefaultConfig defaultConfig;
    @Nullable
    private final AnimationHolder animation;
    private final CastType castType;

    protected UmbraSpell(String name, SpellRarity minRarity, int maxLevel, int cooldownSeconds, CastType castType, @Nullable AnimationHolder animation) {
        this.spellId = ArcanesOublies.id(name);
        this.defaultConfig = config(minRarity, maxLevel, cooldownSeconds);
        this.animation = animation;
        this.castType = castType;
    }

    static DefaultConfig config(SpellRarity minRarity, int maxLevel, int cooldownSeconds) {
        return new DefaultConfig()
                .setMinRarity(minRarity)
                .setSchoolResource(ModSchools.UMBRA_RESOURCE)
                .setMaxLevel(maxLevel)
                .setCooldownSeconds(cooldownSeconds)
                .build();
    }

    /** Whether {@code entity} looks at someone within {@code range} the void can take hold of (told so if they are too vast for it). */
    static boolean aimed(AbstractSpell spell, Level level, LivingEntity entity, MagicData data, int range) {
        if (!Utils.preCastTargetHelper(level, entity, data, spell, range, .35f)) {
            return false;
        }
        if (data.getAdditionalCastData() instanceof TargetEntityCastData aim && level instanceof ServerLevel sl) {
            LivingEntity target = aim.getTarget(sl);
            if (target != null && UmbraScene.tooVast(target)) {
                if (entity instanceof ServerPlayer player) {
                    player.displayClientMessage(Component.translatable("ui.arcanes_oublies.umbra.too_strong"), true);
                }
                return false;
            }
        }
        return true;
    }

    /** Whom it was aimed at, if they can be taken hold of, and no one else has them. */
    @Nullable
    static LivingEntity target(Level level, MagicData data) {
        LivingEntity target = data.getAdditionalCastData() instanceof TargetEntityCastData aim && level instanceof ServerLevel sl ? aim.getTarget(sl) : null;
        return target == null || !target.isAlive() || UmbraScene.tooVast(target) || ShadeScene.holding(target) != null ? null : target;
    }

    @Override
    public boolean allowLooting() {
        return false;
    }

    @Override
    public boolean canBeCraftedBy(Player player) {
        return false;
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
