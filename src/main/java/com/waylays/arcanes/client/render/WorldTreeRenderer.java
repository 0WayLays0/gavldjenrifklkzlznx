package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.entity.wood.WorldTree;
import com.waylays.arcanes.spells.wood.WoodFx;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * The World Tree, built of blocks as a player would build it, on the world's own grid (see {@link GreatTree}): block after block
 * pops into place from its roots to its crown, the ground coming into flower round it; petals and leaves drift down, sparks of life go up.
 * Roots lash out along the ground at the enemies it seizes.
 * <p>
 * Its end takes four and a half seconds: its leaves turn rust and gold one by one and fall; its bark dries and greys, its heart
 * goes out, its wood comes down block after block from the top; and a last breath of life rises from where it stood.
 */
public class WorldTreeRenderer extends EntityRenderer<WorldTree> {
    private static final ResourceLocation WHITE = com.waylays.arcanes.ArcanesOublies.id("textures/entity/umbra/white.png");

    public WorldTreeRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(WorldTree tree, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int light) {
        float age = tree.tickCount + partialTicks;
        float risen = tree.risen(age);
        // Ticks since its end began (negative while it stands)
        float end = age - tree.getLife();
        if (risen <= .005f || end > WorldTree.WITHER) {
            return;
        }
        int seed = tree.getId() * 7121;
        Vec3 origin = new Vec3(Mth.lerp(partialTicks, tree.xo, tree.getX()), Mth.lerp(partialTicks, tree.yo, tree.getY()), Mth.lerp(partialTicks, tree.zo, tree.getZ()));
        // Set on the world's own blocks, turned by quarter turns
        poseStack.pushPose();
        poseStack.translate(Math.floor(origin.x) + .5 - origin.x, 0, Math.floor(origin.z) + .5 - origin.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(90 * (tree.getId() & 3)));
        float alive = risen * (1 - Mth.clamp(end / 60, 0, 1));
        // The ground in flower round it
        for (int k = 0; k < 16; k++) {
            float a = k * 2.4f, r = 3.2f + 9.5f * Mth.sqrt((k + .5f) / 16);
            WoodArt.glade(poseStack, buffer, Mth.cos(a) * r, .004f * (k % 4), Mth.sin(a) * r, 2.2f * Mth.clamp(alive * 2.2f - r / 12, 0, 1), k, light);
        }
        WoodArt.ring(poseStack, buffer, .06f, WorldTree.CROWN + 4, age * .006f, .55f * alive);
        GreatTree.get().draw(poseStack, buffer, light, risen, end, age);
        air(poseStack, buffer, light, age, alive, seed);
        poseStack.popPose();
        VertexConsumer bark = WoodArt.bark(buffer);
        PoseStack.Pose p = poseStack.last();
        // Roots lashing out along the ground at those it seizes
        float since = age - tree.getLashTick();
        if (end < 0 && since >= 0 && since < WorldTree.LASH_TICKS) {
            float out = since < 4 ? since / 4 : since > WorldTree.LASH_TICKS - 5 ? (WorldTree.LASH_TICKS - since) / 5 : 1;
            for (int id : tree.getLashed()) {
                Entity e = tree.level().getEntity(id);
                if (e == null) {
                    continue;
                }
                Vec3 to = e.getPosition(partialTicks).subtract(origin);
                Vec3 flat = new Vec3(to.x, 0, to.z);
                double dist = flat.length();
                if (dist < 2) {
                    continue;
                }
                Vec3 dir = flat.scale(1 / dist);
                Vec3 side = new Vec3(-dir.z, 0, dir.x);
                Vector3f[] lash = new Vector3f[12];
                for (int i = 0; i < lash.length; i++) {
                    float u = (float) i / (lash.length - 1) * out;
                    double along = 2 + (dist - 2) * u;
                    double wave = Math.sin(u * 9 + age * .6f) * .5 * (1 - u);
                    double y = .2 + Math.sin(u * Math.PI) * 1.2 + (to.y + e.getBbHeight() * .5) * u * u;
                    Vec3 at = dir.scale(along).add(side.scale(wave));
                    lash[i] = new Vector3f((float) at.x, (float) y, (float) at.z);
                }
                Blocky.limb(bark, p, lash, .75f, .19f, light, -1, id);
                for (int i = 2; i < lash.length - 1; i += 2) {
                    Vector3f o = new Vector3f((float) side.x, .4f, (float) side.z).mul(i % 4 == 0 ? .5f : -.5f);
                    Blocky.thorn(bark, p, lash[i], new Vector3f(lash[i]).add(o), .19f, light, WoodArt.THORN, id + i);
                }
            }
        }

        // The ground torn open as it breaks out, and a last breath of life when it has gone: rings of light running out
        float torn = Mth.clamp(1 - Math.abs(age - WorldTree.BREAK_OUT) / 18, 0, 1), last = Mth.clamp((end - 68) / (WorldTree.WITHER - 68), 0, 1);
        WoodArt.ring(poseStack, buffer, .08f, WorldTree.QUAKE * (1.3f - torn), -age * .02f, torn);
        if (last > 0) {
            float fade = Mth.sin(last * Mth.PI);
            WoodArt.ring(poseStack, buffer, .09f, 2 + last * 14, age * .02f, fade);
            VertexConsumer motes = buffer.getBuffer(SpellRenderTypes.glow(WHITE));
            for (int i = 0; i < 60; i++) {
                float a = WoodFx.hash(seed + i * 17) * Mth.TWO_PI, r = Mth.sqrt(WoodFx.hash(seed + i * 17 + 1)) * 6, y = last * (4 + 10 * WoodFx.hash(seed + i * 17 + 2)) + .3f;
                WoodArt.sparkle(motes, poseStack.last(), Mth.cos(a) * r, y, Mth.sin(a) * r, .05f, fade, i % 3 == 0 ? 0xFFE4FFB0 : WoodArt.LIFE);
            }
        }
        super.render(tree, entityYaw, partialTicks, poseStack, buffer, light);
    }

    /** What drifts about it: petals and leaves coming down from its crown, sparks of life going up. */
    private static void air(PoseStack poseStack, MultiBufferSource buffer, int light, float age, float alive, int seed) {
        if (alive <= .3f) {
            return;
        }
        PoseStack.Pose p = poseStack.last();
        for (int pass = 0; pass < 2; pass++) {
            VertexConsumer c = pass == 0 ? WoodArt.blossom(buffer) : WoodArt.leaf(buffer);
            for (int i = 0; i < 45; i++) {
                int s = seed + i * 7 + pass * 999;
                float t = (WoodFx.hash(s) + age * (.0035f + .002f * WoodFx.hash(s + 1))) % 1, a = WoodFx.hash(s + 2) * Mth.TWO_PI + t * 1.2f, r = 2.5f + WoodFx.hash(s + 3) * (WorldTree.CROWN - 1);
                float sway = age * .09f + i, h = .16f * Math.min(1, Math.min(t, 1 - t) * 12);
                Vector3f wide = new Vector3f(Mth.cos(sway), .4f * Mth.sin(sway * .7f), Mth.sin(sway)).normalize(), up = new Vector3f(wide).cross(.2f, 1, .1f).normalize();
                Blocky.card(c, p, Mth.cos(a) * r + .4f * Mth.sin(sway * .5f), 18.5f * (1 - t) + .1f, Mth.sin(a) * r, wide, up, h, h, light, pass == 0 ? -1 : WoodArt.green(s));
            }
        }
        VertexConsumer glow = buffer.getBuffer(SpellRenderTypes.glow(WHITE));
        for (int i = 0; i < 50; i++) {
            float t = (WoodFx.hash(seed + i) + age * (.003f + .003f * WoodFx.hash(seed + i * 3))) % 1, a = WoodFx.hash(seed + i * 5) * Mth.TWO_PI + t * 3, r = 2.5f + WoodFx.hash(seed + i * 7) * WorldTree.CROWN;
            WoodArt.sparkle(glow, p, Mth.cos(a) * r, .5f + t * 20, Mth.sin(a) * r, .035f, Mth.sin(t * Mth.PI) * alive, i % 4 == 0 ? 0xFFE4FFB0 : WoodArt.LIFE);
        }
    }

    @Override
    public boolean shouldRender(WorldTree tree, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(tree.getBoundingBox().inflate(WorldTree.REACH + 4, WorldTree.HEIGHT + 6, WorldTree.REACH + 4));
    }

    @Override
    public ResourceLocation getTextureLocation(WorldTree tree) {
        return WoodRender.BARK;
    }
}
