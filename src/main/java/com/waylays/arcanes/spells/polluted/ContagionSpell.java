package com.waylays.arcanes.spells.polluted;

import com.waylays.arcanes.entity.polluted.PollutedScene;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/**
 * Contagion: the spreading one. A gout of red smoke clings to the creature the caster looks at (friend or foe), bites it
 * every second, and jumps to everyone who comes within a few blocks of one who has it, then from them to the next:
 * a crowd, a group of friends, a fight side by side are its fodder. The caster alone is never caught.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class ContagionSpell extends PollutedSpell {
    public static final float RANGE = 24;

    public ContagionSpell() {
        super("contagion", SpellRarity.RARE, 5, 22, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 5;
        this.baseSpellPower = 2;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 40;
    }

    public static int duration(int spellLevel) {
        return 120 + 20 * spellLevel;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.polluted.bite", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.irons_spellbooks.effect_length", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.polluted.spreads", Utils.stringTruncation(PollutedScene.CONTAGION_REACH, 1)));
    }

    /** The creature {@code caster} looks at within reach, whoever it is; null if none. */
    @Nullable
    static LivingEntity aimed(Level level, LivingEntity caster) {
        HitResult hit = Utils.raycastForEntity(level, caster, RANGE, true, .6f);
        if (hit instanceof EntityHitResult e && e.getEntity() instanceof LivingEntity living && living != caster && living.isAlive()
                && !(living instanceof ArmorStand)) {
            return living;
        }
        return null;
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        if (aimed(level, entity) != null) {
            return true;
        }
        if (entity instanceof ServerPlayer p) {
            p.connection.send(new ClientboundSetActionBarTextPacket(Component.translatable("ui.arcanes_oublies.polluted.no_target")
                    .withStyle(ChatFormatting.RED)));
        }
        return false;
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.FIRE_EXTINGUISH);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        LivingEntity target = aimed(level, entity);
        if (target != null) {
            infect(level, spellLevel, entity, target);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The contagion set on {@code target}. */
    public PollutedScene infect(Level level, int spellLevel, LivingEntity caster, LivingEntity target) {
        PollutedScene s = PollutedScene.spawn(level, caster, this, PollutedScene.Kind.CONTAGION, target.position(), 1, duration(spellLevel),
                getPower(spellLevel, caster), 0);
        s.infect(target);
        return s;
    }
}
