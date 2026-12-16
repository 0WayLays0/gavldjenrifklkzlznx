package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.polluted.PollutedScene;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

import static com.waylays.arcanes.client.render.ElementFx.FULL;

/**
 * Polluted Magic, drawn: a thick smoke painted solid and hard-edged (black outlines, a body of soot and dried blood,
 * crimson where the light catches it, embers of red mana here and there), billowing and tearing apart as it fades;
 * red lightning crawling through it, crescents of it whirling round the storm's eye, bolts where it strikes. Red
 * Miasma: a heaped cloud over the ground, a skirt of smoke along its edge. Contagion: smoke wound round each one who
 * has it, bolts from one to the next. Crimson Storm: a wall of smoke whirling round the caster, crescents of lightning
 * inside it. Scarlet Collapse: smoke spiralling into a core of red light, a ring of smoke on the ground where it will
 * reach, then a burst and a ring of smoke flung out.
 */
public class PollutedSceneRenderer extends EntityRenderer<PollutedScene> {
    /** Four billows (a bank, a heap, a long drift, a leaning heap), one a row, each in four stages: whole, holed, shreds, last scraps. */
    public static final ResourceLocation SMOG = ArcanesOublies.id("textures/entity/polluted/smog.png");
    private static final int RED = 0xFF1C2C, HOT = 0xFFC8B8, EMBER = 0xB0101E, DEEP = 0x5A0612;

    public PollutedSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(PollutedScene e, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource out, int packedLight) {
        SceneBuffers buffer = SceneBuffers.begin();
        poseStack.pushPose();
        float age = e.tickCount + partialTicks;
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, partialTicks);
        int seed = e.getId() * 73;
        // Torn more and more over its last second
        float end = Mth.clamp((e.getLife() - age) / 20f, 0, 1);
        switch (e.getKind()) {
            case MIASMA -> miasma(e, poseStack, buffer, view, age, partialTicks, seed, end);
            case CONTAGION -> contagion(e, poseStack, buffer, view, age, partialTicks, seed, end);
            case STORM -> storm(e, poseStack, buffer, view, age, partialTicks, seed, end);
            case COLLAPSE -> collapse(e, poseStack, buffer, view, age, seed);
        }
        buffer.flush(out);
        poseStack.popPose();
        super.render(e, entityYaw, partialTicks, poseStack, out, packedLight);
    }

    // ---------------------------------------------------------------- the pieces

    private static float hash(int seed) {
        return PollutedScene.hash(seed);
    }

    private static VertexConsumer smog(MultiBufferSource buffer) {
        return buffer.getBuffer(RenderType.entityCutoutNoCull(SMOG));
    }

    /** One billow (row 0 to 3) at {@code at}, at {@code stage} (0 whole to 3 last scraps). */
    private static void billow(VertexConsumer c, PoseStack poseStack, WaterMesh.View view, Vector3f at, float size, float spin, int row, int stage) {
        if (size > .01f && stage < 4) {
            RitualMesh.billboard(c, poseStack, view, at, size, spin, (row & 3) * 4 + Mth.clamp(stage, 0, 3), 0xFFFFFFFF, FULL);
        }
    }

    /** The stage a billow is at when its scene is {@code end} (1 to 0) from its close; some go a little before the others. */
    private static int stage(float end, float h) {
        return Math.min(3, (int) ((1 - end) * 4 + (h > .75f && end < 1 ? 1 : 0)));
    }

    /** Where {@code other} stands from the scene (at {@code rise} of its height). */
    private static Vector3f rel(PollutedScene e, Entity other, float pt, float rise) {
        Vec3 d = other.getPosition(pt).subtract(e.getPosition(pt)).add(0, other.getBbHeight() * rise, 0);
        return new Vector3f((float) d.x, (float) d.y, (float) d.z);
    }

    private static Vec3 v(Vector3f p) {
        return new Vec3(p.x, p.y, p.z);
    }

    private static void bolt(MultiBufferSource buffer, PoseStack poseStack, Vector3f from, Vector3f to, int seed, float strength, float width) {
        if (strength > .02f) {
            GlyphRender.lightning(buffer, poseStack, v(from), v(to), seed, RED, HOT, Math.min(1, strength), width);
        }
    }

    /** A crescent of lightning: an arc of {@code radius} round the scene's axis, at {@code y}, from {@code a0} through {@code span}. */
    private static void crescent(MultiBufferSource buffer, PoseStack poseStack, float radius, float y, float tilt, float a0, float span, int seed,
                                 float strength, float width) {
        int n = 7;
        Vector3f prev = null;
        for (int i = 0; i <= n; i++) {
            float t = i / (float) n;
            float a = a0 + span * t;
            // Thinner at its tips: the middle reaches out further
            float r = radius * (.92f + .08f * Mth.sin(t * Mth.PI));
            Vector3f p = new Vector3f(Mth.cos(a) * r, y + tilt * Mth.sin(t * Mth.PI), Mth.sin(a) * r);
            if (prev != null) {
                bolt(buffer, poseStack, prev, p, seed + i * 5, strength, width * (.5f + .5f * Mth.sin(t * Mth.PI)));
            }
            prev = p;
        }
    }

    // ---------------------------------------------------------------- Red Miasma

    private void miasma(PollutedScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, int seed, float end) {
        float grow = Math.min(1, age / PollutedScene.MIASMA_SPREAD);
        float out = 1 - (1 - grow) * (1 - grow);
        float r = e.getSize() * (.25f + .75f * out);
        float top = e.getSize() * .45f + 1.2f;
        VertexConsumer c = smog(buffer);
        // The heaped cloud: billows piled over the ground, higher in the middle, turning slowly, each its own way
        int n = 40 + (int) (e.getSize() * 12);
        for (int k = 0; k < n; k++) {
            float h1 = hash(seed + k), h2 = hash(seed + k * 3 + 1), h3 = hash(seed + k * 7 + 2);
            float a = h1 * Mth.TWO_PI + age * (.004f + .006f * h3) * (k % 2 == 0 ? 1 : -1);
            float rr = r * Mth.sqrt(h2);
            float y = .4f + h3 * top * (1 - .6f * rr / Math.max(r, .01f));
            float size = (2.6f + 2.0f * h3) * (.6f + .4f * out) * (1 + .06f * Mth.sin(age * .1f + k));
            billow(c, poseStack, view, new Vector3f(Mth.cos(a) * rr, y, Mth.sin(a) * rr), size, a + age * .01f, k, stage(end, h1));
        }
        // A skirt of smoke along its edge, low over the ground
        int m = 16 + (int) (r * 4);
        for (int k = 0; k < m; k++) {
            float a = k * Mth.TWO_PI / m + age * .003f + hash(seed + k * 11) * .3f;
            billow(c, poseStack, view, new Vector3f(Mth.cos(a) * r * .95f, .4f, Mth.sin(a) * r * .95f), 2.6f * (.5f + .5f * out), a, k + 1,
                    stage(end, hash(seed + k * 13)));
            // A second ring, higher and further in
            if (k % 2 == 0) {
                float b = a + .4f;
                billow(c, poseStack, view, new Vector3f(Mth.cos(b) * r * .7f, 1.3f, Mth.sin(b) * r * .7f), 2.4f * (.5f + .5f * out), b, k + 2,
                        stage(end, hash(seed + k * 17)));
            }
        }
        // A crown of smoke heaped over its middle
        int crown = 8 + (int) (e.getSize() * 2);
        for (int k = 0; k < crown; k++) {
            float a = hash(seed + k * 19) * Mth.TWO_PI - age * .005f;
            float rr = r * .5f * Mth.sqrt(hash(seed + k * 23));
            billow(c, poseStack, view, new Vector3f(Mth.cos(a) * rr, top * .9f + hash(seed + k * 29) * .7f, Mth.sin(a) * rr), 2.8f * (.6f + .4f * out), a,
                    k + 3, stage(end, hash(seed + k * 31)));
        }
        // Red lightning crawling through it, a new crawl every few ticks
        int beat = (int) (age / 3);
        for (int i = 0; i < 3; i++) {
            int s = seed + beat * 31 + i * 7;
            Vector3f a = cloudPoint(s, r, top), b = cloudPoint(s + 3, r, top);
            bolt(buffer, poseStack, a, b, s, .9f * end * out, .6f);
        }
        // Its strike: a bolt down out of the cloud onto the one it chose
        float since = e.sinceFlash(pt);
        if (since >= 0 && since < 6) {
            for (Entity t : e.held()) {
                Vector3f to = rel(e, t, pt, .6f);
                Vector3f from = new Vector3f(to.x * .3f, top + .6f, to.z * .3f);
                bolt(buffer, poseStack, from, to, seed + (int) since * 3, 1 - since / 6, 1.4f);
                ElementFx.bloom(poseStack, buffer, view, to, 1.4f * (1 - since / 6), RED, .8f * (1 - since / 6));
            }
        }
        ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, top * .5f, 0), r * .9f, EMBER, .25f * end * grow);
    }

    /** A point inside the miasma's cloud, chosen by {@code s}. */
    private static Vector3f cloudPoint(int s, float r, float top) {
        float a = hash(s) * Mth.TWO_PI, rr = r * .85f * Mth.sqrt(hash(s + 1));
        return new Vector3f(Mth.cos(a) * rr, .4f + hash(s + 2) * top * .8f, Mth.sin(a) * rr);
    }

    // ---------------------------------------------------------------- Contagion

    private void contagion(PollutedScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, int seed, float end) {
        List<Entity> sick = e.held();
        VertexConsumer c = smog(buffer);
        int beat = (int) (age / 2);
        float flash = Math.max(0, 1 - e.sinceFlash(pt) / 8);
        for (int i = 0; i < sick.size(); i++) {
            Entity t = sick.get(i);
            Vector3f base = rel(e, t, pt, 0);
            float h = t.getBbHeight(), w = t.getBbWidth() * .7f + .3f;
            // Smoke wound round it, climbing
            for (int k = 0; k < 16; k++) {
                float a = k * Mth.TWO_PI / 16 * 2 + age * .06f + i;
                float y = .15f + h * ((k / 16f + age * .01f) % 1f);
                Vector3f p = new Vector3f(base).add(Mth.cos(a) * w, y, Mth.sin(a) * w);
                billow(c, poseStack, view, p, 1.2f + .6f * hash(seed + i * 9 + k), a, k + i, stage(end, hash(seed + i * 5 + k)));
            }
            // A plume rising off it
            for (int k = 0; k < 4; k++) {
                float f = (age * .02f + k * .25f) % 1f;
                float a = k * 1.7f + i;
                Vector3f p = new Vector3f(base).add(Mth.cos(a) * .3f * f, h + f * 2.2f, Mth.sin(a) * .3f * f);
                billow(c, poseStack, view, p, 1.1f + 1.2f * f, a + age * .02f, k + i + 1, Math.min(3, (int) (f * 3.2f) + stage(end, 0)));
            }
            // Sparks crackling over it
            for (int j = 0; j < 2; j++) {
                int s = seed + i * 97 + beat * 13 + j * 5;
                Vector3f a = new Vector3f(base).add((hash(s) - .5f) * w * 2, h * hash(s + 1), (hash(s + 2) - .5f) * w * 2);
                Vector3f b = new Vector3f(base).add((hash(s + 3) - .5f) * w * 2, h * hash(s + 4), (hash(s + 5) - .5f) * w * 2);
                bolt(buffer, poseStack, a, b, s, .8f * end, .35f);
            }
            // A bolt from the one it came from (the nearest before it)
            if (i > 0) {
                Entity from = sick.get(0);
                double best = Double.MAX_VALUE;
                for (int j = 0; j < i; j++) {
                    double d = sick.get(j).distanceToSqr(t);
                    if (d < best) {
                        best = d;
                        from = sick.get(j);
                    }
                }
                bolt(buffer, poseStack, rel(e, from, pt, .55f), rel(e, t, pt, .55f), seed + i * 17 + beat, (.5f + .5f * flash) * end, .7f + .5f * flash);
            }
            ElementFx.bloom(poseStack, buffer, view, new Vector3f(base).add(0, h * .5f, 0), 1.2f + h * .4f, EMBER, .3f * end);
        }
    }

    // ---------------------------------------------------------------- Crimson Storm

    private void storm(PollutedScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, int seed, float end) {
        float r = PollutedScene.STORM_R;
        float grow = Math.min(1, age / 10);
        VertexConsumer c = smog(buffer);
        // The wall: three rings of billows whirling round the eye, the lower faster
        for (int ring = 0; ring < 4; ring++) {
            float y = .3f + ring * 1.0f;
            float rad = r * (.92f - ring * .08f) * (.4f + .6f * grow);
            for (int k = 0; k < 34; k++) {
                float a = k * Mth.TWO_PI / 34 + age * (.09f - ring * .015f) + ring;
                Vector3f p = new Vector3f(Mth.cos(a) * rad, y + .2f * Mth.sin(age * .2f + k), Mth.sin(a) * rad);
                billow(c, poseStack, view, p, 2.6f - ring * .25f, a, k + ring, stage(end, hash(seed + ring * 31 + k)));
            }
        }
        // A floor of smoke rolling round inside the wall
        for (int k = 0; k < 20; k++) {
            float a = k * Mth.TWO_PI / 20 + age * .05f;
            float rad = (2.6f + 2.2f * hash(seed + k * 37)) * (.4f + .6f * grow);
            billow(c, poseStack, view, new Vector3f(Mth.cos(a) * rad, .3f, Mth.sin(a) * rad), 2f, a, k + 1, stage(end, hash(seed + k * 41)));
        }
        // Wisps rising round the eye
        for (int k = 0; k < 22; k++) {
            float a = hash(seed + k * 3) * Mth.TWO_PI + age * .12f;
            float rad = 2.2f + .8f * hash(seed + k * 5);
            float y = (age * .05f + hash(seed + k * 7) * 3) % 3f;
            billow(c, poseStack, view, new Vector3f(Mth.cos(a) * rad, y, Mth.sin(a) * rad), 1.7f * (1 - y / 4), a, k, stage(end, hash(seed + k)));
        }
        // Crescents of lightning whirling inside the wall
        int beat = (int) (age / 2);
        for (int j = 0; j < 3; j++) {
            float a0 = age * .25f + j * Mth.TWO_PI / 3;
            float rad = 3.4f + 1.2f * Mth.sin(age * .1f + j);
            float y = 1 + .8f * Mth.sin(age * .13f + j * 2);
            crescent(buffer, poseStack, rad, y, .5f, a0, 1.3f, seed + j * 11 + beat * 5, .9f * end * grow, .55f);
        }
        // Its strikes: bolts out of the eye onto those it chose
        float since = e.sinceFlash(pt);
        if (since >= 0 && since < 5) {
            Vector3f eye = new Vector3f(0, 1.3f, 0);
            int i = 0;
            for (Entity t : e.held()) {
                bolt(buffer, poseStack, eye, rel(e, t, pt, .5f), seed + i++ * 19 + (int) since, 1 - since / 5, 1.2f);
            }
        }
        ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, 1.2f, 0), 2.2f, RED, .35f * end * grow);
    }

    // ---------------------------------------------------------------- Scarlet Collapse

    private void collapse(PollutedScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, int seed) {
        float r = e.getSize();
        Vector3f core = new Vector3f(0, 1.2f, 0);
        VertexConsumer c = smog(buffer);
        int gather = PollutedScene.COLLAPSE_GATHER;
        if (age < gather) {
            float g = age / gather;
            // A ring of smoke on the ground, where the burst will reach
            int m = 36 + (int) (r * 4);
            for (int k = 0; k < m; k++) {
                float a = k * Mth.TWO_PI / m + age * .01f;
                billow(c, poseStack, view, new Vector3f(Mth.cos(a) * r, .4f, Mth.sin(a) * r), 2.2f, a, k, 1);
                if (k % 2 == 1) {
                    billow(c, poseStack, view, new Vector3f(Mth.cos(a) * r * .97f, 1.4f, Mth.sin(a) * r * .97f), 1.8f, a + 1, k + 1, 2);
                }
            }
            // Smoke drawn in, spiralling to the core
            for (int k = 0; k < 64; k++) {
                float f = (hash(seed + k) + age * .025f) % 1f;
                float rad = r * (1 - f);
                float a = hash(seed + k * 3) * Mth.TWO_PI + f * 4;
                float y = core.y + (1 - f) * 2 * (hash(seed + k * 5) - .3f);
                billow(c, poseStack, view, new Vector3f(Mth.cos(a) * rad, y, Mth.sin(a) * rad), 3.0f - 1.6f * f, a, k, f > .85f ? 2 : 0);
            }
            // Lightning crawling out of the core, more of it as it fills
            int beat = (int) (age / 2);
            for (int i = 0; i < 2 + (int) (g * 4); i++) {
                int s = seed + beat * 23 + i * 7;
                float a = hash(s) * Mth.TWO_PI, up = hash(s + 1) * 2 - .6f, len = 1.5f + r * .6f * hash(s + 2);
                Vector3f to = new Vector3f(core).add(Mth.cos(a) * len, up * len * .4f, Mth.sin(a) * len);
                bolt(buffer, poseStack, core, to, s, .8f, .5f + g * .4f);
            }
            ElementFx.bloom(poseStack, buffer, view, core, .6f + 1.8f * g, RED, .9f);
            ElementFx.bloom(poseStack, buffer, view, core, .3f + .8f * g, HOT, .8f);
            return;
        }
        float since = age - gather;
        float t = Math.min(1, since / PollutedScene.COLLAPSE_AFTER);
        float s2 = Math.min(1, since / 10);
        float rad = r * (1 - (1 - s2) * (1 - s2));
        // The ring of smoke flung out, tearing as it goes
        for (int k = 0; k < 64; k++) {
            float a = k * Mth.TWO_PI / 64 + hash(seed + k) * .2f;
            Vector3f p = new Vector3f(Mth.cos(a) * rad, .4f + hash(seed + k * 3) * .8f, Mth.sin(a) * rad);
            billow(c, poseStack, view, p, 3.0f + 1.6f * t, a, k, Math.min(3, (int) (t * 4)));
            // A second ring behind the first
            if (k % 2 == 0) {
                Vector3f q = new Vector3f(Mth.cos(a + .05f) * rad * .6f, .6f + hash(seed + k * 5) * 1.4f, Mth.sin(a + .05f) * rad * .6f);
                billow(c, poseStack, view, q, 2.6f + 1.4f * t, a + 2, k + 1, Math.min(3, (int) (t * 4)));
            }
        }
        // A pall over where it burst
        for (int k = 0; k < 28; k++) {
            float a = hash(seed + k * 7) * Mth.TWO_PI;
            float rr = r * .5f * hash(seed + k * 9);
            billow(c, poseStack, view, new Vector3f(Mth.cos(a) * rr, 1 + t * 2 + hash(seed + k) * 1.5f, Mth.sin(a) * rr), 3.8f, a, k + 2,
                    Math.min(3, (int) (t * 4)));
        }
        if (since < 8) {
            for (int i = 0; i < 8; i++) {
                float a = i * Mth.TWO_PI / 8 + hash(seed + i) * .5f;
                Vector3f to = new Vector3f(Mth.cos(a) * r * .9f, .5f + hash(seed + i * 3), Mth.sin(a) * r * .9f);
                bolt(buffer, poseStack, core, to, seed + i * 13 + (int) since, 1 - since / 8, 1.1f);
            }
        }
        ElementFx.bloom(poseStack, buffer, view, core, r * .8f * (1 - t * .5f), RED, 1 - t);
        ElementFx.bloom(poseStack, buffer, view, core, r * .3f * (1 - t), HOT, 1 - t);
        ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, .3f, 0), r, DEEP, .4f * (1 - t));
    }

    @Override
    public boolean shouldRender(PollutedScene e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(PollutedScene e) {
        return SMOG;
    }
}
