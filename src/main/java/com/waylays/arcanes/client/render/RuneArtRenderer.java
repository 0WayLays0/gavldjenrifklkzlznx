package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.rune.RuneArt;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

import static com.waylays.arcanes.client.render.ElementFx.FULL;

/**
 * The newer Rune Magic spells, drawn (see {@link RuneArt}): crows of dark rune-light with magenta trails, chains of
 * interlocked rings of light, spikes and standing stones of real deepslate (never crystal), a sphere and a dome of rune lattice, sigils and circles of
 * transmutation laid flat (whole textures on flat squares, never wrapped round a ring), slashes. Violet and magenta;
 * the Alchemy spells gold and magenta, the Blood Price crimson.
 */
public class RuneArtRenderer extends EntityRenderer<RuneArt> {
    private static final ResourceLocation CROW_UP = tex("crow_up"), CROW_DOWN = tex("crow_down"), SLASH = tex("slash"),
            ALCHEMY = tex("alchemy"), MARK = tex("mark"), DOME = tex("dome"), BAND = tex("band"), FILL = tex("fill");
    private static final int VIOLET = 0x9A4DFF, MAGENTA = 0xFF3FB0, PINK = 0xFF9BE0, DEEP = 0x2A0840, GOLD = 0xF0C060, WHITE = 0xFFFFFF,
            CRIMSON = 0xFF2050, BLOOD_DEEP = 0x48001A, MINT = 0x8CF0C0;
    private static final Vector3f UP = new Vector3f(0, 1, 0);
    /** The stone of the spikes and the beacon: deepslate in its kinds; the Blood Price's, blackstone. */
    private static final BlockState[] DEEPSLATE = {Blocks.DEEPSLATE.defaultBlockState(), Blocks.COBBLED_DEEPSLATE.defaultBlockState(),
            Blocks.POLISHED_DEEPSLATE.defaultBlockState(), Blocks.DEEPSLATE_BRICKS.defaultBlockState(), Blocks.DEEPSLATE_TILES.defaultBlockState(),
            Blocks.CHISELED_DEEPSLATE.defaultBlockState()};
    private static final BlockState[] BLACKSTONE = {Blocks.BLACKSTONE.defaultBlockState(), Blocks.POLISHED_BLACKSTONE.defaultBlockState(),
            Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState()};

    public RuneArtRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private static ResourceLocation tex(String name) {
        return ArcanesOublies.id("textures/entity/rune/" + name + ".png");
    }

    @Override
    public void render(RuneArt e, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource out, int packedLight) {
        SceneBuffers buffer = SceneBuffers.begin();
        float age = e.tickCount + partialTicks;
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, partialTicks);
        float fade = Math.min(1, age / 4f) * (1 - BossMesh.ramp(age, e.getLife() - 8, e.getLife()));
        switch (e.getKind()) {
            case CROWS -> crows(e, poseStack, buffer, view, age);
            case CHAINS -> chains(e, poseStack, buffer, age, partialTicks, fade);
            case RUPTURE -> spikes(e, poseStack, buffer, view, age, e.getSize(), DEEP, MAGENTA, 18, false, packedLight);
            case BLOOD -> {
                circle(poseStack, buffer, ALCHEMY, new Vector3f(), e.getSize() * 2.1f, age * .01f, BossMesh.glow(CRIMSON, .8f * fade));
                spikes(e, poseStack, buffer, view, age, e.getSize(), BLOOD_DEEP, CRIMSON, 28, true, packedLight);
            }
            case AEGIS -> aegis(e, poseStack, buffer, age, partialTicks, fade);
            case CHAIN_WARD -> chainWard(e, poseStack, buffer, age, partialTicks, fade);
            case COUNTER -> counter(e, poseStack, buffer, view, age, partialTicks);
            case LINK -> link(e, poseStack, buffer, age, partialTicks, fade);
            case HASTE -> haste(e, poseStack, buffer, view, age, partialTicks);
            case BEACON -> beacon(e, poseStack, buffer, view, age, fade, packedLight);
            case MARK -> mark(poseStack, buffer, view, age, fade);
            case DOME -> dome(e, poseStack, buffer, age, fade);
            case EXCHANGE -> exchange(e, poseStack, buffer, view, age, partialTicks, fade);
            case TRANSMUTE -> transmute(e, poseStack, buffer, view, age, fade);
            case PHILOSOPHER -> philosopher(e, poseStack, buffer, view, age, partialTicks, fade);
        }
        buffer.flush(out);
        super.render(e, entityYaw, partialTicks, poseStack, out, packedLight);
    }

    // ---------------------------------------------------------------- the pieces

    /** Where {@code other} stands from the scene (at {@code rise} of its height). */
    private static Vector3f rel(RuneArt e, Entity other, float pt, float rise) {
        Vec3 d = other.getPosition(pt).subtract(e.getPosition(pt)).add(0, other.getBbHeight() * rise, 0);
        return new Vector3f((float) d.x, (float) d.y, (float) d.z);
    }

    /** A flat circle of {@code texture} lying on the ground at {@code at}, {@code size} across, turned by {@code spin}. */
    private static void circle(PoseStack poseStack, MultiBufferSource buffer, ResourceLocation texture, Vector3f at, float size, float spin, int argb) {
        BossMesh.pool(BossMesh.light(buffer, texture), poseStack.last(), at.x, at.y + .04f, at.z, size, spin, argb, FULL);
    }

    /** One link of a chain at {@code at}, lying along {@code along}, turned flat or upright by {@code turn}. */
    private static void link(VertexConsumer c, PoseStack.Pose p, Vector3f at, Vector3f along, boolean turn, float size, int argb) {
        Vector3f side = BossMesh.across(along);
        Vector3f v = turn ? side : new Vector3f(along).cross(side).normalize();
        BossMesh.annulus(c, p, at, along, v, size * .55f, size, 10, 1, 0, 0, argb, argb, FULL, true);
    }

    /** A chain of links through {@code points}, {@code size} a link. */
    private static void chain(MultiBufferSource buffer, PoseStack.Pose p, List<Vector3f> points, float size, int argb) {
        VertexConsumer c = BossMesh.light(buffer, BAND);
        float step = size * 1.5f, carried = 0;
        int k = 0;
        for (int i = 0; i + 1 < points.size(); i++) {
            Vector3f a = points.get(i), b = points.get(i + 1);
            float len = a.distance(b);
            if (len < 1.0E-4f) {
                continue;
            }
            Vector3f along = new Vector3f(b).sub(a).div(len);
            for (float t = carried; t < len; t += step) {
                link(c, p, new Vector3f(along).mul(t).add(a), along, (k++ & 1) == 0, size, argb);
                carried = t + step - len;
            }
            if (carried < 0) {
                carried = 0;
            }
        }
    }

    /** The points of a chain hanging from {@code a} to {@code b}, sagging {@code sag} at its middle. */
    private static List<Vector3f> hang(Vector3f a, Vector3f b, float sag, int n) {
        List<Vector3f> pts = new java.util.ArrayList<>();
        for (int i = 0; i <= n; i++) {
            float t = (float) i / n;
            pts.add(new Vector3f(a).lerp(b, t).add(0, -sag * 4 * t * (1 - t), 0));
        }
        return pts;
    }

    /**
     * A spike of real stone from {@code base} along {@code dir}, {@code len} long and {@code r} thick at its root: three
     * blocks of one of {@code kinds} stacked and narrowing to a point, turned by {@code seed}.
     */
    private static void stone(PoseStack poseStack, MultiBufferSource buffer, int light, BlockState[] kinds, Vector3f base, Vector3f dir, float len, float r,
                              int seed) {
        if (len <= .02f) {
            return;
        }
        BlockState state = kinds[Math.min(kinds.length - 1, (int) (RuneArt.hash(seed * 7 + 3) * kinds.length))];
        poseStack.pushPose();
        poseStack.translate(base.x, base.y, base.z);
        poseStack.mulPose(new Quaternionf().rotationTo(0, 1, 0, dir.x, dir.y, dir.z));
        poseStack.mulPose(Axis.YP.rotationDegrees(RuneArt.hash(seed) * 90));
        float w = 2 * r;
        RuneRender.block(state, poseStack, buffer, light, 0, 0, 0, w, len * .5f, w, 0, 0);
        RuneRender.block(state, poseStack, buffer, light, 0, len * .5f, 0, w * .66f, len * .3f, w * .66f, 0, 0);
        RuneRender.block(state, poseStack, buffer, light, 0, len * .8f, 0, w * .33f, len * .2f, w * .33f, 0, 0);
        poseStack.popPose();
    }

    /** A slash: a crescent at {@code at} in the plane of {@code u} and {@code v}, {@code w} by {@code h}. */
    private static void slash(MultiBufferSource buffer, PoseStack.Pose p, Vector3f at, Vector3f u, Vector3f v, float w, float h, int edge, float alpha) {
        Vector3f a = new Vector3f(at).sub(new Vector3f(u).mul(w)).sub(new Vector3f(v).mul(h));
        Vector3f b = new Vector3f(at).add(new Vector3f(u).mul(w)).sub(new Vector3f(v).mul(h));
        Vector3f d = new Vector3f(at).add(new Vector3f(u).mul(w)).add(new Vector3f(v).mul(h));
        Vector3f f = new Vector3f(at).sub(new Vector3f(u).mul(w)).add(new Vector3f(v).mul(h));
        BossMesh.quad2(BossMesh.see(buffer, SLASH), p, a, b, d, f, 0, 1, 1, 1, 1, 0, 0, 0, BossMesh.argb(DEEP, .95f * alpha), BossMesh.argb(DEEP, .95f * alpha), FULL);
        BossMesh.quad2(BossMesh.light(buffer, SLASH), p, a, b, d, f, 0, 1, 1, 1, 1, 0, 0, 0, BossMesh.glow(edge, .8f * alpha), BossMesh.glow(edge, .8f * alpha), FULL);
    }

    private static void bloom(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f at, float size, int rgb, float k) {
        RitualMesh.billboard(BossMesh.light(buffer, RuneRender.GLOW), poseStack, view, at, size, 0, -1, BossMesh.glow(rgb, k), FULL);
    }

    // ---------------------------------------------------------------- Rune Crows

    private void crows(RuneArt e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age) {
        Vector3f aim = ElementFx.v(e.aim()).normalize();
        Vector3f side = BossMesh.across(aim);
        Vector3f lift = new Vector3f(side).cross(aim).normalize();
        float head = age < RuneArt.CROWS_FLIGHT ? RuneArt.CROWS_REACH * age / RuneArt.CROWS_FLIGHT
                : RuneArt.CROWS_REACH + (age - RuneArt.CROWS_FLIGHT) * .9f;
        float fade = 1 - BossMesh.ramp(age, RuneArt.CROWS_FLIGHT, RuneArt.CROWS_FLIGHT + RuneArt.CROWS_AFTER);
        int seed = e.getId() * 131;
        PoseStack.Pose p = poseStack.last();
        for (int i = 0; i < 18; i++) {
            float d = head - RuneArt.hash(seed + i) * 3.5f - i * .22f;
            if (d < .3f) {
                continue;
            }
            float across = (RuneArt.hash(seed + i + 50) - .5f) * 2 * RuneArt.CROWS_WIDTH * .7f + Mth.sin(age * .6f + i) * .2f;
            float up = (RuneArt.hash(seed + i + 90) - .5f) * 1.2f + Mth.sin(age * .9f + i * 2) * .15f;
            Vector3f at = new Vector3f(aim).mul(d).add(new Vector3f(side).mul(across)).add(new Vector3f(lift).mul(up));
            float size = .55f + .35f * RuneArt.hash(seed + i + 7);
            boolean wingsUp = (((int) (age * .8f) + i) & 1) == 0;
            // Its trail first, then the glow it flies in, then the crow
            RitualMesh.shaft(BossMesh.light(buffer, BAND), p, view.eye(), new Vector3f(at).sub(new Vector3f(aim).mul(1.6f)), at, size * .35f,
                    BossMesh.glow(MAGENTA, .55f * fade), FULL);
            bloom(poseStack, buffer, view, at, size * 1.6f, VIOLET, .3f * fade);
            RitualMesh.billboard(BossMesh.see(buffer, wingsUp ? CROW_UP : CROW_DOWN), poseStack, view, at, size, 0, -1, BossMesh.argb(0x1A0626, .95f * fade),
                    FULL);
        }
        // Slashes running ahead of the flock
        if (age < RuneArt.CROWS_FLIGHT + 4) {
            Vector3f front = new Vector3f(aim).mul(head + .6f);
            float a = 1 - BossMesh.ramp(age, RuneArt.CROWS_FLIGHT, RuneArt.CROWS_FLIGHT + 4);
            slash(buffer, p, front, aim, lift, .9f, .7f, MAGENTA, a);
            slash(buffer, p, new Vector3f(front).add(new Vector3f(side).mul(.8f)), aim, side, .7f, .5f, PINK, .7f * a);
        }
    }

    // ---------------------------------------------------------------- Spectral Chains

    private void chains(RuneArt e, PoseStack poseStack, MultiBufferSource buffer, float age, float pt, float fade) {
        float r = e.getSize();
        float rise = BossMesh.ramp(age, 0, RuneArt.CHAINS_RISE);
        circle(poseStack, buffer, RuneRender.RING_GLOW, new Vector3f(), r * 2.1f, age * .02f, BossMesh.glow(MAGENTA, .85f * fade));
        circle(poseStack, buffer, RuneRender.RING_GLOW, new Vector3f(), r * 1.2f, -age * .03f, BossMesh.glow(VIOLET, .7f * fade));
        PoseStack.Pose p = poseStack.last();
        int argb = BossMesh.glow(0xC070FF, .95f * fade);
        List<Entity> held = e.held();
        if (held.isEmpty()) {
            // Rising: six chains whipping up out of the circle toward its middle
            for (int k = 0; k < 6; k++) {
                float a = k * Mth.TWO_PI / 6 + age * .05f;
                Vector3f base = new Vector3f(Mth.cos(a) * r * .9f, 0, Mth.sin(a) * r * .9f);
                Vector3f top = new Vector3f(Mth.cos(a + 1) * r * .3f, 2.5f * rise, Mth.sin(a + 1) * r * .3f);
                chain(buffer, p, hang(base, top, -.8f * rise, 10), .16f, argb);
            }
            return;
        }
        for (Entity t : held) {
            Vector3f chest = rel(e, t, pt, .55f);
            Vector3f feet = rel(e, t, pt, 0);
            for (int k = 0; k < 3; k++) {
                float a = k * Mth.TWO_PI / 3 + t.getId();
                Vector3f ground = new Vector3f(feet).add(Mth.cos(a) * 1.4f, 0, Mth.sin(a) * 1.4f);
                chain(buffer, p, hang(ground, chest, -.4f, 8), .14f, argb);
            }
            // A loop of chain round it, turning
            List<Vector3f> loop = new java.util.ArrayList<>();
            float lr = t.getBbWidth() * .75f + .25f;
            for (int i = 0; i <= 16; i++) {
                float a = i * Mth.TWO_PI / 16 + age * .08f;
                loop.add(new Vector3f(chest).add(Mth.cos(a) * lr, Mth.sin(a * 2) * .08f, Mth.sin(a) * lr));
            }
            chain(buffer, p, loop, .13f, argb);
        }
    }

    // ---------------------------------------------------------------- Rune Rupture, Blood Price

    private void spikes(RuneArt e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float r, int root, int tip, int count,
                        boolean blood, int light) {
        int wave = RuneArt.RUPTURE_WAVE;
        float reach = r * Math.min(1, age / wave);
        float end = 1 - BossMesh.ramp(age, e.getLife() - 8, e.getLife());
        PoseStack.Pose p = poseStack.last();
        // The ground cracking along a star of runes
        for (int k = 0; k < 7; k++) {
            float a = k * Mth.TWO_PI / 7 + e.getId();
            Vector3f to = new Vector3f(Mth.cos(a) * reach, .05f, Mth.sin(a) * reach);
            RitualMesh.shaft(BossMesh.light(buffer, BAND), p, view.eye(), new Vector3f(0, .05f, 0), to, .18f, BossMesh.glow(tip, .7f * end), FULL);
        }
        if (!blood) {
            circle(poseStack, buffer, RuneRender.RING_GLOW, new Vector3f(), reach * 1.2f + .5f, age * .02f, BossMesh.glow(VIOLET, .6f * end));
        }
        int seed = e.getId();
        for (int k = 0; k < count * Math.max(1, (int) (r / 3)); k++) {
            Vec3 at = RuneArt.spike(seed, k, r);
            float d = (float) Math.sqrt(at.x * at.x + at.z * at.z);
            float since = age - d / Math.max(.1f, r) * wave;
            if (since <= 0) {
                continue;
            }
            // Pushed up out of the ground, then drawn back into it (stone does not fade)
            float hidden = Math.min(1, (1 - BossMesh.ramp(since, 0, 3)) + (1 - end));
            Vector3f out = d < .01f ? new Vector3f(0, 0, 1) : new Vector3f((float) at.x / d, 0, (float) at.z / d);
            Vector3f dir = new Vector3f(out).mul(.35f + .2f * RuneArt.hash(seed + k * 3)).add(0, 1, 0).normalize();
            float len = (1f + 1.5f * RuneArt.hash(seed + k * 7)) * Math.min(1.3f, .6f + r / 8);
            if (hidden < .98f) {
                Vector3f base = new Vector3f((float) at.x, -.2f, (float) at.z).sub(new Vector3f(dir).mul(len * hidden));
                stone(poseStack, buffer, light, blood ? BLACKSTONE : DEEPSLATE, base, dir, len, .22f + .14f * RuneArt.hash(seed + k * 11), seed + k);
                // A rune glowing on the stone where it broke out
                RitualMesh.billboard(BossMesh.light(buffer, RuneRender.GLYPHS), poseStack, view, new Vector3f((float) at.x, .45f, (float) at.z), .5f, 0,
                        (seed + k) & 15, BossMesh.glow(tip, .7f * end * (1 - hidden)), FULL);
            }
            if (since < 4) {
                // A puff of dust where it broke out
                RitualMesh.billboard(BossMesh.see(buffer, RuneRender.GLOW), poseStack, view, new Vector3f((float) at.x, .3f, (float) at.z), 1 + since * .3f, 0,
                        -1, BossMesh.argb(blood ? 0x5A2030 : 0x8A7A90, .35f * (1 - since / 4)), FULL);
            }
        }
    }

    // ---------------------------------------------------------------- Rune Aegis

    private void aegis(RuneArt e, PoseStack poseStack, MultiBufferSource buffer, float age, float pt, float fade) {
        float r = e.getSize() * BossMesh.ramp(age, 0, 6);
        float hit = 1 - BossMesh.ramp(e.sinceFlash(pt), 0, 8);
        Vector3f c = new Vector3f(0, 1, 0);
        PoseStack.Pose p = poseStack.last();
        BossMesh.sphere(BossMesh.see(buffer, FILL), p, c, r, 14, 22, 0, 0, 1, BossMesh.argb(VIOLET, (.08f + .1f * hit) * fade), FULL);
        BossMesh.sphere(BossMesh.light(buffer, DOME), p, c, r, 14, 22, age * .004f, 0, 1, BossMesh.glow(BossMesh.mix(VIOLET, WHITE, hit * .6f), (.55f + .4f * hit) * fade),
                FULL);
        BossMesh.annulus(BossMesh.light(buffer, BAND), p, c, new Vector3f(1, 0, 0), new Vector3f(0, 0, 1), r * .98f, r * 1.04f, 40, 1, age * .02f, 0,
                BossMesh.glow(MAGENTA, .8f * fade), BossMesh.glow(MAGENTA, .8f * fade), FULL, true);
        circle(poseStack, buffer, RuneRender.RING_GLOW, new Vector3f(), r * 2, age * .01f, BossMesh.glow(VIOLET, .6f * fade));
    }

    // ---------------------------------------------------------------- Chain Ward

    private void chainWard(RuneArt e, PoseStack poseStack, MultiBufferSource buffer, float age, float pt, float fade) {
        PoseStack.Pose p = poseStack.last();
        int argb = BossMesh.glow(0xC070FF, .9f * fade);
        for (int j = 0; j < 3; j++) {
            float tilt = (j - 1) * .55f, turn = age * .07f * (j % 2 == 0 ? 1 : -1) + j * 2.1f;
            List<Vector3f> ring = new java.util.ArrayList<>();
            for (int i = 0; i <= 24; i++) {
                float a = i * Mth.TWO_PI / 24 + turn;
                float x = Mth.cos(a) * 1.5f, z = Mth.sin(a) * 1.5f;
                ring.add(new Vector3f(x, 1.1f + z * Mth.sin(tilt), z * Mth.cos(tilt)));
            }
            chain(buffer, p, ring, .13f, argb);
        }
        // The lash at the last foe struck
        Entity t = e.target();
        float since = e.sinceFlash(pt);
        if (t != null && since < 8) {
            chain(buffer, p, hang(new Vector3f(0, 1.1f, 0), rel(e, t, pt, .5f), -.2f, 8), .14f, BossMesh.glow(PINK, (1 - since / 8) * fade));
        }
    }

    // ---------------------------------------------------------------- Counter Rune

    private void counter(RuneArt e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt) {
        Vector3f aim = ElementFx.v(e.aim());
        aim.y = 0;
        if (aim.lengthSquared() < 1.0E-4f) {
            aim.set(0, 0, 1);
        }
        aim.normalize();
        Vector3f side = BossMesh.across(aim);
        PoseStack.Pose p = poseStack.last();
        Entity t = e.target();
        float since = e.sinceFlash(pt);
        boolean answered = t != null && since < RuneArt.COUNTER_SLASH + 6;
        float shown = Math.min(1, age / 5) * (answered ? 1 - BossMesh.ramp(since, 0, 6) : 1 - BossMesh.ramp(age, e.getLife() - 8, e.getLife()));
        // The sigil standing before the caster, turning
        float spin = age * .05f;
        Vector3f u = new Vector3f(side).mul(Mth.cos(spin)).add(0, Mth.sin(spin), 0);
        Vector3f v = new Vector3f(UP).mul(Mth.cos(spin)).sub(new Vector3f(side).mul(Mth.sin(spin)));
        Vector3f c = new Vector3f(aim).mul(.9f).add(0, 1.2f, 0);
        BossMesh.plate(BossMesh.light(buffer, RuneRender.RING_GLOW), p, c, u, v, 1.5f, BossMesh.glow(MAGENTA, .9f * shown), FULL);
        BossMesh.plate(BossMesh.light(buffer, MARK), p, c, side, UP, .8f, BossMesh.glow(VIOLET, .8f * shown), FULL);
        if (answered) {
            // Three slashes across whoever struck, one after another
            Vector3f at = rel(e, t, pt, .55f);
            Vector3f toward = new Vector3f(at).normalize();
            Vector3f across = BossMesh.across(toward);
            for (int i = 0; i < 3; i++) {
                float s = since - i * 3;
                if (s < 0 || s > 10) {
                    continue;
                }
                float tilt = (i - 1) * .9f;
                Vector3f su = new Vector3f(across).mul(Mth.cos(tilt)).add(new Vector3f(UP).mul(Mth.sin(tilt)));
                Vector3f sv = new Vector3f(UP).mul(Mth.cos(tilt)).sub(new Vector3f(across).mul(Mth.sin(tilt)));
                slash(buffer, p, at, su, sv, .8f + s * .08f, .45f, MAGENTA, 1 - s / 10);
            }
        }
    }

    // ---------------------------------------------------------------- Soul Link

    private void link(RuneArt e, PoseStack poseStack, MultiBufferSource buffer, float age, float pt, float fade) {
        Entity caster = e.caster(), t = e.target();
        if (caster == null || t == null) {
            return;
        }
        Vector3f a = rel(e, caster, pt, .55f), b = rel(e, t, pt, .55f);
        float pulse = .75f + .25f * Mth.sin(age * .25f);
        chain(buffer, poseStack.last(), hang(a, b, .5f, 14), .12f, BossMesh.glow(BossMesh.mix(MINT, PINK, .5f + .5f * Mth.sin(age * .1f)), .8f * pulse * fade));
        circle(poseStack, buffer, RuneRender.RING_GLOW, rel(e, caster, pt, 0), 1.4f, age * .03f, BossMesh.glow(MINT, .7f * fade));
        circle(poseStack, buffer, RuneRender.RING_GLOW, rel(e, t, pt, 0), 1.4f, -age * .03f, BossMesh.glow(MINT, .7f * fade));
    }

    // ---------------------------------------------------------------- Haste Rune

    private void haste(RuneArt e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt) {
        float k = 1 - age / RuneArt.HASTE_TIME;
        for (Entity t : e.held()) {
            Vector3f feet = rel(e, t, pt, 0);
            circle(poseStack, buffer, RuneRender.RING_GLOW, new Vector3f(feet).add(0, age * .04f, 0), 1.6f + age * .02f, age * .1f, BossMesh.glow(MINT, .9f * k));
            BossMesh.annulus(BossMesh.light(buffer, BAND), poseStack.last(), rel(e, t, pt, .6f), new Vector3f(1, 0, 0), new Vector3f(0, 0, 1), .45f, .55f, 24, 1,
                    age * .1f, 0, BossMesh.glow(PINK, .8f * k), BossMesh.glow(PINK, .8f * k), FULL, true);
            for (int i = 0; i < 4; i++) {
                float a = i * Mth.HALF_PI + age * .2f;
                Vector3f s = new Vector3f(feet).add(Mth.cos(a) * .5f, .1f + (age * .08f + i * .3f) % 1.8f, Mth.sin(a) * .5f);
                RitualMesh.shaft(BossMesh.light(buffer, BAND), poseStack.last(), view.eye(), s, new Vector3f(s).add(0, .6f, 0), .06f, BossMesh.glow(MINT, .8f * k),
                        FULL);
            }
        }
    }

    // ---------------------------------------------------------------- Rune Beacon

    private void beacon(RuneArt e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float fade, int light) {
        float r = e.getSize();
        float rise = BossMesh.ramp(age, 0, 10);
        circle(poseStack, buffer, RuneRender.RING_GLOW, new Vector3f(), r * 2, age * .008f, BossMesh.glow(VIOLET, .55f * fade));
        circle(poseStack, buffer, RuneRender.RING_GLOW, new Vector3f(), 2.4f, -age * .03f, BossMesh.glow(PINK, .8f * fade));
        // A standing stone of carved deepslate pushed up out of the ground, lesser stones leaning round it (drawn back in at its end)
        float hidden = Math.min(1, (1 - rise) + (1 - fade));
        float bob = 0;
        stone(poseStack, buffer, light, new BlockState[]{Blocks.CHISELED_DEEPSLATE.defaultBlockState()}, new Vector3f(0, -.1f - 2.4f * hidden, 0), UP,
                2.4f, .42f, e.getId());
        for (int k = 0; k < 6; k++) {
            float a = k * Mth.TWO_PI / 6 + .3f;
            Vector3f dir = new Vector3f(Mth.cos(a) * .45f, 1, Mth.sin(a) * .45f).normalize();
            float len = 1 + .4f * RuneArt.hash(k + e.getId());
            Vector3f base = new Vector3f(Mth.cos(a) * .6f, -.1f, Mth.sin(a) * .6f).sub(new Vector3f(dir).mul(len * hidden));
            stone(poseStack, buffer, light, DEEPSLATE, base, dir, len, .26f, e.getId() * 13 + k);
        }
        bloom(poseStack, buffer, view, new Vector3f(0, 1.6f + bob, 0), 3.5f, PINK, .35f * fade * (.8f + .2f * Mth.sin(age * .2f)));
        // Its runes turning round it
        for (int i = 0; i < 6; i++) {
            float a = i * Mth.TWO_PI / 6 + age * .04f;
            RitualMesh.billboard(BossMesh.light(buffer, RuneRender.GLYPHS), poseStack, view, new Vector3f(Mth.cos(a) * 1.3f, 1.2f + bob + Mth.sin(age * .1f + i) * .2f,
                    Mth.sin(a) * 1.3f), .45f, 0, (i * 5 + e.getId()) & 15, BossMesh.glow(PINK, .8f * fade), FULL);
        }
    }

    // ---------------------------------------------------------------- Arcane Dome

    private void mark(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float fade) {
        float pulse = .75f + .25f * Mth.sin(age * .15f);
        circle(poseStack, buffer, MARK, new Vector3f(), 2.4f, age * .01f, BossMesh.glow(GOLD, .9f * pulse * fade));
        circle(poseStack, buffer, RuneRender.RING_GLOW, new Vector3f(), 3.2f, -age * .02f, BossMesh.glow(MAGENTA, .5f * fade));
        RitualMesh.shaft(BossMesh.light(buffer, BAND), poseStack.last(), view.eye(), new Vector3f(0, 0, 0), new Vector3f(0, 3.5f, 0), .25f,
                BossMesh.glow(GOLD, .45f * pulse * fade), FULL);
    }

    private void dome(RuneArt e, PoseStack poseStack, MultiBufferSource buffer, float age, float fade) {
        float r = e.getSize() * BossMesh.ramp(age, 0, 20);
        PoseStack.Pose p = poseStack.last();
        circle(poseStack, buffer, ALCHEMY, new Vector3f(), e.getSize() * 2.05f, age * .003f, BossMesh.glow(GOLD, .9f * fade));
        circle(poseStack, buffer, RuneRender.RING_GLOW, new Vector3f(), e.getSize() * 1.2f, -age * .005f, BossMesh.glow(MAGENTA, .7f * fade));
        Vector3f c = new Vector3f();
        // Only its upper half: a dome standing on the ground
        BossMesh.sphere(BossMesh.see(buffer, FILL), p, c, r, 16, 28, 0, 0, .5f, BossMesh.argb(0x3A0A50, .16f * fade), FULL);
        BossMesh.sphere(BossMesh.light(buffer, DOME), p, c, r, 16, 28, age * .002f, 0, .5f, BossMesh.glow(MAGENTA, .6f * fade), FULL);
        BossMesh.sphere(BossMesh.light(buffer, DOME), p, c, r * .985f, 16, 28, -age * .003f + .5f, 0, .5f, BossMesh.glow(VIOLET, .4f * fade), FULL);
    }

    // ---------------------------------------------------------------- Equivalent Exchange, Transmutation, Philosopher's Rune

    private void exchange(RuneArt e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, float fade) {
        Entity t = e.target();
        circle(poseStack, buffer, ALCHEMY, new Vector3f(), 2.6f, age * .03f, BossMesh.glow(GOLD, .9f * fade));
        if (t == null) {
            return;
        }
        Vector3f to = rel(e, t, pt, 0);
        circle(poseStack, buffer, ALCHEMY, to, 2.6f, -age * .03f, BossMesh.glow(MAGENTA, .9f * fade));
        Vector3f a = new Vector3f(0, 1.1f, 0), b = new Vector3f(to).add(0, t.getBbHeight() * .55f, 0);
        for (int i = 0; i < 14; i++) {
            float s = (age * .05f + i / 14f) % 1;
            Vector3f at = new Vector3f(a).lerp(b, s).add(0, Mth.sin(s * Mth.PI) * 1.2f, 0);
            bloom(poseStack, buffer, view, at, .5f, BossMesh.mix(GOLD, MAGENTA, s), .9f * fade);
        }
    }

    private void transmute(RuneArt e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float fade) {
        float r = e.getSize();
        float lit = .7f + .3f * (1 - BossMesh.ramp(e.sinceFlash(0), 0, 10));
        circle(poseStack, buffer, ALCHEMY, new Vector3f(), r * 2.1f, age * .01f, BossMesh.glow(GOLD, .95f * lit * fade));
        circle(poseStack, buffer, MARK, new Vector3f(0, .02f, 0), r * 1.1f, -age * .02f, BossMesh.glow(MAGENTA, .8f * lit * fade));
        PoseStack.Pose p = poseStack.last();
        for (int k = 0; k < 8; k++) {
            float a = k * Mth.TWO_PI / 8 + age * .01f;
            Vector3f base = new Vector3f(Mth.cos(a) * r, 0, Mth.sin(a) * r);
            float h = 1.5f + Mth.sin(age * .2f + k) * .5f;
            RitualMesh.shaft(BossMesh.light(buffer, BAND), p, view.eye(), base, new Vector3f(base).add(0, h, 0), .18f, BossMesh.glow(GOLD, .5f * fade), FULL);
        }
    }

    private void philosopher(RuneArt e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, float fade) {
        Entity t = e.target();
        Vector3f at = t == null ? new Vector3f() : rel(e, t, pt, 0);
        float height = t == null ? 1.8f : t.getBbHeight();
        circle(poseStack, buffer, ALCHEMY, at, 3.2f, age * .02f, BossMesh.glow(GOLD, fade));
        BossMesh.annulus(BossMesh.light(buffer, BAND), poseStack.last(), new Vector3f(at).add(0, height + .35f, 0), new Vector3f(1, 0, 0), new Vector3f(0, 0, 1),
                .32f, .42f, 28, 1, age * .05f, 0, BossMesh.glow(GOLD, fade), BossMesh.glow(GOLD, fade), FULL, true);
        RitualMesh.shaft(BossMesh.light(buffer, BAND), poseStack.last(), view.eye(), at, new Vector3f(at).add(0, 5, 0), .9f, BossMesh.glow(GOLD, .45f * fade), FULL);
        bloom(poseStack, buffer, view, new Vector3f(at).add(0, height * .6f, 0), 2.4f, GOLD, .4f * fade);
    }

    @Override
    public boolean shouldRender(RuneArt e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(RuneArt e) {
        return RuneRender.GLOW;
    }
}
