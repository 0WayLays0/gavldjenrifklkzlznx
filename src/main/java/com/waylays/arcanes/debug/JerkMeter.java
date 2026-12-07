package com.waylays.arcanes.debug;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Vector3f;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Client smoke test only ({@code -Darcanes.autotest=true}): measures, spell by spell, how evenly what a spell shows
 * moves and what drawing it costs, so that what makes spells judder on a player's screen is found by measure.
 * <ul>
 * <li>Motion: at the end of every client tick, where each of the addon's entities and the player are (between two ticks
 * the game draws a thing on the straight line between its two places), and each synced number or vector of the addon's
 * entities (sizes, directions, beam ends: drawn as they are). A thing moving smoothly moves about as far each tick as
 * the ticks either side; one that stops, then moves twice as far (word from the server coming unevenly, used as it
 * comes) is counted jerky on that tick.</li>
 * <li>Drawing: each frame's time, what the game's thread allocated in it (garbage that, piling up, makes the collector
 * stop the game), split by where it was allocated (the ticks, each stage of drawing the world, the rest), the most
 * particles and addon entities seen, and the collector's pauses.</li>
 * </ul>
 * One {@code [Jerk]} line per spell, then the worst of all ({@code [JerkTop]}) when the run ends.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class JerkMeter {
    private static final boolean ENABLED = Boolean.getBoolean("arcanes.autotest");
    /** Ticks where the two either side moved less than this (blocks, or units of the value) are not judged. */
    private static final double STILL = .02;
    /** A tick moving less than this share of the ticks either side, or more than {@link #LEAP} of it, is jerky. */
    private static final double STALL = .45;
    private static final double LEAP = 1.8;
    /** A spell's thing is reported once it has this many jerky ticks and this share of its moving ones. */
    private static final int MIN_JERKY = 3;
    private static final double MIN_SHARE = .15;
    /** Where to write a flight recording of the casts ({@link FlightRecording}), if asked for. */
    private static final String RECORDING = ENABLED ? System.getProperty("arcanes.jfr") : null;
    private static final com.sun.management.ThreadMXBean THREADS = ENABLED && ManagementFactory.getThreadMXBean() instanceof com.sun.management.ThreadMXBean t
            && t.isThreadAllocatedMemorySupported() && t.isThreadAllocatedMemoryEnabled() ? t : null;

    /** One thing followed: an entity's place, or one of its synced values. */
    private static final class Track {
        final String what;
        double[] last;
        int lastTick = -10;
        final List<Double> steps = new ArrayList<>();

        Track(String what) {
            this.what = what;
        }
    }

    /** What a spell showed, summed by kind of thing. */
    private static final class Tally {
        int moving, jerky;
    }

    private record Row(String spell, String what, int moving, int jerky) {
        double share() {
            return moving == 0 ? 0 : jerky / (double) moving;
        }
    }

    private record Cost(String spell, int frames, double medianMs, double maxMs, int hitches, double kbPerFrame, long gcs, long gcMs, String where) {}

    private static final Map<String, Track> tracks = new HashMap<>();
    private static final List<Row> rows = new ArrayList<>();
    private static final List<Cost> costs = new ArrayList<>();
    private static String spell;
    private static int tick;
    private static long lastFrame;
    private static long lastAllocated = -1;
    private static final List<Double> frameMs = new ArrayList<>();
    private static long allocated;
    private static int allocFrames;
    private static long gcCount0, gcTime0;
    /** Bytes allocated by where (the ticks, a stage of drawing, the rest) during the spell, and the moment's marks. */
    private static final Map<String, Long> where = new LinkedHashMap<>();
    private static long tickBytes = -1, stageBytes = -1;
    private static int mostParticles, mostEntities;

    private JerkMeter() {}

    /** The smoke test casts {@code name} now: what the spell before showed is judged and logged. */
    static void spell(String name) {
        if (spell != null) {
            judge();
        }
        if (RECORDING != null) {
            try {
                FlightRecording.spell(name);
            } catch (LinkageError e) {
                log("[Jerk] no flight recording: {}", e.toString());
            }
        }
        spell = name;
        frameMs.clear();
        allocated = 0;
        allocFrames = 0;
        gcCount0 = gcCount();
        gcTime0 = gcTime();
        where.clear();
        mostParticles = 0;
        mostEntities = 0;
        for (Track t : tracks.values()) {
            t.steps.clear();
        }
    }

    /** The run ends: the last spell is judged, then the worst of all are logged. */
    static void report() {
        if (spell != null) {
            judge();
            spell = null;
        }
        if (RECORDING != null) {
            try {
                FlightRecording.write(RECORDING);
            } catch (LinkageError e) {
                log("[Jerk] no flight recording: {}", e.toString());
            }
        }
        rows.sort((a, b) -> Double.compare(b.share() * Math.min(1, b.jerky / 8.0), a.share() * Math.min(1, a.jerky / 8.0)));
        log("[JerkTop] {} spell things moved in jerks", rows.size());
        rows.stream().limit(60).forEach(r -> log("[JerkTop] jerky {}/{} ({}%) {} in {}", r.jerky, r.moving,
                Math.round(r.share() * 100), r.what, r.spell));
        List<Cost> byAlloc = new ArrayList<>(costs);
        byAlloc.sort((a, b) -> Double.compare(b.kbPerFrame, a.kbPerFrame));
        byAlloc.stream().limit(40).forEach(c -> log("[JerkTop] alloc {} KB/frame in {} ({} frames, median {} ms):{}",
                Math.round(c.kbPerFrame), c.spell, c.frames, Math.round(c.medianMs), c.where));
        List<Cost> byHitch = new ArrayList<>(costs);
        byHitch.sort((a, b) -> Double.compare(b.maxMs / Math.max(1, b.medianMs), a.maxMs / Math.max(1, a.medianMs)));
        byHitch.stream().limit(25).forEach(c -> log("[JerkTop] hitch max {} ms vs median {} ms ({} slow frames, {} GC / {} ms) in {}",
                Math.round(c.maxMs), Math.round(c.medianMs), c.hitches, c.gcs, c.gcMs, c.spell));
        double[] medians = costs.stream().mapToDouble(Cost::medianMs).sorted().toArray();
        double[] kb = costs.stream().mapToDouble(Cost::kbPerFrame).sorted().toArray();
        if (medians.length > 0) {
            log("[JerkTop] overall: median frame {} ms, median {} KB/frame, {} GC / {} ms in all", Math.round(medians[medians.length / 2]),
                    Math.round(kb[kb.length / 2]), costs.stream().mapToLong(Cost::gcs).sum(), costs.stream().mapToLong(Cost::gcMs).sum());
        }
    }

    @SubscribeEvent
    public static void beforeTick(ClientTickEvent.Pre event) {
        tickBytes = ENABLED && spell != null && THREADS != null ? THREADS.getCurrentThreadAllocatedBytes() : -1;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!ENABLED || spell == null || mc.level == null || mc.player == null) {
            return;
        }
        if (tickBytes >= 0 && THREADS != null) {
            where.merge("tick", THREADS.getCurrentThreadAllocatedBytes() - tickBytes, Long::sum);
            tickBytes = -1;
        }
        tick++;
        try {
            mostParticles = Math.max(mostParticles, Integer.parseInt(mc.particleEngine.countParticles().trim()));
        } catch (NumberFormatException ignored) {
            // Not a plain number in this version: not counted
        }
        int entities = 0;
        for (Entity e : mc.level.entitiesForRendering()) {
            ResourceLocation type = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType());
            boolean ours = type.getNamespace().equals(ArcanesOublies.MODID);
            if (!ours && e != mc.player) {
                continue;
            }
            if (ours) {
                entities++;
            }
            String name = e == mc.player ? "player" : type.getPath();
            Vec3 p = e.position();
            follow(e.getId() + "", name, new double[]{p.x, p.y, p.z});
            if (ours) {
                List<SynchedEntityData.DataValue<?>> values = e.getEntityData().getNonDefaultValues();
                if (values != null) {
                    for (SynchedEntityData.DataValue<?> v : values) {
                        if (v.value() instanceof Float f) {
                            follow(e.getId() + "#" + v.id(), name + " data#" + v.id(), new double[]{f});
                        } else if (v.value() instanceof Vector3f f) {
                            follow(e.getId() + "#" + v.id(), name + " data#" + v.id(), new double[]{f.x, f.y, f.z});
                        }
                    }
                }
            }
        }
        mostEntities = Math.max(mostEntities, entities);
    }

    /** Each stage of drawing the world: what was allocated since the stage before (since the frame began, for the first). */
    @SubscribeEvent
    public static void onStage(RenderLevelStageEvent event) {
        if (!ENABLED || spell == null || THREADS == null || stageBytes < 0) {
            return;
        }
        long now = THREADS.getCurrentThreadAllocatedBytes();
        String stage = String.valueOf(event.getStage());
        where.merge(stage.substring(stage.lastIndexOf(':') + 1), now - stageBytes, Long::sum);
        stageBytes = now;
    }

    @SubscribeEvent
    public static void afterFrame(RenderFrameEvent.Post event) {
        if (!ENABLED || spell == null || THREADS == null || stageBytes < 0) {
            return;
        }
        long now = THREADS.getCurrentThreadAllocatedBytes();
        where.merge("hud", now - stageBytes, Long::sum);
        stageBytes = -1;
    }

    private static void follow(String key, String what, double[] now) {
        Track t = tracks.computeIfAbsent(key, k -> new Track(what));
        if (t.last != null && t.lastTick == tick - 1) {
            double d = 0;
            for (int i = 0; i < now.length; i++) {
                d += (now[i] - t.last[i]) * (now[i] - t.last[i]);
            }
            t.steps.add(Math.sqrt(d));
        } else if (t.last != null) {
            // Not seen last tick: what came before does not count
            t.steps.add(Double.NaN);
        }
        t.last = now;
        t.lastTick = tick;
    }

    @SubscribeEvent
    public static void onFrame(RenderFrameEvent.Pre event) {
        if (!ENABLED || spell == null) {
            return;
        }
        long now = System.nanoTime();
        long bytes = THREADS != null ? THREADS.getCurrentThreadAllocatedBytes() : -1;
        if (lastFrame != 0) {
            frameMs.add((now - lastFrame) / 1.0e6);
            if (bytes >= 0 && lastAllocated >= 0) {
                allocated += bytes - lastAllocated;
                allocFrames++;
            }
        }
        lastFrame = now;
        lastAllocated = bytes;
        stageBytes = bytes;
    }

    private static void judge() {
        Map<String, Tally> tallies = new LinkedHashMap<>();
        for (Iterator<Track> it = tracks.values().iterator(); it.hasNext(); ) {
            Track t = it.next();
            List<Double> s = t.steps;
            for (int i = 1; i + 1 < s.size(); i++) {
                double a = s.get(i - 1), b = s.get(i), c = s.get(i + 1);
                if (Double.isNaN(a) || Double.isNaN(b) || Double.isNaN(c) || a < STILL || c < STILL) {
                    continue;
                }
                double around = (a + c) / 2;
                Tally tally = tallies.computeIfAbsent(t.what, k -> new Tally());
                tally.moving++;
                if (b < around * STALL || b > around * LEAP) {
                    tally.jerky++;
                }
            }
            if (t.lastTick < tick) {
                it.remove();
            }
        }
        StringBuilder bad = new StringBuilder();
        tallies.forEach((what, tally) -> {
            if (tally.jerky >= MIN_JERKY && tally.jerky >= tally.moving * MIN_SHARE) {
                rows.add(new Row(spell, what, tally.moving, tally.jerky));
                bad.append(" | ").append(what).append(' ').append(tally.jerky).append('/').append(tally.moving);
            }
        });
        double[] ms = frameMs.stream().mapToDouble(Double::doubleValue).sorted().toArray();
        double median = ms.length == 0 ? 0 : ms[ms.length / 2];
        double max = ms.length == 0 ? 0 : ms[ms.length - 1];
        int hitches = (int) Arrays.stream(ms).filter(m -> m > Math.max(median * 2.5, median + 30)).count();
        double kb = allocFrames == 0 ? 0 : allocated / 1024.0 / allocFrames;
        // Where it was allocated, KB a frame (what no stage covers: the frame's start, the server's word handled)
        StringBuilder at = new StringBuilder();
        long covered = 0;
        for (Map.Entry<String, Long> w : where.entrySet()) {
            covered += w.getValue();
            long k = allocFrames == 0 ? 0 : Math.round(w.getValue() / 1024.0 / allocFrames);
            if (k >= 5) {
                at.append(' ').append(w.getKey()).append(' ').append(k);
            }
        }
        if (allocFrames > 0) {
            at.append(" rest ").append(Math.round((allocated - covered) / 1024.0 / allocFrames));
        }
        at.append("; most particles ").append(mostParticles).append(", addon entities ").append(mostEntities);
        Cost cost = new Cost(spell, ms.length, median, max, hitches, kb, gcCount() - gcCount0, gcTime() - gcTime0, at.toString());
        costs.add(cost);
        log("[Jerk] {}: {} frames, median {} ms, max {} ms, {} slow, {} KB/frame, {} GC / {} ms{} | KB/frame by where:{}", spell, cost.frames,
                Math.round(median), Math.round(max), hitches, Math.round(kb), cost.gcs, cost.gcMs, bad.length() == 0 ? " | smooth" : bad, at);
    }

    private static long gcCount() {
        long n = 0;
        for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
            n += Math.max(0, gc.getCollectionCount());
        }
        return n;
    }

    private static long gcTime() {
        long n = 0;
        for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
            n += Math.max(0, gc.getCollectionTime());
        }
        return n;
    }

    private static void log(String msg, Object... args) {
        ArcanesOublies.LOGGER.info(msg, args);
    }
}
