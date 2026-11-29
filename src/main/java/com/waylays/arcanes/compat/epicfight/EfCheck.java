package com.waylays.arcanes.compat.epicfight;

import com.waylays.arcanes.registry.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.capabilities.item.WeaponCategory;

import java.util.List;

/**
 * What the CI's Epic Fight server checks of the movesets (see debug/EfMovesetServerCheck): the three skills are in Epic
 * Fight's registry, every animation (attacks, holds and guards) was built and its file read, and each item has its
 * weapon type from the data pack (the longsword's category tells it from Epic Fight's default for a sword; the glitch
 * blade and the chakram are swords to Epic Fight, so for them it only tells that a weapon type was given).
 */
public final class EfCheck {
    private EfCheck() {}

    /** Null when all is well, else what is wrong. */
    public static String problems() {
        for (DeferredHolder<Skill, Skill> skill : List.of(EfSkills.MURDER_STROKE, EfSkills.DESYNC, EfSkills.ORBIT)) {
            if (!skill.isBound()) {
                return "the skill " + skill.getId() + " is not registered";
            }
        }
        List<AnimationAccessor<? extends StaticAnimation>> all = List.of(EfAnimations.LONGSWORD_AUTO1, EfAnimations.LONGSWORD_AUTO2,
                EfAnimations.LONGSWORD_AUTO3, EfAnimations.LONGSWORD_AUTO4, EfAnimations.LONGSWORD_DASH, EfAnimations.LONGSWORD_AIR,
                EfAnimations.LONGSWORD_MURDER_STROKE, EfAnimations.LONGSWORD_HOLD, EfAnimations.LONGSWORD_GUARD, EfAnimations.GLITCH_AUTO1,
                EfAnimations.GLITCH_AUTO2, EfAnimations.GLITCH_AUTO3, EfAnimations.GLITCH_AUTO4, EfAnimations.GLITCH_DASH,
                EfAnimations.GLITCH_AIR, EfAnimations.GLITCH_DESYNC, EfAnimations.GLITCH_HOLD, EfAnimations.GLITCH_GUARD,
                EfAnimations.CHAKRAM_AUTO1, EfAnimations.CHAKRAM_AUTO2, EfAnimations.CHAKRAM_AUTO3, EfAnimations.CHAKRAM_AUTO4,
                EfAnimations.CHAKRAM_AUTO5, EfAnimations.CHAKRAM_SOLO2, EfAnimations.CHAKRAM_DASH, EfAnimations.CHAKRAM_AIR,
                EfAnimations.CHAKRAM_ORBIT, EfAnimations.CHAKRAM_HOLD, EfAnimations.CHAKRAM_GUARD);
        for (AnimationAccessor<? extends StaticAnimation> accessor : all) {
            if (accessor == null) {
                return "an animation was never registered (Epic Fight's animation event did not reach the mod)";
            }
            StaticAnimation animation = accessor.get();
            if (animation == null || animation.getAnimationClip() == null) {
                return "the animation " + accessor.registryName() + " was not built or its file not read";
            }
        }
        String wrong = category(ModItems.SOLDIERS_LONGSWORD.get(), CapabilityItem.WeaponCategories.LONGSWORD);
        if (wrong == null) {
            wrong = category(ModItems.GLITCH_BLADE.get(), CapabilityItem.WeaponCategories.SWORD);
        }
        if (wrong == null) {
            // A sword to Epic Fight: its guard takes no daggers (see EfWeapons#chakram)
            wrong = category(ModItems.RING_CHAKRAM.get(), CapabilityItem.WeaponCategories.SWORD);
        }
        return wrong;
    }

    private static String category(Item item, WeaponCategory want) {
        CapabilityItem cap = EpicFightCapabilities.getItemStackCapability(new ItemStack(item));
        if (cap == null || cap.isEmpty()) {
            return item + " has no Epic Fight weapon type";
        }
        if (cap.getWeaponCategory() != want) {
            return item + " is an Epic Fight " + cap.getWeaponCategory() + ", not a " + want + " (its weapon type was not applied)";
        }
        return null;
    }
}
