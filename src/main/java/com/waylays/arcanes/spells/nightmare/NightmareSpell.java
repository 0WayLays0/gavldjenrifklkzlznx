package com.waylays.arcanes.spells.nightmare;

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
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/** Base of Nightmare's spells: the school, the config and the caster's gesture. */
public abstract class NightmareSpell extends AbstractSpell {
    private final ResourceLocation spellId;
    private final DefaultConfig defaultConfig;
    @Nullable
    private final AnimationHolder animation;
    private final CastType castType;

    protected NightmareSpell(String name, SpellRarity minRarity, int maxLevel, int cooldownSeconds, CastType castType, @Nullable AnimationHolder animation) {
        this(ModSchools.NIGHTMARE_RESOURCE, name, minRarity, maxLevel, cooldownSeconds, castType, animation);
    }

    /** For another school whose spells are scenes too (Teleportation). */
    protected NightmareSpell(ResourceLocation school, String name, SpellRarity minRarity, int maxLevel, int cooldownSeconds, CastType castType, @Nullable AnimationHolder animation) {
        this.spellId = ArcanesOublies.id(name);
        this.defaultConfig = new DefaultConfig()
                .setMinRarity(minRarity)
                .setSchoolResource(school)
                .setMaxLevel(maxLevel)
                .setCooldownSeconds(cooldownSeconds)
                .build();
        this.animation = animation;
        this.castType = castType;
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

    /** The scenes make their own sounds. */
    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
    }

    public float getPower(int spellLevel, @Nullable LivingEntity caster) {
        return getSpellPower(spellLevel, caster);
    }

    /** The horizontal direction {@code caster} faces. */
    public static Vec3 facing(LivingEntity caster) {
        float r = caster.getYRot() * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(r), 0, Mth.cos(r));
    }

    /** Tells {@code caster} so, over their hands. */
    public static void tell(LivingEntity caster, String key) {
        if (caster instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable(key), true);
        }
    }

    /** Which of {@code many} forms {@code caster} last chose for the spell {@code of}. */
    public static int chosen(LivingEntity caster, String of, int many) {
        return Math.floorMod(caster.getPersistentData().getInt("arcanes_nightmare_" + of), many);
    }

    /**
     * Crouched, a cast chooses the next of {@code many} forms instead (nothing is spent): tells its name ({@code key} and its number)
     * and returns true.
     */
    public static boolean choose(LivingEntity caster, String of, int many, String key) {
        if (!(caster instanceof ServerPlayer player) || !player.isShiftKeyDown()) {
            return false;
        }
        int next = (chosen(caster, of, many) + 1) % many;
        player.getPersistentData().putInt("arcanes_nightmare_" + of, next);
        player.displayClientMessage(Component.translatable(key + "." + next), true);
        return true;
    }

    /**
     * Opens {@code again} more casts of a spell that goes on (Iron's own recast: free, at once), for a player casting it for
     * real (not from a scroll, which has nothing to cast again with).
     */
    protected static void openRecast(AbstractSpell spell, int spellLevel, LivingEntity caster, CastSource castSource, @Nullable MagicData data, int again, int ticks) {
        if (caster instanceof ServerPlayer && data != null && castSource != CastSource.SCROLL && !data.getPlayerRecasts().hasRecastForSpell(spell.getSpellId())) {
            data.getPlayerRecasts().addRecast(new RecastInstance(spell.getSpellId(), spellLevel, again + 1, ticks, castSource, null), data);
        }
    }

    /** What the next cast of {@code spell} was for is over: it closes. */
    public static void closeRecast(String spell, LivingEntity caster) {
        if (caster instanceof ServerPlayer player) {
            String id = ArcanesOublies.id(spell).toString();
            var recasts = MagicData.getPlayerMagicData(player).getPlayerRecasts();
            if (recasts.hasRecastForSpell(id)) {
                recasts.removeRecast(recasts.getRecastInstance(id), RecastResult.TIMEOUT);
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
