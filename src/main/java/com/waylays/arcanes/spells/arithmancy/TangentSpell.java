package com.waylays.arcanes.spells.arithmancy;

import com.waylays.arcanes.entity.arithmancy.ArithmancyScene;
import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Tangent: a line, straight from the hand; where it meets a wall it leaves it at the angle it came, twice at most. The first foe on
 * its way is struck, a little harder for each wall it has touched.
 */
@AutoSpellConfig
public class TangentSpell extends ArithmancySpell {
    public static final double REACH = 22;
    public static final int BOUNCES = 2;

    public TangentSpell() {
        super("tangent", SpellRarity.COMMON, 8, 4, CastType.INSTANT, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 2;
        this.baseSpellPower = 4;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 14;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (!level.isClientSide) {
            cast(level, entity, this, entity.getEyePosition().subtract(0, .25, 0), entity.getLookAngle(), getPower(spellLevel, entity));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The line from {@code from} along {@code dir}; the foe it struck, if any. */
    public static LivingEntity cast(Level level, LivingEntity caster, ArithmancySpell spell, Vec3 from, Vec3 dir, float power) {
        double left = REACH;
        for (int k = 0; k <= BOUNCES && left > .5; k++) {
            Vec3 to = from.add(dir.scale(left));
            BlockHitResult wall = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
            boolean hit = wall.getType() == HitResult.Type.BLOCK;
            Vec3 end = hit ? wall.getLocation() : to;
            LivingEntity struck = null;
            double near = Double.MAX_VALUE;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, end).inflate(.6), e -> e != caster && e.isAlive() && !SpellUtil.isAlly(caster, e))) {
                Optional<Vec3> at = e.getBoundingBox().inflate(.25).clip(from, end);
                double d = e.getBoundingBox().inflate(.25).contains(from) ? 0 : at.map(from::distanceTo).orElse(Double.MAX_VALUE);
                if (d < near) {
                    near = d;
                    struck = e;
                }
            }
            if (struck != null) {
                end = from.add(dir.scale(near));
                ArithmancyScene.tangent(level, caster, spell, from, end, k);
                DamageSources.applyDamage(struck, power * (1 + .25f * k), SpellUtil.damageSource(spell, caster, caster));
                return struck;
            }
            ArithmancyScene.tangent(level, caster, spell, from, end, k);
            if (!hit) {
                return null;
            }
            left -= from.distanceTo(end);
            Vec3 n = Vec3.atLowerCornerOf(wall.getDirection().getNormal());
            dir = dir.subtract(n.scale(2 * dir.dot(n)));
            from = end.add(n.scale(.02));
        }
        return null;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.arcanes_oublies.arithmancy.tangent", BOUNCES));
    }

    @Override
    protected boolean operated() {
        return false;
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.AMETHYST_BLOCK_HIT);
    }
}
