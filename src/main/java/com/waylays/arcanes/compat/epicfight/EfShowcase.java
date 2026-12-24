package com.waylays.arcanes.compat.epicfight;

import com.waylays.arcanes.entity.rings.RingScene;
import com.waylays.arcanes.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;

/**
 * Sets the player up for the CI's client test run with Epic Fight (debug/ClientSmokeTest with
 * {@code -Darcanes.epicfight=true}): hands empty, Epic Fight's mode on, standing still, or throwing Epic Fight's own
 * punches, both arms swinging out (to see the Rings' rings go with the forearms).
 */
public final class EfShowcase {
    /** What the player does: stand still, or punch. */
    public static final String STAND = "stand", PUNCH = "punch";

    private EfShowcase() {}

    /**
     * The size of {@code player}'s body in Epic Fight's common model matrix, the one its hitboxes are measured on (see
     * {@link EfSize}), or -1 without its patch.
     */
    public static float bodySize(ServerPlayer player) {
        PlayerPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, PlayerPatch.class);
        return patch == null ? -1 : EfSize.size(patch.getModelMatrix(1f));
    }

    /**
     * Empties the player's hands, puts Epic Fight's mode on and, for {@link #PUNCH}, throws a punch; null if all went
     * well. The rings of light thrown by an earlier spell are cleared away first, so that they hang about no picture.
     */
    public static String play(ServerPlayer player, String what) {
        player.level().getEntitiesOfClass(RingScene.class, player.getBoundingBox().inflate(24)).forEach(Entity::discard);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        PlayerPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, PlayerPatch.class);
        if (patch == null) {
            return "the player has no Epic Fight patch";
        }
        // The longsword of the void is a longsword to Epic Fight too (data/arcanes_oublies/capabilities/weapons)
        var held = EpicFightCapabilities.getItemStackCapability(new ItemStack(ModItems.ABYSSAL_BLADE.get())).getWeaponCategory();
        if (held != CapabilityItem.WeaponCategories.LONGSWORD) {
            return "the Abyssal Longsword is fought with as a " + held;
        }
        patch.toEpicFightMode(true);
        if (PUNCH.equals(what)) {
            patch.playAnimationSynchronized(Animations.FIST_AUTO2, 0.0F);
        }
        return null;
    }
}
