package com.waylays.arcanes.debug;

import com.waylays.arcanes.ArcanesOublies;
import jdk.jfr.Event;
import jdk.jfr.Label;
import jdk.jfr.Name;
import jdk.jfr.Recording;

import java.nio.file.Path;
import java.time.Duration;

/**
 * Client smoke test only, with {@code -Darcanes.jfr=<file>}: a Java Flight Recording of the casts, written to that file
 * when the run ends. It holds where the game allocates (sampled, with the line) and where it spends its time, and when
 * each spell was being cast, so that tools/ci/JfrAlloc.java can say which lines make the garbage that makes the
 * collector pause the game. Only {@link JerkMeter} touches this class, and only when asked to: a player's game never
 * loads it.
 */
final class FlightRecording {
    private static Recording recording;
    private static Cast cast;
    private static boolean failed;

    /** The time one spell was being cast. */
    @Name("arcanes.SpellCast")
    @Label("Spell cast")
    static final class Cast extends Event {
        @Label("Spell")
        String spell;
    }

    private FlightRecording() {}

    /** Records from now on (the first time) and marks {@code name}'s cast as running from now. */
    static void spell(String name) {
        if (failed) {
            return;
        }
        try {
            if (recording == null) {
                Recording r = new Recording();
                r.setName("arcanes casts");
                r.setToDisk(true);
                r.enable("jdk.ObjectAllocationSample").with("throttle", "500/s");
                r.enable("jdk.ExecutionSample").withPeriod(Duration.ofMillis(10));
                r.enable("jdk.GarbageCollection");
                r.enable("arcanes.SpellCast");
                r.start();
                recording = r;
            }
            end();
            cast = new Cast();
            cast.spell = name;
            cast.begin();
        } catch (RuntimeException e) {
            failed = true;
            ArcanesOublies.LOGGER.warn("[Jerk] no flight recording: {}", e.toString());
        }
    }

    /** The run ends: the recording is written to {@code file}. */
    static void write(String file) {
        if (recording == null) {
            return;
        }
        try {
            end();
            recording.stop();
            recording.dump(Path.of(file));
            ArcanesOublies.LOGGER.info("[Jerk] flight recording written to {}", file);
        } catch (Exception e) {
            ArcanesOublies.LOGGER.warn("[Jerk] flight recording not written: {}", e.toString());
        } finally {
            recording.close();
            recording = null;
        }
    }

    private static void end() {
        if (cast != null) {
            cast.end();
            cast.commit();
            cast = null;
        }
    }
}
