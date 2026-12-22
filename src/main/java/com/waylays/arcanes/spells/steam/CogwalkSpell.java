package com.waylays.arcanes.spells.steam;

import com.waylays.arcanes.entity.steam.SteamScene;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Cogwalk: wheels of brass turn up under the caster's feet wherever they step in the air: they walk there as on the ground,
 * each jump a storey higher; crouching lets them down. Cast again to have done with it.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class CogwalkSpell extends SteamSpell {
    public CogwalkSpell() {
        super("cogwalk", SpellRarity.UNCOMMON, 5, 25, CastType.INSTANT, SpellAnimations.ANIMATION_INSTANT_CAST);
        this.manaCostPerLevel = 8;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 0;
        this.baseManaCost = 60;
    }

    public static int duration(int spellLevel) {
        return 200 + 100 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        SteamScene walk = SteamScene.cogwalkOf(entity);
        if (walk != null) {
            walk.stepDown();
        } else {
            begin(level, entity, this, spellLevel);
            openRecast(this, spellLevel, entity, castSource, playerMagicData, 1, duration(spellLevel) + 5);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    public static SteamScene begin(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel) {
        return SteamScene.spawn(level, caster, spell, spellLevel, SteamScene.Kind.COGWALK, caster.position(), facing(caster), duration(spellLevel), 1);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.steam.walks"),
                Component.translatable("ui.arcanes_oublies.steam.crouch"),
                Component.translatable("ui.arcanes_oublies.steam.again_down"));
    }
}
