package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.entity.scriptomancy.ScriptScene;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static com.waylays.arcanes.client.render.ElementFx.FULL;

/**
 * Scriptomancy, drawn: letters of light (luminous white, gold, violet and electric blue), the words of the spell and of
 * the caster's codex, written in the air one after another, then given a body: a blade made of characters swinging in
 * front of the caster; chains of letters wound round a foe; a word trembling then flung apart into characters every way;
 * a sentence drawn together into a giant spike of characters, hurled, a trail of letters behind it.
 */
public class ScriptSceneRenderer extends EntityRenderer<ScriptScene> {
    private static final ResourceLocation GLOW = BossMesh.GLOW;
    private static final int WHITE = 0xF4F8FF, GOLD = 0xF2C75C, VIOLET = 0xA070FF, BLUE = 0x4FA8FF;
    private static final int[] COLOURS = {WHITE, GOLD, VIOLET, BLUE};

    public ScriptSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(ScriptScene e) {
        return GLOW;
    }

    @Override
    public boolean shouldRender(ScriptScene e, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(ScriptScene e, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource out, int packedLight) {
        float age = e.tickCount + partialTicks;
        String text = e.text().replace(" ", "");
        if (text.isEmpty()) {
            text = "VERBUM";
        }
        switch (e.getKind()) {
            case VERBUM -> verbum(e, poseStack, out, age, text);
            case VINCULUM -> vinculum(e, poseStack, out, age, text);
            case DETONATIO -> detonatio(e, poseStack, out, age, text);
            case PENETRATIO -> penetratio(e, poseStack, out, age, text);
        }
        super.render(e, entityYaw, partialTicks, poseStack, out, packedLight);
    }

    // ---------------------------------------------------------------- letters of light

    /** A letter of light at {@code at}, facing the camera, {@code size} high, turned {@code roll} in the picture. */
    private void letter(PoseStack poseStack, MultiBufferSource out, char ch, Vector3f at, float size, float roll, int rgb, float alpha) {
        if (alpha <= .02f) {
            return;
        }
        Font font = getFont();
        poseStack.pushPose();
        poseStack.translate(at.x, at.y, at.z);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.mulPose(com.mojang.math.Axis.ZP.rotation(roll));
        float s = size / 9f;
        poseStack.scale(s, -s, s);
        String c = String.valueOf(ch);
        int a = Math.max(8, (int) (255 * Mth.clamp(alpha, 0, 1)));
        font.drawInBatch(c, -font.width(c) / 2f, -4, a << 24 | rgb, false, poseStack.last().pose(), out, Font.DisplayMode.NORMAL, 0, FULL);
        poseStack.popPose();
    }

    private void glowAt(PoseStack poseStack, MultiBufferSource out, Vector3f at, float size, int rgb, float k) {
        if (k <= .01f) {
            return;
        }
        Quaternionf q = this.entityRenderDispatcher.cameraOrientation();
        BossMesh.plate(BossMesh.light(out, GLOW), poseStack.last(), at, q.transform(new Vector3f(1, 0, 0)), q.transform(new Vector3f(0, 1, 0)), size,
                BossMesh.glow(rgb, Mth.clamp(k, 0, 1)), FULL);
    }

    private static int colour(int i) {
        return COLOURS[Math.floorMod(i, COLOURS.length)];
    }

    /** How much of a word is written yet: letters appear one after another over {@code ticks}. */
    private static float written(float age, int i, int n, float ticks) {
        return Mth.clamp((age - i * ticks / Math.max(1, n)) / 3f, 0, 1);
    }

    // ---------------------------------------------------------------- Verbum

    private void verbum(ScriptScene e, PoseStack poseStack, MultiBufferSource out, float age, String text) {
        Entity guard = e.getClientAnchor();
        float yaw = (guard != null ? guard.getYRot() : e.getYRot()) * Mth.DEG_TO_RAD;
        Vector3f f = new Vector3f(-Mth.sin(yaw), 0, Mth.cos(yaw)), side = new Vector3f(-f.z, 0, f.x);
        float fade = 1 - BossMesh.ramp(age, ScriptScene.VERBUM_TIME - 8, ScriptScene.VERBUM_TIME);
        int blades = Math.max(1, e.count());
        for (int b = 0; b < blades; b++) {
            float spread = (b - (blades - 1) / 2f) * .9f;
            // Each slash sweeps the blade across the caster's front, from one side to the other
            float swing = 0;
            for (int s = 0; s < ScriptScene.SLASHES.length; s++) {
                float t = (age - ScriptScene.SLASHES[s] + 4) / 8f;
                if (t > 0 && t < 1) {
                    swing = (s % 2 == 0 ? 1 : -1) * (Mth.lerp(t, -1.1f, 1.1f));
                }
            }
            float a = swing + spread * .35f;
            Vector3f dir = new Vector3f(f).mul(Mth.cos(a)).add(new Vector3f(side).mul(Mth.sin(a))).normalize();
            Vector3f hilt = new Vector3f(dir).mul(.8f).add(new Vector3f(side).mul(spread * .2f)).add(0, 1.3f, 0);
            // The blade: letters packed along it, broad at the hilt, narrowing to the point
            int n = 14;
            for (int i = 0; i < n; i++) {
                float t = i / (float) (n - 1);
                float w = .18f * (1 - t * .8f);
                for (int edge = -1; edge <= 1; edge++) {
                    Vector3f at = new Vector3f(dir).mul(t * 2.8f).add(hilt).add(0, edge * w, 0);
                    int idx = i * 3 + edge + 1 + b * 7;
                    letter(poseStack, out, text.charAt(Math.floorMod(idx, text.length())), at, .28f - .1f * t, (float) (age * .05 + idx),
                            edge == 0 ? WHITE : colour(idx), written(age, i, n, 8) * fade);
                }
            }
            // The cross-guard
            for (int k = -2; k <= 2; k++) {
                Vector3f at = new Vector3f(hilt).add(0, k * .14f, 0).sub(new Vector3f(dir).mul(.05f));
                letter(poseStack, out, text.charAt(Math.floorMod(k + 2, text.length())), at, .22f, 0, GOLD, written(age, 0, n, 8) * fade);
            }
            glowAt(poseStack, out, new Vector3f(dir).mul(1.4f).add(hilt), 2.6f, BLUE, .35f * fade + .4f * Math.max(0, 1 - e.sinceFlash(0) / 6));
        }
    }

    // ---------------------------------------------------------------- Vinculum

    private void vinculum(ScriptScene e, PoseStack poseStack, MultiBufferSource out, float age, String text) {
        float life = e.getLife();
        float wind = BossMesh.ramp(age, 0, 10);
        float loose = 1 - BossMesh.ramp(age, life - 10, life);
        float r = Math.max(.5f, e.getSize() * .9f + .2f);
        float h = 2.2f;
        // Three chains of letters wound round it, tightening
        int n = 26;
        for (int strand = 0; strand < 3; strand++) {
            for (int i = 0; i < n; i++) {
                float t = i / (float) n;
                float a = t * Mth.TWO_PI * 2.2f + strand * Mth.TWO_PI / 3 + age * .04f;
                float rr = r * (1.6f - .6f * wind) + (1 - loose) * t * 2;
                Vector3f at = new Vector3f(Mth.cos(a) * rr, t * h * wind, Mth.sin(a) * rr);
                int idx = i + strand * 9;
                letter(poseStack, out, text.charAt(Math.floorMod(idx, text.length())), at, .3f, a, strand == 0 ? GOLD : strand == 1 ? VIOLET : BLUE,
                        wind * loose);
            }
        }
        // A ring of letters at its feet, a glow
        for (int i = 0; i < 16; i++) {
            float a = i * Mth.TWO_PI / 16 - age * .02f;
            letter(poseStack, out, text.charAt(i % text.length()), new Vector3f(Mth.cos(a) * (r + .5f), .15f, Mth.sin(a) * (r + .5f)), .26f, 0, WHITE,
                    wind * loose);
        }
        glowAt(poseStack, out, new Vector3f(0, 1, 0), 2.8f, VIOLET, .35f * wind * loose);
    }

    // ---------------------------------------------------------------- Detonatio

    private void detonatio(ScriptScene e, PoseStack poseStack, MultiBufferSource out, float age, String text) {
        Vector3f mid = new Vector3f(0, 1.6f, 0);
        int n = Math.min(12, text.length());
        float fuse = ScriptScene.FUSE;
        if (age < fuse + 1) {
            // The word written large over the spot, trembling more and more
            float shake = BossMesh.ramp(age, fuse * .4f, fuse) * .12f;
            for (int i = 0; i < n; i++) {
                float x = (i - (n - 1) / 2f) * .55f;
                Vector3f at = new Vector3f(mid).add(x + (ScriptScene.hash((int) (age * 3) + i) - .5f) * shake * 2,
                        (ScriptScene.hash((int) (age * 5) + i * 7) - .5f) * shake * 2, 0);
                letter(poseStack, out, text.charAt(i), at, .6f, 0, i % 2 == 0 ? WHITE : GOLD, written(age, i, n, fuse * .5f));
            }
            glowAt(poseStack, out, mid, n * .7f, VIOLET, .4f + .5f * BossMesh.ramp(age, fuse * .5f, fuse));
            return;
        }
        // Burst: characters flung every way, spinning, fading
        float t = age - fuse;
        float fade = 1 - BossMesh.ramp(t, 10, ScriptScene.DETONATIO_TIME - fuse);
        int count = 60 + (int) (e.getSize() * 6);
        for (int i = 0; i < count; i++) {
            float u = ScriptScene.hash(e.getId() * 13 + i) * 2 - 1, ph = ScriptScene.hash(e.getId() * 17 + i) * Mth.TWO_PI;
            float rad = Mth.sqrt(1 - u * u);
            Vector3f d = new Vector3f(rad * Mth.cos(ph), u * .6f + .15f, rad * Mth.sin(ph));
            float speed = e.getSize() / 10f * (.6f + .8f * ScriptScene.hash(e.getId() * 19 + i));
            Vector3f at = new Vector3f(d).mul(speed * t * (1 - t / 60f)).add(mid).sub(0, .01f * t * t, 0);
            letter(poseStack, out, text.charAt(i % text.length()), at, .35f, t * .4f + i, colour(i), fade);
        }
        glowAt(poseStack, out, mid, e.getSize() * 2.2f * (1 - t / 30f), WHITE, Math.max(0, 1 - t / 8f));
    }

    // ---------------------------------------------------------------- Penetratio

    private void penetratio(ScriptScene e, PoseStack poseStack, MultiBufferSource out, float age, String text) {
        Vec3 a = e.aim();
        Vector3f d = new Vector3f((float) a.x, (float) a.y, (float) a.z).normalize();
        Vector3f u = BossMesh.across(d), v = new Vector3f(d).cross(u).normalize();
        float form = BossMesh.ramp(age, 0, ScriptScene.FORM);
        float stop = e.stoppedAt() >= 0 ? 1 - BossMesh.ramp(age, e.stoppedAt(), e.stoppedAt() + 10) : 1;
        float wide = 1 + .25f * e.count();
        // The spike: letters packed in a long cone pointing the way, drawn together from a written line as it forms
        int rings = 10, per = 8;
        float len = 3.6f * wide;
        for (int i = 0; i < rings; i++) {
            float t = i / (float) (rings - 1);
            float r = .55f * wide * (1 - t) + .03f;
            for (int k = 0; k < per; k++) {
                float ang = k * Mth.TWO_PI / per + age * .3f;
                Vector3f cone = new Vector3f(d).mul(t * len - len * .6f).add(new Vector3f(u).mul(Mth.cos(ang) * r)).add(new Vector3f(v).mul(Mth.sin(ang) * r));
                Vector3f line = new Vector3f(u).mul((i * per + k - rings * per / 2f) * .12f).add(0, .6f, 0);
                Vector3f at = new Vector3f(line).lerp(cone, form);
                int idx = i * per + k;
                letter(poseStack, out, text.charAt(idx % text.length()), at, .24f + .1f * (1 - t), ang, t > .8f ? WHITE : colour(idx), stop);
            }
        }
        glowAt(poseStack, out, new Vector3f(d).mul(len * .3f), 2.2f * wide, BLUE, .5f * stop);
        // A trail of letters left behind as it flies
        if (age > ScriptScene.FORM && e.stoppedAt() < 0) {
            for (int i = 0; i < 12; i++) {
                float back = i * .7f;
                Vector3f at = new Vector3f(d).mul(-len * .6f - back).add(new Vector3f(u).mul((ScriptScene.hash(e.getId() + i) - .5f) * .6f));
                letter(poseStack, out, text.charAt(i % text.length()), at, .2f, i, colour(i), 1 - i / 12f);
            }
        }
    }
}
