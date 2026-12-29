package com.waylays.arcanes.spells.rune;

import com.waylays.arcanes.ArcanesConfig;
import com.waylays.arcanes.entity.rune.AlchemyRite;
import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Arcane Dome (alchemy, the ultimate rune): cast six times, each time a mark is laid where the caster stands (under
 * their feet), each mark somewhere else; with the sixth, the marks rise into a dome over them, as big as they were spread
 * (up to {@link #MAX_RADIUS} blocks round: the caster walks the place out, then shuts it in). Inside it, the
 * offensive runes are cast again and again at everyone but the caster and their allies, and no foe walks out.
 * <p>
 * Its price: once the dome stands, its caster can use no magic at all for ten minutes (real time, kept with the world;
 * ArcanesConfig, rune_alchemy). Not in creative; the staff can lift it (/arcanes pardonrunes). INSPIRED by the "domain expansion"
 * of a manga (Jujutsu Kaisen): an original rune, its look and its rules our own.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class ArcaneDomeSpell extends RuneSpell {
    /** How near two marks can be; how big the dome can be (its radius, the smallest and the largest). */
    public static final double APART = 3;
    public static final float MIN_RADIUS = 6, MAX_RADIUS = 96;

    /** Where a mark is laid: on the ground under the caster. */
    public static Vec3 spot(Level level, LivingEntity caster) {
        return SpellUtil.groundAt(level, caster.position(), 3, 1);
    }

    public ArcaneDomeSpell() {
        super("arcane_dome", SpellRarity.LEGENDARY, 3, 2, CastType.INSTANT, SpellAnimations.TOUCH_GROUND_ANIMATION);
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 6;
        this.spellPowerPerLevel = 2;
        this.castTime = 0;
        this.baseManaCost = 40;
    }

    @Override
    public RuneCategory category() {
        return RuneCategory.ALCHEMY;
    }

    /** How long the dome stands. */
    public static int domeTime(int spellLevel) {
        return 600 + 200 * spellLevel;
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.rune.dome_marks", ArcanesConfig.domeMarks()),
                Component.translatable("ui.irons_spellbooks.effect_length", Utils.timeFromTicks(domeTime(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.rune.dome_price", Utils.stringTruncation(ArcanesConfig.domeLockMinutes(), 0)));
    }

    /** The caster's marks standing now. */
    public static List<AlchemyRite> marks(Level level, LivingEntity caster) {
        return level.getEntitiesOfClass(AlchemyRite.class, caster.getBoundingBox().inflate(MAX_RADIUS * 2 + 8),
                s -> s.isAlive() && s.getKind() == AlchemyRite.Kind.MARK && caster.getUUID().equals(s.getOwnerUUID()));
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        if (level.isClientSide) {
            return true;
        }
        Vec3 at = spot(level, entity);
        for (AlchemyRite m : marks(level, entity)) {
            if (m.position().distanceTo(at) < APART) {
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
        lay(level, spellLevel, entity, spot(level, entity));
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** A mark laid at {@code at}; the dome it raises if it is the last one needed, else null. */
    @Nullable
    public AlchemyRite lay(Level level, int spellLevel, LivingEntity entity, Vec3 at) {
        List<AlchemyRite> marks = new ArrayList<>(marks(level, entity));
        marks.add(AlchemyRite.spawn(level, entity, this, spellLevel, AlchemyRite.Kind.MARK, at, new Vec3(0, 1, 0), 1, AlchemyRite.MARK_TIME, 0));
        int need = ArcanesConfig.domeMarks();
        if (marks.size() < need) {
            refuse(entity, "mark_placed", marks.size(), need);
            return null;
        }
        return raise(level, spellLevel, entity, marks);
    }

    /** The marks rise into a dome over the place they stand round, as big as they were spread; then its price is taken. */
    private AlchemyRite raise(Level level, int spellLevel, LivingEntity entity, List<AlchemyRite> marks) {
        double x = 0, y = 0, z = 0;
        for (AlchemyRite m : marks) {
            x += m.getX();
            y += m.getY();
            z += m.getZ();
        }
        Vec3 c = new Vec3(x / marks.size(), y / marks.size(), z / marks.size());
        double far = 0;
        for (AlchemyRite m : marks) {
            far = Math.max(far, Math.hypot(m.getX() - c.x, m.getZ() - c.z));
        }
        marks.forEach(AlchemyRite::discard);
        float radius = (float) Math.min(MAX_RADIUS, Math.max(MIN_RADIUS, far + 1.5));
        AlchemyRite dome = AlchemyRite.spawn(level, entity, this, spellLevel, AlchemyRite.Kind.DOME, SpellUtil.groundAt(level, c, 4, 1), new Vec3(0, 1, 0),
                radius, domeTime(spellLevel), getPower(spellLevel, entity));
        if (entity instanceof ServerPlayer p && !p.getAbilities().instabuild && ArcanesConfig.domeLockMinutes() > 0) {
            RuneDebts.charge(p, "arcane_dome", 0, 0, ArcanesConfig.domeLockMinutes() / 60);
            p.sendSystemMessage(Component.translatable("ui.arcanes_oublies.rune.dome_paid", Utils.stringTruncation(ArcanesConfig.domeLockMinutes(), 0))
                    .withStyle(ChatFormatting.DARK_RED));
        }
        return dome;
    }
}
