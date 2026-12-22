package com.waylays.arcanes.spells.terra;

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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/** Base of Earth and Stone's spells: the school, the config and the caster's gesture. */
public abstract class TerraSpell extends AbstractSpell {
    /** How long the hand of a titan leaves its caster spent. */
    public static final int FATIGUE = 240;

    private final ResourceLocation spellId;
    private final DefaultConfig defaultConfig;
    @Nullable
    private final AnimationHolder animation;
    private final CastType castType;

    protected TerraSpell(String name, SpellRarity minRarity, int maxLevel, int cooldownSeconds, CastType castType, @Nullable AnimationHolder animation) {
        this.spellId = ArcanesOublies.id(name);
        this.defaultConfig = config(minRarity, maxLevel, cooldownSeconds);
        this.animation = animation;
        this.castType = castType;
    }

    static DefaultConfig config(SpellRarity minRarity, int maxLevel, int cooldownSeconds) {
        return new DefaultConfig()
                .setMinRarity(minRarity)
                .setSchoolResource(ModSchools.TERRA_RESOURCE)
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
     * Opens the {@code again} casts that follow the first of a spell that goes on (Iron's own recasts: free, at once), for a
     * player casting it for real (not from a scroll, which has nothing to cast again with), for {@code ticks}.
     */
    static void openRecast(AbstractSpell spell, int spellLevel, LivingEntity caster, CastSource castSource, @Nullable MagicData data, int again, int ticks) {
        if (caster instanceof ServerPlayer && data != null && castSource != CastSource.SCROLL && !data.getPlayerRecasts().hasRecastForSpell(spell.getSpellId())) {
            data.getPlayerRecasts().addRecast(new RecastInstance(spell.getSpellId(), spellLevel, again + 1, ticks, castSource, null), data);
        }
    }

    /** What the casts that follow were for is over: they close. */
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

    /** Whether {@code caster} still has casts of {@code spell} to follow the first (always, for one who is no player). */
    static boolean again(AbstractSpell spell, LivingEntity caster) {
        return !(caster instanceof ServerPlayer player) || MagicData.getPlayerMagicData(player).getPlayerRecasts().hasRecastForSpell(spell.getSpellId());
    }

    /** Says {@code key} over the hotbar of who cast it. */
    static void tell(LivingEntity caster, String key, Object... args) {
        if (caster instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable("ui.arcanes_oublies.terra." + key, args), true);
        }
    }

    protected abstract List<MutableComponent> info(int spellLevel, LivingEntity caster);

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return info(spellLevel, caster);
    }
}
