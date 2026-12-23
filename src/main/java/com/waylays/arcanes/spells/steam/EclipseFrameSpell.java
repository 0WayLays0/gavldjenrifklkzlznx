package com.waylays.arcanes.spells.steam;

import com.waylays.arcanes.entity.eclipse.EclipseScene;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Eclipse Frame: a black sun lights on the caster's breast and an armour of crimson plates comes to it, piece by piece, from the
 * boots to the helmet; the blow of its waking throws back whoever stands by. Cast again, it lets go of them.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class EclipseFrameSpell extends SteamSpell {
    public EclipseFrameSpell() {
        super("eclipse_frame", SpellRarity.LEGENDARY, 5, 90, CastType.INSTANT, null);
        this.manaCostPerLevel = 25;
        this.baseSpellPower = 10;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
        this.baseManaCost = 180;
    }

    public static int duration(int spellLevel) {
        return 3600 + 1200 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        EclipseScene worn = EclipseScene.worn(entity);
        if (worn != null) {
            worn.dismiss();
        } else {
            EclipseScene.wear(level, entity, duration(spellLevel)).strong(getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, 1, duration(spellLevel) + 5);
            if (entity instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("gui.arcanes_oublies.eclipse.keys", Component.keybind("key.arcanes_oublies.eclipse_visor")), true);
            }
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.eclipse.plates", 16, 8),
                Component.translatable("ui.arcanes_oublies.eclipse.holds"),
                Component.translatable("ui.arcanes_oublies.eclipse.wakes", Utils.stringTruncation(EclipseScene.WAKES, 1)),
                Component.translatable("ui.arcanes_oublies.eclipse.flies"),
                Component.translatable("ui.arcanes_oublies.eclipse.shoots", Utils.stringTruncation(getPower(spellLevel, caster) * .55f, 1), Utils.stringTruncation(getPower(spellLevel, caster) * 3, 1)),
                Component.translatable("ui.arcanes_oublies.eclipse.burns", Utils.stringTruncation(getPower(spellLevel, caster) * 2.5f, 1)),
                Component.translatable("ui.arcanes_oublies.eclipse.sends", EclipseScene.SALVO, Utils.stringTruncation(getPower(spellLevel, caster) * .75f, 1)),
                Component.translatable("ui.arcanes_oublies.eclipse.shields", Utils.timeFromTicks(EclipseScene.SHIELD_STANDS, 1)),
                Component.translatable("ui.arcanes_oublies.eclipse.again"),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)));
    }
}
