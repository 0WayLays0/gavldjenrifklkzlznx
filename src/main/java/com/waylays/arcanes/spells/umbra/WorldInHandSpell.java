package com.waylays.arcanes.spells.umbra;

import com.waylays.arcanes.entity.umbra.UmbraScene;
import com.waylays.arcanes.registry.ModSpells;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.TargetEntityCastData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/**
 * World in Hand: the darkness closes on the foe looked at and gathers over the caster's open palm, a small ball of pure
 * black with them in it, squeezed now and then. Cast again to throw it: it breaks on the first wall or foe it meets, on
 * all those near. Held too long, it leaves the hand on its own. A boss will not fit.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class WorldInHandSpell extends UmbraSpell {
    public static final int RANGE = 14;

    public WorldInHandSpell() {
        super("world_in_hand", SpellRarity.LEGENDARY, 5, 14, CastType.INSTANT, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 12;
        this.baseSpellPower = 26;
        this.spellPowerPerLevel = 6;
        this.castTime = 0;
        this.baseManaCost = 80;
    }

    public static int hold(int spellLevel) {
        return 60 + 20 * spellLevel;
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        // With one in hand, there is nothing to aim at but where it goes
        if (UmbraScene.orbOf(entity) != null) {
            return true;
        }
        if (!Utils.preCastTargetHelper(level, entity, playerMagicData, this, RANGE, .35f)) {
            return false;
        }
        if (playerMagicData.getAdditionalCastData() instanceof TargetEntityCastData data && level instanceof ServerLevel sl) {
            LivingEntity target = data.getTarget(sl);
            if (target != null && UmbraScene.tooVast(target)) {
                if (entity instanceof ServerPlayer player) {
                    player.displayClientMessage(Component.translatable("ui.arcanes_oublies.umbra.too_vast"), true);
                }
                return false;
            }
        }
        return true;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        UmbraScene held = UmbraScene.orbOf(entity);
        if (held != null) {
            held.hurl(entity);
        } else if (playerMagicData.getAdditionalCastData() instanceof TargetEntityCastData data && level instanceof ServerLevel sl) {
            LivingEntity target = data.getTarget(sl);
            if (target != null && !UmbraScene.tooVast(target)) {
                hold(level, entity, this, spellLevel, target, getPower(spellLevel, entity));
                openRecast(this, spellLevel, entity, castSource, playerMagicData, hold(spellLevel) + 5);
            }
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** {@code target} shut in a ball of darkness over the caster's palm. */
    public static UmbraScene hold(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, LivingEntity target, float power) {
        UmbraScene s = UmbraScene.spawn(level, caster, spell, spellLevel, UmbraScene.Kind.ORB, UmbraScene.palm(caster, 1), caster.getLookAngle(), .3f,
                hold(spellLevel), power);
        s.setEnd(target.position().add(0, target.getBbHeight() * .5, 0));
        s.setTarget(target);
        return s;
    }

    /** It left the hand on its own: the cast that would have thrown it closes. */
    public static void closeRecast(LivingEntity caster) {
        closeRecast(ModSpells.WORLD_IN_HAND.get(), caster);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(UmbraScene.BURST_R, 1)),
                Component.translatable("ui.arcanes_oublies.umbra.held", Utils.timeFromTicks(hold(spellLevel), 1)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
    }
}
