package com.waylays.arcanes.compat.epicfight;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.rings.RingScene;
import com.waylays.arcanes.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Plays the movesets' animations on a player, each with its weapon in hand: the CI's client test photographs them
 * (debug/ClientSmokeTest with {@code -Darcanes.movesets=true}, the game run with Epic Fight). The holds and the guards
 * are not played here but left to Epic Fight, as in a game: a weapon in hand standing still shows its hold, and the
 * client test holds the guard key down (EfShowcaseClient) for the guard.
 */
public final class EfShowcase {
    private EfShowcase() {}

    private static Map<String, AnimationAccessor<? extends StaticAnimation>> all() {
        Map<String, AnimationAccessor<? extends StaticAnimation>> m = new LinkedHashMap<>();
        m.put("longsword_auto1", EfAnimations.LONGSWORD_AUTO1);
        m.put("longsword_auto2", EfAnimations.LONGSWORD_AUTO2);
        m.put("longsword_auto3", EfAnimations.LONGSWORD_AUTO3);
        m.put("longsword_auto4", EfAnimations.LONGSWORD_AUTO4);
        m.put("longsword_dash", EfAnimations.LONGSWORD_DASH);
        m.put("longsword_air", EfAnimations.LONGSWORD_AIR);
        m.put("longsword_murder_stroke", EfAnimations.LONGSWORD_MURDER_STROKE);
        m.put("glitch_auto1", EfAnimations.GLITCH_AUTO1);
        m.put("glitch_auto2", EfAnimations.GLITCH_AUTO2);
        m.put("glitch_auto3", EfAnimations.GLITCH_AUTO3);
        m.put("glitch_auto4", EfAnimations.GLITCH_AUTO4);
        m.put("glitch_dash", EfAnimations.GLITCH_DASH);
        m.put("glitch_air", EfAnimations.GLITCH_AIR);
        m.put("glitch_desync", EfAnimations.GLITCH_DESYNC);
        m.put("chakram_auto1", EfAnimations.CHAKRAM_AUTO1);
        m.put("chakram_auto2", EfAnimations.CHAKRAM_AUTO2);
        m.put("chakram_auto3", EfAnimations.CHAKRAM_AUTO3);
        m.put("chakram_auto4", EfAnimations.CHAKRAM_AUTO4);
        m.put("chakram_auto5", EfAnimations.CHAKRAM_AUTO5);
        m.put("chakram_solo2", EfAnimations.CHAKRAM_SOLO2);
        m.put("chakram_dash", EfAnimations.CHAKRAM_DASH);
        m.put("chakram_air", EfAnimations.CHAKRAM_AIR);
        m.put("chakram_orbit", EfAnimations.CHAKRAM_ORBIT);
        // The held stances and the guards last: they loop on layers of their own over the body (a hold under the
        // attacks, a guard over them), so one left playing would show through what comes after it
        m.put("longsword_hold", EfAnimations.LONGSWORD_HOLD);
        m.put("glitch_hold", EfAnimations.GLITCH_HOLD);
        m.put("chakram_hold", EfAnimations.CHAKRAM_HOLD);
        m.put("longsword_guard", EfAnimations.LONGSWORD_GUARD);
        m.put("glitch_guard", EfAnimations.GLITCH_GUARD);
        m.put("chakram_guard", EfAnimations.CHAKRAM_GUARD);
        return m;
    }

    /** The animations' names, in the order they are shown. */
    public static List<String> names() {
        return List.copyOf(all().keySet());
    }

    /**
     * Starts Epic Fight's guard from the server, as its answer to a player holding the guard key does (it tells the
     * client too): with the key held on the client (EfShowcaseClient), a guard that the key alone did not start.
     * Returns what happened, for the test's log.
     */
    public static String guardOnServer(ServerPlayer player) {
        if (!(EpicFightCapabilities.getEntityPatch(player, PlayerPatch.class) instanceof ServerPlayerPatch patch)) {
            return "no Epic Fight patch on the server";
        }
        SkillContainer guard = patch.getSkill(SkillSlots.GUARD);
        if (guard == null || guard.getSkill() == null) {
            return "no guard skill on the server";
        }
        if (guard.isActivated()) {
            return "already guarding";
        }
        return "the server's hold request " + (guard.requestHold(patch, new CompoundTag()) ? "started" : "refused")
                + " the guard, active " + guard.isActivated();
    }

    /**
     * The size of {@code player}'s body in Epic Fight's common model matrix, the one its hitboxes are measured on (see
     * {@link EfSize}), or -1 without its patch.
     */
    public static float bodySize(ServerPlayer player) {
        PlayerPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, PlayerPatch.class);
        return patch == null ? -1 : EfSize.size(patch.getModelMatrix(1f));
    }

    /** Whether Epic Fight plays this one by itself: a hold (standing still) or a guard (blocking). */
    public static boolean living(String name) {
        return name.endsWith("_hold") || name.endsWith("_guard");
    }

    /**
     * Gives the player the move's weapon (a ring in each hand for the chakrams' pair moves) and plays it, unless Epic
     * Fight plays it by itself ({@link #living}); null if all went well. The rings of light thrown by an earlier move
     * are cleared away first, so that they hang about no picture.
     */
    public static String play(ServerPlayer player, String name) {
        AnimationAccessor<? extends StaticAnimation> move = all().get(name);
        if (move == null) {
            return "no animation " + name;
        }
        player.level().getEntitiesOfClass(RingScene.class, player.getBoundingBox().inflate(24)).forEach(Entity::discard);
        Item weapon = name.startsWith("longsword") ? ModItems.SOLDIERS_LONGSWORD.get()
                : name.startsWith("glitch") ? ModItems.GLITCH_BLADE.get() : ModItems.RING_CHAKRAM.get();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(weapon));
        boolean pair = name.startsWith("chakram") && !name.equals("chakram_solo2");
        player.setItemInHand(InteractionHand.OFF_HAND, pair ? new ItemStack(ModItems.RING_CHAKRAM.get()) : ItemStack.EMPTY);
        PlayerPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, PlayerPatch.class);
        if (patch == null) {
            return "the player has no Epic Fight patch";
        }
        patch.toEpicFightMode(true);
        if (name.endsWith("_guard")) {
            // Epic Fight's own guard skill in the player's guard slot, if it has none (a new player has none: Epic Fight
            // gives its skills through its books); the client's own slot is filled by EfShowcaseClient
            SkillContainer guard = patch.getSkill(SkillSlots.GUARD);
            if (guard != null && guard.getSkill() == null) {
                guard.setSkill(EpicFightSkills.GUARD.get());
            }
            ArcanesOublies.LOGGER.info("[SmokeTest] {}: the server's guard slot holds {}, active {}", name,
                    guard == null || guard.getSkill() == null ? "nothing" : guard.getSkill().getRegistryName(),
                    guard != null && guard.isActivated());
        }
        if (!living(name)) {
            patch.playAnimationSynchronized(move, 0.0F);
        }
        return null;
    }
}
