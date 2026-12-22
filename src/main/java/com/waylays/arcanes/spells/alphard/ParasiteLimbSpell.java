package com.waylays.arcanes.spells.alphard;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.alphard.AlphardScene;
import com.waylays.arcanes.entity.alphard.ParasiteLimb;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.SummoningSpell;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/**
 * Parasite Limb: Hydra makes an appendage of flesh and bone burst out of the ground where they point (under the foe they
 * look at). Rooted there, it strikes, seizes or flings what comes within its reach. One limb, two from level 3, three at
 * level 5. Casting it again sends them back into the ground.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class ParasiteLimbSpell extends SummoningSpell {
    private final ResourceLocation spellId = ArcanesOublies.id("parasite_limb");
    private final DefaultConfig defaultConfig = AlphardSpell.config(SpellRarity.UNCOMMON, 5, 25);

    public ParasiteLimbSpell() {
        this.manaCostPerLevel = 6;
        this.baseSpellPower = 5;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 40;
    }

    public static int count(int spellLevel) {
        return 1 + (spellLevel - 1) / 2;
    }

    public static double health(int spellLevel) {
        return 20 + 5 * spellLevel;
    }

    @Override
    public int getLifetime(int spellLevel) {
        return 300 + 60 * spellLevel;
    }

    public float getDamage(int spellLevel, @Nullable LivingEntity caster) {
        return getSpellPower(spellLevel, caster);
    }

    @Override
    protected boolean summon(Level level, int spellLevel, LivingEntity caster) {
        if (level instanceof ServerLevel serverLevel) {
            dismissSummons(serverLevel, caster);
        }
        LivingEntity foe = SpellUtil.aimedEnemy(level, caster, 16);
        if (foe == null && caster instanceof Mob mob) {
            foe = mob.getTarget();
        }
        Vec3 spot = foe != null ? SpellUtil.groundAt(level, foe.position(), 3, 1) : SpellUtil.aimedGround(level, caster, 16);
        boolean any = false;
        int n = count(spellLevel);
        for (int k = 0; k < n; k++) {
            // The others come up round the first, a step or two off
            float a = k * Mth.TWO_PI / Math.max(1, n) + caster.getRandom().nextFloat();
            Vec3 at = k == 0 && foe == null ? spot : SpellUtil.groundAt(level, spot.add(Mth.cos(a) * 1.8, 0, Mth.sin(a) * 1.8), 3, 2);
            ParasiteLimb limb = ModEntities.PARASITE_LIMB.get().create(level);
            if (limb == null) {
                continue;
            }
            limb.moveTo(at.x, at.y, at.z, caster.getRandom().nextFloat() * 360, 0);
            limb.setup(caster, getLifetime(spellLevel), health(spellLevel), getDamage(spellLevel, caster));
            if (foe != null) {
                limb.setTarget(foe);
            }
            level.addFreshEntity(limb);
            AlphardScene.spawn(level, caster, this, spellLevel, AlphardScene.Kind.BURST, at, new Vec3(0, 1, 0), 1, 16, 0).setState(1);
            any = true;
        }
        return any;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.arcanes_oublies.alphard.limbs", count(spellLevel)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(getLifetime(spellLevel), 1)),
                Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getDamage(spellLevel, caster), 1)),
                Component.translatable("ui.irons_spellbooks.hp", (int) health(spellLevel)));
    }

    @Override
    public CastType getCastType() {
        return CastType.INSTANT;
    }

    @Override
    public DefaultConfig getDefaultConfig() {
        return defaultConfig;
    }

    @Override
    public ResourceLocation getSpellResource() {
        return spellId;
    }

    @Override
    public AnimationHolder getCastStartAnimation() {
        return SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION;
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.SCULK_BLOCK_SPREAD);
    }
}
