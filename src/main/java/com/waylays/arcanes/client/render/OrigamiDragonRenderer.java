package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.book.OrigamiDragon;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The Origami Dragon, as {@link OrigamiArt} folds it: its body follows the path it flew (the tail trails behind its turns), its
 * wings beat when it is slow and are held out when it is fast; on the ground it stands on its four feet, its wings folded away.
 * <p>
 * When it appears every fold starts as a square of one creased sheet of white paper, and they fold into place one after
 * the other from the head to the tail; at the end they unfold back into the sheet.
 */
public class OrigamiDragonRenderer extends EntityRenderer<OrigamiDragon> {
    private static final ResourceLocation[] FACES = {ArcanesOublies.id("textures/entity/origami_washi.png"), ArcanesOublies.id("textures/entity/origami_pattern.png"),
            ArcanesOublies.id("textures/entity/umbra/white.png")};
    private static final int BEHIND = 12;
    private static final float SPACING = .5f, SHEET = 6.5f;

    private final OrigamiArt art = new OrigamiArt();

    public OrigamiDragonRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 1.3f;
    }

    @Override
    public void render(OrigamiDragon entity, float entityYaw, float pt, PoseStack ps, MultiBufferSource buffer, int packedLight) {
        float age = entity.tickCount + pt;
        int duration = entity.getDuration();
        // 1 = a dragon, 0 = a flat sheet
        float unfold = Mth.clamp((age - 8) / (OrigamiDragon.UNFOLD_TICKS - 8), 0f, 1f);
        float refold = Mth.clamp((age - (duration - OrigamiDragon.FOLD_TICKS)) / (OrigamiDragon.FOLD_TICKS - 4), 0f, 1f);
        float shape = Math.min(unfold, 1 - refold), sheet = Mth.clamp(age / 8f, 0f, 1f);
        Vec3 heading = entity.getHeading(pt);
        Vector3f f = heading.toVector3f(), u = OrigamiDragon.up(heading).toVector3f();
        float stands = Mth.lerp(pt, entity.standingO, entity.standing);
        stands = stands * stands * (3 - 2 * stands);
        Vec3 last = entity.getTrailPoint(0), before = entity.getTrailPoint(1);
        double speed = last != null && before != null ? last.distanceTo(before) : 0;
        // Beats hard when slow, glides with its wings held out when fast
        float glide = (float) Mth.clamp((speed - .55) / .45, 0, 1), rate = .30f - .10f * glide;
        float arm = Mth.lerp(glide, .28f + .55f * Mth.sin(age * rate), .14f + .07f * Mth.sin(age * rate)), hand = Mth.lerp(glide, .10f + .55f * Mth.sin(age * rate - .9f), .02f + .08f * Mth.sin(age * rate - .9f));
        float jaws = entity.isBreathing() ? .85f + .15f * Mth.sin(age * 1.4f) : .10f + .05f * Mth.sin(age * .09f), nod = entity.isVehicle() ? .5f : entity.isBreathing() ? .3f : 0;
        art.build(OrigamiArt.spine(f, u, followPath(entity, pt, heading, stands, age), nod, age), new OrigamiArt.Stance(arm, hand, stands, jaws, stands, age));

        ps.pushPose();
        // On its feet it breathes; in the air it rides its own beat
        ps.translate(0, OrigamiDragon.CHEST + .02f * Mth.sin(age * .09f) * stands - .05f * (1 - stands) * (1 - glide) * Mth.sin(age * rate + .5f), 0);
        // Paper gleams a little even at night
        int light = LightTexture.pack(Math.max(LightTexture.block(packedLight), 9), LightTexture.sky(packedLight)), count = art.folds.size();
        Vector3f flat = new Vector3f(f.x, 0, f.z);
        flat = flat.lengthSquared() < 1.0E-4f ? new Vector3f(0, 0, 1) : flat.normalize();
        Vector3f right = new Vector3f(flat).cross(0, 1, 0);
        int grid = (int) Math.ceil(Math.sqrt(count / 2.0));
        float cell = SHEET * sheet / grid, half = SHEET * sheet * .5f;
        for (int face = 0; face < FACES.length; face++) {
            VertexConsumer paper = buffer.getBuffer(RenderType.entityCutoutNoCull(FACES[face]));
            for (int k = 0; k < count; k++) {
                OrigamiArt.Fold q = art.folds.get(k);
                if (q.face() != face) {
                    continue;
                }
                if (shape >= 1) {
                    OrigamiArt.emit(paper, ps.last(), q, q.a(), q.b(), q.c(), light);
                    continue;
                }
                // Where it lies on the unfolded sheet: half of one square of the crease grid. Head first, tail last
                int square = k / 2;
                float x = (square % grid) * cell - half, z = (square / grid) * cell - half, t = Mth.clamp((shape - k / (float) count * .45f) / .55f, 0f, 1f);
                t = t * t * (3 - 2 * t);
                Vector3f p11 = sheet(right, flat, x + cell, z + cell, age), a = sheet(right, flat, x, z, age), b = k % 2 == 0 ? sheet(right, flat, x + cell, z, age) : p11, c = k % 2 == 0 ? p11 : sheet(right, flat, x, z + cell, age);
                OrigamiArt.Fold white = new OrigamiArt.Fold(q.a(), q.b(), q.c(), q.ua(), q.va(), q.ub(), q.vb(), q.uc(), q.vc(), blend(0xFFFFFDF8, q.color(), t), face);
                OrigamiArt.emit(paper, ps.last(), white, a.lerp(q.a(), t), new Vector3f(b).lerp(q.b(), t), new Vector3f(c).lerp(q.c(), t), light);
            }
        }
        if (shape > .9f) {
            // Its eyes light up once the head has folded
            VertexConsumer glow = buffer.getBuffer(SpellRenderTypes.glow(FACES[2]));
            float on = (shape - .9f) * 10 * (Math.abs(age % 97 - 90) < 2 ? .1f : 1);
            for (OrigamiArt.Fold q : art.eyes) {
                OrigamiArt.Fold lit = new OrigamiArt.Fold(q.a(), q.b(), q.c(), 0, 0, 1, 0, 1, 1, blend(0xFF000000, 0xFFFFC95E, on), q.face());
                OrigamiArt.emit(glow, ps.last(), lit, q.a(), q.b(), q.c(), LightTexture.FULL_BRIGHT);
            }
        }
        ps.popPose();
        super.render(entity, entityYaw, pt, ps, buffer, packedLight);
    }

    private static int blend(int a, int b, float t) {
        int r = Math.round(Mth.lerp(t, a >> 16 & 255, b >> 16 & 255)), g = Math.round(Mth.lerp(t, a >> 8 & 255, b >> 8 & 255)), l = Math.round(Mth.lerp(t, a & 255, b & 255));
        return 0xFF000000 | r << 16 | g << 8 | l;
    }

    /** A point of the unfolded sheet, which ripples gently while it hangs in the air. */
    private static Vector3f sheet(Vector3f right, Vector3f ahead, float x, float z, float age) {
        return new Vector3f(right).mul(x).add(new Vector3f(ahead).mul(z)).add(0, Mth.sin(age * .3f + x * 1.3f) * .12f + Mth.cos(age * .23f + z * 1.1f) * .08f, 0);
    }

    /** Points every {@link #SPACING} blocks back along the path it flew, from its chest; straight on past the recorded part; to the ground when it stands. */
    private static List<Vector3f> followPath(OrigamiDragon entity, float pt, Vec3 heading, float stands, float age) {
        List<Vector3f> out = new ArrayList<>();
        Vec3 origin = entity.getPosition(pt), cursor = origin, dir = heading.scale(-1);
        Vec3 side = heading.cross(new Vec3(0, 1, 0)), across = side.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : side.normalize();
        double need = SPACING;
        int k = 0;
        while (out.size() < BEHIND) {
            Vec3 next = entity.getTrailPoint(k);
            double d = next == null ? 0 : next.distanceTo(cursor);
            if (next != null && d < need) {
                need -= d;
                cursor = next;
                k++;
                continue;
            }
            if (next != null) {
                dir = next.subtract(cursor).scale(1 / d);
            }
            cursor = cursor.add(dir.scale(need));
            need = SPACING;
            int i = out.size();
            float t = (i + 1f) / BEHIND;
            // A slow sway, growing toward the tail
            Vec3 at = cursor.subtract(origin).add(across.scale(Mth.sin(age * Mth.lerp(stands, .20f, .06f) - i * .62f) * Mth.lerp(stands, .16f, .34f) * t));
            out.add(at.subtract(0, stands * .72 * t * t, 0).toVector3f());
        }
        return out;
    }

    @Override
    public ResourceLocation getTextureLocation(OrigamiDragon entity) {
        return FACES[0];
    }
}
