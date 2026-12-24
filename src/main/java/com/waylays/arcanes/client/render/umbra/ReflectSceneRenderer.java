package com.waylays.arcanes.client.render.umbra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.WaterViews;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.umbra.ForgeForm;
import com.waylays.arcanes.entity.umbra.ReflectScene;
import com.waylays.arcanes.umbra.Abyssal;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static com.waylays.arcanes.client.render.umbra.UmbraSceneRenderer.FULL;
import static com.waylays.arcanes.client.render.umbra.UmbraSceneRenderer.hash;
import static com.waylays.arcanes.client.render.umbra.UmbraSceneRenderer.puff;
import static com.waylays.arcanes.client.render.umbra.UmbraSceneRenderer.ramp;
import static com.waylays.arcanes.client.render.umbra.UmbraSceneRenderer.ring;
import static com.waylays.arcanes.client.render.umbra.UmbraSceneRenderer.v;
import static com.waylays.arcanes.client.render.umbra.UmbraSceneRenderer.whip;

/** Draws the Abyssal Forge at work ({@link ReflectScene}), in the same dark as the rest of the Void's. */
public class ReflectSceneRenderer extends EntityRenderer<ReflectScene> {
    /** What light there is, drawn last of all, over the smoke. */
    private final List<Consumer<SceneBuffers>> lights = new ArrayList<>();

    public ReflectSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(ReflectScene e) {
        return VoidBody.WHITE;
    }

    @Override
    public boolean shouldRender(ReflectScene e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(ReflectScene e, float entityYaw, float pt, PoseStack ps, MultiBufferSource out, int light) {
        lights.clear();
        SceneBuffers buffer = SceneBuffers.begin();
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, pt);
        float age = e.age(pt);
        forge(e, ps, buffer, view, age, pt);
        buffer.flush(out);
        if (!lights.isEmpty()) {
            SceneBuffers bright = SceneBuffers.begin();
            for (Consumer<SceneBuffers> l : lights) {
                l.accept(bright);
            }
            bright.flush(out);
            lights.clear();
        }
        super.render(e, entityYaw, pt, ps, out, light);
    }

    // ---------------------------------------------------------------- Abyssal Forge

    private void forge(ReflectScene e, PoseStack ps, SceneBuffers buffer, WaterMesh.View view, float age, float pt) {
        int seed = e.getId() * 41;
        float since = e.sinceFlash(pt), come = ramp(age, 0, 9), made = e.state() == 0 ? 0 : e.state() == 1 ? Mth.clamp(since / ReflectScene.FORMING, 0, 1) : 1;
        float gone = e.state() == 2 ? ramp(since, 0, ReflectScene.FORGE_GONE) : 0;
        if (gone >= 1) {
            return;
        }
        ForgeForm form = e.form();
        Vec3 aim = e.aim();
        LivingEntity caster = e.caster();
        Vector3f way = v(caster == null ? aim : Vec3.directionFromRotation(0, caster.getViewYRot(pt))).normalize();
        // The mass: it heaves, and as it takes its shape there is less and less of it
        float r = .30f * come * (1 - .82f * made * made) * (1 - gone);
        boolean built = !form.held() && e.state() > 0;
        if (r > .015f) {
            int rows = 14, round = 22;
            Vector3f[][] pts = new Vector3f[rows + 1][round + 1];
            float[][] u = new float[rows + 1][round + 1], w = new float[rows + 1][round + 1];
            int[][] c = new int[rows + 1][round + 1];
            float boil = .30f + .35f * Mth.sin(made * Mth.PI);
            for (int i = 0; i <= rows; i++) {
                float lat = (float) i / rows * Mth.PI, y = Mth.cos(lat), rr = Mth.sin(lat);
                for (int j = 0; j <= round; j++) {
                    float a = (j % round) * Mth.TWO_PI / round, x = Mth.cos(a) * rr, z = Mth.sin(a) * rr;
                    float heave = 1 + boil * WaterMesh.noise(x * 1.9f + seed % 97, y * 1.9f - age * .06f, z * 1.9f + age * .04f);
                    pts[i][j] = v(x, y, z).mul(r * heave);
                    if (built) {
                        // Drawn out the way it is to go
                        pts[i][j].add(new Vector3f(way).mul(new Vector3f(x, y, z).dot(way) * r * 2.6f * made));
                    }
                    c[i][j] = Dark.look(.35f, .28f, .35f, 1);
                }
            }
            WaterMesh.grid(Dark.plain(buffer), ps.last(), pts, u, w, c, FULL);
            // It drips, and what drips goes back up into it; strands feel about it
            for (int i = 0; i < 7; i++) {
                float a = i * 2.39996f + age * .015f, t = (age * .02f + hash(seed + i)) % 1, down = r * (1 + 1.5f * Mth.sin(t * Mth.PI));
                Vector3f from = v(Mth.cos(a) * r * .55, -r * .6, Mth.sin(a) * r * .55);
                whip(ps, buffer, from, new Vector3f(from).add(0, -down * .5f, 0), new Vector3f(from).mul(.7f, 1, .7f).add(0, -down, 0), r * .13f, .02f, age, seed + i * 3, Dark.TENDRIL);
            }
            for (int i = 0; i < 6; i++) {
                float y = hash(seed + i * 5) * 1.6f - .6f, a = i * 2.39996f - age * .04f, rr = Mth.sqrt(Math.max(0, 1 - y * y)), far = r * (1.5f + .5f * Mth.sin(age * .13f + i * 2));
                Vector3f d = v(Mth.cos(a) * rr, y, Mth.sin(a) * rr);
                whip(ps, buffer, new Vector3f(d).mul(r * .7f), v(-d.z, d.y + .4, d.x).mul(far * .6f).add(new Vector3f(d).mul(far * .7f)), new Vector3f(d).mul(far), r * .10f, .03f, age, seed + i * 7, Dark.TENDRIL);
            }
        }
        for (int i = 0; i < 9; i++) {
            float a = i * 2.39996f + age * .02f, y = (i + .5f) / 4.5f - 1, rr = Mth.sqrt(Math.max(0, 1 - y * y)), far = .24f + .10f * Mth.sin(age * .06f + i);
            puff(ps, buffer, view, v(Mth.cos(a) * rr * far, y * far, Mth.sin(a) * rr * far), (.5f + .25f * made) * come * (1 + gone), a, seed + i * 11, .62f * come * (1 - gone));
        }
        if (e.state() > 0 && form.held() && made > .15f) {
            // The thing itself, black yet, coming out of it, turning slowly
            float grown = ramp(made, .15f, .85f) * (1 - gone);
            ItemStack stack = new ItemStack(Abyssal.item(form));
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees((caster == null ? 0 : -caster.getViewYRot(pt)) + 40 * (1 - made)));
            ps.translate(0, .12f * grown + .02f * Mth.sin(age * .2f), 0);
            ps.scale(.95f * grown, .95f * grown, .95f * grown);
            Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, FULL, OverlayTexture.NO_OVERLAY, ps,
                    new Darkened(buffer, Dark.look(.9f, .35f * (1 - made), .2f, Mth.clamp(.35f + made, 0, 1))), e.level(), 0);
            ps.popPose();
        }
        // It sets: a ring of cold light goes out from it
        float set = e.state() == 2 ? 1 - gone : ramp(made, .9f, 1) * .6f;
        Vector3f to = new Vector3f(view.eye());
        if (set > .02f && to.lengthSquared() > .01f) {
            to.normalize();
            lights.add(b -> ring(ps, b, v(0, 0, 0), to, .25f + .75f * gone, .012f, age * .1f, .5f, set * .8f));
        }
    }
}
