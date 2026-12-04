package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Skips drawing the spells nobody can see. Most spell renderers draw their effect whatever the camera looks at (their
 * effects reach far past their entity, so the game's own test on the entity's box would cut them off): this learns how
 * far each spell actually draws round its entity, by measuring the vertices it draws while it is drawn, and stops
 * drawing it while that whole reach, with room to spare, is out of view. An effect out of view is still drawn now and
 * then, so one that has grown into view since is caught; and a kind of spell keeps the largest reach any of its kind
 * has drawn, so a new one is given room for all it will grow to. Only the mod's own effects (not its creatures) are
 * concerned, and nothing they draw changes: only when they are drawn at all.
 */
public final class SpellCull {
    /** How much further than it has drawn yet an effect is taken to reach (a factor, then blocks). */
    private static final float GROW = 1.3f, PAD = 3;
    /** How often an effect out of view is drawn anyway, to see whether it has grown into view (nanoseconds). */
    private static final long RECHECK = 150_000_000L;
    /** How often an effect in view has what it draws measured again (nanoseconds). */
    private static final long REMEASURE = 40_000_000L;

    private static final Map<EntityType<?>, Boolean> OURS = new IdentityHashMap<>();
    private static final Map<EntityType<?>, float[]> KIND_REACH = new IdentityHashMap<>();
    private static final Map<Entity, Seen> SEEN = new WeakHashMap<>();

    private SpellCull() {}

    /** What has been seen of one effect: how far it has drawn from its entity at most, and when it was last measured. */
    private static final class Seen {
        float reach;
        long measured;
    }

    /** Whether {@code entity} is one of the mod's effects (not a creature): those whose drawing is culled here. */
    public static boolean concerns(Entity entity) {
        if (entity instanceof LivingEntity) {
            return false;
        }
        return OURS.computeIfAbsent(entity.getType(), t -> ArcanesOublies.MODID.equals(BuiltInRegistries.ENTITY_TYPE.getKey(t).getNamespace()));
    }

    /** Whether to draw {@code entity} this frame, its renderer having said yes: no if all it can reach is out of view. */
    public static boolean shouldDraw(Entity entity, Frustum frustum) {
        if (!concerns(entity)) {
            return true;
        }
        Seen seen = SEEN.get(entity);
        if (seen == null || seen.reach <= 0) {
            // Not drawn yet (or nothing drawn yet): draw it, and learn how far it reaches
            return true;
        }
        float[] kind = KIND_REACH.get(entity.getType());
        double reach = Math.max(seen.reach, kind == null ? 0 : kind[0]) * GROW + PAD;
        double x = entity.getX(), y = entity.getY(), z = entity.getZ();
        if (frustum.isVisible(new AABB(x - reach, y - reach, z - reach, x + reach, y + reach, z + reach))) {
            return true;
        }
        return System.nanoTime() - seen.measured > RECHECK;
    }

    /**
     * The buffers to draw {@code entity} into: {@code buffer} itself, or one that measures how far from the entity's
     * origin (where {@code poseStack} stands) what is drawn reaches, when it is due to be measured.
     */
    public static MultiBufferSource measuring(Entity entity, PoseStack poseStack, MultiBufferSource buffer) {
        if (!concerns(entity)) {
            return buffer;
        }
        Seen seen = SEEN.get(entity);
        if (seen != null && seen.reach > 0 && System.nanoTime() - seen.measured < REMEASURE) {
            return buffer;
        }
        Matrix4f m = poseStack.last().pose();
        return new Measure(buffer, m.m30(), m.m31(), m.m32());
    }

    /** Keeps what {@code buffer} (from {@link #measuring}) measured of {@code entity}. */
    public static void measured(Entity entity, MultiBufferSource buffer) {
        if (!(buffer instanceof Measure measure)) {
            return;
        }
        Seen seen = SEEN.computeIfAbsent(entity, e -> new Seen());
        float reach = (float) Math.sqrt(measure.far2);
        seen.reach = Math.max(seen.reach, reach);
        seen.measured = System.nanoTime();
        float[] kind = KIND_REACH.computeIfAbsent(entity.getType(), t -> new float[1]);
        kind[0] = Math.max(kind[0], reach);
    }

    /** Buffers that pass everything on, keeping how far from (ox, oy, oz) the furthest vertex lies. */
    private static final class Measure implements MultiBufferSource {
        private final MultiBufferSource inner;
        private final float ox, oy, oz;
        private final Map<RenderType, Consumer> consumers = new IdentityHashMap<>();
        float far2;

        Measure(MultiBufferSource inner, float ox, float oy, float oz) {
            this.inner = inner;
            this.ox = ox;
            this.oy = oy;
            this.oz = oz;
        }

        @Override
        public VertexConsumer getBuffer(RenderType type) {
            // Always ask the real source (it may end the batch it had open); wrap what it gives
            VertexConsumer real = inner.getBuffer(type);
            Consumer c = consumers.get(type);
            if (c == null || c.inner != real) {
                c = new Consumer(real);
                consumers.put(type, c);
            }
            return c;
        }

        private void at(float x, float y, float z) {
            float dx = x - ox, dy = y - oy, dz = z - oz;
            float d2 = dx * dx + dy * dy + dz * dz;
            if (d2 > far2) {
                far2 = d2;
            }
        }

        private final class Consumer implements VertexConsumer {
            final VertexConsumer inner;

            Consumer(VertexConsumer inner) {
                this.inner = inner;
            }

            @Override
            public VertexConsumer addVertex(float x, float y, float z) {
                at(x, y, z);
                inner.addVertex(x, y, z);
                return this;
            }

            @Override
            public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) {
                at(x, y, z);
                inner.addVertex(x, y, z, color, u, v, overlay, light, nx, ny, nz);
            }

            @Override
            public VertexConsumer setColor(int r, int g, int b, int a) {
                inner.setColor(r, g, b, a);
                return this;
            }

            @Override
            public VertexConsumer setUv(float u, float v) {
                inner.setUv(u, v);
                return this;
            }

            @Override
            public VertexConsumer setUv1(int u, int v) {
                inner.setUv1(u, v);
                return this;
            }

            @Override
            public VertexConsumer setUv2(int u, int v) {
                inner.setUv2(u, v);
                return this;
            }

            @Override
            public VertexConsumer setNormal(float x, float y, float z) {
                inner.setNormal(x, y, z);
                return this;
            }
        }
    }
}
