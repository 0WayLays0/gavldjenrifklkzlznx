package com.waylays.arcanes.compat.epicfight;

import net.minecraft.client.Minecraft;
import yesman.epicfight.client.input.EpicFightKeyMappings;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/**
 * The client's side of the movesets' photographs (debug/ClientSmokeTest): holds Epic Fight's guard key down, as a
 * player blocking would, so that the guard each weapon plays while blocking is seen. Client only; touched only when
 * Epic Fight is there.
 */
public final class EfShowcaseClient {
    private EfShowcaseClient() {}

    /** Epic Fight's guard key held down ({@code true}) or let go. */
    public static void guard(boolean down) {
        EpicFightKeyMappings.GUARD.setDown(down);
    }

    /**
     * Epic Fight's own guard skill in the player's guard slot on the client, if it has none (the server's slot is
     * filled by EfShowcase): a new player has none, Epic Fight giving its skills through its books.
     */
    public static void giveGuardSkill() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayerPatch patch = mc.player == null ? null : EpicFightCapabilities.getEntityPatch(mc.player, LocalPlayerPatch.class);
        SkillContainer guard = patch == null ? null : patch.getSkill(SkillSlots.GUARD);
        if (guard != null && guard.getSkill() == null) {
            guard.setSkill(EpicFightSkills.GUARD.get());
        }
    }

    /** The size Epic Fight draws the player's body at (see {@link EfSize}), or -1 without its patch on the player. */
    public static float drawnSize() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayerPatch patch = mc.player == null ? null : EpicFightCapabilities.getEntityPatch(mc.player, LocalPlayerPatch.class);
        return patch == null ? -1 : EfSize.size(patch.getModelMatrix(1f));
    }

    /** What stands between the guard key and a guard, for the test's log: the key, the mode, the skill, the motions. */
    public static String guardState() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayerPatch patch = mc.player == null ? null : EpicFightCapabilities.getEntityPatch(mc.player, LocalPlayerPatch.class);
        if (patch == null) {
            return "no Epic Fight patch on the player";
        }
        SkillContainer guard = patch.getSkill(SkillSlots.GUARD);
        Skill skill = guard == null ? null : guard.getSkill();
        return "key down " + EpicFightKeyMappings.GUARD.isDown() + " (bound to " + EpicFightKeyMappings.GUARD.getKey().getName()
                + ", use is " + mc.options.keyUse.getKey().getName() + "), Epic Fight mode " + patch.isEpicFightMode()
                + ", guard skill " + (skill == null ? "none" : skill.getRegistryName()) + ", active "
                + (guard != null && guard.isActivated()) + ", living motion " + patch.currentLivingMotion + ", composite motion "
                + patch.currentCompositeMotion;
    }
}
