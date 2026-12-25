package com.waylays.arcanes.client.render.vigil;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.SpellRenderTypes;
import com.waylays.arcanes.client.render.umbra.VoidBody;
import com.waylays.arcanes.entity.vigil.VigilScene;
import com.waylays.arcanes.spells.SpellUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Draws the Order of the Vigil at work ({@link VigilScene}): says where and when; what it looks like is {@link VigilArt}'s. */
public class VigilSceneRenderer extends EntityRenderer<VigilScene> {
    public VigilSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private static boolean oneself(LivingEntity e) {
        Minecraft mc = Minecraft.getInstance();
        return e == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
    }

    private static float yaw(LivingEntity e, float pt) {
        return Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot) * Mth.DEG_TO_RAD;
    }

    /** Turned so that +Z goes the way of {@code v}. */
    private static void face(PoseStack ps, Vec3 v) {
        ps.mulPose(Axis.YP.rotation((float) Mth.atan2(v.x, v.z)));
    }

    /** Words standing at the origin in the plane of x and y, their middle there, {@code size} a line high. */
    private static void words(PoseStack ps, MultiBufferSource out, String text, float size, int argb) {
        Font font = Minecraft.getInstance().font;
        ps.pushPose();
        ps.scale(size / 9, -size / 9, size / 9);
        font.drawInBatch(text, -font.width(text) / 2f, -4, argb, false, ps.last().pose(), out, Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT);
        ps.popPose();
    }

    @Override
    public void render(VigilScene s, float entityYaw, float pt, PoseStack ps, MultiBufferSource out, int light) {
        Minecraft mc = Minecraft.getInstance();
        LivingEntity me = mc.player, caster = s.caster(), target = s.target();
        float age = s.age(pt);
        int seed = s.seed();
        SceneBuffers b = SceneBuffers.begin();
        Vec3 here = new Vec3(Mth.lerp(pt, s.xo, s.getX()), Mth.lerp(pt, s.yo, s.getY()), Mth.lerp(pt, s.zo, s.getZ()));
        ps.pushPose();
        switch (s.getKind()) {
            case TRACE -> {
                if (mc.player != null && VigilClient.watches()) {
                    trace(s, ps, b, target, pt, age, seed);
                }
            }
            case KNELL -> {
                if (target != null) {
                    float since = s.sinceAct(pt), in = Mth.clamp(age / 10, 0, 1), gone = Mth.clamp((s.getLife() - age) / 14, 0, 1), swing = since < 50 ? .55f * (float) Math.exp(-since / 14) * Mth.sin(since * .45f) : .04f * Mth.sin(age * .06f);
                    if (since < 18) {
                        VigilArt.toll(ps, b, since / 18, 3 + s.count());
                    }
                    // A notch lower at each toll
                    ps.translate(0, target.getBbHeight() + 1.95f - .32f * s.count() + (1 - in) * 1.5f, 0);
                    VigilArt.bell(ps, b, light, 1.05f + Math.min(.35f, s.size() * .006f), swing, in * gone);
                }
            }
            case BEARERS -> {
                if (target != null) {
                    bearers(s, ps, b, light, target, pt, age, seed);
                }
            }
            case GUEST -> {
                face(ps, s.aim());
                VigilArt.guest(ps, b, light, s.state(), s.size(), s.shown(pt, 20, 20), s.sinceAct(pt), age, seed);
            }
            case STEP -> step(s, ps, b, light, here, pt, age);
            case PLOT -> VigilArt.plot(ps, b, light, s.size(), s.shown(pt, 14, 20), age, seed);
            case GRAFT -> {
                if (target != null && !oneself(target) && !target.isInvisible()) {
                    ps.mulPose(Axis.YP.rotation(-yaw(target, pt)));
                    VigilArt.graft(ps, b, light, s.state(), target.getBbWidth(), target.getBbHeight(), Mth.clamp(age / 16, 0, 1), s.sinceAct(pt), age, seed);
                }
            }
            case SEEK -> {
                if (caster != null && me == caster) {
                    Vec3 to = s.end().subtract(caster.getPosition(pt)), flat = new Vec3(to.x, 0, to.z);
                    if (flat.length() > .5) {
                        VigilArt.shows(ps, b, flat.normalize().toVector3f(), caster.getEyeHeight() * .74f, Mth.clamp((s.getLife() - age) / 40, 0, 1), age, seed);
                        if (age < 70) {
                            // Who it was, for a moment: a dark shape of theirs, that way
                            Vec3 n = flat.normalize().scale(3.2);
                            ps.pushPose();
                            ps.translate(n.x, 0, n.z);
                            face(ps, flat.scale(-1));
                            VigilArt.veiled(ps, b, light, 1.9f, 0, 0, 0xFF8A3040, 0x4A4258, Mth.clamp(Math.min(age / 10, (70 - age) / 20), 0, 1), seed);
                            ps.popPose();
                        }
                    }
                }
            }
            case REVEAL -> {
                if (caster != null && me != null && (me == caster || SpellUtil.isAlly(caster, me))) {
                    var c = b.getBuffer(SpellRenderTypes.through(VoidBody.WHITE));
                    for (long l : s.more().getLongArray("found")) {
                        BlockPos at = BlockPos.of(l);
                        ps.pushPose();
                        ps.translate(at.getX() - here.x, at.getY() - here.y, at.getZ() - here.z);
                        VigilArt.edges(ps, c, s.shown(pt, 12, 20) * (.8f + .3f * Mth.sin(age * .15f + at.getX() + at.getZ())), age);
                        ps.popPose();
                    }
                }
            }
            case PROCESSION -> {
                face(ps, s.aim());
                float up = Mth.clamp(age / 24, 0, 1), left = Mth.clamp((s.getLife() - age) / 26, 0, 1);
                up = 1 - (1 - up) * (1 - up);
                VigilArt.gate(ps, b, light, up * (s.state() == 0 ? 1 : left), s.state() == 0 ? Mth.clamp((age - 20) / 12, 0, 1) : left, age, seed);
                float gone = s.gone(pt);
                VigilArt.crowd(ps, b, light, Math.max(0, (age - VigilScene.GATE_OPENS) * .17f), Math.min(VigilScene.LONG, gone + 5), VigilScene.WIDE, left, age, seed);
            }
            case SPECTRE -> {
                if (target != null && !oneself(target)) {
                    VigilArt.spectre(ps, b, target.getBbWidth(), target.getBbHeight(), age, seed);
                }
            }
            case DRAINED -> {
                if (target != null) {
                    VigilArt.drained(ps, b, target.getBbWidth(), target.getBbHeight(), s.shown(pt, 5, 20), age, seed);
                }
            }
        }
        if (s.getKind() == VigilScene.Kind.PLOT) {
            stones(s, ps, b, light, age);
        }
        b.flush(out);
        if (s.getKind() == VigilScene.Kind.PLOT) {
            names(s, ps, out, age);
        }
        ps.popPose();
        super.render(s, entityYaw, pt, ps, out, light);
    }

    private static void trace(VigilScene s, PoseStack ps, SceneBuffers b, LivingEntity by, float pt, float age, int seed) {
        float k = s.shown(pt, 20, 60), read = Mth.clamp(1 - s.sinceAct(pt) / 40, 0, 1);
        if (s.state() == 1 && by != null) {
            // About whoever carries it, like a firefly
            float a = age * .05f + s.count() * 2.094f, r = by.getBbWidth() * .5f + .55f;
            ps.translate(Mth.cos(a) * r, by.getBbHeight() * (.55f + .06f * s.count()) + .08f * Mth.sin(age * .09f + s.count()), Mth.sin(a) * r);
            VigilArt.flame(ps, b, .26f, VigilArt.BLUE, k, age, seed);
            return;
        }
        VigilArt.trace(ps, b, .62f, k, read, age, seed);
    }

    private static void bearers(VigilScene s, PoseStack ps, SceneBuffers b, int light, LivingEntity target, float pt, float age, int seed) {
        float k = s.shown(pt, 14, 20), since = s.sinceAct(pt);
        int left = s.count();
        Vec3 from = s.end().subtract(target.getPosition(pt));
        float r = target.getBbWidth() * .5f + 1.05f;
        for (int i = 0; i <= left && i < VigilScene.BEARERS; i++) {
            boolean goes = i == left;
            if (goes && since > 18) {
                continue;
            }
            // The one who stepped in stands before the blow, bows, and is gone
            float a = goes ? (float) Mth.atan2(from.z, from.x) : age * .028f + i * Mth.TWO_PI / Math.max(1, left), seen = goes ? 1 - Mth.clamp((since - 6) / 12, 0, 1) : k;
            ps.pushPose();
            ps.translate(Mth.cos(a) * r, 0, Mth.sin(a) * r);
            ps.mulPose(Axis.YP.rotation(goes ? Mth.HALF_PI - a : -a));
            VigilArt.veiled(ps, b, light, 1.95f, goes ? 0 : age * .17f + i, goes ? Mth.clamp(since / 7, 0, 1) : 0, VigilArt.BLUE, 0xF2F6FF, seen * .95f, seed + i * 9);
            ps.popPose();
        }
    }

    private static void step(VigilScene s, PoseStack ps, SceneBuffers b, int light, Vec3 here, float pt, float age) {
        CompoundTag t = s.more();
        ListTag l = t.getList("way", Tag.TAG_COMPOUND);
        if (l.size() < 2) {
            return;
        }
        float t0 = Mth.clamp(age / VigilScene.STEP_TICKS, 0, 1), k = Mth.clamp((s.getLife() - age) / 12, 0, 1);
        Vector3f[] way = new Vector3f[l.size()];
        for (int i = 0; i < way.length; i++) {
            CompoundTag c = l.getCompound(i);
            way[i] = new Vector3f((float) (t.getFloat("x") + c.getFloat("x") - here.x), (float) (t.getFloat("y") + c.getFloat("y") - here.y), (float) (t.getFloat("z") + c.getFloat("z") - here.z));
        }
        VigilArt.steps(ps, b, way, t0, k);
        if (age < VigilScene.STEP_TICKS + 3) {
            // The one who left it, running in their own steps
            float u = t0 * (way.length - 1);
            int i = Math.min(way.length - 2, (int) u);
            Vector3f on = new Vector3f(way[i + 1]).sub(way[i]);
            ps.pushPose();
            face(ps, new Vec3(on.x, 0, on.z));
            VigilArt.veiled(ps, b, light, 1.9f, age * .8f, .15f, VigilArt.BLUE, 0xC4D6FF, .9f, 3);
            ps.popPose();
        }
    }

    private static void stones(VigilScene s, PoseStack ps, SceneBuffers b, int light, float age) {
        ListTag l = s.more().getList("stones", Tag.TAG_COMPOUND);
        for (int i = 0; i < l.size(); i++) {
            CompoundTag c = l.getCompound(i);
            float up = risen(s, c, age);
            if (up > .02f) {
                ps.pushPose();
                ps.translate(c.getFloat("x"), c.getFloat("y"), c.getFloat("z"));
                face(ps, new Vec3(-c.getFloat("x"), 0, -c.getFloat("z")));
                VigilArt.stone(ps, b, light, up);
                ps.popPose();
            }
        }
    }

    private static float risen(VigilScene s, CompoundTag c, float age) {
        float up = Mth.clamp((age - c.getInt("t")) / 10, 0, 1) * Mth.clamp((s.getLife() - age) / 14, 0, 1);
        return c.contains("gone") ? up * (1 - Mth.clamp((age - c.getInt("gone")) / 10, 0, 1)) : up;
    }

    /** The names write themselves. */
    private static void names(VigilScene s, PoseStack ps, MultiBufferSource out, float age) {
        ListTag l = s.more().getList("stones", Tag.TAG_COMPOUND);
        for (int i = 0; i < l.size(); i++) {
            CompoundTag c = l.getCompound(i);
            float since = age - c.getInt("t") - 8, up = risen(s, c, age);
            String name = c.getString("name");
            int n = Mth.clamp((int) (since * .6f), 0, Math.min(12, name.length()));
            if (n > 0 && up > .95f) {
                ps.pushPose();
                ps.translate(c.getFloat("x"), c.getFloat("y"), c.getFloat("z"));
                face(ps, new Vec3(-c.getFloat("x"), 0, -c.getFloat("z")));
                ps.translate(0, .52f, .036f);
                words(ps, out, name.substring(0, n), Math.min(.14f, .60f / Math.max(4, name.length()) * 1.6f), 0xFFD0B0FF);
                ps.popPose();
            }
        }
    }

    @Override
    public boolean shouldRender(VigilScene s, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(VigilScene s) {
        return VoidBody.WHITE;
    }
}
