package com.waylays.arcanes.spells.illusion;

import com.waylays.arcanes.entity.illusion.IllusionScene;
import com.waylays.arcanes.entity.illusion.PhantomCry;
import com.waylays.arcanes.network.IllusionPackets;
import com.waylays.arcanes.spells.SpellUtil;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Phantom Sound: something is heard where there is nothing, as far as the caster can aim: steps that go away, voices, a growl,
 * a blast, a door, a scream. They choose which. Creatures that hear it go and see.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class PhantomSoundSpell extends IllusionSpell {
    public static final double RANGE = 48;

    public PhantomSoundSpell() {
        super("phantom_sound", SpellRarity.COMMON, 5, 8, CastType.INSTANT, SpellAnimations.ANIMATION_INSTANT_CAST);
        this.manaCostPerLevel = 3;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 0;
        this.baseManaCost = 20;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        Vec3 at = SpellUtil.aimedSpot(level, entity, reach(spellLevel));
        if (entity instanceof ServerPlayer player) {
            IllusionPackets.ask(player, IllusionPackets.SOUND, spellLevel, 0, at);
        } else {
            IllusionScene.sound(level, entity, this, spellLevel, PhantomCry.of(level.random.nextInt(PhantomCry.values().length)), at);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    public static double reach(int spellLevel) {
        return RANGE + 6 * (spellLevel - 1);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.illusion.sounds", PhantomCry.values().length),
                Component.translatable("ui.arcanes_oublies.illusion.investigate"),
                Component.translatable("ui.irons_spellbooks.distance", Utils.stringTruncation(reach(spellLevel), 1)));
    }
}
