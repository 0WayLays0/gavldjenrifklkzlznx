package com.waylays.arcanes.spells.magnet;

import com.waylays.arcanes.entity.magnet.MagnetScene;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Iron Orbit: dropped metal rises and turns about the caster (scrap of the spell's own, where there is none): it strikes
 * whoever comes near and catches what is shot at them. Cast again to send all of it where one looks; it comes back. What was
 * picked up falls at the caster's feet when it ends.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class IronOrbitSpell extends MagnetSpell {
    public IronOrbitSpell() {
        super("iron_orbit", SpellRarity.UNCOMMON, 8, 30, CastType.INSTANT, SpellAnimations.ANIMATION_INSTANT_CAST);
        this.manaCostPerLevel = 8;
        this.baseSpellPower = 6;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 60;
    }

    public static final int THROWS = 4;

    public static int duration(int spellLevel) {
        return 300 + 30 * spellLevel;
    }

    /** Not while it is on its way already. */
    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        MagnetScene orbit = MagnetScene.of(entity, MagnetScene.Kind.ORBIT);
        return orbit == null || MagnetScene.thrown(orbit.sinceAct(0)) <= 0;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        MagnetScene orbit = MagnetScene.of(entity, MagnetScene.Kind.ORBIT);
        if (orbit != null) {
            orbit.hurl(aimed(level, entity));
        } else {
            MagnetScene.orbit(level, entity, this, spellLevel, duration(spellLevel), getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, THROWS, duration(spellLevel) + 5);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The foe looked at, or as far as one looks. */
    private static Vec3 aimed(Level level, LivingEntity caster) {
        LivingEntity foe = SpellUtil.aimedEnemy(level, caster, MagnetScene.ORBIT_RANGE);
        if (foe != null) {
            return MagnetScene.heart(foe, 1);
        }
        Vec3 eye = caster.getEyePosition(), end = eye.add(caster.getLookAngle().scale(MagnetScene.ORBIT_RANGE * .7));
        return level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster)).getLocation().subtract(caster.getLookAngle().scale(.6));
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.magnet.pieces", MagnetScene.orbitPieces(spellLevel)),
                Component.translatable("ui.arcanes_oublies.magnet.brushes", Utils.stringTruncation(p * .35f, 1)),
                Component.translatable("ui.arcanes_oublies.magnet.sent", Utils.stringTruncation(p, 1), THROWS),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.magnet.catches"),
                Component.translatable("ui.arcanes_oublies.magnet.given_back"));
    }
}
