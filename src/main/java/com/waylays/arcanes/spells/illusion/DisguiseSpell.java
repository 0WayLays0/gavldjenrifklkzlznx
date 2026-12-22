package com.waylays.arcanes.spells.illusion;

import com.waylays.arcanes.entity.illusion.IllusionScene;
import com.waylays.arcanes.registry.ModSounds;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Disguise: the caster takes the look of whoever they look at, person or creature: their shape, their skin, what they wear,
 * their name. Creatures that hunt people take one who looks like a monster for one of their own, till they are struck. With
 * no one in sight, the last face worn comes back. The mask slips for a moment when its bearer is hurt. Cast again to drop it.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class DisguiseSpell extends IllusionSpell {
    public static final float RANGE = 24;
    /** The last look taken, on the player who took it. */
    private static final String LAST = "arcanes_oublies.last_face";

    public DisguiseSpell() {
        super("disguise", SpellRarity.UNCOMMON, 5, 20, CastType.LONG, SpellAnimations.CHARGE_RAISED_HAND);
        this.manaCostPerLevel = 8;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 20;
        this.baseManaCost = 50;
    }

    public static int duration(int spellLevel) {
        return 1200 + 600 * spellLevel;
    }

    /** Dropping it takes no time. */
    @Override
    public int getEffectiveCastTime(int spellLevel, @Nullable LivingEntity entity) {
        return recasting(this, entity) ? 0 : super.getEffectiveCastTime(spellLevel, entity);
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        if (recasting(this, entity) || entity.getPersistentData().contains(LAST) || face(level, entity) != null) {
            return true;
        }
        tell(entity, "ui.arcanes_oublies.illusion.no_face");
        return false;
    }

    /** Whose face the caster could take. */
    @Nullable
    private static LivingEntity face(Level level, LivingEntity caster) {
        LivingEntity seen = lookedAt(level, caster, RANGE);
        return seen != null && IllusionScene.canPassFor(seen) ? seen : null;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        IllusionScene worn = IllusionScene.of(entity, IllusionScene.Kind.MASK, 4);
        if (recasting(this, entity)) {
            if (worn != null) {
                worn.end();
            }
        } else {
            LivingEntity face = face(level, entity);
            CompoundTag look = face != null ? IllusionScene.lookOf(face) : entity.getPersistentData().getCompound(LAST);
            if (!look.isEmpty()) {
                wear(level, entity, this, spellLevel, look);
                openRecast(this, spellLevel, entity, castSource, playerMagicData, duration(spellLevel));
            }
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** {@code caster} looks like {@code look} from now on. */
    public static IllusionScene wear(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, CompoundTag look) {
        IllusionScene worn = IllusionScene.of(caster, IllusionScene.Kind.MASK, 4);
        if (worn != null) {
            worn.discard();
        }
        caster.getPersistentData().put(LAST, look.copy());
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), ModSounds.ILLUSION_MASK.get(), SoundSource.PLAYERS, 1, 1);
        return IllusionScene.mask(level, caster, spell, spellLevel, look, duration(spellLevel));
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.arcanes_oublies.illusion.face"),
                Component.translatable("ui.arcanes_oublies.illusion.last_face"),
                Component.translatable("ui.arcanes_oublies.illusion.one_of_theirs"),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.irons_spellbooks.distance", Utils.stringTruncation(RANGE, 1)),
                Component.translatable("ui.arcanes_oublies.illusion.again_drop"));
    }
}
