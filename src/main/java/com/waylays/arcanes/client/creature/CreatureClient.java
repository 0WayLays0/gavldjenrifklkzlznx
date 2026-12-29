package com.waylays.arcanes.client.creature;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;

import java.util.List;

/** The client's side of /arcanes creature: opens the editor, tells it what became of a save. */
public final class CreatureClient {
    private CreatureClient() {}

    public static void open(List<String> kinds, String profiles) {
        JsonObject all;
        try {
            JsonElement e = JsonParser.parseString(profiles);
            all = e.isJsonObject() ? e.getAsJsonObject() : new JsonObject();
        } catch (RuntimeException e) {
            all = new JsonObject();
        }
        if (!kinds.isEmpty()) {
            Minecraft.getInstance().setScreen(new CreatureScreen(kinds, all));
        }
    }

    public static void saved(String kind, boolean ok) {
        if (Minecraft.getInstance().screen instanceof CreatureScreen screen) {
            screen.saved(kind, ok);
        }
    }
}
