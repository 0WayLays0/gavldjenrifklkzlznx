package com.waylays.arcanes.entity.creature;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * What a game master changed about one kind of creature through /arcanes creature, the addon's or any other (the game's, a
 * mod's; everything left out keeps the creature's own design): whether it attacks on sight, defends itself or never
 * fights, and the players it never attacks; whether it fights with its own
 * moves or as a plain mob with whatever it holds (Epic Fight's movesets then, where Epic Fight drives it); its stats;
 * its chance to dodge; each of its moves (on or off, cooldown, wind-up, recovery, range, how often it picks it); the
 * spells it casts and what for; effects its blows leave and effects it always has; what it holds and wears; what it
 * drops (items taken from the game master's inventory, with all their data, each its chance and how many); a name. The
 * moves, the spells, the dodge and the way of fighting are the addon's creatures' alone. Kept as JSON
 * (CreatureProfiles), the same shape as the editor sends it.
 */
public final class CreatureProfile {
    /** How it meets players: as its design says, attacking on sight, only fighting back, or never fighting. */
    public enum Hostility { DEFAULT, HOSTILE, NEUTRAL, PASSIVE }

    /** How it fights: with its own moves (and spells), or as a plain mob striking with what it holds. */
    public enum Mode { MOVES, PLAIN }

    /** What a spell is cast for (the AI casts it when that is what it needs). */
    public enum Role { ATTACK, DEFENSE, MOVEMENT, SUPPORT }

    /** The stats that can be set, by their key, with the attribute each stands for (see CreatureMob.ATTRIBUTES). */
    public static final List<String> STATS = List.of("health", "armor", "toughness", "speed", "damage", "knockback",
            "knockback_resistance", "follow_range", "scale");
    /** The slots that can be filled, by their key. */
    public static final List<String> SLOTS = List.of("mainhand", "offhand", "head", "chest", "legs", "feet");

    public record MoveTune(@Nullable Boolean enabled, int cooldown, int prepare, int recover, double near, double far, int weight) {
        static MoveTune read(JsonObject o) {
            return new MoveTune(o.has("enabled") ? o.get("enabled").getAsBoolean() : null, i(o, "cooldown"), i(o, "prepare"), i(o, "recover"),
                    d(o, "near"), d(o, "far"), i(o, "weight"));
        }

        JsonObject write() {
            JsonObject o = new JsonObject();
            if (enabled != null) {
                o.addProperty("enabled", enabled);
            }
            put(o, "cooldown", cooldown);
            put(o, "prepare", prepare);
            put(o, "recover", recover);
            put(o, "near", near);
            put(o, "far", far);
            put(o, "weight", weight);
            return o;
        }
    }

    /** A spell it casts: its id, level, what for, how long before it casts it again (ticks), at what range. */
    public record SpellEntry(String id, int level, Role role, int cooldown, double min, double max) {
        static SpellEntry read(JsonObject o) {
            return new SpellEntry(s(o, "id"), Math.max(1, i(o, "level")), enumOf(Role.class, s(o, "role"), Role.ATTACK),
                    Math.max(0, i(o, "cooldown")), Math.max(0, d(o, "min")), d(o, "max") <= 0 ? 16 : d(o, "max"));
        }

        JsonObject write() {
            JsonObject o = new JsonObject();
            o.addProperty("id", id);
            o.addProperty("level", level);
            o.addProperty("role", role.name().toLowerCase(Locale.ROOT));
            o.addProperty("cooldown", cooldown);
            o.addProperty("min", min);
            o.addProperty("max", max);
            return o;
        }
    }

    /** An effect: its id, seconds (for effects its blows leave), level (0 = I), chance (0 to 1, for blows). */
    public record EffectEntry(String id, int seconds, int amplifier, double chance) {
        static EffectEntry read(JsonObject o) {
            return new EffectEntry(s(o, "id"), Math.max(1, i(o, "seconds")), Math.max(0, i(o, "amplifier")),
                    o.has("chance") ? Math.max(0, Math.min(1, o.get("chance").getAsDouble())) : 1);
        }

        JsonObject write() {
            JsonObject o = new JsonObject();
            o.addProperty("id", id);
            o.addProperty("seconds", seconds);
            o.addProperty("amplifier", amplifier);
            o.addProperty("chance", chance);
            return o;
        }
    }

    /** An item held or worn: its id, how many, its chance to be dropped on death (0 to 1). */
    public record ItemEntry(String id, int count, double dropChance) {
        static ItemEntry read(JsonObject o) {
            return new ItemEntry(s(o, "id"), Math.max(1, i(o, "count")), Math.max(0, Math.min(1, d(o, "drop"))));
        }

        JsonObject write() {
            JsonObject o = new JsonObject();
            o.addProperty("id", id);
            o.addProperty("count", count);
            o.addProperty("drop", dropChance);
            return o;
        }
    }

    /**
     * A drop: an item, between min and max of it, with a chance (0 to 1). {@code item}: the whole item as it was in the
     * game master's inventory (SNBT, with its name, enchantments and the rest), empty for a plain one of {@code id}.
     */
    public record DropEntry(String id, int min, int max, double chance, String item) {
        public DropEntry(String id, int min, int max, double chance) {
            this(id, min, max, chance, "");
        }

        static DropEntry read(JsonObject o) {
            int min = Math.max(0, i(o, "min"));
            return new DropEntry(s(o, "id"), min, Math.max(min, i(o, "max")), o.has("chance") ? Math.max(0, Math.min(1, o.get("chance").getAsDouble())) : 1,
                    s(o, "item"));
        }

        JsonObject write() {
            JsonObject o = new JsonObject();
            o.addProperty("id", id);
            o.addProperty("min", min);
            o.addProperty("max", max);
            o.addProperty("chance", chance);
            if (!item.isEmpty()) {
                o.addProperty("item", item);
            }
            return o;
        }

        /** {@code count} of it, with the data it was taken with (empty if its item is unknown). */
        public net.minecraft.world.item.ItemStack stack(net.minecraft.core.HolderLookup.Provider registries, int count) {
            if (!item.isEmpty()) {
                try {
                    var full = net.minecraft.world.item.ItemStack.parse(registries, net.minecraft.nbt.TagParser.parseTag(item));
                    if (full.isPresent()) {
                        return full.get().copyWithCount(count);
                    }
                } catch (com.mojang.brigadier.exceptions.CommandSyntaxException | RuntimeException e) {
                    // Falls back to a plain one of its id
                }
            }
            net.minecraft.resources.ResourceLocation rl = net.minecraft.resources.ResourceLocation.tryParse(id);
            var it = rl == null ? null : net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(rl).orElse(null);
            return it == null ? net.minecraft.world.item.ItemStack.EMPTY : new net.minecraft.world.item.ItemStack(it, count);
        }

        /** What it drops this time (empty: nothing), by its chance and between its min and max. */
        public net.minecraft.world.item.ItemStack roll(net.minecraft.core.HolderLookup.Provider registries, net.minecraft.util.RandomSource random) {
            if (random.nextDouble() >= chance) {
                return net.minecraft.world.item.ItemStack.EMPTY;
            }
            int count = min + random.nextInt(max - min + 1);
            return count <= 0 ? net.minecraft.world.item.ItemStack.EMPTY : stack(registries, count);
        }
    }

    public Hostility hostility = Hostility.DEFAULT;
    public Mode mode = Mode.MOVES;
    /** Stats by key (STATS); missing: the creature's own. */
    public final Map<String, Double> stats = new LinkedHashMap<>();
    /** Chance to dodge a blow (0 to 1), or -1 for its own. */
    public double dodge = -1;
    public final Map<String, MoveTune> moves = new LinkedHashMap<>();
    public final List<SpellEntry> spells = new ArrayList<>();
    public final List<EffectEntry> onHit = new ArrayList<>();
    public final List<EffectEntry> permanent = new ArrayList<>();
    public final Map<String, ItemEntry> equipment = new LinkedHashMap<>();
    public final List<DropEntry> drops = new ArrayList<>();
    /** Whether the drops replace its own loot (true) or come on top of it. */
    public boolean replaceLoot;
    /** A name shown over it, or empty. */
    public String name = "";
    /** The players it never attacks (their names, in lower case), whatever its hostility. */
    public final List<String> spared = new ArrayList<>();

    /** Whether it spares {@code name}. */
    public boolean spares(String name) {
        return !spared.isEmpty() && spared.contains(name.toLowerCase(Locale.ROOT));
    }

    /** Whether it changes anything at all. */
    public boolean isEmpty() {
        return write().equals(new CreatureProfile().write());
    }

    public static CreatureProfile read(@Nullable JsonObject o) {
        CreatureProfile p = new CreatureProfile();
        if (o == null) {
            return p;
        }
        p.hostility = enumOf(Hostility.class, s(o, "hostility"), Hostility.DEFAULT);
        p.mode = enumOf(Mode.class, s(o, "mode"), Mode.MOVES);
        if (o.has("stats") && o.get("stats").isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("stats").entrySet()) {
                if (STATS.contains(e.getKey()) && e.getValue().isJsonPrimitive()) {
                    p.stats.put(e.getKey(), e.getValue().getAsDouble());
                }
            }
        }
        p.dodge = o.has("dodge") ? Math.max(-1, Math.min(1, o.get("dodge").getAsDouble())) : -1;
        if (o.has("moves") && o.get("moves").isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("moves").entrySet()) {
                if (e.getValue().isJsonObject()) {
                    p.moves.put(e.getKey(), MoveTune.read(e.getValue().getAsJsonObject()));
                }
            }
        }
        for (JsonObject x : list(o, "spells")) {
            p.spells.add(SpellEntry.read(x));
        }
        for (JsonObject x : list(o, "on_hit")) {
            p.onHit.add(EffectEntry.read(x));
        }
        for (JsonObject x : list(o, "permanent")) {
            p.permanent.add(EffectEntry.read(x));
        }
        if (o.has("equipment") && o.get("equipment").isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("equipment").entrySet()) {
                if (SLOTS.contains(e.getKey()) && e.getValue().isJsonObject()) {
                    p.equipment.put(e.getKey(), ItemEntry.read(e.getValue().getAsJsonObject()));
                }
            }
        }
        for (JsonObject x : list(o, "drops")) {
            p.drops.add(DropEntry.read(x));
        }
        p.replaceLoot = o.has("replace_loot") && o.get("replace_loot").getAsBoolean();
        p.name = s(o, "name");
        if (o.has("spared") && o.get("spared").isJsonArray()) {
            for (JsonElement e : o.getAsJsonArray("spared")) {
                if (e.isJsonPrimitive() && !e.getAsString().isBlank()) {
                    p.spared.add(e.getAsString().trim().toLowerCase(Locale.ROOT));
                }
            }
        }
        return p;
    }

    public JsonObject write() {
        JsonObject o = new JsonObject();
        o.addProperty("hostility", hostility.name().toLowerCase(Locale.ROOT));
        o.addProperty("mode", mode.name().toLowerCase(Locale.ROOT));
        JsonObject st = new JsonObject();
        stats.forEach(st::addProperty);
        o.add("stats", st);
        o.addProperty("dodge", dodge);
        JsonObject mv = new JsonObject();
        moves.forEach((k, v) -> mv.add(k, v.write()));
        o.add("moves", mv);
        o.add("spells", array(spells.stream().map(SpellEntry::write).toList()));
        o.add("on_hit", array(onHit.stream().map(EffectEntry::write).toList()));
        o.add("permanent", array(permanent.stream().map(EffectEntry::write).toList()));
        JsonObject eq = new JsonObject();
        equipment.forEach((k, v) -> eq.add(k, v.write()));
        o.add("equipment", eq);
        o.add("drops", array(drops.stream().map(DropEntry::write).toList()));
        o.addProperty("replace_loot", replaceLoot);
        o.addProperty("name", name);
        JsonArray sp = new JsonArray();
        spared.forEach(sp::add);
        o.add("spared", sp);
        return o;
    }

    // ---------------------------------------------------------------- JSON helpers

    private static JsonArray array(List<JsonObject> items) {
        JsonArray a = new JsonArray();
        items.forEach(a::add);
        return a;
    }

    private static List<JsonObject> list(JsonObject o, String key) {
        List<JsonObject> out = new ArrayList<>();
        if (o.has(key) && o.get(key).isJsonArray()) {
            for (JsonElement e : o.getAsJsonArray(key)) {
                if (e.isJsonObject()) {
                    out.add(e.getAsJsonObject());
                }
            }
        }
        return out;
    }

    static int i(JsonObject o, String key) {
        try {
            return o.has(key) ? o.get(key).getAsInt() : 0;
        } catch (RuntimeException e) {
            return 0;
        }
    }

    static double d(JsonObject o, String key) {
        try {
            return o.has(key) ? o.get(key).getAsDouble() : 0;
        } catch (RuntimeException e) {
            return 0;
        }
    }

    static String s(JsonObject o, String key) {
        try {
            return o.has(key) ? o.get(key).getAsString() : "";
        } catch (RuntimeException e) {
            return "";
        }
    }

    private static void put(JsonObject o, String key, int v) {
        if (v > 0) {
            o.addProperty(key, v);
        }
    }

    private static void put(JsonObject o, String key, double v) {
        if (v > 0) {
            o.addProperty(key, v);
        }
    }

    static <E extends Enum<E>> E enumOf(Class<E> type, String name, E fallback) {
        try {
            return name.isEmpty() ? fallback : Enum.valueOf(type, name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
