package com.waylays.arcanes.spells.umbra;

import com.waylays.arcanes.entity.umbra.ForgeForm;
import com.waylays.arcanes.entity.umbra.ReflectScene;
import com.waylays.arcanes.network.ForgePackets;
import io.redspace.ironsspellbooks.api.magic.MagicData;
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
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Optional;

/**
 * Abyssal Forge: a black mass gathers before the caster, who chooses what it is to be: a blade, an axe, a pickaxe, a
 * shield, a bridge or a wall. It takes that shape, all black and shapeless at the edges, then hardens: solid, and there
 * to be used, for a time.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class AbyssalForgeSpell extends UmbraSpell {
    public AbyssalForgeSpell() {
        super("abyssal_forge", SpellRarity.RARE, 5, 30, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 10;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
        this.baseManaCost = 70;
    }

    /** How long what it makes lasts. */
    public static int duration(int spellLevel) {
        return 800 + 200 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        ReflectScene mass = ReflectScene.forge(level, entity, this, spellLevel, getPower(spellLevel, entity), duration(spellLevel));
        if (entity instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new ForgePackets.Open());
        } else {
            mass.shape(ForgeForm.BLADE);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.umbra.forged", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.arcanes_oublies.umbra.bridge", ReflectScene.bridge(spellLevel)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
    }
}
