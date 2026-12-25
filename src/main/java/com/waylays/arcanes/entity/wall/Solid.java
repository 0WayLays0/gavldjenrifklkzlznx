package com.waylays.arcanes.entity.wall;

import com.waylays.arcanes.entity.SpellEffectEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/**
 * What Wall Magic builds without real blocks, and that no one walks through all the same: walls that slide, charge and
 * topple ({@link WallPiece}), whatever way they face, and the towers of the fortress ({@link Citadel}). The game only
 * knows entities that are boxes along the axes: these say themselves what they fill, as many small boxes, and are
 * added to what stops whoever moves (rp/mixin/EntitySolidMixin). One who plays is stopped by their own game; the
 * server takes their word for it, as it does for all their steps.
 */
public interface Solid {
    /** Adds what it fills near {@code near} to {@code out}. */
    void fills(AABB near, List<VoxelShape> out);

    /** All there are, each side of the game with its own list (they live on two threads). */
    final class All {
        private static final List<WeakReference<Entity>> SERVER = new ArrayList<>(), CLIENT = new ArrayList<>();

        private All() {}

        private static List<WeakReference<Entity>> of(Level level) {
            return level.isClientSide ? CLIENT : SERVER;
        }

        /** Each tick, by each of them: it is there. */
        public static <T extends Entity & Solid> void mark(T e) {
            for (WeakReference<Entity> r : of(e.level())) {
                if (r.get() == e) {
                    return;
                }
            }
            of(e.level()).add(new WeakReference<>(e));
        }

        /** {@code found}, what stops {@code e} as it moves within {@code near}, and with it all that is built there. */
        public static List<VoxelShape> with(Entity e, AABB near, List<VoxelShape> found) {
            List<WeakReference<Entity>> all = of(e.level());
            if (all.isEmpty() || e.noPhysics || e instanceof ServerPlayer || e instanceof SpellEffectEntity) {
                return found;
            }
            List<VoxelShape> out = null;
            for (int i = all.size() - 1; i >= 0; i--) {
                Entity s = all.get(i).get();
                if (s == null || s.isRemoved()) {
                    all.remove(i);
                } else if (s.level() == e.level() && s != e) {
                    if (out == null) {
                        out = new ArrayList<>(found);
                    }
                    ((Solid) s).fills(near, out);
                }
            }
            return out == null ? found : out;
        }

        /** One box of it, if it is anywhere near. */
        public static void box(double x0, double y0, double z0, double x1, double y1, double z1, AABB near, List<VoxelShape> out) {
            if (y1 > y0 && near.intersects(x0, y0, z0, x1, y1, z1)) {
                out.add(Shapes.create(x0, y0, z0, x1, y1, z1));
            }
        }

        /** Whether it is this side of the game that says where {@code e} is. */
        public static boolean moves(Entity e) {
            return !(e instanceof ServerPlayer) && !(e instanceof SpellEffectEntity) && !e.noPhysics && !e.isPassenger() && e.isControlledByLocalInstance();
        }

        /** {@code e} moved by {@code way}, as far as there is room. */
        public static void push(Entity e, Vec3 way) {
            e.move(MoverType.SHULKER_BOX, way);
        }

        /** How far {@code e} reaches from its middle along the flat direction {@code d}. */
        static double reach(Entity e, Vec3 d) {
            return e.getBbWidth() * .5 * (Mth.abs((float) d.x) + Mth.abs((float) d.z));
        }
    }
}
