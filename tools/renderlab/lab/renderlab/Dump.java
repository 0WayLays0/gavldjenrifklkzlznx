package renderlab;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.nio.file.Path;

/**
 * Render lab dump: writes every vertex of each scene at each age, so an optimisation can be checked to draw exactly
 * what it drew before. {@code java renderlab.Dump <scene,scene,...> <age,age,...> <dir>}
 */
public final class Dump {
    private Dump() {}

    public static void main(String[] args) throws Exception {
        Vector3f eye = new Vector3f(9, 7, -14), at = new Vector3f(0, 2, 0);
        Vector3f d = new Vector3f(at).sub(eye).normalize();
        float yaw = (float) Math.atan2(-d.x, d.z);
        float pitch = (float) Math.asin(-d.y);
        Quaternionf camera = new Quaternionf().rotationYXZ((float) Math.PI - yaw, -pitch, 0);
        for (String scene : args[0].split(",")) {
            for (String a : args[1].split(",")) {
                Recorder rec = new Recorder();
                try {
                    Scenes.draw(scene, Float.parseFloat(a), new Scenes.Ctx(rec, camera, eye));
                } catch (RuntimeException e) {
                    rec.box(0, 0, 0, 0, 0, 0, e.toString().hashCode());
                }
                rec.save(Path.of(args[2], scene + "_" + a + ".txt"));
            }
        }
    }
}
