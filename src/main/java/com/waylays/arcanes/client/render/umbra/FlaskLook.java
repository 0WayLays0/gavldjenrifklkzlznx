package com.waylays.arcanes.client.render.umbra;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;

/**
 * What the potions are made of, each stuff its own shader (shaders/core/flask_*): glass and crystal that mirror a room and
 * deepen at their edges, black glass one cannot see into, a brew and a lightning with depth to them, smoke and glow with no
 * surface, worked metal.
 */
public abstract class FlaskLook extends RenderType {
    public enum Stuff {METAL, BREW, JET, PLASMA, GLOW, GLASS, SMOKE}

    private static final Map<Stuff, ShaderInstance> SHADERS = new EnumMap<>(Stuff.class);
    private static final Map<Stuff, RenderType> TYPES = new EnumMap<>(Stuff.class);

    private FlaskLook(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    static void load(RegisterShadersEvent event) throws IOException {
        for (String file : new String[]{"metal", "brew", "jet", "plasma", "glass", "soft"}) {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ArcanesOublies.id("flask_" + file), DefaultVertexFormat.NEW_ENTITY), loaded -> {
                for (Stuff s : Stuff.values()) {
                    if (file.equals(file(s))) {
                        SHADERS.put(s, loaded);
                    }
                }
            });
        }
    }

    private static String file(Stuff s) {
        return switch (s) {
            case METAL -> "metal";
            case BREW -> "brew";
            case JET -> "jet";
            case PLASMA -> "plasma";
            case GLASS -> "glass";
            case GLOW, SMOKE -> "soft";
        };
    }

    /** The render type of {@code stuff}. The solid ones say "entity_solid" in their name: SceneBuffers draws those first. */
    public static RenderType of(Stuff stuff) {
        return TYPES.computeIfAbsent(stuff, s -> {
            boolean solid = s == Stuff.METAL || s == Stuff.BREW || s == Stuff.JET, light = s == Stuff.PLASMA || s == Stuff.GLOW;
            ResourceLocation texture = switch (s) {
                case METAL -> VoidBodies.tex("iron");
                case GLASS -> VoidBodies.tex("crystal");
                case SMOKE -> VoidBodies.tex("glass");
                default -> VoidBody.WHITE;
            };
            ShaderStateShard shader = new ShaderStateShard(() -> {
                ShaderInstance own = SHADERS.get(s);
                return own != null ? own : solid ? GameRenderer.getRendertypeEntityCutoutNoCullShader() : GameRenderer.getRendertypeEntityTranslucentShader();
            });
            CompositeState.CompositeStateBuilder state = CompositeState.builder().setShaderState(shader).setTextureState(new TextureStateShard(texture, false, false))
                    .setCullState(NO_CULL).setLightmapState(LIGHTMAP).setOverlayState(OVERLAY);
            if (!solid) {
                state.setTransparencyState(light ? LIGHTNING_TRANSPARENCY : TRANSLUCENT_TRANSPARENCY).setWriteMaskState(COLOR_WRITE);
            }
            return create(ArcanesOublies.MODID + (solid ? "_entity_solid_flask" : "_flask"), DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false,
                    s == Stuff.GLASS || s == Stuff.SMOKE, state.createCompositeState(true));
        });
    }
}
