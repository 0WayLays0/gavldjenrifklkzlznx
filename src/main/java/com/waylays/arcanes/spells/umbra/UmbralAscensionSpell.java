package com.waylays.arcanes.spells.umbra;

import com.waylays.arcanes.entity.umbra.UmbraScene;
import com.waylays.arcanes.registry.ModSpells;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/**
 * Umbral Ascension: the caster lets the void have their body: a silhouette full of stars, two white eyes, hair and cape
 * of darkness floating about it. They fly, are harder to hurt, and their darkness lashes at who comes near. Cast again
 * to come back.
 */
@AutoSpellConfig
@SuppressWarnings("unused")
public class UmbralAscensionSpell extends UmbraSpell {
    public UmbralAscensionSpell() {
        super("umbral_ascension", SpellRarity.EPIC, 5, 90, CastType.INSTANT, SpellAnimations.SELF_CAST_ANIMATION);
        this.manaCostPerLevel = 20;
        this.baseSpellPower = 4;
        this.spellPowerPerLevel = 1;
        this.castTime = 0;
        this.baseManaCost = 120;
    }

    public static int duration(int spellLevel) {
        return 20 * (20 + 5 * spellLevel);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource, MagicData playerMagicData) {
        if (toggle(level, spellLevel, entity) != null) {
            openRecast(this, spellLevel, entity, castSource, playerMagicData, duration(spellLevel));
        }
        super.onCast(level, spellLevel, entity, castSource, playerMagicData);
    }

    /** The void's body taken on, or left if it is worn; null when it was left. */
    @Nullable
    public UmbraScene toggle(Level level, int spellLevel, LivingEntity caster) {
        UmbraScene worn = UmbraScene.ascensionOf(caster);
        if (worn != null) {
            worn.sentAway();
            return null;
        }
        return UmbraScene.spawn(level, caster, this, spellLevel, UmbraScene.Kind.ASCENSION, caster.position(), new Vec3(0, 0, 1), 1, duration(spellLevel),
                getPower(spellLevel, caster));
    }

    /** The body was left on its own (its time ran out, the caster died): the cast that would have left it closes. */
    public static void closeRecast(LivingEntity caster) {
        closeRecast(ModSpells.UMBRAL_ASCENSION.get(), caster);
    }

    @Override
    protected List<MutableComponent> info(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration(spellLevel), 1)),
                Component.translatable("ui.arcanes_oublies.umbra.lash", Utils.stringTruncation(getPower(spellLevel, caster), 1),
                        Utils.stringTruncation(UmbraScene.LASH_REACH, 1)),
                Component.translatable("ui.arcanes_oublies.umbra.again_leave"));
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.empty();
    }
}
