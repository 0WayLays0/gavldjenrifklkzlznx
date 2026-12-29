package com.waylays.arcanes.entity.creature;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The creature profiles a game master set with /arcanes creature, one per kind of creature, kept on the server in
 * {@code config/arcanes_oublies/creatures.json} (readable and editable by hand) and read again when the server starts.
 * Creatures look theirs up every tick through {@link #get}, cheaply: each remembers the {@link #version} it applied.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class CreatureProfiles {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Map<ResourceLocation, CreatureProfile> PROFILES = new LinkedHashMap<>();
    private static final CreatureProfile NONE = new CreatureProfile();
    private static int version = 1;

    private CreatureProfiles() {}

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve(ArcanesOublies.MODID).resolve("creatures.json");
    }

    /** Bumped on every change: a creature applies its profile again when it sees a new one. */
    public static int version() {
        return version;
    }

    public static CreatureProfile get(EntityType<?> type) {
        CreatureProfile p = PROFILES.get(BuiltInRegistries.ENTITY_TYPE.getKey(type));
        return p == null ? NONE : p;
    }

    /** The profile as JSON (empty object: none). */
    public static JsonObject json(ResourceLocation type) {
        CreatureProfile p = PROFILES.get(type);
        return p == null ? new JsonObject() : p.write();
    }

    /** Sets (or with an empty object, clears) one kind's profile, saves them all, and tells every creature. */
    public static void set(ResourceLocation type, JsonObject json) {
        if (json == null || json.size() == 0) {
            PROFILES.remove(type);
        } else {
            PROFILES.put(type, CreatureProfile.read(json));
        }
        version++;
        save();
    }

    @SubscribeEvent
    public static void onServerStarting(ServerAboutToStartEvent event) {
        load();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        PROFILES.clear();
        version++;
    }

    static void load() {
        PROFILES.clear();
        version++;
        Path f = file();
        if (!Files.exists(f)) {
            return;
        }
        try {
            JsonElement root = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8));
            if (root.isJsonObject()) {
                for (Map.Entry<String, JsonElement> e : root.getAsJsonObject().entrySet()) {
                    ResourceLocation id = ResourceLocation.tryParse(e.getKey());
                    if (id != null && e.getValue().isJsonObject()) {
                        PROFILES.put(id, CreatureProfile.read(e.getValue().getAsJsonObject()));
                    }
                }
            }
        } catch (IOException | RuntimeException e) {
            ArcanesOublies.LOGGER.warn("Could not read the creature profiles ({}); the creatures keep their own design", f, e);
        }
    }

    private static void save() {
        JsonObject root = new JsonObject();
        PROFILES.forEach((id, p) -> root.add(id.toString(), p.write()));
        Path f = file();
        try {
            Files.createDirectories(f.getParent());
            Files.writeString(f, GSON.toJson(root), StandardCharsets.UTF_8);
        } catch (IOException e) {
            ArcanesOublies.LOGGER.warn("Could not save the creature profiles to {}", f, e);
        }
    }
}
