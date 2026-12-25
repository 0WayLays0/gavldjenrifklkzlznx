package com.waylays.arcanes.client.render.frost;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.umbra.VoidBody;
import com.waylays.arcanes.entity.frost.FrostScene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Draws the White Silence at work ({@link FrostScene}): says where and when; what it looks like is {@link FrostArt}'s. */
public class FrostSceneRenderer extends EntityRenderer<FrostScene> {
    /** Where the feet of each who slips have been of late. */
    private static final Map<FrostScene, ArrayDeque<Vec3>> TRAILS = new WeakHashMap<>();

    public FrostSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    /** Whether {@code e} is the one who looks, from their own eyes. */
    static boolean oneself(LivingEntity e) {
        Minecraft mc = Minecraft.getInstance();
        return e == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
    }

    private static float yaw(LivingEntity e, float pt) {
        return Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot) * Mth.DEG_TO_RAD;
    }

    /** The left palm of {@code e}, held out, from their feet. */
    static Vector3f palm(LivingEntity e, float pt) {
        float yaw = yaw(e, pt), s = Mth.sin(yaw), c = Mth.cos(yaw), h = e.getBbHeight();
        return new Vector3f(c * .36f - s * .42f, h * .72f, s * .36f + c * .42f);
    }

    @Override
    public void render(FrostScene s, float entityYaw, float pt, PoseStack ps, MultiBufferSource out, int light) {
        float age = s.age(pt);
        int seed = s.seed();
        LivingEntity caster = s.caster(), target = s.target();
        SceneBuffers b = SceneBuffers.begin();
        Vec3 here = new Vec3(Mth.lerp(pt, s.xo, s.getX()), Mth.lerp(pt, s.yo, s.getY()), Mth.lerp(pt, s.zo, s.getZ()));
        ps.pushPose();
        switch (s.getKind()) {
            case COLD -> {
                if (target != null && !oneself(target) && s.count() > 0 && !target.isInvisible()) {
                    FrostArt.cold(ps, b, light, target.getBbWidth(), target.getBbHeight(), yaw(target, pt), s.count(), s.sinceAct(pt), age, seed);
                }
            }
            case EMBER -> ember(s, ps, b, caster, target, here, pt, age, seed);
            case SEED -> seed(s, ps, b, light, here, pt, age, seed);
            case VAULT -> FrostArt.vault(ps, b, light, FrostScene.VAULT_R, s.shown(pt, 8, 10), s.count() / (float) FrostScene.VAULT_MOST, s.end().subtract(s.position()).toVector3f().add(0, .01f, 0), s.sinceAct(pt),
                    s.state() == 1 ? Mth.clamp(s.sinceState(pt) / 14, .01f, 1) : 0, age, seed);
            case WHITEOUT -> {
                float k = s.shown(pt, 16, 30);
                LivingEntity me = Minecraft.getInstance().player;
                boolean friend = me != null && s.friend(me);
                FrostArt.mist(ps, b, light, s.size(), k * (friend ? .55f : 1), age, seed);
                if (friend) {
                    // One it does not blind sees who is in it
                    for (LivingEntity e : s.level().getEntitiesOfClass(LivingEntity.class, new AABB(s.position(), s.position()).inflate(s.size()), e -> e != me && e.isAlive() && s.over(e))) {
                        Vec3 at = e.getPosition(pt).subtract(here);
                        ps.pushPose();
                        ps.translate(at.x, at.y, at.z);
                        ps.mulPose(com.mojang.math.Axis.YP.rotation(-yaw(e, pt)));
                        FrostArt.warmth(ps, b, e.getBbWidth(), e.getBbHeight(), k);
                        ps.popPose();
                    }
                }
            }
            case TIDE -> FrostArt.tide(ps, b, light, s.path(), FrostScene.TIDE_WIDE, age, Mth.clamp((s.getLife() - age) / 20, 0, 1), seed);
            case WAKE -> FrostArt.road(ps, b, light, s.path(), FrostScene.WAKE_WIDE, age, seed);
            case RIME -> {
                if (target != null) {
                    ArrayDeque<Vec3> way = TRAILS.computeIfAbsent(s, x -> new ArrayDeque<>());
                    if (target.onGround() && (way.isEmpty() || way.getLast().distanceTo(target.position()) > .12)) {
                        way.addLast(target.position());
                        if (way.size() > 44) {
                            way.removeFirst();
                        }
                    }
                    List<float[]> trail = new ArrayList<>();
                    for (Vec3 v : way) {
                        trail.add(new float[]{(float) (v.x - here.x), (float) (v.y - here.y), (float) (v.z - here.z)});
                    }
                    FrostArt.soles(ps, b, light, yaw(target, pt), s.shown(pt, 5, 10), trail, age, seed);
                }
            }
            case SUPERCOOL -> supercool(s, ps, b, light, here, pt, age, seed);
            case SILENCE -> silence(s, ps, b, light, pt, age, seed);
        }
        ps.popPose();
        b.flush(out);
        super.render(s, entityYaw, pt, ps, out, light);
    }

    private static void ember(FrostScene s, PoseStack ps, SceneBuffers b, LivingEntity caster, LivingEntity target, Vec3 here, float pt, float age, int seed) {
        if (caster == null) {
            return;
        }
        Vector3f palm = palm(caster, pt);
        float heat = s.count() / 100f;
        if (s.state() == 0 && target != null) {
            Vec3 from = target.getPosition(pt).add(0, target.getBbHeight() * .6, 0).subtract(here);
            FrostArt.debt(ps, b, from.toVector3f(), palm, Mth.clamp(age / 6, 0, 1), age, seed);
        }
        if (s.state() == 2) {
            // On its way to whoever it is given to
            Vector3f to = s.level().getEntity(s.more().getInt("to")) instanceof LivingEntity e ? e.getPosition(pt).add(0, e.getBbHeight() * .55, 0).subtract(here).toVector3f() : s.end().subtract(here).toVector3f();
            float t = Mth.clamp(s.sinceState(pt) / 6, 0, 1);
            palm.lerp(to, t * t);
            heat *= 1 - Mth.clamp((s.sinceState(pt) - 5) / 3, 0, 1);
        }
        if (heat > .02f) {
            ps.translate(palm.x, palm.y + .02f * Mth.sin(age * .2f), palm.z);
            FrostArt.ember(ps, b, heat, age);
        }
    }

    /** Where the seed sits: between the shoulders of {@code e}, from the scene. */
    private static Vec3 back(LivingEntity e, Vec3 here, float pt) {
        float yaw = yaw(e, pt), out = e.getBbWidth() * .5f + .12f;
        return e.getPosition(pt).subtract(here).add(Mth.sin(yaw) * out, e.getBbHeight() * .68, -Mth.cos(yaw) * out);
    }

    private static void seed(FrostScene s, PoseStack ps, SceneBuffers b, int light, Vec3 here, float pt, float age, int seed) {
        LivingEntity target = s.target(), caster = s.caster();
        if (target == null) {
            return;
        }
        Vec3 at = back(target, here, pt);
        CompoundTag tag = s.more();
        float r = .40f + .20f * target.getBbWidth();
        if (s.state() == 1) {
            // Harvested: its needles to those around, what it took back to the caster
            float t = s.sinceState(pt) / FrostScene.SEED_FLIES;
            int[] foes = tag.getIntArray("foes");
            for (int i = 0; i < foes.length; i++) {
                if (s.level().getEntity(foes[i]) instanceof LivingEntity e) {
                    FrostArt.needle(ps, b, at.toVector3f(), e.getPosition(pt).add(0, e.getBbHeight() * .55, 0).subtract(here).toVector3f(), .5f, t * 1.9f - .02f * i, false, i);
                }
            }
            for (int i = 0; i < s.count() * 2 && caster != null; i++) {
                FrostArt.needle(ps, b, at.toVector3f(), caster.getPosition(pt).add(0, caster.getBbHeight() * .6, 0).subtract(here).toVector3f(), 1.0f + .5f * (i % 3), t * 1.35f - .03f * i, true, seed + i);
            }
        }
        float k = Mth.clamp(age / 8, 0, 1) * (s.state() == 0 ? 1 : 1 - Mth.clamp(s.sinceState(pt) / 4, 0, 1));
        if (k <= 0) {
            return;
        }
        float yaw = yaw(target, pt), leapt = tag.contains("leapt") ? age - tag.getInt("leapt") : 99;
        if (leapt < 9) {
            // On its way from the one who died to the next
            Vec3 from = new Vec3(tag.getFloat("x"), tag.getFloat("y"), tag.getFloat("z")).subtract(here);
            at = from.lerp(at, leapt / 9).add(0, 1.4 * Mth.sin(leapt / 9 * Mth.PI), 0);
            yaw += (1 - leapt / 9) * 9;
        }
        ps.pushPose();
        ps.translate(at.x, at.y, at.z);
        ps.pushPose();
        ps.mulPose(com.mojang.math.Axis.YP.rotation(-yaw));
        FrostArt.seed(ps, b, light, r, s.count(), s.sinceAct(pt), k, age);
        ps.popPose();
        Minecraft mc = Minecraft.getInstance();
        if (s.state() == 0 && mc.player != null && target != mc.player && (mc.player == caster || s.friend(mc.player))) {
            // For those who sowed it: seen through walls, and as large to the eye however far
            Vec3 to = here.add(at).subtract(mc.gameRenderer.getMainCamera().getPosition());
            float far = (float) to.length(), size = Mth.clamp(far * .028f, .16f, 1.6f);
            ps.translate(0, target.getBbHeight() * .32f + .55f + size, 0);
            ps.mulPose(mc.gameRenderer.getMainCamera().rotation());
            FrostArt.mark(ps, b.getBuffer(com.waylays.arcanes.client.render.SpellRenderTypes.through(VoidBody.WHITE)), size, s.count(), k * Mth.clamp(far / 4 - .3f, .25f, 1), age);
        }
        ps.popPose();
    }

    private static void supercool(FrostScene s, PoseStack ps, SceneBuffers b, int light, Vec3 here, float pt, float age, int seed) {
        if (s.state() == 0) {
            FrostArt.clear(ps, b, s.size(), s.shown(pt, 12, 20), age, seed);
            return;
        }
        float since = s.sinceState(pt), left = Mth.clamp((s.getLife() - age) / 10, 0, 1);
        CompoundTag t = s.more();
        body(s, ps, b, light, here, pt, t.getInt("first"), since, left, seed);
        ListTag links = t.getList("links", Tag.TAG_COMPOUND);
        for (int i = 0; i < links.size(); i++) {
            CompoundTag l = links.getCompound(i);
            int at = l.getInt("t");
            if (s.level().getEntity(l.getInt("a")) instanceof LivingEntity a && s.level().getEntity(l.getInt("b")) instanceof LivingEntity e && since > at - FrostScene.HOP_TICKS) {
                FrostArt.leap(ps, b, light, a.getPosition(pt).subtract(here).toVector3f(), e.getPosition(pt).subtract(here).toVector3f(), Mth.clamp((since - at + FrostScene.HOP_TICKS) / FrostScene.HOP_TICKS, 0, 1), left,
                        seed + i * 31);
            }
            body(s, ps, b, light, here, pt, l.getInt("b"), since - at, left, seed + i);
        }
    }

    private static void body(FrostScene s, PoseStack ps, SceneBuffers b, int light, Vec3 here, float pt, int id, float since, float left, int seed) {
        if (since < 0 || !(s.level().getEntity(id) instanceof LivingEntity e)) {
            return;
        }
        Vec3 at = e.getPosition(pt).subtract(here);
        float k = Mth.clamp(since / 3, 0, 1) * Mth.clamp((FrostScene.GRIPS + 4 - since) / 4, 0, 1) * left;
        if (k > .02f && !oneself(e)) {
            ps.pushPose();
            ps.translate(at.x, at.y, at.z);
            FrostArt.taken(ps, b, light, e.getBbWidth(), e.getBbHeight(), k, seed);
            ps.popPose();
        }
    }

    private static void silence(FrostScene s, PoseStack ps, SceneBuffers b, int light, float pt, float age, int seed) {
        boolean broken = s.state() == 3;
        float grown = Mth.clamp(age / FrostScene.HUSH, 0, 1), down = Mth.clamp((age - FrostScene.STILL) / (FrostScene.LANDS - FrostScene.STILL), 0, 1);
        float gone = broken ? Mth.clamp(s.sinceState(pt) / 12, 0, 1) : Mth.clamp((age - FrostScene.LANDS) / (FrostScene.SILENCE_LIFE - FrostScene.LANDS), 0, 1), k = 1 - gone;
        grown = 1 - (1 - grown) * (1 - grown);
        // It opens over the field, waits, and comes down without a sound
        ps.pushPose();
        ps.translate(0, 34 * (1 - down * down * (3 - 2 * down)) + .4f, 0);
        ps.mulPose(com.mojang.math.Axis.YP.rotation(age * .004f));
        FrostArt.sky(ps, b, FrostScene.SILENCE_R + 2, grown, gone, age);
        ps.popPose();
        FrostArt.aurora(ps, b, FrostScene.SILENCE_R, 26, grown * k, age, seed);
        // The snow goes back up; then it hangs still
        float moved = age < FrostScene.HUSH ? age : FrostScene.HUSH + (age - FrostScene.HUSH) * .06f;
        FrostArt.snow(ps, b, FrostScene.SILENCE_R, 24, (int) (420 * grown * k), .010f, moved, seed, light);
        float frost = Mth.clamp((age - 20) / 60, 0, 1) * k;
        for (int i = 0; i < 19; i++) {
            float a = i * 2.4f, d = FrostScene.SILENCE_R * .92f * Mth.sqrt(i / 19f);
            FrostArt.ferns(ps, b, Mth.cos(a) * d, .004f * (i % 4), Mth.sin(a) * d, 5.2f * Mth.clamp(frost * 2 - d / FrostScene.SILENCE_R, 0, 1), i, .8f * k);
        }
        if (age >= FrostScene.LANDS && !broken) {
            // All of it breaks at once: out of the ground too
            float since = age - FrostScene.LANDS;
            FrostArt.spires(ps, b, light, FrostScene.SILENCE_R, Mth.clamp(since / 4, 0, 1) * Mth.clamp((FrostScene.SILENCE_LIFE - age) / 8, 0, 1), seed);
            FrostArt.snow(ps, b, FrostScene.SILENCE_R, 9, (int) (700 * k), .05f, age, seed + 3, light);
        }
    }

    @Override
    public boolean shouldRender(FrostScene s, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(FrostScene s) {
        return VoidBody.WHITE;
    }
}
