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
    /** What the player does: stand still, or punch; with the prosthesis and the mechanical leg on, bare, punching, in iron. */
    public static final String STAND = "stand", PUNCH = "punch", LIMBS = "limbs", LIMBS_PUNCH = "limbs_punch", LIMBS_IRON = "limbs_iron";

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
        // Nor does the spell of the turn before go on: its gesture moves the whole body, which is the game's own then
        io.redspace.ironsspellbooks.api.util.Utils.serverSideCancelCast(player);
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
        boolean limbs = what.startsWith(LIMBS), iron = LIMBS_IRON.equals(what);
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, iron ? new ItemStack(net.minecraft.world.item.Items.IRON_CHESTPLATE) : ItemStack.EMPTY);
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, iron ? new ItemStack(net.minecraft.world.item.Items.IRON_LEGGINGS) : ItemStack.EMPTY);
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, iron ? new ItemStack(net.minecraft.world.item.Items.IRON_BOOTS) : ItemStack.EMPTY);
        var arm = com.waylays.arcanes.entity.steam.SteamScene.armOf(player);
        var leg = com.waylays.arcanes.entity.steam.LegScene.worn(player);
        if (limbs && arm == null) {
            com.waylays.arcanes.spells.steam.ArcaneProsthesisSpell.attach(player.level(), player, com.waylays.arcanes.registry.ModSpells.ARCANE_PROSTHESIS.get(), 1, 5);
        } else if (!limbs && arm != null) {
            arm.discard();
        }
        if (limbs && leg == null) {
            com.waylays.arcanes.entity.steam.LegScene.attach(player.level(), player, com.waylays.arcanes.registry.ModSpells.GALVANIC_LEG.get(), 5);
        } else if (!limbs && leg != null) {
            leg.discard();
        }
        if (PUNCH.equals(what) || LIMBS_PUNCH.equals(what)) {
            patch.playAnimationSynchronized(Animations.FIST_AUTO2, 0.0F);
        }
        return null;
    }
}
