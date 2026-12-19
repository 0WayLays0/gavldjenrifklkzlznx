package com.waylays.arcanes.spells.rune;

import com.waylays.arcanes.entity.rune.AlchemyRite;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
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
 * or some health) for spider legs of rune-stone on their back, which strike whoever comes near (or whom the caster looks
 * at, further than a hand reaches), throwing them back and leaving them withered or in darkness. Cast again to end it.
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
                Component.translatable("ui.arcanes_oublies.rune.sacrifice_reach", Utils.stringTruncation(AlchemyRite.LEGS_AIM, 1)),
                Component.translatable("ui.arcanes_oublies.rune.sacrifice_price", Utils.timeFromTicks(AlchemyRite.BACKLASH, 1)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.SPIDER_AMBIENT);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        toggle(level, spellLevel, entity);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The legs called up, or sent away if they are on; null when they went. */
    @javax.annotation.Nullable
    public AlchemyRite toggle(Level level, int spellLevel, LivingEntity entity) {
        AlchemyRite on = AlchemyRite.legsOf(entity);
        if (on != null) {
            on.discard();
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
