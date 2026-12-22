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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Iron Wall: plates of iron fly into place across the way the caster faces: a wall of real blocks, for a time. Cast again to
 * throw the whole of it ahead, foes before it.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class IronWallSpell extends MagnetSpell {
    public IronWallSpell() {
        super("iron_wall", SpellRarity.UNCOMMON, 6, 28, CastType.INSTANT, SpellAnimations.ANIMATION_INSTANT_CAST);
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 8;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
        this.baseManaCost = 60;
    }

    /** How far ahead of the caster it rises, at most. */
    public static final float RANGE = 12;

    public static int duration(int spellLevel) {
        return 200 + 40 * spellLevel;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        MagnetScene wall = MagnetScene.of(entity, MagnetScene.Kind.WALL);
        if (wall != null) {
            wall.throwWall();
        } else {
            MagnetScene.wall(level, entity, this, spellLevel, foot(level, entity), duration(spellLevel), getPower(spellLevel, entity));
            openRecast(this, spellLevel, entity, castSource, playerMagicData, 1, duration(spellLevel) + 5);
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** Where the caster looks, no nearer than three blocks. */
    private static Vec3 foot(Level level, LivingEntity caster) {
        Vec3 at = SpellUtil.aimedGround(level, caster, RANGE), feet = caster.position();
        if (at.subtract(feet).multiply(1, 0, 1).lengthSqr() < 9) {
            at = SpellUtil.groundAt(level, feet.add(facing(caster).scale(3)), 3, 1);
        }
        return at;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        float p = getPower(spellLevel, caster);
        return List.of(Component.translatable("ui.arcanes_oublies.magnet.wall", MagnetScene.wallWidth(spellLevel), MagnetScene.wallHeight(spellLevel)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.magnet.thrown_ahead", Utils.stringTruncation(p, 1)));
    }
}
