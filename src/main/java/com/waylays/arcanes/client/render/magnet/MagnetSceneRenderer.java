package com.waylays.arcanes.client.render.magnet;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.WaterViews;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.steam.SteamArms;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.magnet.MagnetScene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

import static com.waylays.arcanes.client.render.magnet.Field.EMBER;
import static com.waylays.arcanes.client.render.magnet.Field.FULL;
import static com.waylays.arcanes.client.render.magnet.Field.PALE;
import static com.waylays.arcanes.client.render.magnet.Field.RED;
import static com.waylays.arcanes.client.render.magnet.Field.v;

/** Draws Magnetomancy at work ({@link MagnetScene}). The armour itself is drawn on its bearer: see {@link IronArmorLayer}. */
public class MagnetSceneRenderer extends EntityRenderer<MagnetScene> {
    public MagnetSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(MagnetScene e) {
        return Iron.PLATE.texture();
    }

    @Override
    public boolean shouldRender(MagnetScene e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    private static float ramp(float x, float a, float b) {
        return BossMesh.ramp(x, a, b);
    }

    private static float hash(int seed) {
        return BossMesh.hash(seed);
    }

    /** Tumbling, each its own way. */
    private static Quaternionf tumble(int seed, float age, float speed) {
        return new Quaternionf().rotationXYZ(hash(seed) * 6 + age * speed * (.6f + hash(seed + 1)), hash(seed + 2) * 6 + age * speed * (.6f + hash(seed + 3)), hash(seed + 4) * 6);
    }

    /** Turned so that what lay along Z lies along {@code way}. */
    private static Quaternionf along(Vector3f way) {
        float l = Math.max(1.0E-4f, way.length());
        return new Quaternionf().rotationY((float) Mth.atan2(way.x, way.z)).rotateX((float) -Math.asin(Mth.clamp(way.y / l, -1, 1)));
    }

    @Override
    public void render(MagnetScene e, float entityYaw, float pt, PoseStack ps, MultiBufferSource out, int light) {
        SceneBuffers b = SceneBuffers.begin();
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, pt);
        float age = e.age(pt);
        Vec3 origin = e.getPosition(pt);
        LivingEntity caster = e.caster();
        switch (e.getKind()) {
            case PULL -> {
                if (caster != null) {
                    pull(e, caster, ps, b, view, origin, age, pt);
                }
            }
            case PUSH -> push(e, ps, b, view, age, light);
            case ORBIT -> {
                if (caster != null) {
                    orbit(e, caster, ps, b, view, origin, age, pt, light);
                }
            }
            case SHRAPNEL -> shrapnel(e, caster, ps, b, view, origin, age, pt, light);
            case ARMOR -> {
                if (caster != null) {
                    armor(e, caster, ps, b, view, origin, age, pt, light);
                }
            }
            case CHAINS -> chains(e, caster, ps, b, view, origin, age, pt, light);
            case WALL -> wall(e, ps, b, view, origin, age, pt);
            case FLIGHT -> {
                if (caster != null) {
                    flight(e, caster, ps, b, view, age, pt, light);
                }
            }
        }
        b.flush(out);
        super.render(e, entityYaw, pt, ps, out, light);
    }

    // ---------------------------------------------------------------- Magnetic Pull, Repulsion

    private static void pull(MagnetScene e, LivingEntity caster, PoseStack ps, SceneBuffers b, WaterMesh.View view, Vec3 origin, float age, float pt) {
        float k = ramp(age, 0, 5) * (1 - ramp(age, MagnetScene.PULL_TIME - 10, MagnetScene.PULL_TIME));
        boolean own = SteamArms.firstPerson(caster);
        Vector3f hand = SteamArms.hand(caster, pt).subtract(origin).toVector3f();
        float low = -caster.getBbHeight() * .58f + .04f;
        Field.filings(ps, b, low, 9 * (.6f + .4f * ramp(age, 0, 9)), -caster.getYRot() * Mth.DEG_TO_RAD, k * .8f);
        // The loops, wide of the caster's own eyes
        Field.dipole(ps, b, view.eye(), v(0, 0, 0), v(0, 1, 0), own ? 3.4f : 2.5f, 8, own ? 1 : 2, age * .05f, k * (own ? .6f : .85f), -age, RED);
        for (Entity thing : e.drawn) {
            if (!thing.isRemoved()) {
                Vector3f at = thing.getPosition(pt).add(0, thing.getBbHeight() * .5, 0).subtract(origin).toVector3f();
                Field.hold(ps, b, view.eye(), at, hand, thing instanceof LivingEntity ? 5 : 3, .25f + thing.getBbWidth() * .4f, k, age, thing.getId());
                Field.mote(ps, b, view, at, .5f + thing.getBbWidth() * .5f, RED, k * .4f);
            }
        }
        // Rings closing on the hand
        for (int i = 0; i < 3; i++) {
            float t = Mth.frac(age / 14 + i / 3f);
            Vector3f way = caster.getViewVector(pt).toVector3f();
            Field.ring(ps, b, view.eye(), new Vector3f(hand).add(new Vector3f(way).mul((1 - t) * 3.2f)), way, .15f + (1 - t) * 1.5f, .02f, k * t * .8f, age, RED);
        }
        Field.mote(ps, b, view, hand, .7f + .12f * Mth.sin(age * .7f), EMBER, k * .8f);
    }

    private static void push(MagnetScene e, PoseStack ps, SceneBuffers b, WaterMesh.View view, float age, int light) {
        Vector3f aim = e.aim().toVector3f();
        // Three waves, one after another, widening as they go
        for (int i = 0; i < 4; i++) {
            float t = (age - i * 1.6f) / 9;
            if (t > 0 && t < 1) {
                float far = 1 - (1 - t) * (1 - t), d = far * MagnetScene.PUSH_RANGE * .8f;
                float k = (1 - t) * (1 - .15f * i);
                Field.ring(ps, b, view.eye(), new Vector3f(aim).mul(.8f + d), aim, .5f + d * .5f, .05f * (1 - .5f * t), k, age, i == 0 ? EMBER : RED);
                Field.ring(ps, b, view.eye(), new Vector3f(aim).mul(.6f + d * .92f), aim, .3f + d * .34f, .03f, k * .7f, age + 3, RED);
            }
        }
        float hot = 1 - ramp(age, 0, 7);
        Vector3f u = BossMesh.across(aim), w = new Vector3f(aim).cross(u);
        if (hot > 0) {
            BossMesh.plate(BossMesh.light(b, Iron.tex("filings")), ps.last(), new Vector3f(aim).mul(1 + age * .5f), u, w, 2.4f + age * .9f, BossMesh.glow(EMBER, hot * .9f), FULL);
            Field.mote(ps, b, view, new Vector3f(aim).mul(.9f), 2.2f * hot + .3f, EMBER, hot);
        }
        // Filings and small scrap carried off
        for (int i = 0; i < 34; i++) {
            float t = age / (12 + 8 * hash(e.seed() + i));
            if (t >= 1) {
                continue;
            }
            float a = hash(e.seed() + i * 3) * 6.28f, r = .62f * Mth.sqrt(hash(e.seed() + i * 5)), far = 1 - (1 - t) * (1 - t), d = .8f + far * (6 + 7 * hash(e.seed() + i * 7));
            Vector3f way = new Vector3f(aim).add(new Vector3f(u).mul(Mth.cos(a) * r)).add(new Vector3f(w).mul(Mth.sin(a) * r)).normalize(), at = new Vector3f(way).mul(d);
            if (i % 3 == 0) {
                ps.pushPose();
                ps.translate(at.x, at.y, at.z);
                ps.mulPose(tumble(e.seed() + i, age, .5f));
                Iron.draw(Iron.scrap(i / 3), ps, b, .7f * (1 - t * t), light);
                ps.popPose();
            } else {
                Field.trail(ps, b, view.eye(), new Vector3f[]{at, new Vector3f(way).mul(d - .5f * (1 - t)), new Vector3f(way).mul(d - 1.1f * (1 - t))}, .03f, 1 - t, EMBER);
            }
        }
    }

    // ---------------------------------------------------------------- Iron Orbit, Shrapnel

    private static void orbit(MagnetScene e, LivingEntity caster, PoseStack ps, SceneBuffers b, WaterMesh.View view, Vec3 origin, float age, float pt, int light) {
        Vec3 heart = MagnetScene.heart(caster, pt);
        float gone = 1 - ramp(age, e.getLife() - 8, e.getLife()), came = ramp(age, 0, 8), out = MagnetScene.thrown(e.sinceAct(pt));
        boolean own = SteamArms.firstPerson(caster);
        Vector3f mid = heart.subtract(origin).toVector3f();
        Field.ring(ps, b, view.eye(), new Vector3f(mid).add(0, own ? -.55f : 0, 0), v(0, 1, 0), MagnetScene.ORBIT_R, .018f, came * gone * (1 - out) * (own ? .3f : .5f), age, RED);
        if (!own) {
            Field.dipole(ps, b, view.eye(), mid, v(0, 1, 0), 1.5f, 6, 1, -age * .04f, came * gone * .35f, age, RED);
        }
        int n = e.many();
        for (int i = 0; i < n; i++) {
            Vector3f[] past = new Vector3f[9];
            for (int j = 0; j < past.length; j++) {
                past[j] = e.piece(i, heart, pt - j * (out > 0 ? .55f : .8f)).subtract(origin).toVector3f();
            }
            Field.trail(ps, b, view.eye(), past, .05f + .05f * out, gone * (.45f + .55f * out), out > 0 ? EMBER : RED);
            ItemStack stack = e.orbiting(i);
            ps.pushPose();
            ps.translate(past[0].x, past[0].y, past[0].z);
            if (out > .02f) {
                Field.mote(ps, b, view, v(0, 0, 0), .7f, EMBER, out * .5f);
            }
            ps.mulPose(tumble(e.seed() + i * 9, age, .07f + .25f * out));
            if (stack.isEmpty()) {
                Iron.draw(Iron.scrap(e.seed() + i), ps, b, 1.55f * gone, light);
            } else {
                ps.scale(.85f * gone, .85f * gone, .85f * gone);
                Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, ps, b, e.level(), i);
            }
            ps.popPose();
        }
        if (out > .9f) {
            // Where they churn
            Vector3f at = e.end().subtract(origin).toVector3f();
            Field.ring(ps, b, view.eye(), at, v(0, 1, 0), 1.05f, .04f, .9f, age * 2, EMBER);
            Field.mote(ps, b, view, at, 1.6f, RED, .5f);
        }
    }

    private static void shrapnel(MagnetScene e, LivingEntity caster, PoseStack ps, SceneBuffers b, WaterMesh.View view, Vec3 origin, float age, float pt, int light) {
        Vec3 home = caster != null ? MagnetScene.heart(caster, pt) : origin;
        boolean back = e.ending();
        float left = back ? 1 : 1 - ramp(age, e.getLife() - 10, e.getLife()), flash = 1 - ramp(age, 0, 5);
        Vector3f aim = e.aim().toVector3f();
        if (flash > 0) {
            Field.mote(ps, b, view, new Vector3f(aim).mul(.3f), 1.6f * flash + .4f, EMBER, flash);
            Field.ring(ps, b, view.eye(), new Vector3f(aim).mul(.4f + age * .5f), aim, .25f + age * .16f, .05f, flash, age, EMBER);
            Field.ring(ps, b, view.eye(), new Vector3f(aim).mul(.2f + age * .3f), aim, .15f + age * .1f, .03f, flash, age, RED);
        }
        float[] stops = e.stops();
        for (int i = 0; i < stops.length; i++) {
            Vec3 now = e.shardAt(i, home, pt), before = e.shardAt(i, home, pt - .9f);
            if (now == null) {
                continue;
            }
            Vector3f at = now.subtract(origin).toVector3f();
            Vector3f way = back && before != null && before.distanceToSqr(now) > 1.0E-4 ? now.subtract(before).toVector3f().normalize() : e.shard(i).toVector3f();
            boolean flying = before != null && before.distanceToSqr(now) > 1.0E-4;
            float size = (1.1f + .9f * hash(e.seed() + i * 13)) * left;
            if (flying) {
                float l = back ? 1.1f : 1.7f;
                Field.trail(ps, b, view.eye(), new Vector3f[]{at, new Vector3f(at).sub(new Vector3f(way).mul(l * .5f)), new Vector3f(at).sub(new Vector3f(way).mul(l))}, .035f, .9f, back ? RED : EMBER);
            } else if (stops[i] < MagnetScene.SHARD_RANGE * .79f || age * MagnetScene.SHARD_SPEED < MagnetScene.SHARD_RANGE) {
                // Waiting where it struck, glowing faintly: it can be called back
                Field.mote(ps, b, view, at, .28f, RED, left * (.35f + .2f * Mth.sin(age * .25f + i)));
            }
            ps.pushPose();
            ps.translate(at.x, at.y, at.z);
            ps.mulPose(along(way));
            ps.mulPose(Axis.ZP.rotation(hash(e.seed() + i) * 6 + (flying ? age * .9f : 0)));
            Iron.draw(Iron.splinter(i), ps, b, size, light);
            ps.popPose();
        }
    }

    // ---------------------------------------------------------------- Iron Assembly, Magnetic Chains

    private static void armor(MagnetScene e, LivingEntity caster, PoseStack ps, SceneBuffers b, WaterMesh.View view, Vec3 origin, float age, float pt, int light) {
        Vector3f heart = MagnetScene.heart(caster, pt).subtract(origin).toVector3f();
        boolean own = SteamArms.firstPerson(caster);
        float since = e.sinceEnding(pt);
        if (since < 0) {
            float k = ramp(age, 0, 5) * (1 - ramp(age, 26, 38));
            Field.filings(ps, b, .04f, 6, age * .02f, k * .8f);
            Field.dipole(ps, b, view.eye(), heart, v(0, 1, 0), own ? 2.6f : 1.9f, 8, 1, age * .07f, k * .8f, -age, RED);
            // The plates on their way, from the ground about them
            for (int i = 0; i < 16; i++) {
                float t = (age - i * 1.35f) / 8;
                if (t <= 0 || t >= 1) {
                    continue;
                }
                float a = i * 2.4f + hash(e.seed() + i), r = 2.8f * (1 - t * t), y = (.05f + 1.4f * t) * (1 - .4f * hash(e.seed() + i * 3));
                Vector3f at = v(Mth.cos(a + t) * r, y + Mth.sin(t * Mth.PI) * .7f, Mth.sin(a + t) * r);
                ps.pushPose();
                ps.translate(at.x, at.y, at.z);
                Field.mote(ps, b, view, v(0, 0, 0), .5f, RED, .5f);
                ps.mulPose(tumble(e.seed() + i, age, .5f));
                Iron.draw(Iron.plate(i), ps, b, .9f - .45f * t, light);
                ps.popPose();
            }
            return;
        }
        // Sent flying
        float t = since / MagnetScene.ARMOR_BURST, far = 1 - (1 - t) * (1 - t), k = 1 - t;
        for (int i = 0; i < 26; i++) {
            float a = i * 2.399963f, up = .9f - 1.5f * (i + .5f) / 26, flat = Mth.sqrt(Math.max(0, 1 - up * up * .7f));
            Vector3f way = v(Mth.cos(a) * flat, up * .7f, Mth.sin(a) * flat), at = new Vector3f(heart).add(new Vector3f(way).mul(.35f + far * MagnetScene.ARMOR_BURST_R)).sub(0, t * t * .8f, 0);
            Field.trail(ps, b, view.eye(), new Vector3f[]{at, new Vector3f(at).sub(new Vector3f(way).mul(.6f * k)), new Vector3f(at).sub(new Vector3f(way).mul(1.3f * k))}, .05f, k, EMBER);
            ps.pushPose();
            ps.translate(at.x, at.y, at.z);
            ps.mulPose(tumble(e.seed() + i, since, .9f));
            Iron.draw(Iron.plate(i), ps, b, .85f * (1 - t * t * t), light);
            ps.popPose();
        }
        for (int i = 0; i < 3; i++) {
            Field.ring(ps, b, view.eye(), new Vector3f(heart).add(0, (i - 1) * .45f, 0), v(0, 1, 0), .4f + far * MagnetScene.ARMOR_BURST_R * (.95f - .12f * i), .06f, k, age, i == 1 ? EMBER : RED);
        }
        Field.mote(ps, b, view, heart, 2.6f * k, EMBER, k * .8f);
    }

    private static void chains(MagnetScene e, LivingEntity caster, PoseStack ps, SceneBuffers b, WaterMesh.View view, Vec3 origin, float age, float pt, int light) {
        LivingEntity foe = e.target();
        if (foe == null) {
            return;
        }
        Vec3 feet = foe.getPosition(pt);
        float r = foe.getBbWidth() * .5f + .1f, tall = foe.getBbHeight(), grow = ramp(age, 0, MagnetScene.CHAINS_CLOSE + 2);
        float haul = e.sinceEnding(pt) < 0 ? 0 : ramp(e.sinceEnding(pt), 0, 5), gone = e.sinceEnding(pt) < 0 ? ramp(age, e.getLife() - 6, e.getLife()) : ramp(e.sinceEnding(pt), MagnetScene.CHAINS_HAUL - 4, MagnetScene.CHAINS_HAUL);
        Vec3 hand = caster != null ? SteamArms.hand(caster, pt) : feet;
        float tight = .92f - .12f * Mth.clamp((age - MagnetScene.CHAINS_CLOSE) / 4, 0, 1);
        for (int i = 0; i < MagnetScene.CHAINS; i++) {
            Vec3 foot = e.anchor(i);
            Vector3f ground = foot.subtract(origin).toVector3f(), from = foot.lerp(hand, haul).subtract(origin).toVector3f();
            float a = (float) Mth.atan2(foot.z - feet.z, foot.x - feet.x), h = tall * (.28f + .13f * i);
            // From the stake up to the body, then more than half round it, climbing a little
            int up = 14, round = 16;
            Vector3f[] path = new Vector3f[up + round + 1];
            Vector3f body = feet.subtract(origin).toVector3f(), touch = new Vector3f(body).add(Mth.cos(a) * r * tight * 1.1f, h, Mth.sin(a) * r * tight * 1.1f);
            for (int j = 0; j <= up; j++) {
                float t = j / (float) up;
                path[j] = new Vector3f(from).lerp(touch, t).add(0, Mth.sin(t * Mth.PI) * (.45f * (1 - grow) - .1f) * (1 - haul), 0);
            }
            for (int j = 1; j <= round; j++) {
                float t = j / (float) round, b0 = a + (i % 2 == 0 ? 1 : -1) * t * 4.2f;
                path[up + j] = new Vector3f(body).add(Mth.cos(b0) * r * tight * 1.1f, h + t * .16f * tall * (i % 2 == 0 ? 1 : -.6f), Mth.sin(b0) * r * tight * 1.1f);
            }
            links(ps, b, path, grow, 1 - gone, light);
            Field.line(ps, b, view.eye(), path, .02f, grow * (1 - gone) * (.35f + .5f * haul), haul > 0 ? -age * 2 : age, i * 1.7f, haul > 0 ? EMBER : RED, true);
            if (haul < .5f) {
                ps.pushPose();
                ps.translate(ground.x, ground.y + .32f * Math.min(1, age / 3) - .32f - .4f * gone, ground.z);
                Iron.draw(Iron.stake(), ps, b, 1, light);
                ps.popPose();
                BossMesh.pool(BossMesh.light(b, BossMesh.MOTE), ps.last(), ground.x, ground.y + .03f, ground.z, 1.5f, 0, BossMesh.glow(RED, .7f * (1 - gone)), FULL);
            }
        }
        float hot = e.sinceEnding(pt) >= 0 ? 1 - ramp(e.sinceEnding(pt), 0, 7) : Mth.clamp(1 - Math.abs(age - MagnetScene.CHAINS_CLOSE - 1) / 4, 0, 1);
        Field.mote(ps, b, view, feet.add(0, tall * .5, 0).subtract(origin).toVector3f(), (1.2f + tall * .6f) * hot, EMBER, hot * .7f);
    }

    /** Links of chain laid along {@code path}, as far as {@code grow} of it, {@code size} of their size. */
    private static void links(PoseStack ps, SceneBuffers b, Vector3f[] path, float grow, float size, int light) {
        float all = 0;
        for (int i = 1; i < path.length; i++) {
            all += path[i].distance(path[i - 1]);
        }
        float end = all * grow, at = Iron.LINK * .5f, done = 0;
        int n = 0;
        for (int i = 1; i < path.length && size > .02f; i++) {
            float l = path[i].distance(path[i - 1]);
            Vector3f way = new Vector3f(path[i]).sub(path[i - 1]).div(Math.max(1.0E-4f, l));
            while (at <= done + l && at <= end && n < 60) {
                Vector3f p = new Vector3f(path[i - 1]).lerp(path[i], (at - done) / l);
                ps.pushPose();
                ps.translate(p.x, p.y, p.z);
                ps.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), way));
                ps.mulPose(Axis.YP.rotation(n % 2 == 0 ? 0 : Mth.HALF_PI));
                Iron.draw(Iron.link(), ps, b, size, light);
                ps.popPose();
                at += Iron.LINK;
                n++;
            }
            done += l;
        }
    }

    // ---------------------------------------------------------------- Iron Wall

    private static void wall(MagnetScene e, PoseStack ps, SceneBuffers b, WaterMesh.View view, Vec3 origin, float age, float pt) {
        List<BlockPos> plates = e.plates();
        Vec3 aim = e.aim();
        boolean thrown = e.ending();
        float far = e.gone(pt), turn = Math.abs(aim.x) > .5 ? Mth.HALF_PI : 0;
        for (int i = 0; i < plates.size(); i++) {
            Vec3 place = Vec3.atCenterOf(plates.get(i));
            float t = (age - MagnetScene.lands(i) + 8) / 8, hot = thrown ? 0 : Mth.clamp(1 - (age - MagnetScene.lands(i)) / 7, 0, 1) * (t >= 1 ? 1 : 0);
            Vector3f at = place.subtract(origin).toVector3f();
            if (hot > 0) {
                // It has just shut: hot at its edges
                Vector3f side = v(Mth.cos(turn), 0, Mth.sin(turn));
                BossMesh.plate(BossMesh.light(b, BossMesh.MOTE), ps.last(), at, side, v(0, 1, 0), 2.1f, BossMesh.glow(EMBER, hot * .6f), FULL);
            }
            if (!thrown && (t <= 0 || t >= 1.25f)) {
                continue;
            }
            int light = LevelRenderer.getLightColor(e.level(), BlockPos.containing(place.add(aim.scale(far))));
            ps.pushPose();
            if (thrown) {
                float shake = .02f * Mth.sin(age * 2 + i);
                at.add(aim.scale(far).toVector3f()).add(0, shake, 0);
                ps.translate(at.x, at.y, at.z);
                ps.mulPose(Axis.YP.rotation(turn));
                ps.mulPose(Axis.XP.rotation(shake));
            } else {
                float k = Mth.clamp(t, 0, 1), left = (1 - k) * (1 - k), a = hash(e.seed() + i * 3) * 6.28f, d = 3 + 4 * hash(e.seed() + i * 5);
                at.add(v(Mth.cos(a) * d * left, (3.5f * hash(e.seed() + i * 7) - .8f) * left, Mth.sin(a) * d * left));
                ps.translate(at.x, at.y, at.z);
                Field.mote(ps, b, view, v(0, 0, 0), .9f, RED, (1 - k) * .6f);
                ps.mulPose(new Quaternionf().slerp(tumble(e.seed() + i, age, .4f), Math.min(1, left * 1.6f)));
                ps.mulPose(Axis.YP.rotation(turn));
                float size = .55f + .45f * k;
                ps.scale(size, size, size);
            }
            Iron.wall().draw(ps, b, light);
            ps.popPose();
            if (thrown && i % 2 == 0) {
                Vector3f way = aim.toVector3f();
                Field.trail(ps, b, view.eye(), new Vector3f[]{new Vector3f(at).sub(new Vector3f(way).mul(.25f)), new Vector3f(at).sub(new Vector3f(way).mul(1.2f)), new Vector3f(at).sub(new Vector3f(way).mul(2.4f))}, .06f, .8f, i % 4 == 0 ? EMBER : RED);
            }
        }
        // The lines that hold it, along its foot
        float k = thrown ? 0 : ramp(age, 0, 6) * (1 - ramp(age, MagnetScene.lands(plates.size()) + 4, MagnetScene.lands(plates.size()) + 24));
        Field.filings(ps, b, .05f, 8, turn, k * .8f);
    }

    // ---------------------------------------------------------------- Magnetic Flight

    private static void flight(MagnetScene e, LivingEntity caster, PoseStack ps, SceneBuffers b, WaterMesh.View view, float age, float pt, int light) {
        boolean own = SteamArms.firstPerson(caster);
        float k = ramp(age, 0, 10) * (e.ending() ? 1 - ramp(e.sinceEnding(pt), 0, MagnetScene.FLIGHT_END) : 1), tall = caster.getBbHeight();
        if (k <= .01f) {
            return;
        }
        Vector3f mid = v(0, tall * .5, 0);
        Field.dipole(ps, b, view.eye(), mid, v(0, 1, 0), own ? 2.8f : 1.7f, own ? 6 : 8, own ? 1 : 2, age * .04f, k * (own ? .3f : .6f), age, RED);
        // Rings under the feet that bear them up
        for (int i = 0; i < 3; i++) {
            float t = Mth.frac(age / 22 + i / 3f);
            Field.ring(ps, b, view.eye(), v(0, .05 - t * 1.5, 0), v(0, 1, 0), .35f + t * .8f, .03f, k * (1 - t) * .9f, age, i == 0 ? EMBER : RED);
        }
        // Scrap close about the feet, girders further out
        for (int i = 0; i < 11; i++) {
            float a = age * (.09f + .02f * hash(e.seed() + i)) + i * Mth.TWO_PI / 11, r = 1.05f + .35f * hash(e.seed() + i * 3), y = -.15f + .3f * Mth.sin(age * .07f + i * 1.9f) - .25f * hash(e.seed() + i * 5);
            ps.pushPose();
            ps.translate(Mth.cos(a) * r, y - (1 - k) * 1.2f, Mth.sin(a) * r);
            ps.mulPose(tumble(e.seed() + i * 7, age, .06f));
            Iron.draw(i % 3 == 0 ? Iron.plate(i) : Iron.scrap(i), ps, b, (i % 3 == 0 ? .7f : 1.1f) * k, light);
            ps.popPose();
        }
        for (int i = 0; i < 4; i++) {
            float a = -age * .035f + i * Mth.HALF_PI + .4f * hash(e.seed() + i * 11), r = 2.5f + .5f * hash(e.seed() + i * 13), y = tall * (own ? .1f : .35f) + .5f * Mth.sin(age * .045f + i * 1.7f) + (i % 2 == 0 ? .35f : -.45f);
            ps.pushPose();
            ps.translate(Mth.cos(a) * r, y - (1 - k) * 2, Mth.sin(a) * r);
            ps.mulPose(Axis.YP.rotation(-a));
            ps.mulPose(new Quaternionf().rotationXYZ(1.2f + .3f * Mth.sin(age * .03f + i), .4f * i, .5f * Mth.sin(age * .025f + i * 2)));
            Iron.draw(Iron.girder(), ps, b, .62f * k, light);
            ps.popPose();
        }
        // Thrown on: rings left behind
        float since = e.sinceAct(pt);
        if (since >= 0 && since < 12) {
            Vector3f way = e.aim().toVector3f(), rear = new Vector3f(way).negate();
            float t = since / 12;
            for (int i = 0; i < 4; i++) {
                Field.ring(ps, b, view.eye(), new Vector3f(mid).add(new Vector3f(rear).mul(.5f + (1.4f + i * 1.1f) * (.4f + t * 2))), way, .4f + .3f * i + t * .9f, .05f, (1 - t) * (1 - .16f * i), age, i % 2 == 0 ? EMBER : RED);
            }
            Field.mote(ps, b, view, new Vector3f(mid).add(new Vector3f(rear).mul(.8f)), 2 * (1 - t), EMBER, (1 - t) * (own ? .3f : .8f));
        }
        Field.mote(ps, b, view, v(0, .02, 0), 1.1f, PALE, k * .18f);
    }
}
