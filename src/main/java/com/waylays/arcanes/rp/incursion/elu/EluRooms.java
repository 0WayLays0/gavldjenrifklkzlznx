package com.waylays.arcanes.rp.incursion.elu;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

import static com.waylays.arcanes.rp.incursion.elu.Elu.*;

/**
 * The Bureau des Temps' part of the chosen one's film (see {@link Elu}): its rooms one after another, their puzzles, the
 * Horloger's lines, the time doors. Each puzzle has a hint after a while, and is done by the Horloger himself after a few
 * minutes more: the film always goes on.
 */
final class EluRooms {
    private static final String[] FRAGMENT_NAMES = {"fige", "cendres", "englouti"};

    private EluRooms() {}

    static void tick(MinecraftServer server, ServerLevel level, ServerPlayer p, Data d, long now, long t, RandomSource r) {
        long inPhase = now - d.phaseSince;
        switch (d.phase) {
            case ARRIVAL -> {
                if (t == 40) {
                    line(p, d, "arrive.1");
                } else if (t == 120) {
                    line(p, d, "arrive.2");
                } else if (t >= ARRIVAL_TIME) {
                    enter(server, d, WAITING, now);
                    line(p, d, "h.arrive");
                }
            }
            case WAITING -> waiting(server, level, p, d, now, t, inPhase, r);
            case CORRIDOR -> corridor(server, level, p, d, now, t, inPhase);
            case ARCHIVES -> archives(server, level, p, d, now, t, inPhase, r);
            case TRIBUNAL -> tribunal(server, level, p, d, now, t, inPhase, r);
            case HUB -> hub(server, level, p, d, now, t);
            case FRAGMENT -> fragment(server, level, p, d, now, t, inPhase);
            case ELEVATOR -> elevator(server, level, p, d, now, t, inPhase);
            case THEATER -> theater(server, level, p, d, now, t, inPhase, r);
            case CONTROL -> control(server, level, p, d, now, t, inPhase);
            case DOOR -> farewell(server, level, p, d, now, t, r);
            default -> {
            }
        }
    }

    /** A block used by the chosen one. */
    static void click(MinecraftServer server, ServerLevel level, ServerPlayer p, Data d, BlockPos pos, long now) {
        switch (d.phase) {
            case WAITING -> {
                if (pos.equals(EluWorld.TICKET)) {
                    if (d.has(F_TICKET)) {
                        sayNow(p, d, now, "waiting.again", "");
                    } else {
                        ticket(server, level, p, d, now);
                    }
                }
            }
            case CORRIDOR -> {
                for (int i = 0; i < EluWorld.CLOCKS.length; i++) {
                    if (pos.equals(EluWorld.CLOCKS[i]) && !d.has(F_CLOCK)) {
                        if (i == d.clock) {
                            clockFound(server, level, p, d);
                        } else {
                            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.BLOCKS, .8f, .6f);
                            sayNow(p, d, now, "corridor.wrong", "");
                        }
                    }
                }
            }
            case ARCHIVES -> {
                for (int i = 0; i < EluWorld.LECTERNS.length; i++) {
                    if (pos.equals(EluWorld.LECTERNS[i])) {
                        level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1, 1);
                        if (d.has(F_FILE)) {
                            continue;
                        }
                        if (i + 1 == d.aisle) {
                            fileFound(server, p, d);
                        } else {
                            sayNow(p, d, now, "archives.wrong", (char) ('A' + (i * 7 + d.ticket) % 26) + "-" + (1000 + (i * 389 + d.ticket * 17) % 9000));
                        }
                    }
                }
                if (pos.equals(EluWorld.BELL)) {
                    level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.5f, 1);
                    if (!d.has(F_FILE)) {
                        sayNow(p, d, now, "archives.no_file", "");
                    } else if (!d.has(F_STAMP)) {
                        stamp(server, level, p, d, now);
                    }
                }
            }
            case CONTROL -> {
                for (int i = 0; i < EluWorld.LEVERS.length; i++) {
                    if (pos.equals(EluWorld.LEVERS[i]) && d.step == 0) {
                        lever(server, level, p, d, now, i);
                    }
                }
            }
            default -> {
            }
        }
    }

    // ---------------------------------------------------------------- the waiting hall

    private static void waiting(MinecraftServer server, ServerLevel level, ServerPlayer p, Data d, long now, long t, long inPhase, RandomSource r) {
        switch (d.step) {
            case 0 -> {
                if (t == 140) {
                    line(p, d, "h.waiting.1");
                } else if (t == 900) {
                    line(p, d, "h.waiting.nudge");
                } else if (t >= AUTO_AFTER) {
                    line(p, d, "h.waiting.auto");
                    ticket(server, level, p, d, now);
                }
            }
            case 1 -> {
                if (t == 60) {
                    line(p, d, "h.waiting.2");
                } else if (t == BOARD_TIME) {
                    d.flags |= F_CALLED;
                    send(server, d);
                    level.playSound(null, BlockPos.containing(0, 72, -206), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 2, 1.2f);
                    line(p, d, "waiting.call", String.valueOf(d.ticket));
                } else if (t == BOARD_TIME + 110) {
                    line(p, d, "h.waiting.3", EluWorld.roman(d.aisle));
                } else if (t == GATE_AT - 90) {
                    line(p, d, "waiting.unravel");
                } else if (t == GATE_AT) {
                    EluWorld.openWaitingGate(level, r);
                    level.playSound(null, BlockPos.containing(0, 65, -205), SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 2, .6f);
                    d.flags |= F_GATE;
                    step(server, d, 2, now);
                    line(p, d, "h.waiting.4");
                }
            }
            default -> {
                if (p.getZ() > EluWorld.CORRIDOR_FROM) {
                    enter(server, d, CORRIDOR, now);
                    line(p, d, "corridor.1");
                }
            }
        }
    }

    private static void ticket(MinecraftServer server, ServerLevel level, ServerPlayer p, Data d, long now) {
        d.ticket = 10 + level.random.nextInt(90);
        d.aisle = 1 + level.random.nextInt(8);
        d.flags |= F_TICKET;
        level.playSound(null, EluWorld.TICKET, SoundEvents.DISPENSER_DISPENSE, SoundSource.BLOCKS, 1, 1.4f);
        step(server, d, 1, now);
        say(p, "waiting.ticket", String.valueOf(d.ticket));
    }

    // ---------------------------------------------------------------- the corridor of clocks

    private static void corridor(MinecraftServer server, ServerLevel level, ServerPlayer p, Data d, long now, long t, long inPhase) {
        double z = p.getZ();
        if (t % 2 == 0) {
            EluWorld.lamps(level, z);
        }
        if (!d.has(F_CLOCK) && (d.loops >= 6 || inPhase >= AUTO_AFTER)) {
            line(p, d, "h.corridor.auto");
            clockFound(server, level, p, d);
        }
        if (!d.has(F_CLOCK) && z > EluWorld.CORRIDOR_LOOP_AT && z < EluWorld.ARCHIVES_FROM) {
            // The corridor folds back on itself (the same walls every 16 blocks: nothing shows it but the glitch)
            d.loops++;
            d.flags |= F_LOOPED;
            shift(p, new Vec3(p.getX(), p.getY(), z - EluWorld.CORRIDOR_LOOP_BY));
            EluWorld.lamps(level, z - EluWorld.CORRIDOR_LOOP_BY);
            send(server, d);
            switch (d.loops) {
                case 1 -> line(p, d, "corridor.loop");
                case 2 -> line(p, d, "h.corridor.hint");
                case 3 -> line(p, d, "h.corridor.hint2");
                default -> say(p, "corridor.again", "");
            }
        }
        if (z > EluWorld.ARCHIVES_FROM) {
            enter(server, d, ARCHIVES, now);
            line(p, d, "archives.1");
        }
    }

    private static void clockFound(MinecraftServer server, ServerLevel level, ServerPlayer p, Data d) {
        d.flags |= F_CLOCK;
        level.playSound(null, EluWorld.CLOCKS[d.clock], SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 1.5f, 1.2f);
        send(server, d);
        line(p, d, "corridor.clock");
        line(p, d, "h.corridor.solved");
    }

    // ---------------------------------------------------------------- the archives

    private static void archives(MinecraftServer server, ServerLevel level, ServerPlayer p, Data d, long now, long t, long inPhase, RandomSource r) {
        if (t == 120 && d.step == 0) {
            line(p, d, "h.archives.1", EluWorld.roman(d.aisle));
        }
        if (!d.has(F_FILE)) {
            if (inPhase == HINT_AFTER) {
                line(p, d, d.aisle % 2 == 1 ? "h.archives.hint.left" : "h.archives.hint.right", EluWorld.roman(d.aisle));
            } else if (inPhase >= AUTO_AFTER) {
                line(p, d, "h.archives.auto");
                fileFound(server, p, d);
            }
        } else if (!d.has(F_STAMP) && now - d.since >= AUTO_AFTER / 2) {
            stamp(server, level, p, d, now);
        }
        if (d.has(F_STAMP) && p.getZ() > EluWorld.TRIBUNAL_FROM + .6) {
            enter(server, d, TRIBUNAL, now);
            line(p, d, "tribunal.1");
        }
    }

    private static void fileFound(MinecraftServer server, ServerPlayer p, Data d) {
        d.flags |= F_FILE;
        d.since = p.server.overworld().getGameTime();
        d.step = 1;
        send(server, d);
        line(p, d, "archives.file", p.getGameProfile().getName());
        line(p, d, "h.archives.2");
    }

    private static void stamp(MinecraftServer server, ServerLevel level, ServerPlayer p, Data d, long now) {
        d.flags |= F_STAMP;
        level.playSound(null, EluWorld.BELL, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, .6f, 1.6f);
        EluWorld.openArchivesGate(level, level.random);
        step(server, d, 2, now);
        line(p, d, "archives.stamp");
    }

    // ---------------------------------------------------------------- the tribunal

    private static void tribunal(MinecraftServer server, ServerLevel level, ServerPlayer p, Data d, long now, long t, long inPhase, RandomSource r) {
        Vec3 ring = EluWorld.DEFENDANT;
        double off = Math.hypot(p.getX() - ring.x, p.getZ() - ring.z);
        switch (d.step) {
            case 0 -> {
                if (off < 2.3 || inPhase >= HINT_AFTER) {
                    if (off >= 2.3) {
                        shift(p, ring);
                    }
                    step(server, d, 1, now);
                }
            }
            case 1 -> {
                // Held in the ring for the sentence
                if (off > 2.6) {
                    shift(p, new Vec3(ring.x + (p.getX() - ring.x) / off * 2, p.getY(), ring.z + (p.getZ() - ring.z) / off * 2));
                }
                if (t == 20) {
                    line(p, d, "tribunal.2", p.getGameProfile().getName());
                } else if (t == 110) {
                    line(p, d, "tribunal.3");
                } else if (t == 200) {
                    line(p, d, "tribunal.4");
                    level.playSound(null, BlockPos.containing(ring), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 1.5f, .5f);
                } else if (t == TEAR_AT + 40) {
                    line(p, d, "tribunal.5");
                }
                tear(level, t, r);
                if (t >= ESCAPE_AT) {
                    d.flags |= F_ESCAPE;
                    step(server, d, 2, now);
                    line(p, d, "h.tribunal.1");
                }
            }
            default -> {
                tear(level, t + ESCAPE_AT, r);
                if (EluWorld.inDoor(p.position(), EluWorld.TRIBUNAL_DOOR, false, .9) || t >= 1200) {
                    toHub(server, level, p, d, now, -1);
                } else if (t == 300) {
                    line(p, d, "h.tribunal.2");
                }
            }
        }
    }

    /** The tribunal's ceiling torn open, a little more each few ticks. */
    private static void tear(ServerLevel level, long t, RandomSource r) {
        if (t >= TEAR_AT && t <= TEAR_AT + TEAR_TIME && t % 5 == 0) {
            double k = (t - TEAR_AT) / (double) TEAR_TIME;
            EluWorld.tearCeiling(level, k * 1.3 - .08, k * 1.3 + .02, r);
        }
    }

    // ---------------------------------------------------------------- the hall of doors, the fragments

    /** Into the hall of doors: arriving by its way out, or back from a fragment (in front of its door). */
    private static void toHub(MinecraftServer server, ServerLevel level, ServerPlayer p, Data d, long now, int from) {
        dry(p);
        Vec3 at = EluWorld.HUB_ARRIVAL;
        float yaw = 90;
        if (from >= 0) {
            Vec3 door = EluWorld.HUB_DOORS[from];
            Vec3 in = door.add(EluWorld.HUB.subtract(door).normalize().scale(3));
            at = new Vec3(in.x, 64, in.z);
            yaw = from == 0 ? 180 : from == 1 ? -90 : 0;
        }
        go(p, level, at, yaw, 0);
        level.playSound(null, BlockPos.containing(at), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1, .6f);
        d.fragment = -1;
        enter(server, d, HUB, now);
        int left = 3 - threads(d);
        if (from >= 0) {
            line(p, d, left == 0 ? "h.hub.3" : "h.hub.2", String.valueOf(left), "h.hub.2#" + left);
        }
    }

    static int threads(Data d) {
        int n = 0;
        for (int k = 0; k < 3; k++) {
            n += d.has(F_THREAD << k) ? 1 : 0;
        }
        return n;
    }

    private static void hub(MinecraftServer server, ServerLevel level, ServerPlayer p, Data d, long now, long t) {
        if (t == 30) {
            line(p, d, "hub.1");
        } else if (t == 150) {
            line(p, d, "h.hub.1");
        }
        Vec3 at = p.position();
        for (int k = 0; k < 4; k++) {
            if (!EluWorld.inDoor(at, EluWorld.HUB_DOORS[k], k % 2 == 1, .95)) {
                continue;
            }
            if (k < 3) {
                if (d.has(F_THREAD << k)) {
                    sayNow(p, d, now, "hub.done", "");
                } else {
                    toFragment(server, level, p, d, now, k);
                }
            } else if (threads(d) == 3) {
                toTower(server, level, p, d, now);
            } else {
                sayNow(p, d, now, "hub.closed", "");
            }
            return;
        }
    }

    private static void toFragment(MinecraftServer server, ServerLevel level, ServerPlayer p, Data d, long now, int k) {
        go(p, level, EluWorld.FRAGMENT_ARRIVALS[k], -90, 0);
        level.playSound(null, BlockPos.containing(EluWorld.FRAGMENT_ARRIVALS[k]), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1, .6f);
        d.fragment = k;
        enter(server, d, FRAGMENT, now);
    }

    private static void fragment(MinecraftServer server, ServerLevel level, ServerPlayer p, Data d, long now, long t, long inPhase) {
        int k = d.fragment;
        if (k < 0 || k > 2) {
            toHub(server, level, p, d, now, -1);
            return;
        }
        String name = FRAGMENT_NAMES[k];
        if (k == EluWorld.ENGLOUTI && t % 40 == 0) {
            p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 200, 0, false, false, false));
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false, false));
            p.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 100, 0, false, false, false));
        }
        if (d.step == 0) {
            if (t == 20) {
                line(p, d, "frag." + name + ".1");
            } else if (t == 140) {
                line(p, d, "h.frag." + name);
            } else if (inPhase == AUTO_AFTER - 1200) {
                line(p, d, "h.frag.help");
            } else if (inPhase >= AUTO_AFTER) {
                Vec3 th = EluWorld.THREADS[k];
                shift(p, new Vec3(th.x, th.y - 1, th.z));
            }
            if (p.position().add(0, 1, 0).distanceTo(EluWorld.THREADS[k]) < 1.9) {
                d.flags |= F_THREAD << k;
                level.playSound(null, BlockPos.containing(EluWorld.THREADS[k]), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 2, 1.4f);
                step(server, d, 1, now);
                line(p, d, "frag.thread", String.valueOf(threads(d)), "frag.thread#" + threads(d));
            } else if (EluWorld.inDoor(p.position(), EluWorld.FRAGMENT_DOORS[k], true, .7)) {
                sayNow(p, d, now, "frag.leave", "");
                toHub(server, level, p, d, now, k);
            }
        } else if (t == 60) {
            line(p, d, "frag.back", "", "frag.back#" + k);
        } else if (t >= 100) {
            toHub(server, level, p, d, now, k);
        }
    }

    /** What the drowned world gave (breathing under water, seeing there) taken back. */
    static void dry(ServerPlayer p) {
        p.removeEffect(MobEffects.WATER_BREATHING);
        p.removeEffect(MobEffects.NIGHT_VISION);
        p.removeEffect(MobEffects.DOLPHINS_GRACE);
    }

    // ---------------------------------------------------------------- the tower

    private static void toTower(MinecraftServer server, ServerLevel level, ServerPlayer p, Data d, long now) {
        go(p, level, EluWorld.TOWER_BASE, -90, -8);
        level.playSound(null, BlockPos.containing(EluWorld.TOWER_BASE), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1, .6f);
        EluWorld.liftFloor(level, false);
        enter(server, d, ELEVATOR, now);
    }

    private static boolean inShaft(ServerPlayer p, double reach) {
        return Math.abs(p.getX() - EluWorld.SHAFT_X) < reach && Math.abs(p.getZ() - EluWorld.SHAFT_Z) < reach;
    }

    private static void elevator(MinecraftServer server, ServerLevel level, ServerPlayer p, Data d, long now, long t, long inPhase) {
        if (d.step == 0) {
            if (t == 20) {
                line(p, d, "elevator.1");
            }
            if (inShaft(p, 1.3) && p.getY() < 70 || inPhase >= HINT_AFTER) {
                if (!inShaft(p, 1.3)) {
                    shift(p, new Vec3(EluWorld.SHAFT_X, 64, EluWorld.SHAFT_Z));
                }
                level.playSound(null, BlockPos.containing(EluWorld.SHAFT_X, 64, EluWorld.SHAFT_Z), SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 1.5f, .7f);
                step(server, d, 1, now);
            }
            return;
        }
        // The lift: up the shaft, over the city, the Horloger telling his story
        p.setNoGravity(false);
        p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 10, 2, false, false, false));
        if (!inShaft(p, 1.45) && p.getY() < EluWorld.TOWER_TOP) {
            shift(p, new Vec3(EluWorld.SHAFT_X, p.getY(), EluWorld.SHAFT_Z));
        }
        if (t == 30) {
            line(p, d, "h.elevator.1");
        } else if (t == 150) {
            line(p, d, "h.elevator.2");
        } else if (t == 270) {
            line(p, d, "h.elevator.3");
        } else if (t == 390) {
            line(p, d, "h.elevator.4");
        }
        if (p.getY() >= EluWorld.TOWER_TOP + 1.2 || t >= 900) {
            if (p.getY() < EluWorld.TOWER_TOP + 1) {
                shift(p, new Vec3(EluWorld.SHAFT_X, EluWorld.TOWER_TOP + 1.3, EluWorld.SHAFT_Z));
            }
            p.removeEffect(MobEffects.LEVITATION);
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 30, 0, false, false, false));
            EluWorld.liftFloor(level, true);
            level.playSound(null, BlockPos.containing(EluWorld.SHAFT_X, EluWorld.TOWER_TOP + 1, EluWorld.SHAFT_Z), SoundEvents.NOTE_BLOCK_BELL.value(),
                    SoundSource.BLOCKS, 1.5f, 1);
            d.flags |= F_TOP;
            enter(server, d, THEATER, now);
        }
    }

    private static void theater(MinecraftServer server, ServerLevel level, ServerPlayer p, Data d, long now, long t, long inPhase, RandomSource r) {
        if (d.step == 0) {
            if (t == 10) {
                line(p, d, "theater.1");
            } else if (t == 80) {
                line(p, d, "h.theater.1");
            }
            boolean in = p.getZ() < EluWorld.THEATRE_BEFORE - .3 && p.getY() > EluWorld.TOWER_TOP - 9;
            if (in && t > 40 || inPhase >= HINT_AFTER / 2) {
                step(server, d, 1, now);
            }
            return;
        }
        // The film (drawn on the screen by the chosen one's game), told by the Horloger
        if (t == 40) {
            line(p, d, "film.1");
        } else if (t == 230) {
            line(p, d, "film.2");
        } else if (t == 430) {
            line(p, d, "film.3");
        } else if (t == 620) {
            line(p, d, "film.4");
        }
        if (t >= FILM_TIME) {
            d.flags |= F_FILM;
            EluWorld.openControlGate(level, r);
            level.playSound(null, BlockPos.containing(60, EluWorld.TOWER_TOP + 2, 66), SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 2, .6f);
            enter(server, d, CONTROL, now);
            line(p, d, "h.theater.2");
        }
    }

    private static void control(MinecraftServer server, ServerLevel level, ServerPlayer p, Data d, long now, long t, long inPhase) {
        if (p.getZ() > EluWorld.CONTROL_AFTER + 1.5) {
            line(p, d, "control.1");
        }
        if (d.step == 0) {
            if (inPhase == HINT_AFTER && !d.has(F_HINT)) {
                d.flags |= F_HINT;
                send(server, d);
                line(p, d, "h.control.hint");
            } else if (inPhase >= AUTO_AFTER) {
                line(p, d, "h.control.auto");
                for (int i = 0; i < 4; i++) {
                    EluWorld.lever(level, i, true);
                }
                d.pressed = 4;
                leversDone(server, level, p, d, now);
            }
            return;
        }
        if (t == 70) {
            line(p, d, "h.control.1");
        }
        if (EluWorld.inDoor(p.position(), EluWorld.CONTROL_DOOR, false, .9) || t >= 1200) {
            toDoor(server, level, p, d, now);
        }
    }

    private static void lever(MinecraftServer server, ServerLevel level, ServerPlayer p, Data d, long now, int i) {
        for (int k = 0; k < d.pressed; k++) {
            if (Elu.lever(d.order, k) == i) {
                // Already thrown
                return;
            }
        }
        level.playSound(null, EluWorld.LEVERS[i], SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 1, .6f);
        if (Elu.lever(d.order, d.pressed) == i) {
            EluWorld.lever(level, i, true);
            d.pressed++;
            level.playSound(null, EluWorld.LEVERS[i], SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 1.2f, .7f + .2f * d.pressed);
            if (d.pressed == 4) {
                leversDone(server, level, p, d, now);
            } else {
                send(server, d);
            }
            return;
        }
        // Wrong: all of them back, the alarm
        EluWorld.leversOff(level);
        d.pressed = 0;
        d.wrongs++;
        level.playSound(null, EluWorld.LEVERS[i], SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.BLOCKS, 1.5f, .5f);
        say(p, "control.wrong", "");
        if (d.wrongs >= 2 && !d.has(F_HINT)) {
            d.flags |= F_HINT;
            line(p, d, "h.control.hint");
        }
        send(server, d);
    }

    private static void leversDone(MinecraftServer server, ServerLevel level, ServerPlayer p, Data d, long now) {
        d.flags |= F_LEVERS;
        level.playSound(null, BlockPos.containing(EluWorld.CONTROL_DOOR), SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2, .8f);
        step(server, d, 1, now);
        line(p, d, "control.open");
    }

    // ---------------------------------------------------------------- the farewell, the great door

    private static void toDoor(MinecraftServer server, ServerLevel level, ServerPlayer p, Data d, long now) {
        go(p, level, EluWorld.BEFORE_DOOR, 0, -4);
        level.playSound(null, BlockPos.containing(EluWorld.BEFORE_DOOR), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1, .6f);
        enter(server, d, DOOR, now);
    }

    private static void farewell(MinecraftServer server, ServerLevel level, ServerPlayer p, Data d, long now, long t, RandomSource r) {
        if (t == 30) {
            line(p, d, "h.door.1");
        } else if (t == 160) {
            line(p, d, "h.door.2");
        } else if (t == 300) {
            line(p, d, "h.door.3");
        } else if (t == 420) {
            line(p, d, "h.door.4");
        } else if (t == DOOR_OPENS + 20) {
            line(p, d, "door.1");
        }
        if (t >= DOOR_OPENS && (t - DOOR_OPENS) % 10 == 0 && (t - DOOR_OPENS) / 10 <= EluWorld.DOOR_R) {
            EluWorld.openDoorRing(level, (int) ((t - DOOR_OPENS) / 10), r);
        }
        if (t >= FAREWELL_TIME) {
            startAttempt(server, p, d, now, false);
        }
    }
}
