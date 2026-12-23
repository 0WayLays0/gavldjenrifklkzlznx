package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.boss.BossMesh;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.io.IOException;
import java.util.concurrent.CompletableFuture;

/**
 * What the Spirit Fists are made of (shaders/core/spirit_hand): a clear, glowing water one sees through. Only the skin
 * nearest the eye is seen, not each finger through the others: the hand first marks how near it is, then is drawn where
 * it is nearest. As that would hide whatever is drawn behind it afterwards (a creature, water), the hands of a frame are
 * kept, and drawn once all else is there.
 */
public abstract class SpiritLook extends RenderType {
    @Nullable
    private static ShaderInstance shader;
    @Nullable
    private static RenderType near, skin, halo;
    @Nullable
    private static SceneBuffers kept;
    /** How the world was seen when they were kept. */
    private static final Matrix4f VIEW = new Matrix4f(), LENS = new Matrix4f();

    private SpiritLook(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    /** How a point of it looks, as the colour it is drawn with: how far along a finger, how torn, how bright (more than .5: the glow round it), how much of it is there. */
    static int look(float tip, float torn, float bright, float there) {
        return byteOf(there) << 24 | byteOf(tip) << 16 | byteOf(torn) << 8 | byteOf(bright);
    }

    private static int byteOf(float k) {
        return (int) (Mth.clamp(k, 0, 1) * 255);
    }

    private static RenderType make(String name, WriteMaskStateShard writes) {
        return create(ArcanesOublies.MODID + name, DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, false, CompositeState.builder()
                .setShaderState(new ShaderStateShard(() -> shader != null ? shader : GameRenderer.getRendertypeEntityTranslucentShader()))
                .setTextureState(new TextureStateShard(BossMesh.GLOW, false, false))
                .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                .setCullState(NO_CULL)
                .setLightmapState(LIGHTMAP)
                .setOverlayState(OVERLAY)
                .setWriteMaskState(writes)
                .createCompositeState(false));
    }

    /** A hand kept for the end of this frame: see {@link FistMesh#hand}. */
    static void hand(PoseStack.Pose p, Vector3f wrist, Vector3f r, Vector3f u, Vector3f f, Vector3f armDir, float size, float curl, float arm, float glow) {
        if (kept == null) {
            kept = SceneBuffers.apart();
        }
        if (near == null) {
            // Its name says "entity_solid": SceneBuffers draws it before the rest
            near = make("_entity_solid_spirit_near", DEPTH_WRITE);
            skin = make("_spirit_skin", COLOR_WRITE);
            halo = make("_spirit_halo", COLOR_WRITE);
        }
        if (!kept.holds() || !LENS.equals(RenderSystem.getProjectionMatrix())) {
            // Seen another way than those before: they were drawn for something else (a shader pack's shadows), not for the eye
            kept.clear();
            VIEW.set(RenderSystem.getModelViewMatrix());
            LENS.set(RenderSystem.getProjectionMatrix());
        }
        paint(kept, near, skin, halo, p, wrist, r, u, f, armDir, size, curl, arm, glow);
    }

    static void paint(MultiBufferSource b, RenderType near, RenderType skin, RenderType halo, PoseStack.Pose p, Vector3f wrist, Vector3f r, Vector3f u, Vector3f f, Vector3f armDir, float size, float curl,
                      float arm, float glow) {
        SpiritHand.draw(p, b.getBuffer(near), wrist, r, u, f, armDir, size, curl, arm, 0, glow * .45f, 1);
        SpiritHand.draw(p, b.getBuffer(skin), wrist, r, u, f, armDir, size, curl, arm, 0, glow * .45f, 1);
        SpiritHand.draw(p, b.getBuffer(halo), wrist, r, u, f, armDir, size, curl, arm, .055f, 1, 1);
    }

    @EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {}

        @SubscribeEvent
        public static void shaders(RegisterShadersEvent event) throws IOException {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ArcanesOublies.id("spirit_hand"), DefaultVertexFormat.NEW_ENTITY), s -> shader = s);
            CompletableFuture.runAsync(SpiritHand::prepare);
        }
    }

    @EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
    public static final class Drawing {
        private Drawing() {}

        /** All else is there: the hands of this frame are drawn over it. */
        @SubscribeEvent
        public static void last(RenderLevelStageEvent event) {
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES && kept != null && kept.holds()) {
                MultiBufferSource.BufferSource out = Minecraft.getInstance().renderBuffers().bufferSource();
                Matrix4fStack view = RenderSystem.getModelViewStack();
                view.pushMatrix();
                view.set(VIEW);
                RenderSystem.applyModelViewMatrix();
                kept.flush(out);
                out.endBatch(near);
                out.endBatch(skin);
                out.endBatch(halo);
                view.popMatrix();
                RenderSystem.applyModelViewMatrix();
            }
        }
    }
}
