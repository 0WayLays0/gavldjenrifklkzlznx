package com.waylays.arcanes.spells.magnet;

import com.waylays.arcanes.entity.magnet.MagnetScene;
import io.redspace.ironsspellbooks.api.magic.MagicData;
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
 * Iron Assembly: plates of iron fly to the caster and close on them, limb by limb, into an armour. Cast again to send them all
 * flying off at once.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class IronAssemblySpell extends MagnetSpell {
    public IronAssemblySpell() {
        super("iron_assembly", SpellRarity.RARE, 6, 45, CastType.LONG, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 12;
        this.baseSpellPower = 8;
        this.spellPowerPerLevel = 2;
        this.castTime = 16;
        this.baseManaCost = 90;
    }

    public static int duration(int spellLevel) {
        return 500 + 80 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        MagnetScene armor = MagnetScene.of(entity, MagnetScene.Kind.ARMOR);
        if (armor != null) {
            armor.burst();
        } else {
            MagnetScene.armor(level, entity, this, spellLevel, duration(spellLevel), getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, 1, duration(spellLevel) + 5);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.magnet.armor", Utils.stringTruncation(MagnetScene.worth(spellLevel), 1)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.magnet.sent_flying", Utils.stringTruncation(p, 1), Utils.stringTruncation(MagnetScene.ARMOR_BURST_R, 1)));
    }
}
