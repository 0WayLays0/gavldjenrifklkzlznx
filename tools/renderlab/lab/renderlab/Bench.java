package renderlab;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderType;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Render lab benchmark: how long each scene's model takes to build a frame, without drawing it.
 * {@code java renderlab.Bench <scene,scene,...> <age,age,...> <iterations>} prints one line per scene and age:
 * microseconds per frame, vertices per frame, kilobytes allocated per frame.
 */
public final class Bench {
    /** What the drawing thread allocates (garbage the collector must then clear: its pauses are hitches in play). */
    private static final com.sun.management.ThreadMXBean ALLOC = (com.sun.management.ThreadMXBean) java.lang.management.ManagementFactory.getThreadMXBean();

    private Bench() {}

    public static void main(String[] args) {
        String[] scenes = args[0].split(",");
        String[] ages = args[1].split(",");
        int iterations = Integer.parseInt(args[2]);
        Counter rec = new Counter();
        Vector3f eye = new Vector3f(9, 7, -14), at = new Vector3f(0, 2, 0);
        Vector3f d = new Vector3f(at).sub(eye).normalize();
        float yaw = (float) Math.atan2(-d.x, d.z);
        float pitch = (float) Math.asin(-d.y);
        Quaternionf camera = new Quaternionf().rotationYXZ((float) Math.PI - yaw, -pitch, 0);
        Scenes.Ctx ctx = new Scenes.Ctx(rec, camera, eye);
        for (String scene : scenes) {
            for (String a : ages) {
                float age = Float.parseFloat(a);
                try {
                    // Warm up, then time
                    for (int i = 0; i < iterations / 2; i++) {
                        Scenes.draw(scene, age + (i % 7) * .01f, ctx);
                    }
                    rec.vertices = 0;
                    long b0 = ALLOC.getCurrentThreadAllocatedBytes();
                    long t0 = System.nanoTime();
                    for (int i = 0; i < iterations; i++) {
                        Scenes.draw(scene, age + (i % 7) * .01f, ctx);
                    }
                    long t1 = System.nanoTime();
                    long b1 = ALLOC.getCurrentThreadAllocatedBytes();
                    System.out.printf(java.util.Locale.ROOT, "%-12s %6.1f %9.1f us %8d verts %9.1f KB%n", scene, age, (t1 - t0) / 1000.0 / iterations, rec.vertices / iterations,
                            (b1 - b0) / 1024.0 / iterations);
                } catch (RuntimeException e) {
                    System.out.printf(java.util.Locale.ROOT, "%-12s %6.1f failed: %s%n", scene, age, e);
                }
            }
        }
    }

    /** Takes every vertex and keeps only a count, the way a buffer that costs nothing would. */
    static final class Counter extends Recorder {
        long vertices;
        long sink;
        private final VertexConsumer consumer = new VertexConsumer() {
            @Override
            public VertexConsumer addVertex(float x, float y, float z) {
                vertices++;
                sink += Float.floatToRawIntBits(x + y + z);
                return this;
            }

            @Override
            public VertexConsumer setColor(int r, int g, int b, int a) {
                sink += r + a;
                return this;
            }

            @Override
            public VertexConsumer setUv(float u, float v) {
                sink += Float.floatToRawIntBits(u + v);
                return this;
            }

            @Override
            public VertexConsumer setUv1(int u, int v) {
                return this;
            }

            @Override
            public VertexConsumer setUv2(int u, int v) {
                return this;
            }

            @Override
            public VertexConsumer setNormal(float x, float y, float z) {
                sink += Float.floatToRawIntBits(x + y + z);
                return this;
            }
        };

        @Override
        public VertexConsumer getBuffer(RenderType type) {
            return consumer;
        }

        @Override
        public void box(double x0, double y0, double z0, double x1, double y1, double z1, int rgb) {
        }
    }
}
