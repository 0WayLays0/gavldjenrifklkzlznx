package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.rune.AlchemyRite;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static com.waylays.arcanes.client.render.ElementFx.FULL;

/**
 * The runes of Alchemy, drawn (see {@link AlchemyRite}): violet and black like every rune, their writing red. The
 * dome's lattice with rows of red writing and runes floating in it; spider legs of rune-stone (real deepslate) breathing
 * violet smoke and small red lightning; a portal opening on the void, ringed with runes, smoking, crackling violet; a
 * sphere of rune-stones in a violet glass, red lightning growing in it as it is charged; the red lightning left on the
 * one it struck.
 */
public class AlchemyRiteRenderer extends EntityRenderer<AlchemyRite> {
    private static final ResourceLocation MARK = tex("mark"), DOME = tex("dome"), BAND = tex("band"), FILL = tex("fill"), ALCHEMY = tex("alchemy"),
            SCRIPT = tex("script"), SMOKE = tex("smoke"), VORTEX = tex("vortex"), LEG = tex("leg");
    private static final int VIOLET = 0x9A4DFF, LATTICE = 0x6A2FC8, DEEP = 0x2A0840, NIGHT = 0x08020E, RED = 0xFF1A2A, EMBER = 0xFF6070, WHITE = 0xFFFFFF,
            SMOKE_VIOLET = 0x4A1C70;
    private static final BlockState[] RUNESTONE = {Blocks.POLISHED_DEEPSLATE.defaultBlockState(), Blocks.DEEPSLATE_TILES.defaultBlockState(),
            Blocks.CHISELED_DEEPSLATE.defaultBlockState(), Blocks.DEEPSLATE_BRICKS.defaultBlockState()};

    public AlchemyRiteRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private static ResourceLocation tex(String name) {
        return ArcanesOublies.id("textures/entity/rune/" + name + ".png");
    }

    @Override
    public void render(AlchemyRite e, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource out, int packedLight) {
        SceneBuffers buffer = SceneBuffers.begin();
        float age = e.tickCount + partialTicks;
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, partialTicks);
        int life = e.getLife();
        float fade = Math.min(1, age / 6f) * (life > 100000 ? 1 : 1 - BossMesh.ramp(age, life - 10, life));
        switch (e.getKind()) {
            case MARK -> mark(e, poseStack, buffer, view, age, fade);
            case DOME -> dome(e, poseStack, buffer, view, age, fade);
            case LEGS -> legs(e, poseStack, buffer, view, age, partialTicks, packedLight);
            case PORTAL -> portal(e, poseStack, buffer, view, age, fade, packedLight);
            case CHARGE -> charge(e, poseStack, buffer, view, age, partialTicks, packedLight);
            case STONE -> stone(e, poseStack, buffer, view, age, packedLight);
            case HOLD -> hold(e, poseStack, buffer, view, age, partialTicks);
            case BURST -> burst(e, poseStack, buffer, view, age);
        }
        buffer.flush(out);
        super.render(e, entityYaw, partialTicks, poseStack, out, packedLight);
    }

    // ---------------------------------------------------------------- the pieces

    /** Where {@code other} stands from the scene (at {@code rise} of its height). */
    private static Vector3f rel(AlchemyRite e, Entity other, float pt, float rise) {
        Vec3 d = other.getPosition(pt).subtract(e.getPosition(pt)).add(0, other.getBbHeight() * rise, 0);
        return new Vector3f((float) d.x, (float) d.y, (float) d.z);
    }

    private static void circle(PoseStack poseStack, MultiBufferSource buffer, ResourceLocation texture, Vector3f at, float size, float spin, int argb) {
        BossMesh.pool(BossMesh.light(buffer, texture), poseStack.last(), at.x, at.y + .04f, at.z, size, spin, argb, FULL);
    }

    private static void glyph(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f at, float size, int index, int argb) {
        RitualMesh.billboard(BossMesh.light(buffer, RuneRender.GLYPHS), poseStack, view, at, size, 0, index & 15, argb, FULL);
    }

    private static void bloom(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f at, float size, int rgb, float k) {
        RitualMesh.billboard(BossMesh.light(buffer, RuneRender.GLOW), poseStack, view, at, size, 0, -1, BossMesh.glow(rgb, k), FULL);
    }

    /** A puff of smoke (seen through, lit by the world). */
    private static void puff(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f at, float size, float spin, float alpha, int light) {
        if (alpha > .01f) {
            RitualMesh.billboard(BossMesh.see(buffer, SMOKE), poseStack, view, at, size, spin, -1, BossMesh.argb(SMOKE_VIOLET, alpha), light);
        }
    }

    /** A quad seen from both sides. */
    private static void quad(VertexConsumer c, PoseStack.Pose p, Vector3f a, Vector3f b, Vector3f d, Vector3f f, float ua, float ub, float va, float vb, int argb) {
        RenderHelper.vertex(c, p, a.x, a.y, a.z, ua, va, argb, FULL, 0, 1, 0);
        RenderHelper.vertex(c, p, b.x, b.y, b.z, ub, va, argb, FULL, 0, 1, 0);
        RenderHelper.vertex(c, p, d.x, d.y, d.z, ub, vb, argb, FULL, 0, 1, 0);
        RenderHelper.vertex(c, p, f.x, f.y, f.z, ua, vb, argb, FULL, 0, 1, 0);
        RenderHelper.vertex(c, p, f.x, f.y, f.z, ua, vb, argb, FULL, 0, 1, 0);
        RenderHelper.vertex(c, p, d.x, d.y, d.z, ub, vb, argb, FULL, 0, 1, 0);
        RenderHelper.vertex(c, p, b.x, b.y, b.z, ub, va, argb, FULL, 0, 1, 0);
        RenderHelper.vertex(c, p, a.x, a.y, a.z, ua, va, argb, FULL, 0, 1, 0);
    }

    /** How many times a row of writing (sixteen times longer than tall) goes round {@code length}, {@code height} tall. */
    private static float tiles(float length, float height) {
        return Math.max(1, Math.round(length / (16 * Math.max(.05f, height))));
    }

    /**
     * Row {@code row} (0 to 3) of the runic writing laid round a flat ring from {@code r0} to {@code r1} in the plane of
     * {@code u} and {@code v}: its runes in proportion, reading round it, turned by {@code turn}.
     */
    private static void writing(MultiBufferSource buffer, PoseStack.Pose p, Vector3f centre, Vector3f u, Vector3f v, float r0, float r1, int row, float turn,
                                int argb) {
        VertexConsumer c = BossMesh.light(buffer, SCRIPT);
        float rm = (r0 + r1) * .5f;
        int segs = Mth.clamp((int) (rm * 10), 24, 120);
        float t = tiles(Mth.TWO_PI * rm, r1 - r0), v0 = row * .25f, v1 = v0 + .25f;
        for (int i = 0; i < segs; i++) {
            float a0 = i * Mth.TWO_PI / segs, a1 = (i + 1) * Mth.TWO_PI / segs;
            Vector3f d0 = new Vector3f(u).mul(Mth.cos(a0)).add(new Vector3f(v).mul(Mth.sin(a0)));
            Vector3f d1 = new Vector3f(u).mul(Mth.cos(a1)).add(new Vector3f(v).mul(Mth.sin(a1)));
            quad(c, p, new Vector3f(d0).mul(r1).add(centre), new Vector3f(d1).mul(r1).add(centre), new Vector3f(d1).mul(r0).add(centre),
                    new Vector3f(d0).mul(r0).add(centre), turn + t * i / segs, turn + t * (i + 1) / segs, v0, v1, argb);
        }
    }

    /** Row {@code row} of the runic writing running round a sphere of {@code r} between two latitudes (radians from its equator). */
    private static void band(MultiBufferSource buffer, PoseStack.Pose p, Vector3f centre, float r, float lat0, float lat1, int row, float turn, int argb) {
        VertexConsumer c = BossMesh.light(buffer, SCRIPT);
        int segs = Mth.clamp((int) (r * 8), 24, 120);
        float mid = (lat0 + lat1) * .5f;
        float t = tiles(Mth.TWO_PI * r * Mth.cos(mid), r * (lat1 - lat0)), v0 = row * .25f, v1 = v0 + .25f;
        float y0 = r * Mth.sin(lat0), y1 = r * Mth.sin(lat1), c0 = r * Mth.cos(lat0), c1 = r * Mth.cos(lat1);
        for (int i = 0; i < segs; i++) {
            float a0 = i * Mth.TWO_PI / segs, a1 = (i + 1) * Mth.TWO_PI / segs;
            float x0 = Mth.cos(a0), z0 = Mth.sin(a0), x1 = Mth.cos(a1), z1 = Mth.sin(a1);
            quad(c, p, new Vector3f(x0 * c1, y1, z0 * c1).add(centre), new Vector3f(x1 * c1, y1, z1 * c1).add(centre),
                    new Vector3f(x1 * c0, y0, z1 * c0).add(centre), new Vector3f(x0 * c0, y0, z0 * c0).add(centre),
                    turn + t * i / segs, turn + t * (i + 1) / segs, v0, v1, argb);
        }
    }

    /** A small bolt of lightning from {@code a} to {@code b}: a glowing strand round a brighter core. */
    private static void bolt(MultiBufferSource buffer, PoseStack.Pose p, Vector3f eye, Vector3f a, Vector3f b, float width, int rgb, float k, int seed) {
        if (k <= .01f) {
            return;
        }
        Vector3f[] pts = BossMesh.jagged(a, b, 6, .55f, seed);
        int[] glow = new int[pts.length], core = new int[pts.length];
        for (int i = 0; i < pts.length; i++) {
            glow[i] = BossMesh.glow(rgb, k);
            core[i] = BossMesh.glow(BossMesh.mix(rgb, WHITE, .55f), k);
        }
        RitualMesh.thread(BossMesh.light(buffer, BAND), p, eye, pts, width, glow, FULL);
        RitualMesh.thread(BossMesh.light(buffer, BAND), p, eye, pts, width * .35f, core, FULL);
    }

    /** Small bolts crackling round {@code centre} within {@code r}, {@code count} of them, {@code len} long; new ones every two ticks. */
    private static void crackle(MultiBufferSource buffer, PoseStack.Pose p, Vector3f eye, Vector3f centre, float rx, float ry, int count, float len, float width,
                                int rgb, float k, int seed) {
        for (int i = 0; i < count; i++) {
            int s = seed * 131 + i * 17;
            Vector3f a = new Vector3f(centre).add((BossMesh.hash(s) * 2 - 1) * rx, (BossMesh.hash(s + 1) * 2 - 1) * ry, (BossMesh.hash(s + 2) * 2 - 1) * rx);
            Vector3f d = new Vector3f(BossMesh.hash(s + 3) * 2 - 1, BossMesh.hash(s + 4) * 2 - 1, BossMesh.hash(s + 5) * 2 - 1);
            if (d.lengthSquared() < 1.0E-4f) {
                d.set(0, 1, 0);
            }
            Vector3f b = new Vector3f(a).add(d.normalize().mul(len * (.6f + .6f * BossMesh.hash(s + 6))));
            bolt(buffer, p, eye, a, b, width, rgb, k * (.6f + .4f * BossMesh.hash(s + 7)), s);
        }
    }

    /** A block of rune-stone from {@code a} to {@code b}, {@code w} thick (a leg's segment, a stone of the sphere). */
    private static void stoneSegment(PoseStack poseStack, MultiBufferSource buffer, int light, Vector3f a, Vector3f b, float w, int seed) {
        Vector3f d = new Vector3f(b).sub(a);
        float len = d.length();
        if (len < .02f) {
            return;
        }
        d.div(len);
        BlockState state = RUNESTONE[Math.min(RUNESTONE.length - 1, (int) (BossMesh.hash(seed * 7 + 3) * RUNESTONE.length))];
        poseStack.pushPose();
        poseStack.translate(a.x, a.y, a.z);
        poseStack.mulPose(new Quaternionf().rotationTo(0, 1, 0, d.x, d.y, d.z));
        RuneRender.block(state, poseStack, buffer, light, 0, 0, 0, w, len, w, 0, 0);
        poseStack.popPose();
    }

    /** A small cube of rune-stone round {@code at}, {@code s} across, turned by {@code turn}. */
    private static void cube(PoseStack poseStack, MultiBufferSource buffer, int light, Vector3f at, float s, float turn, int seed) {
        BlockState state = RUNESTONE[Math.min(RUNESTONE.length - 1, (int) (BossMesh.hash(seed * 5 + 1) * RUNESTONE.length))];
        poseStack.pushPose();
        poseStack.translate(at.x, at.y, at.z);
        poseStack.mulPose(new Quaternionf().rotationXYZ(turn + seed, turn * .7f + seed * 2, turn * .4f));
        RuneRender.block(state, poseStack, buffer, light, 0, -s * .5f, 0, s, s, s, 0, 0);
        poseStack.popPose();
    }

    /** Whether {@code who} is the one the camera looks out of, in first person (their own legs are kept out of their eyes). */
    private static boolean seenFromInside(Entity who) {
        Minecraft mc = Minecraft.getInstance();
        return mc.getCameraEntity() == who && mc.options.getCameraType().isFirstPerson();
    }

    // ---------------------------------------------------------------- Arcane Dome

    private void mark(AlchemyRite e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float fade) {
        float pulse = .75f + .25f * Mth.sin(age * .15f);
        circle(poseStack, buffer, MARK, new Vector3f(), 2.4f, age * .01f, BossMesh.glow(RED, .9f * pulse * fade));
        circle(poseStack, buffer, RuneRender.RING_GLOW, new Vector3f(), 3.2f, -age * .02f, BossMesh.glow(VIOLET, .6f * fade));
        RitualMesh.shaft(BossMesh.light(buffer, BAND), poseStack.last(), view.eye(), new Vector3f(), new Vector3f(0, 4, 0), .22f,
                BossMesh.glow(VIOLET, .5f * pulse * fade), FULL);
        for (int i = 0; i < 4; i++) {
            float a = i * Mth.HALF_PI + age * .03f;
            glyph(poseStack, buffer, view, new Vector3f(Mth.cos(a) * .9f, 1.1f + .4f * Mth.sin(age * .08f + i), Mth.sin(a) * .9f), .4f, e.getId() + i * 3,
                    BossMesh.glow(i % 2 == 0 ? RED : VIOLET, .85f * fade));
        }
    }

    private void dome(AlchemyRite e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float fade) {
        float size = e.getSize();
        float r = size * BossMesh.ramp(age, 0, 24);
        PoseStack.Pose p = poseStack.last();
        float lit = 1 + .5f * (1 - BossMesh.ramp(e.sinceFlash(0), 0, 12));
        // The circle under it, written in red
        circle(poseStack, buffer, ALCHEMY, new Vector3f(), size * 2.05f, age * .002f, BossMesh.glow(RED, .7f * fade));
        circle(poseStack, buffer, RuneRender.RING_GLOW, new Vector3f(), size * 2.2f, -age * .004f, BossMesh.glow(VIOLET, .45f * fade));
        Vector3f c = new Vector3f();
        // Black glass, the violet lattice, the red writing running round it
        // Dark enough that inside it the day goes violet-black
        // A larger dome is drawn finer, so that it stays round
        int rings = Mth.clamp((int) (r * .8f), 16, 32), segs = Mth.clamp((int) (r * 1.4f), 32, 64);
        BossMesh.sphere(BossMesh.see(buffer, FILL), p, c, r, rings, segs, 0, 0, .5f, BossMesh.argb(NIGHT, .78f * fade), FULL);
        BossMesh.sphere(BossMesh.light(buffer, DOME), p, c, r, rings, segs, age * .0015f, 0, .5f, BossMesh.glow(LATTICE, .5f * fade), FULL);
        for (int k = 0; k < 4; k++) {
            float lat = .1f + k * .33f;
            band(buffer, p, c, r * .99f, lat, lat + .13f, k, age * (k % 2 == 0 ? .0015f : -.002f), BossMesh.glow(RED, Math.min(1, .9f * lit) * fade));
        }
        BossMesh.sphere(BossMesh.light(buffer, DOME), p, c, r * .97f, rings, segs, -age * .002f + .5f, 0, .5f, BossMesh.glow(DEEP, .6f * fade), FULL);
        // Rows of red writing floating in it, turning
        for (int k = 0; k < 3; k++) {
            float h = r * (.18f + .2f * k), rr = r * (.78f - .17f * k);
            writing(buffer, p, new Vector3f(0, h + .3f * Mth.sin(age * .03f + k), 0), new Vector3f(1, 0, 0), new Vector3f(0, 0, 1), rr - .6f, rr, k + 1,
                    age * (k % 2 == 0 ? .002f : -.003f), BossMesh.glow(RED, .8f * fade));
        }
        // Runes drifting up through it
        int seed = e.getId();
        for (int i = 0; i < 36; i++) {
            float phase = (age * .004f + BossMesh.hash(seed + i * 13)) % 1;
            float a = BossMesh.hash(seed + i * 7) * Mth.TWO_PI + age * .003f;
            float d = r * (.15f + .75f * BossMesh.hash(seed + i * 29));
            float y = phase * Math.max(.5f, Mth.sqrt(Math.max(0, r * r - d * d)) * .9f);
            float show = Mth.sin(phase * Mth.PI);
            glyph(poseStack, buffer, view, new Vector3f(Mth.cos(a) * d, y + .4f, Mth.sin(a) * d), .55f, seed + i,
                    BossMesh.glow(i % 3 == 0 ? VIOLET : RED, .9f * show * fade));
        }
    }

    // ---------------------------------------------------------------- Sacrifice

    /** A leg's three joints (root on the back, knee high and out, foot down and out), in the caster's frame. */
    /**
     * A leg in the caster's frame (left, up, forward): its root on the upper back, its knee raised over and behind the
     * shoulder, its next joint out over the shoulder, its point held forward, ahead of the caster, as if ready to strike;
     * the four of a side fanned out, the higher inside, swaying.
     */
    private static Vector3f[] leg(int side, int i, float age, int seed) {
        float sway = Mth.sin(age * .1f + i * 1.3f + seed) * .12f, poise = Mth.sin(age * .16f + i * 2.1f) * .08f;
        Vector3f root = new Vector3f(side * (.12f + .04f * i), 1.45f - i * .1f, -.2f);
        Vector3f knee = new Vector3f(side * (.5f + .2f * i), 2.3f - .14f * i + sway, -.6f + .05f * i);
        Vector3f joint = new Vector3f(side * (.75f + .26f * i), 2.05f - .22f * i + sway * .6f, .35f + .14f * i);
        Vector3f tip = new Vector3f(side * (.62f + .34f * i), 1.55f - .2f * i + poise, 1.45f + .22f * i);
        return new Vector3f[]{root, knee, joint, tip};
    }

    /** From the caster's frame (left, up, forward) to the world's, for a body turned {@code yaw} degrees. */
    private static Vector3f world(Vector3f local, float yaw, Vector3f origin) {
        float r = yaw * Mth.DEG_TO_RAD, cos = Mth.cos(r), sin = Mth.sin(r);
        return new Vector3f(local.x * cos - local.z * sin + origin.x, local.y + origin.y, local.x * sin + local.z * cos + origin.z);
    }

    private void legs(AlchemyRite e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, int light) {
        Entity who = e.caster();
        if (!(who instanceof LivingEntity caster)) {
            return;
        }
        float yaw = Mth.rotLerp(pt, caster.yBodyRotO, caster.yBodyRot);
        Vector3f at = rel(e, caster, pt, 0);
        float held = e.held(pt);
        // The lightning grows the longer the legs are kept (and more again once it turns on the caster)
        float grow = Math.min(2, held / AlchemyRite.BACKLASH);
        boolean inside = seenFromInside(caster);
        Vector3f eye = view.eye();
        PoseStack.Pose p = poseStack.last();
        Entity target = e.target();
        float since = e.sinceFlash(pt);
        float lunge = target != null && since < 10 ? Mth.sin(Mth.PI * Math.min(1, since / 10f)) : 0;
        int striking = target == null ? -1 : (int) (BossMesh.hash((int) (age - since)) * 8);
        int seed = e.getId();
        int tick = (int) (age / 2);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 4; i++) {
                int n = (side < 0 ? 0 : 4) + i;
                Vector3f[] j = leg(side, i, age, seed + n);
                Vector3f root = world(j[0], yaw, at), knee = world(j[1], yaw, at), joint = world(j[2], yaw, at), foot = world(j[3], yaw, at);
                if (n == striking && lunge > 0) {
                    // The striking leg thrown out at its foe, its joints following
                    Vector3f to = rel(e, target, pt, .6f);
                    foot.lerp(to, lunge);
                    joint.lerp(new Vector3f(knee).lerp(to, .55f).add(0, .5f, 0), lunge * .8f);
                }
                // Dark chitin, rune cracks down it, a ball at each joint, a red claw for its point
                VertexConsumer chitin = buffer.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(LEG));
                if (!inside || new Vector3f(root).lerp(knee, .5f).distance(eye) > 1.1f) {
                    BoneRender.tube(chitin, p, root, knee, .12f, .1f, 8, light, 0xFFFFFFFF);
                }
                BoneRender.ball(chitin, p, knee, .12f, light, 0xFFFFFFFF);
                BoneRender.tube(chitin, p, knee, joint, .1f, .08f, 8, light, 0xFFFFFFFF);
                BoneRender.ball(chitin, p, joint, .095f, light, 0xFFFFFFFF);
                Vector3f reach = new Vector3f(foot).sub(joint);
                float len = reach.length();
                if (len > .05f) {
                    BossMesh.horn(chitin, p, joint, reach.div(len), new Vector3f(0, -.08f, 0), len, .08f, 8, 6, 0xFFFFFFFF, 0xFFFF7080, light);
                }
                bloom(poseStack, buffer, view, foot, .45f + .4f * grow, RED, .55f + .3f * grow);
                glyph(poseStack, buffer, view, new Vector3f(knee).add(0, .22f, 0), .3f, seed + n * 5, BossMesh.glow(VIOLET, .85f));
                RitualMesh.shaft(BossMesh.light(buffer, BAND), p, eye, knee, joint, .05f, BossMesh.glow(VIOLET, .5f), FULL);
                RitualMesh.shaft(BossMesh.light(buffer, BAND), p, eye, joint, foot, .045f, BossMesh.glow(RED, .45f), FULL);
                // Violet smoke breathing out of the joints
                for (int s = 0; s < 2; s++) {
                    float ph = (age * .018f + BossMesh.hash(seed + n * 11 + s * 5)) % 1;
                    Vector3f from = s == 0 ? knee : new Vector3f(knee).lerp(foot, .6f);
                    puff(poseStack, buffer, view, new Vector3f(from).add(Mth.sin(ph * 6 + n) * .2f, ph * 1.4f, Mth.cos(ph * 5 + n) * .2f), .5f + ph * .9f, ph * 2,
                            .5f * Mth.sin(ph * Mth.PI), light);
                }
                // Small red lightning along the leg
                crackle(buffer, p, eye, new Vector3f(knee).lerp(foot, .5f), .35f, .35f, grow > .3f ? 2 : 1, .3f + .5f * grow, .05f + .05f * grow, RED,
                        .7f + .3f * Math.min(1, grow), tick * 8 + n);
            }
        }
        // Smoke round the body too, runes floating round it, lightning on it
        Vector3f body = new Vector3f(at).add(0, 1, 0);
        for (int s = 0; s < 6; s++) {
            float ph = (age * .015f + BossMesh.hash(seed + s * 23)) % 1;
            float a = s * Mth.TWO_PI / 6 + age * .01f;
            Vector3f from = new Vector3f(body).add(Mth.cos(a) * .45f, -.6f + ph * 2f, Mth.sin(a) * .45f);
            if (!inside || from.distance(eye) > 1) {
                puff(poseStack, buffer, view, from, .6f + ph, ph * 3, .4f * Mth.sin(ph * Mth.PI), light);
            }
        }
        for (int k = 0; k < 10; k++) {
            float a = k * Mth.TWO_PI / 10 + age * (k % 2 == 0 ? .025f : -.02f);
            float y = (k % 2 == 0 ? .5f : 1.5f) + .15f * Mth.sin(age * .07f + k);
            glyph(poseStack, buffer, view, new Vector3f(at).add(Mth.cos(a) * 1.15f, y, Mth.sin(a) * 1.15f), .38f, seed + k * 7,
                    BossMesh.glow(k % 3 == 0 ? VIOLET : RED, .85f));
        }
        if (!inside) {
            crackle(buffer, p, eye, body, .35f, .7f, 1 + (int) (2 * grow), .25f + .55f * grow, .04f + .06f * grow, RED, .8f, tick);
        }
    }

    // ---------------------------------------------------------------- Portal of Judgement

    private void portal(AlchemyRite e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float fade, int light) {
        Vector3f n = new Vector3f((float) e.aim().x, (float) e.aim().y, (float) e.aim().z);
        Vector3f u = e.onWall() ? new Vector3f(0, 1, 0).cross(n).normalize() : new Vector3f(1, 0, 0);
        Vector3f v = e.onWall() ? new Vector3f(0, 1, 0) : new Vector3f(0, 0, 1);
        float open = BossMesh.ramp(age, 0, 14);
        float r = e.getSize() * open;
        float gulp = 1 - BossMesh.ramp(e.sinceFlash(0), 0, 14);
        PoseStack.Pose p = poseStack.last();
        Vector3f c = new Vector3f(n).mul(.03f);
        // The hole into the void, the vortex turning in it
        BossMesh.annulus(BossMesh.see(buffer, FILL), p, c, u, v, 0, r, 40, 1, 0, 0, BossMesh.argb(0x050109, .95f * fade), BossMesh.argb(0x050109, .95f * fade),
                FULL, true);
        Vector3f c2 = new Vector3f(n).mul(.05f);
        BossMesh.annulus(BossMesh.light(buffer, VORTEX), p, c2, u, v, 0, r * .98f, 40, 1, age * .02f, 0, BossMesh.glow(VIOLET, (.25f + .5f * gulp) * fade),
                BossMesh.glow(VIOLET, (.8f + .4f * gulp) * fade), FULL, true);
        BossMesh.annulus(BossMesh.light(buffer, VORTEX), p, new Vector3f(n).mul(.06f), u, v, 0, r * .8f, 40, 1, -age * .03f + .3f, 0,
                BossMesh.glow(RED, .3f * gulp * fade), BossMesh.glow(DEEP, .5f * fade), FULL, true);
        // Its rim, and runes going round it
        BossMesh.annulus(BossMesh.light(buffer, BAND), p, c2, u, v, r * .96f, r * 1.12f, 48, 12, 0, 0, BossMesh.glow(VIOLET, .9f * fade),
                BossMesh.glow(VIOLET, .2f * fade), FULL, true);
        writing(buffer, p, new Vector3f(n).mul(.07f), u, v, r * 1.12f, r * 1.12f + .42f, 0, age * .004f, BossMesh.glow(RED, .9f * fade));
        int seed = e.getId();
        for (int k = 0; k < 10; k++) {
            float a = k * Mth.TWO_PI / 10 - age * .02f;
            Vector3f at = new Vector3f(u).mul(Mth.cos(a) * (r + .75f)).add(new Vector3f(v).mul(Mth.sin(a) * (r + .75f))).add(new Vector3f(n).mul(.35f + .15f
                    * Mth.sin(age * .1f + k)));
            glyph(poseStack, buffer, view, at, .42f, seed + k * 5, BossMesh.glow(k % 2 == 0 ? RED : VIOLET, .9f * fade));
        }
        // Smoke coming out of it, rising
        for (int s = 0; s < 9; s++) {
            float ph = (age * .02f + BossMesh.hash(seed + s * 31)) % 1;
            float a = BossMesh.hash(seed + s * 7) * Mth.TWO_PI;
            float d = r * .7f * BossMesh.hash(seed + s * 13);
            Vector3f at = new Vector3f(u).mul(Mth.cos(a) * d).add(new Vector3f(v).mul(Mth.sin(a) * d)).add(new Vector3f(n).mul(ph * 1.2f)).add(0, ph * 1.3f, 0);
            puff(poseStack, buffer, view, at, .7f + ph * 1.2f, ph * 2 + s, .55f * Mth.sin(ph * Mth.PI) * fade, light);
        }
        // Small violet lightning round it
        int tick = (int) (age / 2);
        for (int k = 0; k < 4; k++) {
            float a = BossMesh.hash(tick * 7 + k * 3 + seed) * Mth.TWO_PI;
            Vector3f from = new Vector3f(u).mul(Mth.cos(a) * r).add(new Vector3f(v).mul(Mth.sin(a) * r)).add(new Vector3f(n).mul(.1f));
            Vector3f to = new Vector3f(u).mul(Mth.cos(a + .5f) * (r + .7f)).add(new Vector3f(v).mul(Mth.sin(a + .5f) * (r + .7f))).add(new Vector3f(n).mul(.4f));
            bolt(buffer, p, view.eye(), from, to, .07f, BossMesh.mix(VIOLET, 0xD9B0FF, .4f), .9f * fade, tick * 13 + k);
        }
        if (gulp > 0) {
            bloom(poseStack, buffer, view, new Vector3f(n).mul(.4f), r * 3, VIOLET, .7f * gulp);
        }
    }

    // ---------------------------------------------------------------- Philosopher's Stone

    /** The sphere: violet glass with rune-stones turning in it, red lightning in it as strong as {@code fury}. */
    private void sphere(AlchemyRite e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f c, float r, float fury, float age, int light) {
        PoseStack.Pose p = poseStack.last();
        int seed = e.getId();
        // The stones first (they are seen through the glass)
        for (int k = 0; k < 9; k++) {
            float a = BossMesh.hash(seed + k * 7) * Mth.TWO_PI + age * (.05f + .04f * BossMesh.hash(seed + k));
            float b = (BossMesh.hash(seed + k * 11) - .5f) * 2.4f;
            float d = r * (.3f + .35f * BossMesh.hash(seed + k * 3));
            Vector3f at = new Vector3f(c).add(Mth.cos(a) * Mth.cos(b) * d, Mth.sin(b) * d, Mth.sin(a) * Mth.cos(b) * d);
            cube(poseStack, buffer, light, at, r * (.2f + .08f * BossMesh.hash(seed + k * 5)), age * .04f, seed + k);
            glyph(poseStack, buffer, view, at, r * .32f, seed + k * 3, BossMesh.glow(k % 3 == 0 ? RED : VIOLET, .9f));
        }
        BossMesh.sphere(BossMesh.see(buffer, FILL), p, c, r, 12, 20, 0, 0, 1, BossMesh.argb(0x3A0A5A, .38f), FULL);
        BossMesh.sphere(BossMesh.light(buffer, DOME), p, c, r * 1.01f, 12, 20, age * .01f, 0, 1, BossMesh.glow(VIOLET, .7f + .3f * fury), FULL);
        band(buffer, p, c, r * 1.03f, -.3f, .3f, 2, -age * .012f, BossMesh.glow(RED, .35f + .5f * fury));
        bloom(poseStack, buffer, view, c, r * 3.2f, BossMesh.mix(VIOLET, RED, fury * .6f), .45f + .35f * fury);
        int tick = (int) (age / 2);
        int count = 1 + (int) (fury * 9);
        crackle(buffer, p, view.eye(), c, r * .8f, r * .8f, count, r * (.7f + 1.6f * fury), .04f + .08f * fury, RED, .6f + .4f * fury, tick + seed * 3);
    }

    private void charge(AlchemyRite e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, int light) {
        float full = Math.max(1, e.getLife() - 20);
        float k = Mth.clamp(e.held(pt) / full, 0, 1);
        sphere(e, poseStack, buffer, view, new Vector3f(), .18f + .4f * k, k * k, age, light);
    }

    private void stone(AlchemyRite e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, int light) {
        sphere(e, poseStack, buffer, view, new Vector3f(), .6f, 1, age, light);
        Vector3f back = new Vector3f((float) -e.aim().x, (float) -e.aim().y, (float) -e.aim().z);
        RitualMesh.shaft(BossMesh.light(buffer, BAND), poseStack.last(), view.eye(), new Vector3f(), new Vector3f(back).mul(3), .7f,
                BossMesh.glow(VIOLET, .45f), FULL);
        for (int s = 0; s < 5; s++) {
            float ph = (age * .1f + s * .2f) % 1;
            puff(poseStack, buffer, view, new Vector3f(back).mul(ph * 2.5f), .5f + ph, ph * 4 + s, .45f * (1 - ph), light);
        }
    }

    private void hold(AlchemyRite e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt) {
        Entity t = e.target();
        if (t == null) {
            return;
        }
        Vector3f at = rel(e, t, pt, 0);
        float h = t.getBbHeight(), w = Math.max(.4f, t.getBbWidth());
        boolean fierce = e.paralysing(pt);
        float k = fierce ? 1 : .45f;
        float struck = 1 - BossMesh.ramp(e.sinceFlash(pt), 0, 8);
        Vector3f mid = new Vector3f(at).add(0, h * .5f, 0);
        PoseStack.Pose p = poseStack.last();
        int tick = (int) (age / 2);
        crackle(buffer, p, view.eye(), mid, w * .7f, h * .55f, fierce ? 7 : 3, fierce ? .9f : .5f, fierce ? .09f : .05f, RED, k + .5f * struck, tick + e.getId());
        if (fierce) {
            // Bolts down to the ground round them, a ring of red runes turning at their waist
            for (int i = 0; i < 3; i++) {
                float a = BossMesh.hash(tick * 3 + i) * Mth.TWO_PI;
                bolt(buffer, p, view.eye(), new Vector3f(mid).add(0, h * .3f, 0), new Vector3f(at).add(Mth.cos(a) * w * 1.6f, .02f, Mth.sin(a) * w * 1.6f),
                        .08f, RED, .9f, tick * 5 + i);
            }
            for (int i = 0; i < 6; i++) {
                float a = i * Mth.TWO_PI / 6 + age * .08f;
                glyph(poseStack, buffer, view, new Vector3f(at).add(Mth.cos(a) * w * 1.3f, h * .55f, Mth.sin(a) * w * 1.3f), .35f, e.getId() + i,
                        BossMesh.glow(RED, .9f));
            }
            circle(poseStack, buffer, RuneRender.RING_GLOW, at, w * 3, age * .05f, BossMesh.glow(RED, .6f));
        }
        bloom(poseStack, buffer, view, mid, h * 1.4f, RED, (fierce ? .35f : .15f) + .4f * struck);
    }

    // ---------------------------------------------------------------- bursts

    private void burst(AlchemyRite e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age) {
        float t = Mth.clamp(age / e.getLife(), 0, 1);
        float k = 1 - t;
        float r = e.getSize();
        int state = e.state();
        int rgb = state == 1 ? 0xE0C8FF : state == 2 ? VIOLET : RED;
        circle(poseStack, buffer, RuneRender.RING_GLOW, new Vector3f(), r * 2.2f * (.3f + t), age * .05f, BossMesh.glow(rgb, k));
        circle(poseStack, buffer, ALCHEMY, new Vector3f(), r * 1.6f * (.3f + .7f * t), -age * .03f, BossMesh.glow(state == 1 ? VIOLET : RED, k));
        bloom(poseStack, buffer, view, new Vector3f(0, .8f, 0), r * (1.5f + t * 2), rgb, k * .9f);
        int seed = e.getId();
        for (int i = 0; i < 14; i++) {
            float a = BossMesh.hash(seed + i * 3) * Mth.TWO_PI;
            float d = r * t * (.6f + .5f * BossMesh.hash(seed + i * 5));
            float y = state == 1 ? t * 3 * BossMesh.hash(seed + i) + .3f : .5f + t * 1.2f * BossMesh.hash(seed + i * 7);
            glyph(poseStack, buffer, view, new Vector3f(Mth.cos(a) * d, y, Mth.sin(a) * d), .45f, seed + i, BossMesh.glow(i % 2 == 0 ? rgb : VIOLET, k));
        }
        if (state == 0) {
            crackle(buffer, poseStack.last(), view.eye(), new Vector3f(0, .8f, 0), r * .5f, 1, 6, r * .5f, .1f, RED, k, (int) (age / 2) + seed);
        }
    }

    @Override
    public boolean shouldRender(AlchemyRite e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(AlchemyRite e) {
        return RuneRender.GLOW;
    }
}
