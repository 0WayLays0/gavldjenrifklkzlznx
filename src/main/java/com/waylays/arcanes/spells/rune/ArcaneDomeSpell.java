package com.waylays.arcanes.spells.rune;

import com.waylays.arcanes.ArcanesConfig;
import com.waylays.arcanes.entity.rune.RuneArt;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Arcane Dome (alchemy): cast again and again, each time a mark of transmutation is laid where the caster looks; once
 * enough marks stand around a place, they rise into a dome over it. Inside, the caster's foes are poisoned for as long as
 * it stands, and every few seconds the runes strike some of them, spikes bursting under their feet.
 * <p>
 * Its price is heavy, and paid in real time: the caster's maximum health is cut for hours, and for a while they can cast
 * no spell at all (ArcanesConfig, rune_alchemy). Not a spell to cast often.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class ArcaneDomeSpell extends RuneSpell {
    public ArcaneDomeSpell() {
        super("arcane_dome", SpellRarity.LEGENDARY, 3, 3, CastType.INSTANT, SpellAnimations.TOUCH_GROUND_ANIMATION);
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 6;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
        this.baseManaCost = 30;
    }

    @Override
    public RuneCategory category() {
        return RuneCategory.ALCHEMY;
    }

    /** How long the dome stands. */
    public static final int DOME_TIME = 800;

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.rune.dome_marks", ArcanesConfig.domeMarks()),
                Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getPower(spellLevel, caster), 1)),
                Component.translatable("ui.irons_spellbooks.effect_length", Utils.timeFromTicks(DOME_TIME, 1)),
                Component.translatable("ui.arcanes_oublies.rune.dome_price", ArcanesConfig.domeHealthLoss() / 2f, ArcanesConfig.domeHealthHours(),
                        ArcanesConfig.domeLockHours()));
    }

    /** The caster's marks standing now. */
    public static List<RuneArt> marks(Level level, LivingEntity caster) {
        return level.getEntitiesOfClass(RuneArt.class, caster.getBoundingBox().inflate(64),
                s -> s.isAlive() && s.getKind() == RuneArt.Kind.MARK && caster.getUUID().equals(s.getOwnerUUID()));
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        if (level.isClientSide) {
            return true;
        }
        Vec3 at = SpellUtil.aimedGround(level, entity, 20);
        for (RuneArt m : marks(level, entity)) {
            if (m.position().distanceTo(at) < 3) {
                refuse(entity, "mark_too_close");
                return false;
            }
        }
        return true;
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.ENCHANTMENT_TABLE_USE);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        lay(level, spellLevel, entity, SpellUtil.aimedGround(level, entity, 20));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** A mark laid at {@code at}; the dome it raises if it is the last one needed, else null. */
    @javax.annotation.Nullable
    public RuneArt lay(Level level, int spellLevel, LivingEntity entity, Vec3 at) {
        List<RuneArt> marks = new java.util.ArrayList<>(marks(level, entity));
        marks.add(RuneArt.spawn(level, entity, this, RuneArt.Kind.MARK, at, direction(entity.getYRot()), 1, RuneArt.MARK_TIME, 0));
        int need = ArcanesConfig.domeMarks();
        if (marks.size() < need) {
            refuse(entity, "mark_placed", marks.size(), need);
            return null;
        }
        return raise(level, spellLevel, entity, marks);
    }

    /** The marks rise into a dome over the place they stand round, if they do stand round it; then its price is taken. */
    @javax.annotation.Nullable
    private RuneArt raise(Level level, int spellLevel, LivingEntity entity, List<RuneArt> marks) {
        double x = 0, y = 0, z = 0;
        for (RuneArt m : marks) {
            x += m.getX();
            y += m.getY();
            z += m.getZ();
        }
        Vec3 c = new Vec3(x / marks.size(), y / marks.size(), z / marks.size());
        double far = 0, near = Double.MAX_VALUE;
        for (RuneArt m : marks) {
            double d = Math.hypot(m.getX() - c.x, m.getZ() - c.z);
            far = Math.max(far, d);
            near = Math.min(near, d);
        }
        if (near < 3 || far < 4) {
            refuse(entity, "marks_around");
            return null;
        }
        marks.forEach(RuneArt::discard);
        float radius = (float) Math.min(16, Math.max(5, far + 1));
        RuneArt dome = RuneArt.spawn(level, entity, this, RuneArt.Kind.DOME, SpellUtil.groundAt(level, c, 4, 1), new Vec3(0, 0, 1), radius, DOME_TIME,
                getPower(spellLevel, entity));
        if (entity instanceof ServerPlayer p && !p.getAbilities().instabuild) {
            RuneDebts.charge(p, "arcane_dome", ArcanesConfig.domeHealthLoss(), ArcanesConfig.domeHealthHours(), ArcanesConfig.domeLockHours());
            p.sendSystemMessage(Component.translatable("ui.arcanes_oublies.rune.dome_paid", ArcanesConfig.domeHealthLoss() / 2f,
                    ArcanesConfig.domeHealthHours(), ArcanesConfig.domeLockHours()).withStyle(net.minecraft.ChatFormatting.DARK_PURPLE));
        }
        return dome;
    }
}
