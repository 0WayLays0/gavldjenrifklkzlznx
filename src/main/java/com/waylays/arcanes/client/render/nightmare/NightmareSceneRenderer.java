package com.waylays.arcanes.client.render.nightmare;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.client.render.ElementFx;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.WaterViews;
import com.waylays.arcanes.client.render.steam.SteamArms;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.nightmare.NightmareScene;
import com.waylays.arcanes.entity.nightmare.SketchForm;
import com.waylays.arcanes.spells.SpellUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

import static com.waylays.arcanes.client.render.nightmare.NightmareMesh.ramp;
import static com.waylays.arcanes.client.render.nightmare.NightmareMesh.v;

/** Draws Nightmare at work ({@link NightmareScene}): works out what {@link NightmareArt} is to draw. The forearms' blades are drawn on the arms: see {@link FangLayer}. */
public class NightmareSceneRenderer extends EntityRenderer<NightmareScene> {
    public NightmareSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(NightmareScene e) {
        return NightmareArt.SIGILS;
    }

    @Override
    public boolean shouldRender(NightmareScene e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    /** From X towards Z (radians). */
    private static float angle(Vec3 way) {
        return (float) Mth.atan2(way.z, way.x);
    }

    /** Whether this client's own player is one the dream has hold of. */
    static boolean dreams(NightmareScene e, @Nullable Player me) {
        return me != null && e.getKind() == NightmareScene.Kind.DREAM && e.caster() != me && !me.isSpectator() && me == Minecraft.getInstance().getCameraEntity()
                && me.position().distanceTo(e.position()) < e.size() && !SpellUtil.isAlly(e.caster(), me);
    }

    /** How much they believe it now. */
    static float believed(NightmareScene e, Player me, float pt) {
        if (e.enteredAt < 0) {
            e.enteredAt = me.level().getGameTime();
        }
        float in = me.level().getGameTime() - e.enteredAt + pt;
        return ramp(in, 0, 14) * NightmareScene.believes(me, in) * e.shown(pt, 12, 30);
    }

    /** How far under the scene the floor is (looked for once). */
    private static float floor(NightmareScene e) {
        if (e.floor > 0) {
            Vec3 at = e.position().add(0, .3, 0);
            var hit = e.level().clip(new ClipContext(at, at.add(0, -7, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e));
            e.floor = Math.min(0, hit.getType() == HitResult.Type.MISS ? -7 : (float) (hit.getLocation().y - e.getY()));
        }
        return e.floor + ElementFx.floorLift(e);
    }

    /** Those near it that are not its caster's friends, from its place: x, y, z, how wide, how tall. */
    private static List<float[]> about(NightmareScene e, float r, float pt, Vec3 origin) {
        List<float[]> out = new ArrayList<>();
        LivingEntity caster = e.caster();
        for (LivingEntity o : e.level().getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().inflate(r, 3.5, r), o -> o != caster && o.isAlive() && !o.isSpectator())) {
            Vec3 p = o.getPosition(pt).subtract(origin);
            if (p.horizontalDistance() < r && out.size() < 24 && (caster == null || !SpellUtil.isAlly(caster, o))) {
                out.add(new float[]{(float) p.x, (float) p.y, (float) p.z, o.getBbWidth(), o.getBbHeight()});
            }
        }
        return out;
    }

    @Override
    public void render(NightmareScene e, float entityYaw, float pt, PoseStack ps, MultiBufferSource out, int light) {
        SceneBuffers b = SceneBuffers.begin();
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, pt);
        Player me = Minecraft.getInstance().player;
        LivingEntity caster = e.caster();
        Vec3 origin = e.getPosition(pt);
        float age = e.age(pt), wide = e.wide(pt);
        int seed = e.seed();
        switch (e.getKind()) {
            case FANGS -> {
                if (caster != null) {
                    int done = Math.min(NightmareScene.SLASHES, e.acts());
                    float[] angles = new float[3];
                    float last = angle(e.aim()), since = age - NightmareScene.SLASH_FIRST - (done - 1) * NightmareScene.SLASH_EVERY;
                    for (int i = 0; i < 3; i++) {
                        int k = Math.max(0, done - 1 - i);
                        angles[i] = last + (NightmareScene.SLASH_WAYS[k] - NightmareScene.SLASH_WAYS[Math.max(0, done - 1)]) * Mth.DEG_TO_RAD;
                    }
                    // Its own dancer sees it from within: a little lower, out of their eyes
                    float high = caster.getBbHeight() * (SteamArms.firstPerson(caster) ? .50f : .58f);
                    Vector3f heart = caster.getPosition(pt).subtract(origin).toVector3f().add(0, high, 0);
                    NightmareArt.fangs(ps, b, view, heart, angles, done, NightmareScene.SLASH_FIRST, since, NightmareScene.SLASH_EVERY, NightmareScene.FUSE, NightmareScene.SWEEP,
                            angle(Vec3.directionFromRotation(0, caster.getViewYRot(pt))), age, seed);
                    List<float[]> field = new ArrayList<>();
                    ListTag planted = e.more().getList("field", Tag.TAG_COMPOUND);
                    for (int i = 0; i < planted.size(); i++) {
                        CompoundTag w = planted.getCompound(i);
                        field.add(new float[]{(float) (w.getDouble("x") - origin.x), (float) (w.getDouble("y") - origin.y), (float) (w.getDouble("z") - origin.z), w.getInt("what"),
                                age - NightmareScene.SLASH_FIRST - (i / 3) * NightmareScene.SLASH_EVERY});
                    }
                    NightmareArt.battlefield(ps, b, view, field, v(heart.x, 0, heart.z), heart.y - high + ElementFx.floorLift(e), NightmareScene.SCYTHE_R, age - NightmareScene.SWEEP,
                            ramp(age, NightmareScene.FANGS_LIFE - 14, NightmareScene.FANGS_LIFE - 1), age, seed);
                }
            }
            case NAUGHT -> {
                boolean open = e.acts() > 0;
                NightmareArt.naught(ps, b, view, wide, e.full() / NightmareScene.NAUGHT_HOLDS, open ? e.sinceAct(pt) : -1, e.sinceEnding(pt), NightmareScene.NAUGHT_FALLS, open ? floor(e) : -9, age, seed);
            }
            case ABYSS -> {
                NightmareArt.abyss(ps, b, wide, e.shown(pt, 8, 12), ElementFx.floorLift(e), seed);
                float t = me == null ? -1 : e.falling(me, pt);
                if (t >= 0 && SteamArms.firstPerson(me)) {
                    NightmareArt.shaft(ps, b, view.eye(), t, ramp(t, 0, 3) * (1 - ramp(t, NightmareScene.FALL - 6, NightmareScene.FALL)), seed);
                }
            }
            case REQUIEM -> NightmareArt.requiem(ps, b, view, e.size(), ramp(age, 0, 16), e.acts(), e.sinceAct(pt), e.sinceEnding(pt), ElementFx.floorLift(e), age, seed);
            case DESPAIR -> {
                List<float[]> held = new ArrayList<>();
                for (int id : e.more().getIntArray("who")) {
                    if (e.level().getEntity(id) instanceof LivingEntity o && !(o == me && SteamArms.firstPerson(o))) {
                        Vec3 p = o.getPosition(pt).subtract(origin);
                        held.add(new float[]{(float) p.x, (float) p.y, (float) p.z, o.getBbWidth(), o.getBbHeight()});
                    }
                }
                Vector3f from = caster == null || SteamArms.firstPerson(caster) ? null : caster.getPosition(pt).subtract(origin).toVector3f();
                NightmareArt.despair(ps, b, view, wide, NightmareScene.DESPAIR_SPREADS, e.shown(pt, 6, 30), held, from, ElementFx.floorLift(e), age, seed);
            }
            case SKETCH -> {
                if (caster != null) {
                    sketch(e, caster, ps, b, view, origin, age, pt);
                }
            }
            case DREAM -> {
                if (dreams(e, me)) {
                    NightmareArt.dreamt(ps, b, view, e.form(), e.size(), angle(e.aim()), believed(e, me, pt), floor(e), age, seed);
                } else {
                    e.enteredAt = -1;
                    NightmareArt.dream(ps, b, view, e.size(), about(e, e.size(), pt, origin), e.shown(pt, 14, 26), ElementFx.floorLift(e), age, seed);
                }
            }
            case GAZE -> {
                if (caster != null) {
                    gaze(e, caster, me, ps, b, view, origin, age, pt);
                }
            }
            case SENTENCE -> {
                LivingEntity foe = e.target();
                if (foe != null) {
                    Vec3 at = foe.getPosition(pt).subtract(origin);
                    float shut = e.ending() ? ramp(e.sinceEnding(pt), 0, 9) : 1 - e.shown(pt, 1, 14);
                    ps.pushPose();
                    ps.translate(at.x, at.y, at.z);
                    WaterMesh.View from = new WaterMesh.View(view.camera(), new Vector3f(view.eye()).sub(at.toVector3f()));
                    NightmareArt.sentence(ps, b, from, foe.getBbHeight(), e.full(), shut, 0, age, seed);
                    if (me != null && me == caster) {
                        NightmareArt.verdict(ps, b, from, foe.getBbWidth(), foe.getBbHeight(), e.end().subtract(foe.getPosition(pt)).toVector3f(), e.full(), e.open(), 1 - shut, age, seed);
                    }
                    ps.popPose();
                }
            }
        }
        b.flush(out);
        super.render(e, entityYaw, pt, ps, out, light);
    }

    // ---------------------------------------------------------------- Sketch of the Impossible

    private static void sketch(NightmareScene e, LivingEntity caster, PoseStack ps, SceneBuffers b, WaterMesh.View view, Vec3 origin, float age, float pt) {
        float drawn = Mth.clamp(age / NightmareScene.SKETCH_DRAWN, 0, 1), real = ramp(age, NightmareScene.SKETCH_DRAWN - 2, NightmareScene.SKETCH_DRAWN + 5), k = e.shown(pt, 1, 9);
        int seed = e.seed();
        switch (SketchForm.of(e.form())) {
            case SWORD -> {
                CompoundTag t = e.more();
                for (int i = 0; i < NightmareScene.SWORDS; i++) {
                    float since = age - NightmareScene.SKETCH_DRAWN - i * NightmareScene.SWORD_EVERY;
                    Vector3f at;
                    Quaternionf turn;
                    float left = 1;
                    if (since <= 0 || !t.contains("s" + i + "_0")) {
                        // Point up, spread like a hand of cards, its flat to whoever is before or behind; then it bows to where it will go
                        float yaw = caster.getViewYRot(pt), bow = ramp(since, -5, 0), lean = (i - (NightmareScene.SWORDS - 1) / 2f) * .30f;
                        at = caster.getPosition(pt).add(NightmareScene.rack(caster, i, yaw)).subtract(origin).toVector3f();
                        turn = new Quaternionf().rotationY(-yaw * Mth.DEG_TO_RAD).rotateZ(-lean * (1 - bow)).rotateX(-Mth.HALF_PI * (1 - bow) + caster.getViewXRot(pt) * Mth.DEG_TO_RAD * bow);
                    } else {
                        Vec3 from = new Vec3(t.getDouble("s" + i + "_0"), t.getDouble("s" + i + "_1"), t.getDouble("s" + i + "_2")), way = new Vec3(t.getDouble("s" + i + "_3"), t.getDouble("s" + i + "_4"), t.getDouble("s" + i + "_5"));
                        float far = (float) t.getDouble("s" + i + "_6"), gone = since * NightmareScene.SWORD_SPEED;
                        left = gone > far ? 1 - (gone - far) / 14 : 1;
                        at = from.add(way.scale(Math.min(gone, Math.max(0, far - .9f)))).subtract(origin).toVector3f();
                        turn = new Quaternionf().rotationY((float) Mth.atan2(way.x, way.z)).rotateX((float) -Math.asin(Mth.clamp(way.y, -1, 1))).rotateZ(gone > far ? 1.2f : 1.2f + since * .35f);
                        if (left > 0 && gone <= far) {
                            Vector3f back = way.scale(-Math.min(gone, 3.2)).toVector3f().add(at);
                            NightmareMesh.stroke(ps, b, view.eye(), new Vector3f[]{back, new Vector3f(back).lerp(at, .5f), at}, 1, .020f, NightmareMesh.INKS[(i * 2 + 1) % 6], .8f, age, seed + 60 + i);
                        }
                    }
                    if (left <= .02f) {
                        continue;
                    }
                    ps.pushPose();
                    ps.translate(at.x, at.y, at.z);
                    ps.mulPose(turn);
                    Vector3f eye = new Quaternionf(turn).conjugate().transform(new Vector3f(view.eye()).sub(at));
                    NightmareArt.sword(ps, b, eye, Mth.clamp(age / NightmareScene.SKETCH_DRAWN * 1.35f - i * .17f, 0, 1), real, Math.min(1, left) * k, i * 2, age, seed + i * 9);
                    ps.popPose();
                }
            }
            case SHIELD -> {
                boolean own = SteamArms.firstPerson(caster);
                float yaw = caster.getViewYRot(pt);
                Vec3 ahead = Vec3.directionFromRotation(own ? caster.getViewXRot(pt) * .6f : 0, yaw);
                Vector3f at = (own ? caster.getEyePosition(pt).add(ahead.scale(1.35)).add(0, -.62, 0) : caster.getPosition(pt).add(ahead.scale(.95)).add(0, caster.getBbHeight() * .62, 0)).subtract(origin).toVector3f();
                Quaternionf turn = new Quaternionf().rotationY(-yaw * Mth.DEG_TO_RAD);
                float gone = e.ending() ? 1 - ramp(e.sinceEnding(pt), 0, 8) : k;
                ps.pushPose();
                ps.translate(at.x, at.y, at.z);
                ps.mulPose(turn);
                NightmareArt.shield(ps, b, new Quaternionf(turn).conjugate().transform(new Vector3f(view.eye()).sub(at)), drawn, real * (own ? .45f : 1), e.full(), e.acts() > 0 ? e.sinceAct(pt) : 99, gone, age, seed);
                ps.popPose();
            }
            default -> {
                long[] all = e.more().getLongArray("at");
                Vector3f lo = v(1.0E6f, 1.0E6f, 1.0E6f), hi = v(-1.0E6f, -1.0E6f, -1.0E6f);
                for (int i = 0; i < all.length; i++) {
                    BlockPos p = BlockPos.of(all[i]);
                    Vector3f a = v((float) (p.getX() - origin.x), (float) (p.getY() - origin.y), (float) (p.getZ() - origin.z)), z = new Vector3f(a).add(1, 1, 1);
                    lo.min(a);
                    hi.max(z);
                    // Each block's lines, till it is there
                    float t = age - i / 3f, laid = NightmareScene.SKETCH_DRAWN + i / 3f;
                    if (t > 0 && age < laid + 7) {
                        NightmareMesh.boxed(ps, b, view.eye(), a, z, Mth.clamp(t / 11, 0, 1), .014f, i, (1 - ramp(age, laid, laid + 7)) * k, age, seed + i * 13);
                    }
                }
                if (all.length > 0) {
                    NightmareMesh.boxed(ps, b, view.eye(), lo.sub(.02f, .02f, .02f), hi.add(.02f, .02f, .02f), drawn, .028f, 0, k * .9f, age, seed);
                }
            }
        }
    }

    // ---------------------------------------------------------------- All-Seeing Gaze

    private static void gaze(NightmareScene e, LivingEntity caster, @Nullable Player me, PoseStack ps, SceneBuffers b, WaterMesh.View view, Vec3 origin, float age, float pt) {
        float shut = e.ending() ? ramp(e.sinceEnding(pt), 0, 10) : 1 - e.shown(pt, 1, 14), r = e.size();
        boolean own = caster == me;
        Vector3f heart = caster.getPosition(pt).subtract(origin).toVector3f().add(0, caster.getBbHeight() * .62f, 0);
        List<Vector3f> things = new ArrayList<>();
        for (Entity o : e.level().getEntities(caster, caster.getBoundingBox().inflate(r), o -> o instanceof LivingEntity && o.isAlive() && !o.isSpectator())) {
            Vector3f at = o.getPosition(pt).subtract(origin).toVector3f().add(0, o.getBbHeight() * .6f, 0);
            things.add(at);
            // What its master could not see: one behind a wall, one unseen
            if (own && things.size() < 48 && at.distance(heart) < r && (o.isInvisible() || !caster.hasLineOfSight(o))) {
                NightmareArt.found(ps, b, view, new Vector3f(at).add(0, o.getBbHeight() * .4f + .45f, 0), o instanceof Player ? 0 : .35f, 1 - shut, age, o.getId());
            }
        }
        if (own) {
            long[] at = e.more().getLongArray("at");
            byte[] what = e.more().getByteArray("what");
            for (int i = 0; i < Math.min(at.length, what.length); i++) {
                Vector3f p = BlockPos.of(at[i]).getCenter().subtract(origin).toVector3f();
                things.add(p);
                NightmareArt.found(ps, b, view, new Vector3f(p).add(0, .15f, 0), what[i] == 1 ? .65f : 1, 1 - shut, age, i);
            }
        }
        NightmareArt.gaze(ps, b, view, heart, e.acts(), things, SteamArms.firstPerson(caster) ? caster.getViewVector(pt).toVector3f() : null, shut, age, e.seed());
    }
}
