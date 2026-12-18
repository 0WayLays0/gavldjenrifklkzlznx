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
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The End of Time (arcanes_oublies:fin_des_temps), where an incursion's chosen one lives its end: its builds (written
 * by tools/elu_structures.py: the bureau, the gantry, the loom, the throne), where things are in it, and what the scene
 * does to it (lamps lit as one walks, the great door opened, the gantry blown away and put back, the loom torn apart,
 * the throne raised). The floors are at y 63; z runs from the bureau towards the loom.
 */
public final class EluWorld {
    public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, ArcanesOublies.id("fin_des_temps"));
    public static final int FLOOR = 63;
    /** Where one arrives (in the hall, facing the way on), and where each part begins. */
    public static final Vec3 ARRIVAL = new Vec3(.5, 64, -163.5);
    public static final int CORRIDOR_FROM = -141, CORRIDOR_LOOP_AT = -66, CORRIDOR_LOOP_BY = 64, ARCHIVES_FROM = -60, DOOR_NEAR = -34;
    public static final Vec3 GANTRY_START = new Vec3(.5, 64, -21.5);
    public static final int PLATFORM_FROM = 95;
    public static final Vec3 PLATFORM = new Vec3(.5, 64, 101.5);
    /** The loom's open front, where the chosen one must take hold of it. */
    public static final Vec3 HEART = new Vec3(.5, 70.5, 122.5);
    /** The loom's middle (where the throne rises), and where the chosen one sits. */
    public static final Vec3 LOOM_CENTRE = new Vec3(.5, 73, 140.5);
    public static final Vec3 SEAT = new Vec3(.5, 72.5, 140.5);
    /** The great door: its middle and radius, its wall. */
    public static final int DOOR_X = 0, DOOR_Y = 69, DOOR_Z = -25, DOOR_R = 5;
    /** The corridor's lamps (lit round the one walking it). */
    public static final int LAMP_Y = FLOOR + 6;
    /** The builds and where their corners go. */
    private static final String[] BUILDS = {"bureau", "passerelle", "metier"};
    private static final BlockPos[] CORNERS = {new BlockPos(-20, 63, -171), new BlockPos(-7, 50, -24), new BlockPos(-18, 34, 122)};
    private static final BlockPos THRONE_CORNER = new BlockPos(-6, 66, 134);
    /** The loom's box, the throne's, the gantry's far end (blown away when an attempt fails). */
    private static final BlockPos LOOM_MIN = new BlockPos(-19, 33, 121), LOOM_MAX = new BlockPos(19, 122, 159);
    private static final BlockPos THRONE_MIN = new BlockPos(-6, 66, 134), THRONE_MAX = new BlockPos(6, 85, 146);
    private static final BlockPos BLAST_MIN = new BlockPos(-8, 50, 66), BLAST_MAX = new BlockPos(8, 66, 109);

    /** Debris flying off into the void (gone after a while). */
    private static final List<FallingBlockEntity> DEBRIS = new ArrayList<>();

    private EluWorld() {}

    public static ServerLevel level(MinecraftServer server) {
        return server.getLevel(DIMENSION);
    }

    private static Optional<StructureTemplate> template(ServerLevel level, String name) {
        return level.getStructureManager().get(ArcanesOublies.id("fin_des_temps/" + name));
    }

    /** Whether all its builds can be found (for the tests). */
    public static boolean buildsFound(MinecraftServer server) {
        ServerLevel level = level(server);
        if (level == null) {
            return false;
        }
        for (String b : BUILDS) {
            if (template(level, b).map(t -> t.getSize().getX() <= 0).orElse(true)) {
                return false;
            }
        }
        return template(level, "trone").isPresent();
    }

    private static void place(ServerLevel level, String name, BlockPos corner) {
        template(level, name).ifPresentOrElse(
                t -> t.placeInWorld(level, corner, corner, new StructurePlaceSettings(), level.random, 2),
                () -> ArcanesOublies.LOGGER.warn("The End of Time's build {} is missing", name));
    }

    /** Everything as it was before the scene: the throne gone, the bureau, the gantry and the loom whole again. */
    public static void build(ServerLevel level) {
        clearDebris();
        fillAir(level, THRONE_MIN, THRONE_MAX);
        for (int i = 0; i < BUILDS.length; i++) {
            place(level, BUILDS[i], CORNERS[i]);
        }
        lamps(level, Integer.MIN_VALUE);
    }

    private static void fillAir(ServerLevel level, BlockPos min, BlockPos max) {
        BlockState air = Blocks.AIR.defaultBlockState();
        for (BlockPos p : BlockPos.betweenClosed(min, max)) {
            if (!level.getBlockState(p).isAir()) {
                level.setBlock(p, air, 2 | 16);
            }
        }
    }

    // ---------------------------------------------------------------- the bureau

    /** The corridor's lamps lit round {@code z} (a pool of light walking with the one in it), the others out. */
    public static void lamps(ServerLevel level, double z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int lz = -139; lz <= -61; lz += 4) {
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
        place(level, BUILDS[1], CORNERS[1]);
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
}
