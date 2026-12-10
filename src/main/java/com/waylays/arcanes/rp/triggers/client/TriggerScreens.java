package com.waylays.arcanes.rp.triggers.client;

import com.waylays.arcanes.rp.triggers.TriggerActions;
import com.waylays.arcanes.rp.triggers.TriggerNet;
import com.waylays.arcanes.rp.triggers.TriggerZone;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * The client end of the triggers' screens: what the server last said (the zones in short, the music files it keeps,
 * whether the zones are shown to this game master), and where its answers go — the list opened or brought up to date,
 * a zone's page opened, a word shown at the bottom of the screen (or above the hotbar when no triggers' screen is open).
 */
public final class TriggerScreens {
    private static TriggerNet.State state = new TriggerNet.State(List.of(), List.of(), false, false, false);

    private TriggerScreens() {}

    public static TriggerNet.State state() {
        return state;
    }

    /** Asks the server for the list (it opens it if this player may set the triggers). */
    public static void openList() {
        PacketDistributor.sendToServer(new TriggerNet.Ask(""));
    }

    public static void state(TriggerNet.State s) {
        state = s;
        Minecraft mc = Minecraft.getInstance();
        if (s.open()) {
            mc.setScreen(new TriggerListScreen());
        } else if (mc.screen instanceof TriggerUi ui) {
            ui.refresh();
        }
    }

    public static void detail(TriggerNet.Detail d) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof TriggerZoneScreen page && page.editing(d.zone().name) && page.dirty()) {
            // Changes being made on it: kept, only told the server's copy changed
            return;
        }
        int tab = mc.screen instanceof TriggerZoneScreen page ? page.tab() : 0;
        mc.setScreen(new TriggerZoneScreen(d.zone(), tab));
    }

    public static void notice(TriggerNet.Notice n) {
        Component text = Component.translatable(n.key(), n.arg());
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof TriggerUi) {
            TriggerUi.status(text, n.ok());
        } else if (mc.player != null) {
            mc.player.displayClientMessage(text.copy().withStyle(n.ok() ? ChatFormatting.GREEN : ChatFormatting.RED), true);
        }
    }

    // ---------------------------------------------------------------- for the client smoke test

    /** A demo zone (not saved anywhere): what the smoke test photographs the screens with. */
    static TriggerZone demo() {
        TriggerZone z = new TriggerZone();
        z.name = "grenier_hante";
        BlockPos at = Minecraft.getInstance().player == null ? BlockPos.ZERO : Minecraft.getInstance().player.blockPosition();
        z.corners(at.offset(-3, 0, -3), at.offset(3, 3, 3));
        z.mode = "chaque_joueur";
        z.when = "nuit";
        z.chance = 75;
        z.actions.add(TriggerActions.create("son"));
        z.actions.add(TriggerActions.create("brouillard"));
        z.actions.add(TriggerActions.sanitize(TriggerActions.create("titre").with("titre", "Le grenier").with("sous_titre", "Quelqu'un vous observe")
                .with("couleur", "rouge")));
        z.actions.add(TriggerActions.create("attendre"));
        z.actions.add(TriggerActions.sanitize(TriggerActions.create("murmure").with("texte", "Tu n'aurais pas dû monter ici...")));
        z.actions.add(TriggerActions.create("eclair"));
        return z;
    }

    /**
     * The screens the client smoke test photographs, in order, each with its name: the list (with the demo zone in it),
     * a zone's three tabs, the "add a step" list, and the forms of a few steps.
     */
    public static List<Shot> smokeShots() {
        TriggerZone z = demo();
        List<TriggerNet.Summary> zones = new ArrayList<>();
        zones.add(TriggerNet.Summary.of(z));
        TriggerZone other = z.copy();
        other.name = "porte_cave";
        other.enabled = false;
        other.mode = "une_fois";
        zones.add(TriggerNet.Summary.of(other));
        List<TriggerNet.Track> music = List.of(new TriggerNet.Track("0".repeat(40), "Ambiance cave", "mp3", 3_200_000));
        List<Shot> shots = new ArrayList<>();
        shots.add(new Shot("triggers_list", () -> {
            state = new TriggerNet.State(zones, music, false, true, false);
            return new TriggerListScreen();
        }));
        shots.add(new Shot("triggers_zone_settings", () -> new TriggerZoneScreen(z, 0)));
        shots.add(new Shot("triggers_zone_place", () -> new TriggerZoneScreen(z, 1)));
        shots.add(new Shot("triggers_zone_steps", () -> new TriggerZoneScreen(z, 2)));
        shots.add(new Shot("triggers_add_step", () -> new TriggerKindScreen(new TriggerZoneScreen(z, 2))));
        shots.add(new Shot("triggers_step_music", () -> new TriggerStepScreen(new TriggerZoneScreen(z, 2), -1, TriggerActions.create("musique"))));
        shots.add(new Shot("triggers_step_title", () -> new TriggerStepScreen(new TriggerZoneScreen(z, 2), 2, z.actions.get(2))));
        return shots;
    }

    /** One screen for the smoke test to open and photograph. */
    public record Shot(String name, Supplier<Screen> screen) {}
}
