package com.waylays.arcanes.spells.rune;

import com.waylays.arcanes.entity.rune.AlchemyRite;
import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Portal of Judgement (alchemy): a portal opens where the caster looks, on the ground or on a wall. Whoever steps on it
 * (or walks into it, on a wall) is swallowed by a void where they choke for a few seconds, then are put back where they
 * stood. The caster stepping into their own portal is cleansed of every harm; crouching, they make it burst instead
 * (no block is broken, every foe near is struck). Either way it closes. While it is open, its caster is slowed and their
 * arms are heavy. One portal at a time. INSPIRED by the portals of a cartoon (Wakfu): an original rune.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class JudgementPortalSpell extends RuneSpell {
    public static final double RANGE = 24;

    public JudgementPortalSpell() {
        super("judgement_portal", SpellRarity.EPIC, 5, 12, CastType.INSTANT, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION);
        this.manaCostPerLevel = 8;
        this.baseSpellPower = 6;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
        this.baseManaCost = 50;
    }

    @Override
    public RuneCategory category() {
        return RuneCategory.ALCHEMY;
    }

    /** How long the portal stays open. */
    public static int openTime(int spellLevel) {
        return 500 + 100 * spellLevel;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float power = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.rune.void_damage", Utils.stringTruncation(Math.max(1, power / 3), 1),
                        Utils.timeFromTicks(AlchemyRite.VOID_TIME, 1)),
                Component.translatable("ui.arcanes_oublies.rune.portal_burst", Utils.stringTruncation(power * 1.5f, 1)),
                Component.translatable("ui.irons_spellbooks.effect_length", Utils.timeFromTicks(openTime(spellLevel), 1)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.END_PORTAL_FRAME_FILL);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        open(level, spellLevel, entity);
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The caster's portal opened where they look (their earlier one closes). */
    public AlchemyRite open(Level level, int spellLevel, LivingEntity entity) {
        for (AlchemyRite old : level.getEntitiesOfClass(AlchemyRite.class, entity.getBoundingBox().inflate(128),
                r -> r.isAlive() && r.getKind() == AlchemyRite.Kind.PORTAL && entity.getUUID().equals(r.getOwnerUUID()))) {
            old.discard();
        }
        Vec3 eye = entity.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(entity.getLookAngle().scale(RANGE)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, entity));
        Vec3 at;
        Vec3 normal = new Vec3(0, 1, 0);
        if (hit.getType() == HitResult.Type.BLOCK && hit.getDirection().getAxis().isHorizontal()) {
            // On the wall, standing on the floor in front of it like a door (if there is a floor near), else where it was struck
            Direction face = hit.getDirection();
            normal = new Vec3(face.getStepX(), 0, face.getStepZ());
            Vec3 on = hit.getLocation().add(normal.scale(.04));
            Vec3 floor = SpellUtil.groundAt(level, on.add(normal.scale(.5)), 3, 2);
            double y = Math.abs(floor.y - on.y) <= 3 ? floor.y + AlchemyRite.PORTAL_R + .05 : on.y;
            at = new Vec3(on.x, y, on.z);
        } else {
            at = SpellUtil.aimedGround(level, entity, RANGE).add(0, .02, 0);
        }
        return place(level, spellLevel, entity, at, normal);
    }

    /** A portal of {@code entity}'s at {@code at}, facing {@code normal} (up: on the ground). */
    public AlchemyRite place(Level level, int spellLevel, LivingEntity entity, Vec3 at, Vec3 normal) {
        return AlchemyRite.spawn(level, entity, this, spellLevel, AlchemyRite.Kind.PORTAL, at, normal, AlchemyRite.PORTAL_R, openTime(spellLevel),
                getPower(spellLevel, entity));
    }
}
