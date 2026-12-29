package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.entity.trap.TrapScene;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Vector3f;

/**
 * Trap Magic's traps ({@link TrapArt}): each kind's magic circle on the ground, its own figure in it, faint while it waits and breathing slowly, and
 * the thing that lies on it; when it springs, the mark flares, runs out in a wave, and the thing is up. The plague and the
 * leech are tied to their victim by a line of beads; the cursed web flares each time it curses.
 */
public class TrapSceneRenderer extends EntityRenderer<TrapScene> {
    public TrapSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(TrapScene e, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float age = e.tickCount + partialTicks;
        int seed = e.getId() * 31, color = e.color(), life = e.getLife();
        TrapScene.Kind kind = e.getKind();
        float since = e.sinceStruck(partialTicks);
        since = since >= 0 && since < 400 ? since : -1;
        float flare = since >= 0 && since < 20 ? 1 - since / 20f : 0;
        // (one that sprang unseen is shown to all by another, there from its first tick)
        float show = (e.isSprung() && kind.hidden ? 1 : BossMesh.ramp(age, 0, TrapScene.ARM)) * (1 - BossMesh.ramp(age, life - 15, life));
        SceneBuffers out = SceneBuffers.begin();
        if (kind == TrapScene.Kind.WEB) {
            TrapArt.web(poseStack, out, e.getSize(), age, flare, show, color, packedLight, seed);
        } else {
            float size = kind == TrapScene.Kind.MINE ? 1.1f : kind.hidden ? .8f : 2.15f;
            // Faint while it waits (an enemy may not see it), bright when it springs; what nobody else sees is clear to its caster
            float seen = (kind.hidden ? .75f : .42f) + .10f * Mth.sin(age * .08f);
            TrapArt.ground(poseStack, out, kind.ordinal(), size, seen * show, flare * show, kind == TrapScene.Kind.MINE ? color : 0xFFFFFF);
            poseStack.pushPose();
            if (kind == TrapScene.Kind.WIRE) {
                poseStack.mulPose(Axis.YP.rotationDegrees(-e.getVariant()));
            }
            TrapArt.thing(poseStack, out, kind.ordinal(), kind == TrapScene.Kind.WIRE ? (float) TrapScene.WIRE_HALF * 2 : size, age, e.isSprung() || kind == TrapScene.Kind.ECHO ? since : -1, show, color,
                    packedLight, seed);
            poseStack.popPose();
            TrapArt.burst(poseStack, out, since, size * .42f, color, seed);
            TrapArt.shine(poseStack, out, WaterViews.of(this.entityRenderDispatcher, e, partialTicks), 2.2f * size, color, flare * .55f);
            // The plague's and the leech's line to their victim
            Entity v = e.victim();
            if (v != null && e.isSprung() && (kind == TrapScene.Kind.PLAGUE || kind == TrapScene.Kind.LEECH)) {
                Vector3f to = v.getPosition(partialTicks).subtract(e.getPosition(partialTicks)).add(0, v.getBbHeight() * .5, 0).toVector3f();
                TrapArt.thread(poseStack, out, to, age, show, color, kind == TrapScene.Kind.LEECH);
            }
        }
        out.flush(buffer);
        super.render(e, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public boolean shouldRender(TrapScene e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(TrapScene e) {
        return TrapArt.mark(e.getKind().ordinal());
    }
}
