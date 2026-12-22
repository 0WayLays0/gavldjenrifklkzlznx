package com.waylays.arcanes.client.render.illusion;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.entity.illusion.Figment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * Those who are not there ({@link Figment}), with the skin, the clothes and the name of the one they are the image of (see
 * {@link Likeness}). Nothing gives a double away, but to its own caster, who sees a light on it. An image sent far away and
 * an echo are seen for what they are, a little: light.
 */
public class FigmentRenderer extends EntityRenderer<Figment> {
    /** The light only their caster sees on them. */
    static final int GLEAM = IllusionLook.look(.62f, 0, .5f, 1);

    public FigmentRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = .5f;
    }

    @Override
    public ResourceLocation getTextureLocation(Figment f) {
        return DefaultPlayerSkin.getDefaultTexture();
    }

    /** Crouching, it is a little lower, as a player is. */
    @Override
    public Vec3 getRenderOffset(Figment f, float pt) {
        return f.isCrouching() ? new Vec3(0, f.getScale() * -2 / 16.0, 0) : super.getRenderOffset(f, pt);
    }

    @Override
    public void render(Figment f, float yaw, float pt, PoseStack ps, MultiBufferSource out, int light) {
        float there = f.there(pt);
        Likeness like = there <= .004f ? null : Likeness.of(f);
        if (like == null) {
            return;
        }
        if (Minecraft.getInstance().options.getCameraType().isFirstPerson() && this.entityRenderDispatcher.distanceToSqr(f.getX(), f.getEyeY(), f.getZ()) < .7 * .7) {
            // It steps out of one's own body: one does not see the inside of its head
            return;
        }
        Vec3 astray = IllusionClient.astray(f, pt);
        ps.translate(astray.x, astray.y, astray.z);
        Figment.Role role = f.role();
        int look = switch (role) {
            case PROJECTION -> IllusionLook.look(.55f, .30f, .45f, there);
            case ECHO -> IllusionLook.look(.75f, .45f, .55f, there);
            case AFTERIMAGE -> IllusionLook.look(.9f, .25f + .5f * (1 - there), 0, there);
            default -> there >= .996f ? 0 : IllusionLook.look(.15f, 0, 0, there);
        };
        boolean mine = Minecraft.getInstance().player != null && Minecraft.getInstance().player.getId() == f.originalId();
        if (look == 0) {
            // In all points like a true one
            like.draw(pt, ps, out, light);
        } else {
            SceneBuffers b = SceneBuffers.begin();
            like.draw(pt, ps, new Ghosts(b, look, false), light);
            b.flush(out);
        }
        if (role == Figment.Role.AFTERIMAGE) {
            return;
        }
        if (mine && look == 0) {
            SceneBuffers b = SceneBuffers.begin();
            like.draw(pt, ps, new Ghosts(b, GLEAM, true), light);
            b.flush(out);
        }
        if (role != Figment.Role.GUARD && !mine && Likeness.named(f)) {
            Likeness.name(like.name(), f.getBbHeight(), f.isDiscrete(), ps, out, light);
        }
    }
}
