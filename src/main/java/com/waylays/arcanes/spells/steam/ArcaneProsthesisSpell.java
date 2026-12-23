package com.waylays.arcanes.spells.steam;

import com.waylays.arcanes.entity.steam.ArmForm;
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
 * Arcane Prosthesis: an arm of violet enamel and chased gold comes together in place of the caster's own, and stays till the
 * spell is cast again. Stronger than theirs, it turns into what they choose on its panel (a right click): a cannon to be armed
 * before it fires, a lamp that lights their way and burns whoever it is broken on, a pincer or a spring, used with a left
 * click, nothing in hand.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class ArcaneProsthesisSpell extends SteamSpell {
    public ArcaneProsthesisSpell() {
        super("arcane_prosthesis", SpellRarity.RARE, 8, 12, CastType.INSTANT, SpellAnimations.ANIMATION_INSTANT_CAST);
        this.manaCostPerLevel = 8;
        this.baseSpellPower = 8;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
        this.baseManaCost = 70;
    }

    /** How long it lasts, if it is not folded away. */
    public static final int LIFE = 20 * 600;

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        SteamScene arm = SteamScene.armOf(entity);
        if (arm != null) {
            arm.fold();
        } else {
            attach(level, entity, this, spellLevel, getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, 1, LIFE + 5);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The arm put on. */
    public static SteamScene attach(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        return SteamScene.spawn(level, caster, spell, spellLevel, SteamScene.Kind.ARM, caster.position().add(0, caster.getBbHeight() * .75, 0), facing(caster), LIFE, power);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.steam.cannon", Utils.stringTruncation(p * SteamScene.CANNON_FORCE, 1), Utils.stringTruncation(SteamScene.LASER_RANGE, 1),
                        Utils.timeFromTicks(SteamScene.CANNON_CHARGE, 1), Utils.timeFromTicks(ArmForm.CANNON.cooldown(), 1)),
                Component.translatable("ui.arcanes_oublies.steam.lamp", Utils.stringTruncation(p * .8f, 1), Utils.timeFromTicks(SteamScene.LAMP_BURNS, 1)),
                Component.translatable("ui.arcanes_oublies.steam.pincer", Utils.stringTruncation(SteamScene.PINCER_RANGE, 1), Utils.timeFromTicks(SteamScene.PINCER_HOLD, 1)),
                Component.translatable("ui.arcanes_oublies.steam.spring"),
                Component.translatable("ui.arcanes_oublies.steam.panel"),
                Component.translatable("ui.arcanes_oublies.steam.again_fold"));
    }
}
