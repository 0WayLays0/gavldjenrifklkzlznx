package com.waylays.arcanes.client.render.illusion;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

import javax.annotation.Nullable;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * What Illusion Magic is drawn with: bodies that are only light (shaders/core/illusion_ghost, illusion_gleam), a false
 * place from inside and from outside (illusion_reality), its ground (illusion_floor), a chasm in the ground
 * (illusion_pit). The colour given to each point is not a colour but how it looks: see {@link #look}.
 */
public abstract class IllusionLook extends RenderType {
    /** The game's own stone, that the walls of a chasm are made of. */
    private static final ResourceLocation STONE = ResourceLocation.withDefaultNamespace("textures/block/stone.png");
    private static final Map<ResourceLocation, RenderType> GHOSTS = new HashMap<>(), GLEAMS = new HashMap<>();
    @Nullable
    private static RenderType reality, floor, pit;
    @Nullable
    private static ShaderInstance ghostShader, gleamShader, realityShader, floorShader, pitShader;

    private IllusionLook(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    static void load(RegisterShadersEvent event) throws IOException {
        event.registerShader(shader(event, "ghost"), s -> ghostShader = s);
        event.registerShader(shader(event, "gleam"), s -> gleamShader = s);
        event.registerShader(shader(event, "reality"), s -> realityShader = s);
        event.registerShader(shader(event, "floor"), s -> floorShader = s);
        event.registerShader(shader(event, "pit"), s -> pitShader = s);
    }

    private static ShaderInstance shader(RegisterShadersEvent event, String name) throws IOException {
        return new ShaderInstance(event.getResourceProvider(), ArcanesOublies.id("illusion_" + name), DefaultVertexFormat.NEW_ENTITY);
    }

    private static RenderType make(String name, CompositeState state) {
        return create(ArcanesOublies.MODID + "_" + name, DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, false, state);
    }

    /** A body with {@code texture} on it, as an illusion of it. */
    public static RenderType ghost(ResourceLocation texture) {
        return GHOSTS.computeIfAbsent(texture, t -> make("illusion_ghost", CompositeState.builder()
                .setShaderState(new ShaderStateShard(() -> ghostShader != null ? ghostShader : GameRenderer.getRendertypeEntityTranslucentShader()))
                .setTextureState(new TextureStateShard(t, false, false))
                .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                .setCullState(NO_CULL)
                .setLightmapState(LIGHTMAP)
                .setOverlayState(OVERLAY)
                .createCompositeState(true)));
    }

    /** The light its caster alone sees on it, laid over the body itself. */
    public static RenderType gleam(ResourceLocation texture) {
        return GLEAMS.computeIfAbsent(texture, t -> make("illusion_gleam", CompositeState.builder()
                .setShaderState(new ShaderStateShard(() -> gleamShader != null ? gleamShader : GameRenderer.getRendertypeEntityTranslucentShader()))
                .setTextureState(new TextureStateShard(t, false, false))
                .setTransparencyState(LIGHTNING_TRANSPARENCY)
                .setWriteMaskState(COLOR_WRITE)
                .setDepthTestState(LEQUAL_DEPTH_TEST)
                .setLayeringState(VIEW_OFFSET_Z_LAYERING)
                .setCullState(NO_CULL)
                .setLightmapState(LIGHTMAP)
                .setOverlayState(OVERLAY)
                .createCompositeState(false)));
    }

    /** Hides what is behind it, as the world does: its name says "entity_solid" (see SceneBuffers). */
    private static RenderType solid(String name, java.util.function.Supplier<ShaderInstance> shader, boolean near) {
        CompositeState.CompositeStateBuilder state = CompositeState.builder()
                .setShaderState(new ShaderStateShard(shader))
                .setTextureState(new TextureStateShard(STONE, false, false))
                .setCullState(NO_CULL)
                .setLightmapState(LIGHTMAP)
                .setOverlayState(OVERLAY);
        if (near) {
            // Laid on the ground itself
            state.setLayeringState(VIEW_OFFSET_Z_LAYERING);
        }
        return make("entity_solid_illusion_" + name, state.createCompositeState(false));
    }

    static VertexConsumer reality(MultiBufferSource buffer) {
        if (reality == null) {
            reality = solid("reality", () -> realityShader != null ? realityShader : GameRenderer.getRendertypeEntityCutoutNoCullShader(), false);
        }
        return buffer.getBuffer(reality);
    }

    static VertexConsumer floor(MultiBufferSource buffer) {
        if (floor == null) {
            floor = solid("floor", () -> floorShader != null ? floorShader : GameRenderer.getRendertypeEntityCutoutNoCullShader(), true);
        }
        return buffer.getBuffer(floor);
    }

    static VertexConsumer pit(MultiBufferSource buffer) {
        if (pit == null) {
            pit = solid("pit", () -> pitShader != null ? pitShader : GameRenderer.getRendertypeEntityCutoutNoCullShader(), true);
        }
        return buffer.getBuffer(pit);
    }

    /**
     * How a point of an illusion looks, as the colour it is drawn with: light at its {@code edges}, how much it is seen to
     * be an {@code image}, {@code glints} of gold over it, how much of it is {@code there}.
     */
    public static int look(float edges, float image, float glints, float there) {
        return b(there) << 24 | b(edges) << 16 | b(image) << 8 | b(glints);
    }

    private static int b(float k) {
        return Mth.clamp(Math.round(k * 255), 0, 255);
    }
}
