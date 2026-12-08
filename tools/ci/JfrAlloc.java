import jdk.jfr.consumer.RecordedEvent;
import jdk.jfr.consumer.RecordedFrame;
import jdk.jfr.consumer.RecordedStackTrace;
import jdk.jfr.consumer.RecordedThread;
import jdk.jfr.consumer.RecordingFile;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads the client smoke test's flight recording (debug/FlightRecording) and prints, for the game's render thread,
 * which lines allocate the most while spells are cast (the garbage that makes the collector pause the game), overall
 * and for the spells that allocate the most, then which of the addon's lines take the most time while the world is
 * drawn. Usage: {@code java tools/ci/JfrAlloc.java <recording.jfr>}.
 * <p>
 * A line is named by the first frame of the addon's code on the stack (what it called allocated for it), or, with none,
 * by the first frame outside the JDK and JOML (marked {@code ~}).
 */
public final class JfrAlloc {
    private static final String RENDER = "Render thread";
    private static final String ADDON = "com.waylays.arcanes.";

    private record Cast(Instant start, Instant end, String spell) {}

    private static final class Sum {
        double bytes;
        long samples;
    }

    public static void main(String[] args) throws IOException {
        Path file = Path.of(args[0]);
        List<Cast> casts = new ArrayList<>();
        try (RecordingFile in = new RecordingFile(file)) {
            while (in.hasMoreEvents()) {
                RecordedEvent e = in.readEvent();
                if (e.getEventType().getName().equals("arcanes.SpellCast")) {
                    casts.add(new Cast(e.getStartTime(), e.getEndTime(), e.getString("spell")));
                }
            }
        }
        casts.sort(Comparator.comparing(Cast::start));

        Map<String, Sum> threads = new HashMap<>(), phases = new HashMap<>(), lines = new HashMap<>(), server = new HashMap<>();
        // A thread's first sample weighs all it allocated before the recording began: left out
        java.util.Set<Long> sampled = new java.util.HashSet<>();
        Map<String, Sum> spells = new HashMap<>();
        Map<String, Map<String, Sum>> spellLines = new HashMap<>();
        Map<String, Sum> cpu = new HashMap<>();
        long cpuDrawing = 0, cpuAddon = 0;
        long gcs = 0;
        double gcMs = 0, total = 0;
        try (RecordingFile in = new RecordingFile(file)) {
            while (in.hasMoreEvents()) {
                RecordedEvent e = in.readEvent();
                String type = e.getEventType().getName();
                switch (type) {
                    case "jdk.ObjectAllocationSample" -> {
                        RecordedThread t = e.getThread("eventThread");
                        if (t != null && sampled.add(t.getJavaThreadId())) {
                            continue;
                        }
                        double w = e.getLong("weight");
                        String thread = name(t);
                        total += w;
                        add(threads, thread, w);
                        RecordedStackTrace stack = e.getStackTrace();
                        if (stack == null) {
                            continue;
                        }
                        String line = line(stack);
                        if (thread.equals("Server thread")) {
                            add(server, line, w);
                        }
                        if (!thread.equals(RENDER)) {
                            continue;
                        }
                        add(phases, phase(stack), w);
                        add(lines, line, w);
                        String spell = spellAt(casts, e.getStartTime());
                        if (spell != null) {
                            add(spells, spell, w);
                            add(spellLines.computeIfAbsent(spell, s -> new HashMap<>()), line, w);
                        }
                    }
                    case "jdk.ExecutionSample" -> {
                        if (!name(e.getThread("sampledThread")).equals(RENDER) || e.getStackTrace() == null
                                || !phase(e.getStackTrace()).equals("drawing the world")) {
                            continue;
                        }
                        cpuDrawing++;
                        String line = addonLine(e.getStackTrace());
                        if (line != null) {
                            cpuAddon++;
                            add(cpu, line, 1);
                        }
                    }
                    case "jdk.GarbageCollection" -> {
                        gcs++;
                        gcMs += e.getDouble("sumOfPauses") / 1.0E6;
                    }
                    default -> {
                    }
                }
            }
        }

        double seconds = casts.isEmpty() ? 0 : (casts.get(casts.size() - 1).end().toEpochMilli() - casts.get(0).start().toEpochMilli()) / 1000.0;
        System.out.printf("[Alloc] %d spells over %.0f s; %.0f MB allocated (sampled weight), %d collections, %.0f ms paused%n",
                casts.size(), seconds, total / 1048576, gcs, gcMs);
        System.out.println("[Alloc] by thread: " + top(threads, 6, total));
        double render = threads.getOrDefault(RENDER, new Sum()).bytes;
        System.out.println("[Alloc] render thread by phase: " + top(phases, 6, render));
        System.out.println("[Alloc] render thread, lines allocating the most (share of the render thread, MB):");
        sorted(lines).stream().limit(70).forEach(en -> System.out.printf("[Alloc]   %5.1f%% %7.1f MB  %s%n",
                100 * en.getValue().bytes / render, en.getValue().bytes / 1048576, en.getKey()));
        System.out.println("[Alloc] spells allocating the most on the render thread (MB per second of cast), their top lines:");
        Map<String, Double> seconds0 = new HashMap<>();
        for (Cast c : casts) {
            seconds0.merge(c.spell(), Math.max(.001, (c.end().toEpochMilli() - c.start().toEpochMilli()) / 1000.0), Double::sum);
        }
        spells.entrySet().stream()
                .sorted(Comparator.comparingDouble((Map.Entry<String, Sum> en) -> -en.getValue().bytes / seconds0.getOrDefault(en.getKey(), 1.0)))
                .limit(25)
                .forEach(en -> {
                    double mb = en.getValue().bytes / 1048576;
                    System.out.printf("[Alloc] %s: %.0f MB/s (%.0f MB in %.1f s)%n", en.getKey(), mb / seconds0.getOrDefault(en.getKey(), 1.0), mb,
                            seconds0.getOrDefault(en.getKey(), 0.0));
                    sorted(spellLines.get(en.getKey())).stream().limit(6).forEach(l -> System.out.printf("[Alloc]     %5.1f%% %s%n",
                            100 * l.getValue().bytes / en.getValue().bytes, l.getKey()));
                });
        double serverTotal = threads.getOrDefault("Server thread", new Sum()).bytes;
        if (serverTotal > 0) {
            System.out.println("[Alloc] server thread (the integrated server), lines allocating the most:");
            sorted(server).stream().limit(15).forEach(en -> System.out.printf("[Alloc]   %5.1f%% %7.1f MB  %s%n",
                    100 * en.getValue().bytes / serverTotal, en.getValue().bytes / 1048576, en.getKey()));
        }
        long drawing = cpuDrawing;
        System.out.printf("[CPU] render thread drawing the world: %d samples, %.0f%% of them in the addon's code; its lines taking the most:%n",
                drawing, drawing == 0 ? 0 : 100.0 * cpuAddon / drawing);
        sorted(cpu).stream().limit(40).forEach(en -> System.out.printf("[CPU]   %5.1f%% %s%n", 100.0 * en.getValue().samples / Math.max(1, drawing), en.getKey()));
    }

    private static String name(RecordedThread thread) {
        if (thread == null) {
            return "?";
        }
        String name = thread.getJavaName();
        return name == null ? thread.getOSName() : name;
    }

    private static void add(Map<String, Sum> map, String key, double bytes) {
        Sum s = map.computeIfAbsent(key, k -> new Sum());
        s.bytes += bytes;
        s.samples++;
    }

    private static List<Map.Entry<String, Sum>> sorted(Map<String, Sum> map) {
        List<Map.Entry<String, Sum>> list = new ArrayList<>(map.entrySet());
        list.sort((a, b) -> Double.compare(b.getValue().bytes, a.getValue().bytes));
        return list;
    }

    private static String top(Map<String, Sum> map, int n, double total) {
        StringBuilder out = new StringBuilder();
        sorted(map).stream().limit(n).forEach(en -> out.append(String.format("%s %.0f MB (%.0f%%); ", en.getKey(),
                en.getValue().bytes / 1048576, total == 0 ? 0 : 100 * en.getValue().bytes / total)));
        return out.toString();
    }

    /** What the render thread was doing: drawing the world, ticking, or something else (the HUD, screens...). */
    private static String phase(RecordedStackTrace stack) {
        for (RecordedFrame f : stack.getFrames()) {
            String m = f.getMethod().getType().getName() + "." + f.getMethod().getName();
            if (m.equals("net.minecraft.client.renderer.LevelRenderer.renderLevel")) {
                return "drawing the world";
            }
            if (m.equals("net.minecraft.client.Minecraft.tick")) {
                return "ticking";
            }
            if (m.equals("net.minecraft.client.gui.Gui.render")) {
                return "hud";
            }
        }
        return stack.isTruncated() ? "deep stack" : "other";
    }

    private static String addonLine(RecordedStackTrace stack) {
        for (RecordedFrame f : stack.getFrames()) {
            String type = f.getMethod().getType().getName();
            if (type.startsWith(ADDON) && !type.startsWith(ADDON + "debug.")) {
                return type.substring(ADDON.length()) + "." + f.getMethod().getName() + ":" + f.getLineNumber();
            }
        }
        return null;
    }

    private static String line(RecordedStackTrace stack) {
        String addon = addonLine(stack);
        if (addon != null) {
            return addon;
        }
        // None of the addon's code: the first frames outside the JDK and the libraries, callers after (to tell who asks)
        StringBuilder chain = new StringBuilder();
        int kept = 0;
        for (RecordedFrame f : stack.getFrames()) {
            String type = f.getMethod().getType().getName();
            if (!type.startsWith("java.") && !type.startsWith("jdk.") && !type.startsWith("sun.") && !type.startsWith("org.joml.")
                    && !type.startsWith("it.unimi.") && !type.startsWith("com.google.")) {
                chain.append(kept == 0 ? "~" : " < ").append(kept == 0 ? type : type.substring(type.lastIndexOf('.') + 1))
                        .append('.').append(f.getMethod().getName()).append(':').append(f.getLineNumber());
                if (++kept == 4) {
                    break;
                }
            }
        }
        if (kept > 0) {
            return chain.toString();
        }
        List<RecordedFrame> frames = stack.getFrames();
        return frames.isEmpty() ? "?" : "~" + frames.get(0).getMethod().getType().getName() + "." + frames.get(0).getMethod().getName();
    }

    private static String spellAt(List<Cast> casts, Instant at) {
        int lo = 0, hi = casts.size() - 1, found = -1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            if (!casts.get(mid).start().isAfter(at)) {
                found = mid;
                lo = mid + 1;
            } else {
                hi = mid - 1;
            }
        }
        return found >= 0 && !casts.get(found).end().isBefore(at) ? casts.get(found).spell() : null;
    }
}
