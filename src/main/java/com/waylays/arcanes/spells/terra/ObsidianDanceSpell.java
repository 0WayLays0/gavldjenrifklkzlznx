package com.waylays.arcanes.spells.terra;

import com.waylays.arcanes.entity.terra.TerraScene;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/**
 * Obsidian Dance: eight shards of obsidian rise and circle the caster. Cast again looking at a foe and three of them strike it
 * from three sides, then come back; at no one in particular, and one goes to each foe about; crouching, and they all lock
 * into a great blade that sweeps what is before the caster.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class ObsidianDanceSpell extends TerraSpell {
    public ObsidianDanceSpell() {
        super("obsidian_dance", SpellRarity.EPIC, 6, 40, CastType.INSTANT, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 10;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
        this.baseManaCost = 75;
    }

    public static int duration(int spellLevel) {
        return 20 * (14 + 2 * spellLevel);
    }

    /** How many times the shards can be sent. */
    public static int orders(int spellLevel) {
        return 5 + spellLevel;
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        TerraScene dance = TerraScene.of(entity, TerraScene.Kind.DANCE, 4);
        if (dance == null || !again(this, entity)) {
            return true;
        }
        if (dance.freeShards() == 0) {
            return false;
        }
        if (!entity.isShiftKeyDown() && dance.foesFor(entity).isEmpty()) {
            tell(entity, "no_foe");
            return false;
        }
        return true;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        TerraScene dance = TerraScene.of(entity, TerraScene.Kind.DANCE, 4);
        if (dance != null && again(this, entity)) {
            dance.command(entity, entity.isShiftKeyDown());
        } else {
            if (dance != null) {
                dance.discard();
            }
            dance = raise(level, entity, this, spellLevel, getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, orders(spellLevel), duration(spellLevel) - 10);
            if (!(entity instanceof ServerPlayer) || castSource == CastSource.SCROLL) {
                dance.onTheirOwn();
            }
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The shards rise round the caster. */
    public static TerraScene raise(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        return TerraScene.spawn(level, caster, spell, spellLevel, TerraScene.Kind.DANCE, caster.position(), facing(caster), 1, duration(spellLevel), power);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.terra.shards", TerraScene.SHARDS, Utils.stringTruncation(p * .4f, 1), orders(spellLevel)),
                Component.translatable("ui.arcanes_oublies.terra.blade", Utils.stringTruncation(p * 1.5f, 1), Utils.stringTruncation(TerraScene.BLADE_REACH, 1)));
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return Optional.empty();
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
    }
}
