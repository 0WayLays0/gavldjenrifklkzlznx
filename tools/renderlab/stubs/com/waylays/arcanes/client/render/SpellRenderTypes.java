package com.waylays.arcanes.client.render;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** Render lab stand-in for the mod's own render types: a veil is drawn see-through, a glow added, as they blend in game. */
public final class SpellRenderTypes {
    private SpellRenderTypes() {}

    public static RenderType veil(ResourceLocation texture) {
        return RenderType.entityTranslucent(texture);
    }

    public static RenderType veilCull(ResourceLocation texture) {
        return RenderType.entityTranslucentCull(texture);
    }

    public static RenderType smoke(ResourceLocation texture) {
        return RenderType.entityTranslucent(texture);
    }

    public static RenderType glow(ResourceLocation texture) {
        return RenderType.eyes(texture);
    }
}
