package com.waylays.arcanes.spells.alphard;

import com.waylays.arcanes.entity.alphard.AlphardScene;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/**
 * Reinterpretation: Hydra touches matter and changes its form. Pointed at a wall, the wall turns to flesh and opens two
 * maws, one on each of its sides, joined: whoever steps into one (Hydra, an ally, a foe) comes out of the other. Pointed
 * at a foe, the weapon in their hands twists: weakened and slowed, their blows go wrong a while. The blocks themselves are
 * not changed: the flesh is only seen and goes with the maws.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class ReinterpretationSpell extends AlphardSpell {
    public ReinterpretationSpell() {
        super("reinterpretation", SpellRarity.RARE, 5, 20, CastType.INSTANT, SpellAnimations.TOUCH_GROUND_ANIMATION);
        this.manaCostPerLevel = 6;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 50;
    }

    /** How thick a wall it goes through. */
    public static int thickness(int spellLevel) {
        return 4 + spellLevel;
    }

    public static int duration(int spellLevel) {
        return 200 + 40 * spellLevel;
    }

    public static int twistTime(int spellLevel) {
        return 100 + 20 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        LivingEntity foe = SpellUtil.aimedEnemy(level, entity, 10);
        if (foe != null) {
            twist(level, entity, this, spellLevel, foe);
        } else if (!openWall(level, entity, this, spellLevel) && entity instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable("ui.arcanes_oublies.alphard.no_wall"), true);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The foe's weapon twists in their hands. */
    public static void twist(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, LivingEntity foe) {
        int t = twistTime(spellLevel);
        foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, t, 1, false, true, true), caster);
        foe.addEffect(new MobEffectInstance(ModEffects.MUTATION_TWIST, t, 0, false, true, true), caster);
        AlphardScene.spawn(level, caster, spell, spellLevel, AlphardScene.Kind.BURST, foe.position().add(0, foe.getBbHeight() * .5, 0),
                new Vec3(0, 1, 0), .8f, 16, 0).setState(4);
    }

    /** The wall the caster points at opens two joined maws; false if there is no wall, or it is too thick. */
    public static boolean openWall(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel) {
        Vec3 eye = caster.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(caster.getLookAngle().scale(8)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        if (hit.getType() != HitResult.Type.BLOCK || hit.getDirection().getAxis() == Direction.Axis.Y) {
            return false;
        }
        Direction out = hit.getDirection();
        Vec3[] ends = through(level, hit.getBlockPos(), out, thickness(spellLevel));
        if (ends == null) {
            return false;
        }
        Vec3 n = new Vec3(out.getStepX(), 0, out.getStepZ());
        AlphardScene.maws(level, caster, spell, spellLevel, ends[0], n, ends[1], n.scale(-1), duration(spellLevel));
        return true;
    }

    /**
     * Through the wall at {@code block} from its {@code out} face: the near maw (on that face, a body's height above the
     * ground in front of it) and the far one (on the wall's other face, above the ground behind it), or null if the
     * wall is thicker than {@code max} or there is no room on either side.
     */
    @Nullable
    public static Vec3[] through(Level level, BlockPos block, Direction out, int max) {
        Direction in = out.getOpposite();
        // The ground in front of the wall
        BlockPos front = block.relative(out);
        Integer feet = floorNear(level, front, 3);
        if (feet == null) {
            return null;
        }
        BlockPos base = new BlockPos(block.getX(), feet, block.getZ());
        for (int k = 1; k <= max; k++) {
            BlockPos cell = base.relative(in, k);
            for (int dy = -1; dy <= 1; dy++) {
                BlockPos at = cell.above(dy);
                if (free(level, at) && free(level, at.above()) && solid(level, at.below())) {
                    Vec3 near = Vec3.atBottomCenterOf(base).add(out.getStepX() * .52, 1, out.getStepZ() * .52);
                    Vec3 far = Vec3.atBottomCenterOf(at).add(out.getStepX() * .48, 1, out.getStepZ() * .48);
                    return new Vec3[]{near, far};
                }
            }
        }
        return null;
    }

    /** The y of the free block standing on ground nearest {@code at} (within {@code range} up or down), or null. */
    @Nullable
    private static Integer floorNear(Level level, BlockPos at, int range) {
        for (int k = 0; k <= range; k++) {
            for (int sign : k == 0 ? new int[]{0} : new int[]{-1, 1}) {
                BlockPos p = at.above(k * sign);
                if (free(level, p) && free(level, p.above()) && solid(level, p.below())) {
                    return p.getY();
                }
            }
        }
        return null;
    }

    private static boolean free(Level level, BlockPos p) {
        return level.getBlockState(p).getCollisionShape(level, p).isEmpty();
    }

    private static boolean solid(Level level, BlockPos p) {
        return !free(level, p);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.alphard.maws", thickness(spellLevel)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.SCULK_BLOCK_SPREAD);
    }
}
