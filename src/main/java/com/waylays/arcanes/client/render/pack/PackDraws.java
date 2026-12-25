package com.waylays.arcanes.client.render.pack;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nullable;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

/**
 * How the mod is seen under a shader pack (Iris), whichever it is. A pack draws the world its own way, in several pictures it then makes one of; while it does, Iris lets nothing be drawn by a shader it
 * does not know (it closes the colour and the depth to it), and what is only light or veil goes where that pack puts such things, or nowhere. So what the mod draws with shaders of its own, and what it
 * draws see-through, is not drawn then: it is kept as it was about to be (its points, how the world was seen, its render type), and drawn once the pack's picture is made, against the depth of the
 * world: the very same textures and shaders, as without a pack. What is solid and drawn the game's way is left to the pack, that lights it and gives it a shadow as it does everything.
 * Without a pack nothing here does anything. (What tells when: LevelRendererPackMixin, RenderStateShardPackMixin, BufferUploaderPackMixin.)
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class PackDraws {
    private static final BooleanSupplier PACK = ask("isShaderPackInUse"), SHADOWS = ask("isRenderingShadowPass");
    /** What there is to know of a render type of the mod: solid, by the game's shaders; see-through, by them; by a shader of the mod, solid; or see-through. */
    private static final int SOLID = 0, CLEAR = 1, OWN_SOLID = 2, OWN_CLEAR = 3;
    private static final Map<RenderType, Integer> KINDS = new IdentityHashMap<>();

    /** One drawing kept: its points, its render type, how the world was seen and coloured. */
    private static final class Kept {
        final VertexBuffer points = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
        final Matrix4f view = new Matrix4f(), lens = new Matrix4f();
        final float[] colour = new float[4], fog = new float[4];
        float fogStart, fogEnd;
        FogShape fogShape = FogShape.SPHERE;
        RenderType type;
    }

    private static final List<Kept> KEPT = new ArrayList<>();
    private static int count;
    private static boolean inside;
    @Nullable
    private static RenderType current;

    private PackDraws() {}

    private static BooleanSupplier ask(String what) {
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            MethodHandle h = MethodHandles.publicLookup().findVirtual(api, what, MethodType.methodType(boolean.class)).bindTo(api.getMethod("getInstance").invoke(null));
            return () -> {
                try {
                    return (boolean) h.invoke();
                } catch (Throwable e) {
                    return false;
                }
            };
        } catch (ReflectiveOperationException | LinkageError e) {
            // No Iris: no packs
            return () -> false;
        }
    }

    /** Whether a shader pack draws the world. */
    public static boolean inUse() {
        return PACK.getAsBoolean();
    }

    /** When to draw what is to lie over the whole world so far, for whoever does it by hand: at {@code usual}; under a pack, only once its picture is made. */
    public static RenderLevelStageEvent.Stage when(RenderLevelStageEvent.Stage usual) {
        return inUse() ? RenderLevelStageEvent.Stage.AFTER_LEVEL : usual;
    }

    // ---------------------------------------------------------------- what the mixins tell

    /** The world begins to be drawn. */
    public static void begins() {
        inside = PACK.getAsBoolean();
        current = null;
        count = 0;
    }

    /** It is drawn. */
    public static void ends() {
        inside = false;
        current = null;
    }

    public static boolean inside() {
        return inside;
    }

    /** One of the mod's render types (known by its name) is about to be drawn with. */
    public static void sets(RenderType type) {
        current = type;
    }

    public static void clears(RenderType type) {
        if (type == current) {
            current = null;
        }
    }

    /** Something is about to be drawn; true if it is not to be, for now. */
    public static boolean keeps(MeshData mesh) {
        RenderType type = current;
        if (!inside || type == null) {
            return false;
        }
        int kind = KINDS.computeIfAbsent(type, PackDraws::look);
        if (SHADOWS.getAsBoolean()) {
            // Light and veils give no shadow; what is solid does, by the pack's own way of drawing creatures
            if (kind == CLEAR || kind == OWN_CLEAR) {
                mesh.close();
                return true;
            }
            if (kind == OWN_SOLID) {
                RenderSystem.setShader(GameRenderer::getRendertypeEntityCutoutNoCullShader);
            }
            return false;
        }
        if (kind == SOLID) {
            return false;
        }
        if (count == KEPT.size()) {
            KEPT.add(new Kept());
        }
        Kept k = KEPT.get(count++);
        k.type = type;
        k.view.set(RenderSystem.getModelViewMatrix());
        k.lens.set(RenderSystem.getProjectionMatrix());
        System.arraycopy(RenderSystem.getShaderColor(), 0, k.colour, 0, 4);
        System.arraycopy(RenderSystem.getShaderFogColor(), 0, k.fog, 0, 4);
        k.fogStart = RenderSystem.getShaderFogStart();
        k.fogEnd = RenderSystem.getShaderFogEnd();
        k.fogShape = RenderSystem.getShaderFogShape();
        k.points.bind();
        // (closes it too)
        k.points.upload(mesh);
        VertexBuffer.unbind();
        return true;
    }

    /** What {@code type} is, asked once, while it is set to be drawn with. */
    private static int look(RenderType type) {
        ShaderInstance shader = RenderSystem.getShader();
        boolean own = shader != null && shader.getName().startsWith(ArcanesOublies.MODID), clear = GL11.glIsEnabled(GL11.GL_BLEND);
        ArcanesOublies.LOGGER.debug("[Pack] {}: {}, {}", type.toString().split(":", 2)[0], own ? "its own shader" : "the game's", clear ? "see-through" : "solid");
        return own ? clear ? OWN_CLEAR : OWN_SOLID : clear ? CLEAR : SOLID;
    }

    // ---------------------------------------------------------------- the end of the world's picture

    private static boolean told;

    /**
     * Before anything is drawn over the finished picture: that depth is looked at and marked, and all colours written, whatever the pack's last pass has left (its own are drawn on the whole screen, with
     * none of that). Set the other way first: the game leaves out what it believes is so already.
     */
    public static void clean() {
        if (!told && inUse()) {
            told = true;
            ArcanesOublies.LOGGER.info("[Pack] left by the shader pack: depth marked {}, looked at {} (by {}), blending {}", GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK), GL11.glIsEnabled(GL11.GL_DEPTH_TEST),
                    GL11.glGetInteger(GL11.GL_DEPTH_FUNC), GL11.glIsEnabled(GL11.GL_BLEND));
        }
        RenderSystem.depthMask(false);
        RenderSystem.depthMask(true);
        RenderSystem.colorMask(false, false, false, false);
        RenderSystem.colorMask(true, true, true, true);
        RenderSystem.depthFunc(GL11.GL_ALWAYS);
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.disableDepthTest();
        RenderSystem.enableDepthTest();
    }

    /** The pack's picture is made: all that was kept, in the order it came. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void last(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || count == 0) {
            return;
        }
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        main.bindWrite(false);
        float[] colour = RenderSystem.getShaderColor().clone(), fog = RenderSystem.getShaderFogColor().clone();
        float start = RenderSystem.getShaderFogStart(), end = RenderSystem.getShaderFogEnd();
        FogShape shape = RenderSystem.getShaderFogShape();
        clean();
        for (int i = 0; i < count; i++) {
            Kept k = KEPT.get(i);
            k.type.setupRenderState();
            RenderSystem.setShaderColor(k.colour[0], k.colour[1], k.colour[2], k.colour[3]);
            RenderSystem.setShaderFogColor(k.fog[0], k.fog[1], k.fog[2], k.fog[3]);
            RenderSystem.setShaderFogStart(k.fogStart);
            RenderSystem.setShaderFogEnd(k.fogEnd);
            RenderSystem.setShaderFogShape(k.fogShape);
            ShaderInstance shader = RenderSystem.getShader();
            if (shader != null) {
                k.points.bind();
                k.points.drawWithShader(k.view, k.lens, shader);
            }
            k.type.clearRenderState();
        }
        VertexBuffer.unbind();
        count = 0;
        RenderSystem.setShaderColor(colour[0], colour[1], colour[2], colour[3]);
        RenderSystem.setShaderFogColor(fog[0], fog[1], fog[2], fog[3]);
        RenderSystem.setShaderFogStart(start);
        RenderSystem.setShaderFogEnd(end);
        RenderSystem.setShaderFogShape(shape);
        main.bindWrite(false);
    }
}
