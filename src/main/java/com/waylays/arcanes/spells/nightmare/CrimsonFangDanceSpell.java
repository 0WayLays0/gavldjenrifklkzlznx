package com.waylays.arcanes.spells.nightmare;

import com.waylays.arcanes.entity.nightmare.NightmareScene;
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

/** Crimson Fang Dance: two short blades of hardened blood along the forearms, six slashes each another way, then a scythe of both that sweeps all round. */
@AutoSpellConfig
@SuppressWarnings("unused")
public class CrimsonFangDanceSpell extends NightmareSpell {
    public CrimsonFangDanceSpell() {
        super("crimson_fang_dance", SpellRarity.COMMON, 10, 14, CastType.INSTANT, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 6;
        this.baseSpellPower = 9;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 35;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        NightmareScene.fangs(level, entity, this, spellLevel, getPower(spellLevel, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.nightmare.slashes", NightmareScene.SLASHES, Utils.stringTruncation(p * .38f, 1)),
                Component.translatable("ui.arcanes_oublies.nightmare.scythe", Utils.stringTruncation(p * 1.25f, 1), Utils.stringTruncation(NightmareScene.SCYTHE_R, 1)));
    }
}
