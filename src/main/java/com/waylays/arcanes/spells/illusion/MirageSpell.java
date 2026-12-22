package com.waylays.arcanes.spells.illusion;

import com.waylays.arcanes.entity.illusion.IllusionScene;
import com.waylays.arcanes.entity.illusion.MirageForm;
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
 * Mirage: where the caster aims, something appears that is not there. They choose what as it does: a treasure that draws
 * the greedy (and bursts when touched), two guards on watch, a beast whose roar sends creatures running, a fire, a wall that
 * hides whoever is behind it, a chasm in the ground. All of it can be walked through: no block is laid.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class MirageSpell extends IllusionSpell {
    public static final double RANGE = 32;

    public MirageSpell() {
        super("mirage", SpellRarity.UNCOMMON, 6, 16, CastType.INSTANT, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 6;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 0;
        this.baseManaCost = 45;
    }

    public static int duration(int spellLevel) {
        return 800 + 200 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        Vec3 at = SpellUtil.aimedGround(level, entity, RANGE);
        if (entity instanceof ServerPlayer player) {
            IllusionPackets.ask(player, IllusionPackets.MIRAGE, spellLevel, duration(spellLevel), at);
        } else {
            // A creature has no panel to choose on
            IllusionScene.mirage(level, entity, this, spellLevel, MirageForm.of(level.random.nextInt(MirageForm.values().length)), at, duration(spellLevel));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.illusion.chosen", MirageForm.values().length),
                Component.translatable("ui.arcanes_oublies.illusion.draws"),
                Component.translatable("ui.arcanes_oublies.illusion.scares"),
                Component.translatable("ui.arcanes_oublies.illusion.hides"),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.irons_spellbooks.distance", Utils.stringTruncation(RANGE, 1)));
    }
}
