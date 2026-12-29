package com.waylays.arcanes.rp.triggers;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * One zone trigger: its box in a world, how often it goes off and for whom, its conditions, and its steps in order.
 *
 * <p>Kept with the world under the names the first version used (Name, Dim, Min, Max, Mode, Every, Enabled, Fired,
 * FiredFor), so a world saved before still loads: its steps, then a list of words ("Actions"), are read through
 * {@link TriggerActions#fromLegacy}; what came later (Steps, Who, Time, Alone, Chance, Notify) takes its default when it
 * is missing.
 */
public final class TriggerZone {
    public static final List<String> MODES = List.of("une_fois", "chaque_joueur", "toujours");
    /** Who sets it off: players not in creative (as before), everyone, one named player, the staff alone (to try it). */
    public static final List<String> WHO = List.of("joueurs", "tous", "joueur", "staff");
    /** When: any time, by day (6 am to 6 pm, game time), at night. */
    public static final List<String> WHEN = List.of("toujours", "jour", "nuit");
    public static final int NAME_MAX = 32, MAX_ACTIONS = 48, MAX_COOLDOWN = 86400, MAX_ALONE = 128;
    /** The largest a zone may be along each side, in blocks. */
    public static final int MAX_SIDE = 1024;

    public String name = "";
    public ResourceKey<Level> dim = Level.OVERWORLD;
    public BlockPos min = BlockPos.ZERO, max = BlockPos.ZERO;
    public String mode = "une_fois";
    /** Seconds between two goings-off for the same player, in mode "toujours". */
    public int every;
    public boolean enabled = true;
    public String who = "joueurs";
    /** The player's name, when only one player sets it off. */
    public String whoName = "";
    public String when = "toujours";
    /** Only when nobody else (in survival or adventure) is within this many blocks; 0: whoever is around. */
    public int alone;
    /** In percent: how likely it is to go off when everything else lets it. */
    public int chance = 100;
    /** Whether the staff are told above their hotbar when it goes off. */
    public boolean notify = true;
    public final List<TriggerAction> actions = new ArrayList<>();

    // What has happened: whether it went off (once), for whom (once each), when last for each (every time)
    boolean fired;
    final Set<UUID> firedFor = new HashSet<>();
    final Map<UUID, Long> last = new HashMap<>();

    public AABB box() {
        return new AABB(min.getX(), min.getY(), min.getZ(), max.getX() + 1, max.getY() + 1, max.getZ() + 1);
    }

    public BlockPos center() {
        return BlockPos.containing(box().getCenter());
    }

    /** Its size along x, y and z, in blocks. */
    public int[] size() {
        return new int[] {max.getX() - min.getX() + 1, max.getY() - min.getY() + 1, max.getZ() - min.getZ() + 1};
    }

    /** Whether it went off once and, being a "once" zone, will not again until it is re-armed. */
    public boolean spent() {
        return mode.equals("une_fois") && fired;
    }

    /** Sets its corners, whichever way round they are given. */
    public void corners(BlockPos a, BlockPos b) {
        min = new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()));
        max = new BlockPos(Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
    }

    /** Forgets that it went off: it goes off again. */
    public void rearm() {
        fired = false;
        firedFor.clear();
        last.clear();
    }

    /** A copy of its settings and steps (not of what has happened). */
    public TriggerZone copy() {
        TriggerZone z = new TriggerZone();
        z.name = name;
        z.dim = dim;
        z.min = min;
        z.max = max;
        z.mode = mode;
        z.every = every;
        z.enabled = enabled;
        z.who = who;
        z.whoName = whoName;
        z.when = when;
        z.alone = alone;
        z.chance = chance;
        z.notify = notify;
        z.actions.addAll(actions);
        return z;
    }

    /** Takes over what has happened from the zone it replaces (its mode unchanged: else it starts afresh). */
    void keepHistory(TriggerZone old) {
        if (old.mode.equals(mode) && old.every == every) {
            fired = old.fired;
            firedFor.addAll(old.firedFor);
            last.putAll(old.last);
        }
    }

    /**
     * A name as the commands can type it (/arcanes declencheur info &lt;nom&gt; takes one word): spaces become "_", accents are
     * dropped from their letters, anything else that a word cannot hold is left out.
     */
    public static String cleanName(String raw) {
        String s = Normalizer.normalize(raw.strip(), Normalizer.Form.NFD).replaceAll("\\p{M}", "").replace(' ', '_');
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c >= '0' && c <= '9' || c >= 'A' && c <= 'Z' || c >= 'a' && c <= 'z' || c == '_' || c == '-' || c == '.' || c == '+') {
                b.append(c);
            }
        }
        return b.length() > NAME_MAX ? b.substring(0, NAME_MAX) : b.toString();
    }

    // ---------------------------------------------------------------- kept with the world

    CompoundTag save() {
        CompoundTag z = new CompoundTag();
        z.putString("Name", name);
        z.putString("Dim", dim.location().toString());
        z.putLong("Min", min.asLong());
        z.putLong("Max", max.asLong());
        z.putString("Mode", mode);
        z.putInt("Every", every);
        z.putBoolean("Enabled", enabled);
        z.putBoolean("Fired", fired);
        ListTag steps = new ListTag();
        for (TriggerAction a : actions) {
            steps.add(a.save());
        }
        z.put("Steps", steps);
        ListTag firedList = new ListTag();
        for (UUID id : firedFor) {
            firedList.add(StringTag.valueOf(id.toString()));
        }
        z.put("FiredFor", firedList);
        z.putString("Who", who);
        z.putString("WhoName", whoName);
        z.putString("Time", when);
        z.putInt("Alone", alone);
        z.putInt("Chance", chance);
        z.putBoolean("Notify", notify);
        return z;
    }

    static TriggerZone load(CompoundTag z) {
        TriggerZone zone = new TriggerZone();
        zone.name = z.getString("Name");
        ResourceLocation dim = ResourceLocation.tryParse(z.getString("Dim"));
        zone.dim = ResourceKey.create(Registries.DIMENSION, dim == null ? Level.OVERWORLD.location() : dim);
        zone.min = BlockPos.of(z.getLong("Min"));
        zone.max = BlockPos.of(z.getLong("Max"));
        zone.mode = MODES.contains(z.getString("Mode")) ? z.getString("Mode") : "une_fois";
        zone.every = Math.max(0, z.getInt("Every"));
        zone.enabled = z.getBoolean("Enabled");
        zone.fired = z.getBoolean("Fired");
        if (z.contains("Steps", Tag.TAG_LIST)) {
            for (Tag t : z.getList("Steps", Tag.TAG_COMPOUND)) {
                TriggerAction a = TriggerActions.sanitize(TriggerAction.load((CompoundTag) t));
                if (a != null) {
                    zone.actions.add(a);
                } else {
                    ArcanesOublies.LOGGER.warn("Trigger {}: a step of an unknown kind was left out: {}", zone.name, t);
                }
            }
        } else {
            // Saved by the first version: its steps as words
            for (Tag t : z.getList("Actions", Tag.TAG_STRING)) {
                TriggerAction a = TriggerActions.fromLegacy(t.getAsString());
                if (a != null) {
                    zone.actions.add(a);
                } else {
                    ArcanesOublies.LOGGER.warn("Trigger {}: the step \"{}\" could not be read and was left out", zone.name, t.getAsString());
                }
            }
        }
        for (Tag a : z.getList("FiredFor", Tag.TAG_STRING)) {
            try {
                zone.firedFor.add(UUID.fromString(a.getAsString()));
            } catch (IllegalArgumentException ignored) {
                // Not a player's id
            }
        }
        if (z.contains("Who")) {
            zone.who = WHO.contains(z.getString("Who")) ? z.getString("Who") : "joueurs";
            zone.whoName = z.getString("WhoName");
        }
        if (z.contains("Time")) {
            zone.when = WHEN.contains(z.getString("Time")) ? z.getString("Time") : "toujours";
        }
        if (z.contains("Alone")) {
            zone.alone = Math.max(0, Math.min(MAX_ALONE, z.getInt("Alone")));
        }
        if (z.contains("Chance")) {
            zone.chance = Math.max(0, Math.min(100, z.getInt("Chance")));
        }
        if (z.contains("Notify")) {
            zone.notify = z.getBoolean("Notify");
        }
        return zone;
    }

    // ---------------------------------------------------------------- over the wire

    void write(FriendlyByteBuf b) {
        b.writeUtf(name, NAME_MAX);
        b.writeUtf(dim.location().toString(), 128);
        b.writeBlockPos(min);
        b.writeBlockPos(max);
        b.writeUtf(mode, 16);
        b.writeVarInt(every);
        b.writeBoolean(enabled);
        b.writeUtf(who, 16);
        b.writeUtf(whoName, 16);
        b.writeUtf(when, 16);
        b.writeVarInt(alone);
        b.writeVarInt(chance);
        b.writeBoolean(notify);
        b.writeBoolean(spent());
        b.writeVarInt(firedFor.size());
        int n = Math.min(MAX_ACTIONS, actions.size());
        b.writeVarInt(n);
        for (int i = 0; i < n; i++) {
            actions.get(i).write(b);
        }
    }

    /** A zone as sent: settings and steps, and (for the screen alone) whether it is spent and for how many it went off. */
    static TriggerZone read(FriendlyByteBuf b) {
        TriggerZone z = new TriggerZone();
        z.name = b.readUtf(NAME_MAX);
        ResourceLocation dim = ResourceLocation.tryParse(b.readUtf(128));
        z.dim = ResourceKey.create(Registries.DIMENSION, dim == null ? Level.OVERWORLD.location() : dim);
        z.min = b.readBlockPos();
        z.max = b.readBlockPos();
        z.mode = b.readUtf(16);
        z.every = b.readVarInt();
        z.enabled = b.readBoolean();
        z.who = b.readUtf(16);
        z.whoName = b.readUtf(16);
        z.when = b.readUtf(16);
        z.alone = b.readVarInt();
        z.chance = b.readVarInt();
        z.notify = b.readBoolean();
        z.fired = b.readBoolean();
        z.firedCount = b.readVarInt();
        int n = b.readVarInt();
        if (n < 0 || n > MAX_ACTIONS) {
            throw new IllegalArgumentException("a trigger with " + n + " steps");
        }
        for (int i = 0; i < n; i++) {
            z.actions.add(TriggerAction.read(b));
        }
        return z;
    }

    /** For a zone the screen was sent: for how many players it went off (the server keeps who). */
    private int firedCount;

    public int firedCount() {
        return Math.max(firedCount, firedFor.size());
    }

    /** For the screen: whether a zone it was sent went off, in mode "once". */
    public boolean wasFired() {
        return fired;
    }
}
