package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.obsidian.ObsidianScene;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import static com.waylays.arcanes.client.render.ElementFx.FULL;

/**
 * Disaster Obsidian, drawn: spikes of faceted obsidian (five-sided horns, opaque and near black like the real stone, a
 * faint violet glint along their edges), a magenta glow at their roots; pushed up out of the ground and drawn back into it,
 * never faded (stone does not fade). A cluster of them; a fortress of them leaning out; a ring of them leaning in and
 * closing into a cage; a giant one forming, flying, and bursting into fragments.
 */
public class ObsidianSceneRenderer extends EntityRenderer<ObsidianScene> {
    private static final ResourceLocation SHARD = tex("shard"), RING = tex("ring");
    /** Real obsidian: near black, a faint violet glint on its edges (the skin is greyscale, tinted by these). */
    private static final int ROOT = 0x120C1C, TIP = 0x2A1C40, MAGENTA = 0xFF2FA0, VIOLET = 0x8A3CC8;
    private static final Vector3f UP = new Vector3f(0, 1, 0);

    public ObsidianSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private static ResourceLocation tex(String name) {
        return ArcanesOublies.id("textures/entity/obsidian/" + name + ".png");
    }

    @Override
    public void render(ObsidianScene e, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource out, int packedLight) {
        SceneBuffers buffer = SceneBuffers.begin();
        float age = e.tickCount + partialTicks;
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, partialTicks);
        switch (e.getKind()) {
            case ERUPTION -> eruption(e, poseStack, buffer, view, age);
            case BASTION -> bastion(e, poseStack, buffer, view, age, partialTicks);
            case TORMENT -> torment(e, poseStack, buffer, view, age);
            case LANCE -> lance(e, poseStack, buffer, view, age);
        }
        buffer.flush(out);
        super.render(e, entityYaw, partialTicks, poseStack, out, packedLight);
    }

    // ---------------------------------------------------------------- the pieces

    private static float h(int seed) {
        return ObsidianScene.hash(seed);
    }

    /** A spike of obsidian from {@code base} along {@code dir}: faceted, opaque (nothing shows through it), only its root glowing magenta. */
    private static void spike(MultiBufferSource buffer, PoseStack.Pose p, Vector3f base, Vector3f dir, Vector3f bend, float len, float r) {
        if (len <= .02f) {
            return;
        }
        Vector3f d = new Vector3f(dir).normalize();
        BossMesh.horn(BossMesh.solid(buffer, SHARD), p, base, d, bend, len, r, 5, 2, BossMesh.argb(ROOT, 1), BossMesh.argb(TIP, 1), FULL);
        BossMesh.hornBase(BossMesh.solid(buffer, SHARD), p, base, d, r, 5, BossMesh.argb(ROOT, 1), FULL);
        BossMesh.horn(BossMesh.light(buffer, SHARD), p, base, d, bend, len * .2f, r * 1.1f, 5, 2, BossMesh.glow(MAGENTA, .7f), BossMesh.glow(VIOLET, 0), FULL);
    }

    /** A spike standing on {@code foot}, pushed {@code hidden} (0 to 1) of its length down into the ground. */
    private static void risen(MultiBufferSource buffer, PoseStack.Pose p, Vector3f foot, Vector3f dir, Vector3f bend, float len, float r, float hidden) {
        if (hidden >= .98f) {
            return;
        }
        Vector3f d = new Vector3f(dir).normalize();
        spike(buffer, p, new Vector3f(foot).sub(new Vector3f(d).mul(len * hidden + .25f)), d, bend, len, r);
    }

    private static void ring(MultiBufferSource buffer, PoseStack.Pose p, float size, float spin, int rgb, float alpha) {
        if (alpha > .02f && size > .05f) {
            BossMesh.pool(BossMesh.light(buffer, RING), p, 0, .06f, 0, size, spin, BossMesh.glow(rgb, alpha), FULL);
        }
    }

    // ---------------------------------------------------------------- Obsidian Eruption

    private void eruption(ObsidianScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age) {
        PoseStack.Pose p = poseStack.last();
        float r = e.getSize();
        int seed = e.getId() * 31;
        float end = 1 - BossMesh.ramp(age, e.getLife() - 12, e.getLife());
        int n = 10 + (int) (r * 5);
        for (int k = 0; k < n; k++) {
            float a = h(seed + k) * Mth.TWO_PI, dist = r * Mth.sqrt(h(seed + k * 3)) * (k == 0 ? 0 : 1);
            Vector3f foot = new Vector3f(Mth.cos(a) * dist, 0, Mth.sin(a) * dist);
            Vector3f outw = dist < .01f ? new Vector3f(0, 0, 0) : new Vector3f(foot).div(dist);
            Vector3f dir = new Vector3f(UP).add(new Vector3f(outw).mul(.25f + .35f * h(seed + k * 5)));
            float len = (1.6f + 2.4f * h(seed + k * 7)) * (1.25f - .55f * dist / r);
            float grow = BossMesh.ramp(age, 0, ObsidianScene.ERUPTION_RISE + 2 * h(seed + k * 11));
            risen(buffer, p, foot, dir, new Vector3f(outw).mul(.2f), len, .22f + .22f * h(seed + k * 13), Math.min(1, (1 - grow) + (1 - end)));
        }
        // Splinters thrown up as it breaks out
        if (age < 14) {
            for (int k = 0; k < 10; k++) {
                float a = h(seed + k * 17) * Mth.TWO_PI, sp = .25f + .2f * h(seed + k * 19);
                Vector3f at = new Vector3f(Mth.cos(a) * sp * age, .6f * age - .05f * age * age + .3f, Mth.sin(a) * sp * age);
                spike(buffer, p, at, new Vector3f(Mth.cos(a + age), 1, Mth.sin(a - age)), new Vector3f(), .5f, .1f);
            }
        }
        ring(buffer, p, r * 2.4f, age * .02f, MAGENTA, .6f * end);
        float burst = 1 - BossMesh.ramp(age, 2, 14);
        ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, .6f, 0), r, MAGENTA, .8f * burst);
    }

    // ---------------------------------------------------------------- Dark Bastion

    private void bastion(ObsidianScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt) {
        PoseStack.Pose p = poseStack.last();
        float r = e.getSize();
        int seed = e.getId() * 37;
        float end = 1 - BossMesh.ramp(age, e.getLife() - 12, e.getLife());
        float hit = 1 - BossMesh.ramp(e.sinceFlash(pt), 0, 8);
        // The outer wall, leaning out, the inner ring lower, four tall spires
        for (int k = 0; k < 16; k++) {
            float a = k * Mth.TWO_PI / 16 + h(seed + k) * .15f;
            Vector3f outw = new Vector3f(Mth.cos(a), 0, Mth.sin(a));
            float grow = BossMesh.ramp(age, k * .5f, k * .5f + 6);
            risen(buffer, p, new Vector3f(outw).mul(r), new Vector3f(UP).add(new Vector3f(outw).mul(.5f)), new Vector3f(outw).mul(.25f),
                    3.6f + 1.6f * h(seed + k * 3), .45f + .15f * h(seed + k * 5), Math.min(1, (1 - grow) + (1 - end)));
        }
        for (int k = 0; k < 10; k++) {
            float a = k * Mth.TWO_PI / 10 + .3f;
            Vector3f outw = new Vector3f(Mth.cos(a), 0, Mth.sin(a));
            float grow = BossMesh.ramp(age, 3 + k * .4f, 9 + k * .4f);
            risen(buffer, p, new Vector3f(outw).mul(r * .75f), new Vector3f(UP).add(new Vector3f(outw).mul(.3f)), new Vector3f(), 2.2f + h(seed + k * 7),
                    .3f, Math.min(1, (1 - grow) + (1 - end)));
        }
        for (int k = 0; k < 4; k++) {
            float a = k * Mth.HALF_PI + Mth.PI / 4;
            Vector3f outw = new Vector3f(Mth.cos(a), 0, Mth.sin(a));
            float grow = BossMesh.ramp(age, 6, 14);
            risen(buffer, p, new Vector3f(outw).mul(r * 1.15f), new Vector3f(UP).add(new Vector3f(outw).mul(.2f)), new Vector3f(outw).mul(.15f), 6.5f, .65f,
                    Math.min(1, (1 - grow) + (1 - end)));
        }
        ring(buffer, p, r * 2.6f, age * .01f, MAGENTA, (.45f + .45f * hit) * end);
        ring(buffer, p, r * 1.7f, -age * .02f, VIOLET, .4f * end);
        ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, .5f, 0), r * .8f, MAGENTA, (.25f + .5f * hit) * end);
    }

    // ---------------------------------------------------------------- Circle of Torment

    private void torment(ObsidianScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age) {
        PoseStack.Pose p = poseStack.last();
        int seed = e.getId() * 41;
        float r = ObsidianScene.tormentRadius(age);
        float shut = BossMesh.ramp(age, 0, ObsidianScene.TORMENT_CLOSE);
        float end = 1 - BossMesh.ramp(age, e.getLife() - 12, e.getLife());
        float grow = BossMesh.ramp(age, 0, 8);
        for (int k = 0; k < 18; k++) {
            float a = k * Mth.TWO_PI / 18 + age * .01f * (1 - shut);
            Vector3f outw = new Vector3f(Mth.cos(a), 0, Mth.sin(a));
            // Leaning in, more as the ring closes: when it is shut their points meet over the middle
            Vector3f dir = new Vector3f(UP).sub(new Vector3f(outw).mul(.25f + .5f * shut));
            risen(buffer, p, new Vector3f(outw).mul(r), dir, new Vector3f(outw).mul(-.2f * shut), 3.6f + .8f * h(seed + k), .38f,
                    Math.min(1, (1 - grow) + (1 - end)));
        }
        ring(buffer, p, r * 2.2f, age * .03f, MAGENTA, .7f * end);
        if (age >= ObsidianScene.TORMENT_CLOSE) {
            float pulse = .5f + .5f * Mth.sin(age * .3f);
            ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, 1.6f, 0), 2.6f, MAGENTA, .35f * pulse * end);
        }
    }

    // ---------------------------------------------------------------- Cataclysm Lance

    private void lance(ObsidianScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age) {
        PoseStack.Pose p = poseStack.last();
        Vec3 aim = e.aim();
        Vector3f d = new Vector3f((float) aim.x, (float) aim.y, (float) aim.z).normalize();
        int seed = e.getId() * 43;
        int impact = e.impact();
        if (impact < 0) {
            float g = BossMesh.ramp(age, 0, ObsidianScene.LANCE_FORM);
            float len = 7.5f * (.3f + .7f * g);
            spike(buffer, p, new Vector3f(d).mul(-len * .45f), d, new Vector3f(), len, .95f * (.4f + .6f * g));
            // A collar of lesser spikes round its base
            Vector3f s1 = BossMesh.across(d), s2 = new Vector3f(d).cross(s1).normalize();
            for (int k = 0; k < 6; k++) {
                float a = k * Mth.TWO_PI / 6 + age * .1f;
                Vector3f off = new Vector3f(s1).mul(Mth.cos(a) * .9f).add(new Vector3f(s2).mul(Mth.sin(a) * .9f));
                Vector3f base = new Vector3f(d).mul(-len * .45f).add(off.mul(1 + 2 * (1 - g)));
                spike(buffer, p, base, new Vector3f(d).add(new Vector3f(off).mul(.15f)), new Vector3f(), 2.2f * g + .3f, .3f);
            }
            ElementFx.bloom(poseStack, buffer, view, new Vector3f(d).mul(-len * .4f), 1.6f, MAGENTA, .4f + .5f * (age < ObsidianScene.LANCE_FORM ? g : 1));
            return;
        }
        // Burst: fragments flung out, falling, the flash
        float since = age - impact;
        float t = Math.min(1, since / ObsidianScene.LANCE_AFTER);
        for (int k = 0; k < 28; k++) {
            float a = h(seed + k) * Mth.TWO_PI, up = h(seed + k * 3) * .9f + .1f, sp = .35f + .3f * h(seed + k * 5);
            Vector3f at = new Vector3f(Mth.cos(a) * sp * since, up * sp * since * 1.4f - .03f * since * since, Mth.sin(a) * sp * since);
            float size = (1 - t * .7f) * (.5f + .6f * h(seed + k * 7));
            spike(buffer, p, at, new Vector3f(Mth.cos(a + since * .4f), Mth.sin(since * .3f + k), Mth.sin(a - since * .2f)), new Vector3f(), size * 1.6f,
                    size * .3f);
        }
        ElementFx.bloom(poseStack, buffer, view, new Vector3f(), e.getSize() * (1 - t * .5f), MAGENTA, 1 - t);
        ElementFx.bloom(poseStack, buffer, view, new Vector3f(), e.getSize() * .5f, VIOLET, .8f * (1 - t));
        poseStack.pushPose();
        poseStack.translate(0, -1, 0);
        ring(buffer, poseStack.last(), e.getSize() * 2 * (.3f + 1.1f * t), since * .05f, MAGENTA, 1 - t);
        poseStack.popPose();
    }

    @Override
    public boolean shouldRender(ObsidianScene e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(ObsidianScene e) {
        return SHARD;
    }
}
