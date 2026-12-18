package com.waylays.arcanes.rp.incursion.elu;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

/**
 * The End of Time (arcanes_oublies:fin_des_temps), where an incursion's chosen one lives its end: its builds (written by
 * tools/elu_structures.py), where things are in them, and what the scene does to them. The floors are at y 63 (one
 * stands at y 64); z runs from the bureau towards the loom.
 * <ul>
 * <li>the bureau (x -30 to 30, z -250 to -35): the waiting hall, the corridor of clocks, the archives, the tribunal and
 * its great round door;</li>
 * <li>the gantry over the void to the loom (z -34 to 158), the throne rising in it;</li>
 * <li>the hall of time doors (x 200, z 0) and three fragments of other worlds (x 400; z 0, 200, 400);</li>
 * <li>the tower (x 60, z 60): its glass lift, the projection room and the control room at its top;</li>
 * <li>the city all round, and the frozen figures.</li>
 * </ul>
 * What the scene changes (gates, the great door, the gantry, the loom, the tower's levers and lift) is put back each
 * time a scene begins; the rest is laid once, a piece per tick.
 */
public final class EluWorld {
    public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, ArcanesOublies.id("fin_des_temps"));
    public static final int FLOOR = 63;
    /** The builds laid once (raised when they change), and what marks them laid. */
    public static final int CITY_VERSION = 2;
    private static final BlockPos CITY_MARK = new BlockPos(200, FLOOR + 2, 0);

    // ---------------------------------------------------------------- the bureau

    /** Where one arrives: the waiting hall's lifts, facing the hall. */
    public static final Vec3 ARRIVAL = new Vec3(.5, 64, -245.5);
    public static final BlockPos TICKET = new BlockPos(4, 65, -241);
    /** The board over the way on (x, y from to, its wall's z): the numbers called are drawn on it. */
    public static final int BOARD_X0 = -12, BOARD_X1 = 12, BOARD_Y0 = 71, BOARD_Y1 = 78, BOARD_Z = -205;
    private static final BlockPos WAITING_GATE_MIN = new BlockPos(-1, 64, -205), WAITING_GATE_MAX = new BlockPos(1, 67, -205);
    /** The corridor: where it begins, where it folds back on itself (by how much), where the archives begin. */
    public static final int CORRIDOR_FROM = -204, CORRIDOR_LOOP_AT = -131, CORRIDOR_LOOP_BY = 64, ARCHIVES_FROM = -125;
    /** The corridor's clocks: their plaques (the blocks one clicks), two by two (west then east), and their faces. */
    public static final BlockPos[] CLOCKS = new BlockPos[10];
    public static final Vec3[] CLOCK_FACES = new Vec3[10];
    public static final int LAMP_Y = FLOOR + 6;
    /** The archives' lecterns, one at the end of each aisle (I to VIII), and each aisle's place over the walkway. */
    public static final BlockPos[] LECTERNS = new BlockPos[8];
    public static final Vec3[] AISLES = new Vec3[8];
    public static final BlockPos BELL = new BlockPos(0, 65, -89);
    private static final BlockPos ARCHIVES_GATE_MIN = new BlockPos(-2, 64, -85), ARCHIVES_GATE_MAX = new BlockPos(2, 68, -85);
    /** The archives' timeline screen (its wall's x, y and z from to). */
    public static final float TIMELINE_X = -19.97f, TIMELINE_Y0 = 71, TIMELINE_Y1 = 79, TIMELINE_Z0 = -118, TIMELINE_Z1 = -91;
    public static final int TRIBUNAL_FROM = -85;
    /** The tribunal: the defendant's ring, the judge, the time door one flees by. */
    public static final Vec3 DEFENDANT = new Vec3(.5, 64, -67.5);
    public static final Vec3 JUDGE = new Vec3(.5, 73.6, -47.5);
    public static final Vec3 TRIBUNAL_DOOR = new Vec3(.5, 64, -78);
    /** The great door: its middle and radius, its wall; where one waits before it. */
    public static final int DOOR_X = 0, DOOR_Y = 69, DOOR_Z = -35, DOOR_R = 5;
    public static final Vec3 BEFORE_DOOR = new Vec3(.5, 64, -42.5);
    private static final BlockPos CEILING_MIN = new BlockPos(-30, FLOOR + 22, -85), CEILING_MAX = new BlockPos(30, FLOOR + 32, -36);

    // ---------------------------------------------------------------- the hall of doors, the fragments

    public static final Vec3 HUB = new Vec3(200.5, 64, .5);
    public static final Vec3 HUB_ARRIVAL = new Vec3(209.5, 64, .5);
    /** The hall's doors (their openings' middles): to the frozen world, the ashes, the drowned one, and out. */
    public static final Vec3[] HUB_DOORS = {new Vec3(200.5, 64, 13.5), new Vec3(187.5, 64, .5), new Vec3(200.5, 64, -12.5), new Vec3(213.5, 64, .5)};
    public static final int FIGE = 0, CENDRES = 1, ENGLOUTI = 2;
    /** Each fragment: where one arrives, its golden thread, its door back (the frame's middle). */
    public static final Vec3[] FRAGMENT_ARRIVALS = {new Vec3(375.5, 64, .5), new Vec3(375.5, 64, 200.5), new Vec3(387.5, 65, 400.5)};
    public static final Vec3[] THREADS = {new Vec3(410.5, 76.8, 1.5), new Vec3(412.5, 79.8, 192.5), new Vec3(406.5, 43.5, 409.5)};
    public static final Vec3[] FRAGMENT_DOORS = {new Vec3(373.5, 64, .5), new Vec3(373.5, 64, 200.5), new Vec3(384.5, 65, 400.5)};
    /** Each fragment's middle (which one one is in). */
    public static final Vec3[] FRAGMENTS = {new Vec3(400, 64, 0), new Vec3(400, 64, 200), new Vec3(400, 64, 400)};

    // ---------------------------------------------------------------- the tower

    public static final Vec3 TOWER_BASE = new Vec3(53.5, 64, 60.5);
    public static final double SHAFT_X = 60.5, SHAFT_Z = 60.5;
    public static final int TOWER_TOP = FLOOR + 64;
    /** The projection room's screen (x, y from to, its face's z), the control room's screens (its face's z). */
    public static final int SCREEN_X0 = 48, SCREEN_X1 = 73, SCREEN_Y0 = TOWER_TOP - 4, SCREEN_Y1 = TOWER_TOP + 11;
    public static final float SCREEN_Z = 30.02f;
    public static final int CONTROL_X0 = 50, CONTROL_X1 = 71, CONTROL_Y0 = TOWER_TOP + 13, CONTROL_Y1 = TOWER_TOP + 18;
    public static final float CONTROL_Z = 90.98f;
    /** The theatre (one is in it north of this z, at the top), the control room (south of this one). */
    public static final int THEATRE_BEFORE = 56, CONTROL_AFTER = 66;
    private static final BlockPos CONTROL_GATE_MIN = new BlockPos(58, TOWER_TOP + 1, 66), CONTROL_GATE_MAX = new BlockPos(62, TOWER_TOP + 4, 66);
    /** The four levers: red, green, blue, yellow. */
    public static final BlockPos[] LEVERS = {new BlockPos(51, TOWER_TOP + 2, 82), new BlockPos(57, TOWER_TOP + 2, 82),
            new BlockPos(63, TOWER_TOP + 2, 82), new BlockPos(69, TOWER_TOP + 2, 82)};
    /** The time door that opens in the control room once the levers are right. */
    public static final Vec3 CONTROL_DOOR = new Vec3(60.5, TOWER_TOP + 1, 74.5);

    // ---------------------------------------------------------------- the gantry, the loom, the throne

    public static final Vec3 GANTRY_START = new Vec3(.5, 64, -31.5);
    public static final int PLATFORM_FROM = 95;
    public static final Vec3 PLATFORM = new Vec3(.5, 64, 101.5);
    /** The loom's open front, where the chosen one must take hold of it. */
    public static final Vec3 HEART = new Vec3(.5, 70.5, 122.5);
    /** The loom's middle (where the throne rises), and where the chosen one sits. */
    public static final Vec3 LOOM_CENTRE = new Vec3(.5, 73, 140.5);
    public static final Vec3 SEAT = new Vec3(.5, 72.5, 140.5);
    private static final BlockPos THRONE_CORNER = new BlockPos(-6, 66, 134);
    private static final BlockPos LOOM_MIN = new BlockPos(-19, 33, 121), LOOM_MAX = new BlockPos(19, 123, 159);
    private static final BlockPos THRONE_MIN = new BlockPos(-6, 66, 134), THRONE_MAX = new BlockPos(6, 85, 146);
    private static final BlockPos BLAST_MIN = new BlockPos(-8, 50, 66), BLAST_MAX = new BlockPos(8, 66, 109);

    /** The builds put back each scene, and where their corners go. */
    private static final String[] SCENE = {"bureau", "passerelle", "metier", "tour"};
    private static final BlockPos[] SCENE_CORNERS = {new BlockPos(-30, 63, -250), new BlockPos(-7, 50, -34), new BlockPos(-18, 34, 122),
            new BlockPos(44, 57, 28)};
    /** The builds laid once. */
    private static final String[] CITY = {"portes", "fige", "cendres", "englouti", "ville"};
    private static final BlockPos[] CITY_CORNERS = {new BlockPos(186, 62, -14), new BlockPos(370, 37, -30), new BlockPos(370, 38, 170),
            new BlockPos(382, 39, 382), new BlockPos(-245, 0, -234)};
    /** How wide each piece of a big build laid in one tick is. */
    private static final int PIECE = 96;

    static {
        int i = 0;
        for (int z = -197; z <= -133; z += 16) {
            CLOCKS[i] = new BlockPos(-4, FLOOR + 3, z);
            CLOCK_FACES[i++] = new Vec3(-2.98, FLOOR + 3.5, z + .5);
            CLOCKS[i] = new BlockPos(4, FLOOR + 3, z);
            CLOCK_FACES[i++] = new Vec3(3.98, FLOOR + 3.5, z + .5);
        }
        for (int a = 0; a < 8; a++) {
            int z = -120 + a * 4;
            LECTERNS[a] = new BlockPos(a % 2 == 0 ? 20 : -20, FLOOR + 1, z);
            AISLES[a] = new Vec3(.5, FLOOR + 4.2, z + .5);
        }
    }

    /** Debris flying off into the void (gone after a while). */
    private static final List<FallingBlockEntity> DEBRIS = new ArrayList<>();
    /** What is still to be laid of the builds laid once, a piece per tick. */
    private static final Deque<Runnable> LAYING = new ArrayDeque<>();

    private EluWorld() {}

    public static ServerLevel level(MinecraftServer server) {
        return server.getLevel(DIMENSION);
    }

    private static Optional<StructureTemplate> template(ServerLevel level, String name) {
        return level.getStructureManager().get(ArcanesOublies.id("fin_des_temps/" + name));
    }

    /** Whether all its builds can be found (for the tests). */
    public static boolean buildsFound(MinecraftServer server) {
        List<String> all = new ArrayList<>(List.of(SCENE));
        all.addAll(List.of(CITY));
        all.add("trone");
        all.add("figurants");
        for (String b : all) {
            if (server.getStructureManager().get(ArcanesOublies.id("fin_des_temps/" + b)).map(t -> t.getSize().getX() <= 0).orElse(true)) {
                return false;
            }
        }
        return true;
    }

    private static void place(ServerLevel level, String name, BlockPos corner) {
        template(level, name).ifPresentOrElse(
                t -> t.placeInWorld(level, corner, corner, new StructurePlaceSettings(), level.random, 2),
                () -> ArcanesOublies.LOGGER.warn("The End of Time's build {} is missing", name));
    }

    /** Everything the scene changes as it was before it: the gates shut, the doors whole, the throne gone, the lift down. */
    public static void build(ServerLevel level) {
        clearDebris();
        fillAir(level, THRONE_MIN, THRONE_MAX);
        for (int i = 0; i < SCENE.length; i++) {
            place(level, SCENE[i], SCENE_CORNERS[i]);
        }
        liftFloor(level, false);
        lamps(level, Integer.MIN_VALUE);
    }

    /** Whether the builds laid once are there (as they are now). */
    public static boolean cityLaid(ServerLevel level, int version) {
        return version == CITY_VERSION && level.getBlockState(CITY_MARK).is(Blocks.VERDANT_FROGLIGHT);
    }

    /** The builds laid once, queued a piece per tick (the figures too, when {@code figures}). */
    public static void layCity(ServerLevel level, boolean figures) {
        LAYING.clear();
        for (int i = 0; i < CITY.length; i++) {
            String name = CITY[i];
            BlockPos corner = CITY_CORNERS[i];
            template(level, name).ifPresent(t -> {
                for (int x = 0; x < t.getSize().getX(); x += PIECE) {
                    for (int z = 0; z < t.getSize().getZ(); z += PIECE) {
                        BoundingBox box = new BoundingBox(corner.getX() + x, level.getMinBuildHeight(), corner.getZ() + z,
                                corner.getX() + Math.min(x + PIECE, t.getSize().getX()) - 1, level.getMaxBuildHeight(),
                                corner.getZ() + Math.min(z + PIECE, t.getSize().getZ()) - 1);
                        LAYING.add(() -> t.placeInWorld(level, corner, corner, new StructurePlaceSettings().setBoundingBox(box), level.random, 2));
                    }
                }
            });
        }
        if (figures) {
            LAYING.add(() -> place(level, "figurants", SCENE_CORNERS[0]));
        }
    }

    /** Each tick: a piece more of what is laid once. Whether all is laid. */
    public static boolean tickLaying() {
        Runnable next = LAYING.poll();
        if (next != null) {
            next.run();
        }
        return LAYING.isEmpty();
    }

    private static void fillAir(ServerLevel level, BlockPos min, BlockPos max) {
        BlockState air = Blocks.AIR.defaultBlockState();
        for (BlockPos p : BlockPos.betweenClosed(min, max)) {
            if (!level.getBlockState(p).isAir()) {
                level.setBlock(p, air, 2 | 16);
            }
        }
    }

    private static void fill(ServerLevel level, BlockPos min, BlockPos max, BlockState st) {
        for (BlockPos p : BlockPos.betweenClosed(min, max)) {
            level.setBlock(p, st, 2 | 16);
        }
    }

    // ---------------------------------------------------------------- the bureau

    /** The corridor's lamps lit round {@code z} (a pool of light walking with the one in it), the others out. */
    public static void lamps(ServerLevel level, double z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int lz = -203; lz <= -127; lz += 4) {
            p.set(0, LAMP_Y, lz);
            BlockState st = level.getBlockState(p);
            if (!st.is(Blocks.REDSTONE_LAMP)) {
                continue;
            }
            boolean lit = lz - z < 14 && z - lz < 22;
            if (st.getValue(RedstoneLampBlock.LIT) != lit) {
                level.setBlock(p, st.setValue(RedstoneLampBlock.LIT, lit), 2 | 16);
            }
        }
    }

    /** The waiting hall's gate to the corridor taken away. */
    public static void openWaitingGate(ServerLevel level, RandomSource r) {
        unbar(level, WAITING_GATE_MIN, WAITING_GATE_MAX, r);
    }

    /** The archives' gate to the tribunal taken away. */
    public static void openArchivesGate(ServerLevel level, RandomSource r) {
        unbar(level, ARCHIVES_GATE_MIN, ARCHIVES_GATE_MAX, r);
    }

    /** The control room's gate taken away. */
    public static void openControlGate(ServerLevel level, RandomSource r) {
        unbar(level, CONTROL_GATE_MIN, CONTROL_GATE_MAX, r);
    }

    private static void unbar(ServerLevel level, BlockPos min, BlockPos max, RandomSource r) {
        for (BlockPos p : BlockPos.betweenClosed(min, max)) {
            BlockState st = level.getBlockState(p);
            if (st.is(Blocks.IRON_BARS)) {
                if (r.nextFloat() < .5f) {
                    debris(level, p.immutable(), st, new Vec3((r.nextDouble() - .5) * .08, .04 + r.nextDouble() * .06, (r.nextDouble() - .5) * .08));
                }
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
            }
        }
    }

    /**
     * Time coming undone in the tribunal: its ceiling and the top of its walls torn open onto the void, from {@code from}
     * to {@code to} (0 to 1) of the way, some of it flung off.
     */
    public static void tearCeiling(ServerLevel level, double from, double to, RandomSource r) {
        for (BlockPos p : BlockPos.betweenClosed(CEILING_MIN, CEILING_MAX)) {
            // A rough tear spreading from above the judge's bench out
            double dx = (p.getX() + .5) / 30, dz = (p.getZ() + 60) / 26.0;
            double d = Math.sqrt(dx * dx + dz * dz) * .7 + noise(p) * .3;
            if (d < from || d >= to) {
                continue;
            }
            BlockState st = level.getBlockState(p);
            if (st.isAir() || p.getY() < FLOOR + 30 && Math.abs(p.getX()) < 26 || Math.abs(p.getX()) < 8 && p.getZ() > -45) {
                // Only the ceiling and the walls' tops (not the guardian over the great door)
                continue;
            }
            if (r.nextFloat() < .12f) {
                debris(level, p.immutable(), st, new Vec3((r.nextDouble() - .5) * .1, .08 + r.nextDouble() * .1, (r.nextDouble() - .5) * .1));
            }
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
        }
    }

    private static double noise(BlockPos p) {
        long h = p.getX() * 73856093L ^ p.getY() * 19349663L ^ p.getZ() * 83492791L;
        return (h & 1023) / 1023.0;
    }

    /** The great door's blocks, the middle first. */
    public static List<BlockPos> doorBlocks() {
        List<BlockPos> out = new ArrayList<>();
        for (int r = 0; r <= DOOR_R; r++) {
            for (int x = -DOOR_R; x <= DOOR_R; x++) {
                for (int y = -DOOR_R; y <= DOOR_R; y++) {
                    double d = Math.sqrt(x * x + y * y);
                    if (d <= DOOR_R + .4 && (int) Math.floor(d) == r && DOOR_Y + y >= FLOOR + 1) {
                        out.add(new BlockPos(DOOR_X + x, DOOR_Y + y, DOOR_Z));
                    }
                }
            }
        }
        return out;
    }

    /** The great door opening: its ring {@code ring} (0 the middle) taken away, thrown towards the void. */
    public static void openDoorRing(ServerLevel level, int ring, RandomSource r) {
        for (BlockPos p : doorBlocks()) {
            double d = Math.sqrt((p.getX() - DOOR_X) * (p.getX() - DOOR_X) + (p.getY() - DOOR_Y) * (p.getY() - DOOR_Y));
            if ((int) Math.floor(d) == ring) {
                BlockState st = level.getBlockState(p);
                if (!st.isAir()) {
                    if (r.nextFloat() < .35f) {
                        debris(level, p, st, new Vec3((r.nextDouble() - .5) * .1, (r.nextDouble() - .5) * .1, .15 + r.nextDouble() * .2));
                    }
                    level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
                }
            }
        }
    }

    // ---------------------------------------------------------------- the tower

    /** The lift's floor at the tower's top (laid once one is up, so that one can walk off it), or the shaft open. */
    public static void liftFloor(ServerLevel level, boolean laid) {
        int y = TOWER_TOP;
        BlockPos min = new BlockPos(59, y, 59), max = new BlockPos(61, y, 61);
        if (laid) {
            fill(level, min, max, Blocks.WAXED_COPPER_GRATE.defaultBlockState());
        } else {
            fillAir(level, min, max);
        }
    }

    /** A lever thrown, or all of them back. */
    public static void lever(ServerLevel level, int i, boolean on) {
        BlockState st = level.getBlockState(LEVERS[i]);
        if (st.is(Blocks.LEVER) && st.getValue(LeverBlock.POWERED) != on) {
            level.setBlock(LEVERS[i], st.setValue(LeverBlock.POWERED, on), 2 | 16);
        }
    }

    public static void leversOff(ServerLevel level) {
        for (int i = 0; i < LEVERS.length; i++) {
            lever(level, i, false);
        }
    }

    // ---------------------------------------------------------------- the gantry, the loom, the throne

    /** A failed attempt: the gantry's far end and the platform blown off into the void. */
    public static void blast(ServerLevel level, RandomSource r) {
        Vec3 from = HEART;
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(BLAST_MIN, BLAST_MAX)) {
            BlockState st = level.getBlockState(p);
            if (st.isAir()) {
                continue;
            }
            double k = Mth.clamp((p.getZ() - BLAST_MIN.getZ()) / (double) (BLAST_MAX.getZ() - BLAST_MIN.getZ()), 0, 1);
            if (r.nextDouble() > .25 + .75 * k) {
                continue;
            }
            if (n++ % 4 == 0) {
                Vec3 away = Vec3.atCenterOf(p).subtract(from).normalize().scale(.25 + r.nextDouble() * .35).add(0, (r.nextDouble() - .3) * .2, 0);
                debris(level, p.immutable(), st, away);
            }
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
        }
    }

    /** Time turned back: the gantry whole again. */
    public static void mendGantry(ServerLevel level) {
        clearDebris();
        place(level, SCENE[1], SCENE_CORNERS[1]);
    }

    /** The loom torn apart: its blocks within {@code from} to {@code to} of its heart taken away, some flung into the void. */
    public static void tearLoom(ServerLevel level, double from, double to, RandomSource r) {
        Vec3 c = LOOM_CENTRE;
        for (BlockPos p : BlockPos.betweenClosed(LOOM_MIN, LOOM_MAX)) {
            double dx = p.getX() + .5 - c.x, dy = (p.getY() + .5 - c.y) * .45, dz = p.getZ() + .5 - c.z;
            double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (d < from || d >= to) {
                continue;
            }
            BlockState st = level.getBlockState(p);
            if (st.isAir()) {
                continue;
            }
            if (r.nextFloat() < .09f && DEBRIS.size() < 500) {
                Vec3 away = new Vec3(dx, dy * 2.2, dz).normalize().scale(.2 + r.nextDouble() * .5);
                debris(level, p.immutable(), st, away);
            }
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
        }
    }

    /** The throne rising: its blocks laid from the bottom up to the height {@code upTo} (its own, 0 to 20). */
    public static void raiseThrone(ServerLevel level, int upTo) {
        template(level, "trone").ifPresent(t -> {
            BlockPos max = THRONE_CORNER.offset(t.getSize().getX(), Math.min(upTo, t.getSize().getY()), t.getSize().getZ());
            // Placed whole each time, then what is above the line taken back off
            t.placeInWorld(level, THRONE_CORNER, THRONE_CORNER, new StructurePlaceSettings(), level.random, 2);
            fillAir(level, new BlockPos(THRONE_MIN.getX(), max.getY(), THRONE_MIN.getZ()), THRONE_MAX);
        });
    }

    private static void debris(ServerLevel level, BlockPos p, BlockState st, Vec3 away) {
        if (DEBRIS.size() >= 600) {
            return;
        }
        FallingBlockEntity fb = FallingBlockEntity.fall(level, p, st);
        fb.setNoGravity(true);
        fb.dropItem = false;
        fb.setDeltaMovement(away);
        DEBRIS.add(fb);
    }

    /** Each tick: the debris drifting off goes after a while. */
    public static void tickDebris() {
        DEBRIS.removeIf(e -> {
            if (!e.isRemoved() && e.tickCount > 240) {
                e.discard();
            }
            return e.isRemoved();
        });
    }

    static void clearDebris() {
        for (FallingBlockEntity e : DEBRIS) {
            e.discard();
        }
        DEBRIS.clear();
    }

    // ---------------------------------------------------------------- where one is

    /** Which fragment of another world {@code at} is in (or -1). */
    public static int fragmentAt(Vec3 at) {
        for (int i = 0; i < FRAGMENTS.length; i++) {
            if (Math.abs(at.x - FRAGMENTS[i].x) < 70 && Math.abs(at.z - FRAGMENTS[i].z) < 70) {
                return i;
            }
        }
        return -1;
    }

    /** Whether {@code at} (feet) stands in a door whose opening's middle is {@code door}, facing along x or z. */
    public static boolean inDoor(Vec3 at, Vec3 door, boolean alongX, double depth) {
        double across = alongX ? Math.abs(at.z - door.z) : Math.abs(at.x - door.x);
        double along = alongX ? Math.abs(at.x - door.x) : Math.abs(at.z - door.z);
        return across < 1.6 && along < depth && at.y > door.y - .6 && at.y < door.y + 3;
    }

    /** The roman numeral of an aisle (1 to 8). */
    public static String roman(int n) {
        return switch (n) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            case 6 -> "VI";
            case 7 -> "VII";
            default -> "VIII";
        };
    }
}
