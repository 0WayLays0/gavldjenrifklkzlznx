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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Gearwright's Harness: four long jointed arms unfold from the caster's back and do as they are told: they push whoever is
 * before them, seize someone and throw them, take their bearer up off the ground and carry them from wall to wall. Cast
 * again, one of them holds a tome open before their eyes and turns its pages (mana comes back); once more, all is put away.
 * By themselves they catch what is shot at their bearer and throw it back. Each thing they do winds them up: they work
 * faster, and so does their bearer. On a creature's back, they strike by themselves whoever comes near.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class GearwrightHarnessSpell extends SteamSpell {
    public GearwrightHarnessSpell() {
        super("gearwrights_harness", SpellRarity.EPIC, 5, 45, CastType.LONG, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 15;
        this.baseSpellPower = 9;
        this.spellPowerPerLevel = 2;
        this.castTime = 20;
        this.baseManaCost = 110;
    }

    public static int duration(int spellLevel) {
        return 900 + 180 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        SteamScene worn = SteamScene.harnessOf(entity);
        if (worn != null && entity instanceof Player) {
            if (worn.reading()) {
                worn.stow();
            } else {
                worn.read();
            }
        } else {
            if (worn != null) {
                worn.discard();
            }
            wear(level, entity, this, spellLevel, getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, 2, duration(spellLevel) + 5);
            if (entity instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("gui.arcanes_oublies.harness.keys", Component.keybind("key.attack"), Component.keybind("key.use"),
                        Component.keybind("key.pickItem")), true);
            }
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    public static SteamScene wear(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        return SteamScene.spawn(level, caster, spell, spellLevel, SteamScene.Kind.HARNESS, caster.position().add(0, caster.getBbHeight() * .7, 0), facing(caster),
                duration(spellLevel), power);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.steam.pushes", Utils.stringTruncation(p * .45f, 1), Utils.stringTruncation(SteamScene.HARNESS_PUSH, 1)),
                Component.translatable("ui.arcanes_oublies.steam.seizes", Utils.stringTruncation(SteamScene.HARNESS_SEIZE, 1)),
                Component.translatable("ui.arcanes_oublies.steam.carries"),
                Component.translatable("ui.arcanes_oublies.steam.reads"),
                Component.translatable("ui.arcanes_oublies.steam.catches"),
                Component.translatable("ui.arcanes_oublies.steam.winds", SteamScene.WOUND * 3, SteamScene.WOUND * 2),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)));
    }
}
