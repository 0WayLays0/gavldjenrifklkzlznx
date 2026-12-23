package com.waylays.arcanes.spells.rune;

import com.waylays.arcanes.entity.rune.AlchemyRite;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.RecastInstance;
import io.redspace.ironsspellbooks.capabilities.magic.RecastResult;
import io.redspace.ironsspellbooks.api.spells.ICastDataSerializable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Sacrifice (alchemy, on and off): one of the caster's senses, chosen at random, is given up (sight, speed, balance,
 * or some health) for spider legs of rune-stone on their back, which strike when a player presses the right button (a
 * creature's strike by themselves) whoever is near, or whom the caster looks at, further than a hand reaches, throwing them
 * back and leaving them withered or in darkness. Cast again to end it:
 * for a player that second cast is Iron's recast (free, at once, whatever their mana), open as long as the legs are on.
 * It has no end of its own, but the red lightning in the legs grows the longer they are kept, and after two minutes it
 * turns on the caster, harder each minute. INSPIRED by the "kagune" of a manga (Tokyo Ghoul): an original rune.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class SacrificeSpell extends RuneSpell {
    public SacrificeSpell() {
        super("sacrifice", SpellRarity.EPIC, 5, 1, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 5;
        this.baseSpellPower = 4;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 40;
    }

    @Override
    public RuneCategory category() {
        return RuneCategory.ALCHEMY;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.arcanes_oublies.rune.sacrifice_click"),
                Component.translatable("ui.arcanes_oublies.rune.sacrifice_reach", Utils.stringTruncation(AlchemyRite.LEGS_AIM, 1)),
                Component.translatable("ui.arcanes_oublies.rune.sacrifice_price", Utils.timeFromTicks(AlchemyRite.BACKLASH, 1)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.SPIDER_AMBIENT);
    }

    /** How long the recast that ends the legs stays open (an hour: the legs have no end of their own). */
    public static final int RECAST_TICKS = 20 * 60 * 60;

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        AlchemyRite legs = toggle(level, spellLevel, entity);
        // Called up: the cast that sends them away is open as a recast (no mana, no wait); sent away, Iron's closes it
        if (legs != null && entity instanceof ServerPlayer && playerMagicData != null && castSource != CastSource.SCROLL
                && !playerMagicData.getPlayerRecasts().hasRecastForSpell(getSpellId())) {
            playerMagicData.getPlayerRecasts().addRecast(new RecastInstance(getSpellId(), spellLevel, 2, RECAST_TICKS, castSource, null), playerMagicData);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** Sending them away takes no time. */
    @Override
    public int getEffectiveCastTime(int spellLevel, @javax.annotation.Nullable LivingEntity entity) {
        return 0;
    }

    @Override
    public void onRecastFinished(ServerPlayer serverPlayer, RecastInstance recastInstance, RecastResult recastResult, ICastDataSerializable castDataSerializable) {
        // Only players get the recast, but the base would crash on a recast without one
        if (serverPlayer != null) {
            super.onRecastFinished(serverPlayer, recastInstance, recastResult, castDataSerializable);
        }
    }

    /** The legs went on their own (their caster died, or left): the recast that would have sent them away closes. */
    public static void closeRecast(LivingEntity caster) {
        if (caster instanceof ServerPlayer player) {
            var recasts = MagicData.getPlayerMagicData(player).getPlayerRecasts();
            var id = com.waylays.arcanes.registry.ModSpells.SACRIFICE.get().getSpellId();
            if (recasts.hasRecastForSpell(id)) {
                recasts.removeRecast(recasts.getRecastInstance(id), RecastResult.TIMEOUT);
            }
        }
    }

    /** The legs called up, or sent away if they are on; null when they went. */
    @javax.annotation.Nullable
    public AlchemyRite toggle(Level level, int spellLevel, LivingEntity entity) {
        AlchemyRite on = AlchemyRite.legsOf(entity);
        if (on != null) {
            on.sentAway();
            refuse(entity, "sacrifice_off");
            return null;
        }
        AlchemyRite legs = AlchemyRite.sacrifice(level, entity, this, spellLevel, getPower(spellLevel, entity));
        if (entity instanceof Player p) {
            p.displayClientMessage(Component.translatable("ui.arcanes_oublies.rune.sacrifice_on",
                    Component.translatable("ui.arcanes_oublies.rune.sense." + legs.sense().name().toLowerCase(Locale.ROOT))).withStyle(ChatFormatting.DARK_RED), true);
        }
        return legs;
    }
}
