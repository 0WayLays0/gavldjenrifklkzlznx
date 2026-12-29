package com.waylays.arcanes.spells.trap;

import com.waylays.arcanes.entity.trap.TrapScene;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/** Unseen Wire: a wire stretched at the ankle across the way the caster faces, seen by nobody but them; the first enemy to cross it trips, is slowed a moment and shows. */
@AutoSpellConfig
public class UnseenWireSpell extends TrapSpell {
    public UnseenWireSpell() {
        super("unseen_wire", SpellRarity.COMMON, 8, 8, CastType.INSTANT, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 1;
        this.baseSpellPower = 5;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 12;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(1 * getPower(spellLevel, caster) / 5f, 1)),
                Component.translatable("ui.arcanes_oublies.trap.unseen_wire"), Component.translatable("ui.arcanes_oublies.trap.unseen"));
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (level instanceof ServerLevel server) {
            Vec3 at = aimedSpot(level, entity, 16).add(0, .02, 0);
            TrapScene.spawn(server, entity, TrapScene.Kind.WIRE, at, 1, 1200, getPower(spellLevel, entity) / 5f, Math.round(entity.getYRot()));
            // Only its caster hears it set
            if (entity instanceof ServerPlayer p) {
                p.playNotifySound(SoundEvents.TRIPWIRE_ATTACH, SoundSource.PLAYERS, .6f, 1.4f);
            }
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** Laid without a sound. */
    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
    }
}
