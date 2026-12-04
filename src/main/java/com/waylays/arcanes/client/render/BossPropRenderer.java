package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.boss.BellModel;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.boss.Sculpt;
import com.waylays.arcanes.client.render.boss.BoardModel;
import com.waylays.arcanes.client.render.boss.ChainsModel;
import com.waylays.arcanes.client.render.boss.ClockModel;
import com.waylays.arcanes.client.render.boss.ColumnModel;
import com.waylays.arcanes.client.render.boss.CollapseModel;
import com.waylays.arcanes.client.render.boss.FistModel;
import com.waylays.arcanes.client.render.boss.KingModel;
import com.waylays.arcanes.client.render.boss.LotusModel;
import com.waylays.arcanes.client.render.boss.MaidenModel;
import com.waylays.arcanes.client.render.boss.PendulumModel;
import com.waylays.arcanes.client.render.boss.ScytheModel;
import com.waylays.arcanes.client.render.boss.EclipseModel;
import com.waylays.arcanes.client.render.boss.MawModel;
import com.waylays.arcanes.client.render.boss.MoonModel;
import com.waylays.arcanes.client.render.boss.PrismModel;
import com.waylays.arcanes.client.render.boss.StormModel;
import com.waylays.arcanes.client.render.boss.SwordModel;
import com.waylays.arcanes.client.render.boss.ThornsModel;
import com.waylays.arcanes.client.render.boss.WheelModel;
import com.waylays.arcanes.client.render.boss.WingsModel;
import com.waylays.arcanes.client.render.boss.BossVox;
import com.waylays.arcanes.client.render.vox.Vox;
import com.waylays.arcanes.client.render.vox.VoxMat;
import com.waylays.arcanes.client.render.vox.VoxShape;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.boss.BossProp;
import com.waylays.arcanes.entity.boss.BossTelegraph;
import com.waylays.arcanes.spells.boss.BellOfDoomSpell;
import com.waylays.arcanes.spells.boss.DivinePrismSpell;
import com.waylays.arcanes.spells.boss.InfernalCheckerboardSpell;
import com.waylays.arcanes.spells.boss.PendulumSpell;
import com.waylays.arcanes.spells.boss.ReapersScytheSpell;
import com.waylays.arcanes.spells.boss.ClockOfFateSpell;
import com.waylays.arcanes.spells.boss.SeraphWingsSpell;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Boss Magic scenery: a meteor (a burning mass of magma and blackstone in a halo of fire), a falling star, the giant
 * blade raised then brought down, a pillar of light; and the great attacks' scenery, each drawn by its own model.
 */
public class BossPropRenderer extends EntityRenderer<BossProp> {
    static final ResourceLocation BLADE = ArcanesOublies.id("textures/entity/boss/judgment_blade.png");
    static final ResourceLocation BEAM = ArcanesOublies.id("textures/entity/boss/beam.png");
    private static final int LIGHT = LightTexture.FULL_BRIGHT;
    /** The blade's swing down takes this many ticks, ending as its warning runs out. */
    private static final float SWING_TICKS = 6;

    public BossPropRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BossProp prop, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float age = prop.age(partialTicks);
        float since = prop.sinceArrival(partialTicks);
        if (age < 0 || since > prop.lingerTicks()) {
            return;
        }
        switch (prop.getKind()) {
            case METEOR -> meteor(prop, partialTicks, age, poseStack, buffer);
            case STAR -> star(prop, partialTicks, age, poseStack, buffer);
            case BLADE -> blade(prop, partialTicks, age, since, poseStack, buffer);
            case PILLAR -> pillar(prop, age, poseStack, buffer);
            default -> scene(prop, partialTicks, age, since, poseStack, buffer);
        }
        super.render(prop, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    /** The renderer's origin is the entity's drawn position; a falling prop is drawn where its schedule puts it. */
    private void toFall(BossProp prop, float partialTicks, PoseStack poseStack) {
        Vec3 at = prop.fallPosition(partialTicks);
        double x = Mth.lerp(partialTicks, prop.xOld, prop.getX());
        double y = Mth.lerp(partialTicks, prop.yOld, prop.getY());
        double z = Mth.lerp(partialTicks, prop.zOld, prop.getZ());
        poseStack.translate(at.x - x, at.y - y, at.z - z);
    }

    /** The meteor's rock: a ball of blackstone seven pixels across its radius, veined with magma and embers. */
    private static final VoxShape ROCK = VoxShape.ball(7, (x, y, z) -> {
        float n = BossMesh.hash(x * 73 + y * 151 + z * 37);
        return n < .22f ? VoxMat.MAGMA : n < .3f ? VoxMat.EMBER : n < .38f ? VoxMat.OBSIDIAN : VoxMat.BLACKSTONE;
    });
    /** A falling star: a cross of light cubes, like a star drawn in pixels, turned in three dimensions. */
    private static final VoxShape STAR_SHAPE = VoxShape.of(9, 9, 9, (x, y, z) -> {
        int dx = Math.abs(x - 4), dy = Math.abs(y - 4), dz = Math.abs(z - 4);
        int far = Math.max(dx, Math.max(dy, dz));
        int axes = (dx > 0 ? 1 : 0) + (dy > 0 ? 1 : 0) + (dz > 0 ? 1 : 0);
        if (far <= 1 && dx + dy + dz <= 2) {
            return VoxMat.HEAT;
        }
        return axes == 1 && far <= 4 ? VoxMat.LIGHT : null;
    }, 4.5f, 4.5f, 4.5f);

    private void meteor(BossProp prop, float partialTicks, float age, PoseStack poseStack, MultiBufferSource buffer) {
        float size = prop.getSize();
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, prop, partialTicks);
        Vox.Batch b = new Vox.Batch(LIGHT);
        poseStack.pushPose();
        toFall(prop, partialTicks, poseStack);
        Vector3f fall = prop.getTo().subtract(prop.getFrom()).normalize().toVector3f();
        Vector3f back = new Vector3f(fall).negate();
        // Fire streaming up behind the fall, pixel flames round the rock
        for (int k = 0; k < 10; k++) {
            float a = k * Mth.TWO_PI / 10 + age * .05f;
            Vector3f side = BossMesh.across(back).mul(Mth.cos(a) * size * .45f).add(new Vector3f(back).cross(BossMesh.across(back)).mul(Mth.sin(a) * size * .45f));
            b.flameAlong(poseStack.last(), view, side, back, size * .7f, size * (1.6f + .8f * BossMesh.hash(k * 7 + prop.getId())), Vox.fireFrame(age, k),
                    k % 3 == 0 ? 0xFFD080 : 0xFF6020);
        }
        BossVox.halo(b, poseStack.last(), view, new Vector3f(), size * 2.6f, 0xFF5020, .8f);
        // Embers shed behind it
        for (int k = 0; k < 12; k++) {
            float t = (age * .12f + BossMesh.hash(prop.getId() + k * 3)) % 1;
            Vector3f at = new Vector3f(back).mul(size * (.6f + 4 * t)).add(BossMesh.across(back).mul((BossMesh.hash(k * 5) - .5f) * size * (1 + t)));
            BossVox.mote(b, poseStack.last(), at, size * .12f * (1 - t * .6f), Vox.lit(t < .3f ? 0xFFE0A0 : 0xFF5020, 1 - t));
        }
        // The rock, tumbling
        poseStack.mulPose(Axis.YP.rotationDegrees(age * 7));
        poseStack.mulPose(Axis.XP.rotationDegrees(age * 11));
        b.shape(poseStack.last(), ROCK, size * .62f / 7, 0xFFFFFFFF, 0xFFA040);
        poseStack.popPose();
        b.flush(buffer);
    }

    private void star(BossProp prop, float partialTicks, float age, PoseStack poseStack, MultiBufferSource buffer) {
        float size = prop.getSize();
        int color = prop.getStyle().rune;
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, prop, partialTicks);
        Vox.Batch b = new Vox.Batch(LIGHT);
        poseStack.pushPose();
        toFall(prop, partialTicks, poseStack);
        // A beam of light streaking along the fall
        Vector3f d = prop.getTo().subtract(prop.getFrom()).normalize().toVector3f();
        Vector3f tail = new Vector3f(d).mul(-4 * size);
        b.beam(poseStack.last(), tail, new Vector3f(), size * .7f, age * .2f, Vox.lit(color, .8f));
        b.beam(poseStack.last(), new Vector3f(tail).mul(.6f), new Vector3f(), size * .3f, age * .3f, Vox.lit(0xFFFFFF, .8f));
        BossVox.halo(b, poseStack.last(), view, new Vector3f(), size * 2.4f, color, 1);
        poseStack.mulPose(Axis.YP.rotationDegrees(age * 20));
        poseStack.mulPose(Axis.ZP.rotationDegrees(35));
        b.shape(poseStack.last(), STAR_SHAPE, size * .9f / 9, 0xFFFFFFFF, BossMesh.mix(color, 0xFFFFFF, .5f));
        poseStack.popPose();
        b.flush(buffer);
    }

    /**
     * The blade: a giant sword of light (the Thousand Blades' shape, as tall as its strip is long) fades in standing on its
     * hilt at the start of the strip, point to the sky, then swings down along the strip in the last ticks before its
     * warning runs out, and fades out lying in it.
     */
    private void blade(BossProp prop, float partialTicks, float age, float since, PoseStack poseStack, MultiBufferSource buffer) {
        float length = prop.getSize();
        float appear = Mth.clamp(age / 15f, 0, 1);
        float fade = since > 0 ? 1 - since / prop.lingerTicks() : appear;
        // 0 standing, 90 lying along the strip
        float swing = Mth.clamp((since + SWING_TICKS) / SWING_TICKS, 0, 1);
        float tilt = Mth.HALF_PI * swing * swing;
        // Hovering and swaying a little while it waits
        float hover = (1 - swing) * (1.5f + Mth.sin(age * .15f) * .25f);
        Quaternionf turn = new Quaternionf().rotationY(-prop.getYRot() * Mth.DEG_TO_RAD).rotateX(tilt);
        Vector3f dir = turn.transform(new Vector3f(0, 1, 0));
        Vector3f flat = turn.transform(new Vector3f(1, 0, 0)), thick = turn.transform(new Vector3f(0, 0, 1));
        Vector3f tip = new Vector3f(dir).mul(length).add(0, hover, 0);
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, prop, partialTicks);
        SwordModel.sword(poseStack, buffer, view, tip, dir, flat, thick, length * 1.3f, 0xFFD25A, Mth.clamp(fade, 0, 1), LIGHT);
    }

    /** A pillar of light shooting up, then thinning out: a square beam, like a beacon's, and a ring of light at its foot. */
    private void pillar(BossProp prop, float age, PoseStack poseStack, MultiBufferSource buffer) {
        float life = Mth.clamp(age / (prop.lingerTicks() + 1), 0, 1);
        float grow = Mth.clamp(age / 3f, 0, 1);
        float width = prop.getSize() * (1 - life * .7f);
        float height = 14 * grow;
        int color = BossTelegraphRenderer.lighten(prop.getStyle().zone, .4f);
        Vox.Batch b = new Vox.Batch(LIGHT);
        PoseStack.Pose p = poseStack.last();
        b.beam(p, new Vector3f(), new Vector3f(0, height, 0), width, -age * .15f, Vox.lit(color, 1 - life));
        b.beam(p, new Vector3f(), new Vector3f(0, height * .8f, 0), width * .45f, -age * .25f, Vox.lit(0xFFFFFF, 1 - life));
        BossVox.ring(b, p, 0, .1f, 0, width * (.6f + life), color, 1 - life);
        BossVox.sparks(b, p, new Vector3f(), 8, width, age, 12, prop.getId(), color, 1 - life);
        b.flush(buffer);
    }

    /** The great attacks' scenery: each drawn by its own model, from where the prop stands. */
    private void scene(BossProp prop, float partialTicks, float age, float since, PoseStack poseStack, MultiBufferSource buffer) {
        Vec3 at = prop.getPosition(partialTicks);
        Vector3f from = prop.getFrom().subtract(at).toVector3f();
        Vector3f to = prop.getTo().subtract(at).toVector3f();
        int seed = prop.getId() * 31;
        float size = prop.getSize();
        float arg = prop.getArg();
        BossTelegraph.Style style = prop.getStyle();
        if (prop.getKind() == BossProp.Kind.WINGS) {
            Quaternionf turn = Axis.YP.rotationDegrees(-prop.getYRot());
            poseStack.pushPose();
            poseStack.mulPose(turn);
            WingsModel.draw(poseStack, buffer, WaterViews.of(this.entityRenderDispatcher, prop, partialTicks, Vec3.ZERO, turn), size, age, -since, arg,
                    SeraphWingsSpell.HALF_ANGLE * Mth.DEG_TO_RAD, seed, LIGHT);
            poseStack.popPose();
            return;
        }
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, prop, partialTicks);
        switch (prop.getKind()) {
            case SWORD -> SwordModel.draw(poseStack, buffer, view, from, age, -since, size, style.zone, seed, LIGHT);
            case WHEEL -> WheelModel.draw(poseStack, buffer, view, to, size, age, Mth.clamp((since + arg) / Math.max(1, arg), 0, 1), since, seed, LIGHT);
            case ECLIPSE -> EclipseModel.draw(poseStack, buffer, view, from.y, size, size * .24f, age, since, arg, seed, LIGHT);
            case MOON -> MoonModel.draw(poseStack, buffer, view, from, size, arg, age, prop.travel(partialTicks), since, seed, LIGHT);
            case MAW -> MawModel.draw(poseStack, buffer, view, size, age, -since, seed, LIGHT);
            case PRISM -> PrismModel.draw(poseStack, buffer, view, from.y, age, since, DivinePrismSpell.BEAMS, arg, DivinePrismSpell.STEP * Mth.DEG_TO_RAD,
                    DivinePrismSpell.INTERVAL, size, seed, LIGHT);
            case CHAINS -> ChainsModel.draw(poseStack, buffer, view, size, age, -since, seed, LIGHT);
            case STORM -> StormModel.storm(poseStack, buffer, view, from.y, size, age, since, seed, LIGHT);
            case BOLT -> StormModel.bolt(poseStack, buffer, view, from, since, seed, LIGHT);
            case THORNS -> ThornsModel.draw(poseStack, buffer, view, to, size, since, seed, LIGHT);
            // The newer attacks: their impact {@code arg} ticks after they show up
            case BELL -> BellModel.draw(poseStack, buffer, view, from, age, age - arg, BellOfDoomSpell.TOLL, size, style.zone, seed, LIGHT);
            case FIST -> FistModel.draw(poseStack, buffer, view, from, age, age - arg, arg, prop.getYRot(), size, style.zone, seed, LIGHT);
            case COLUMN -> ColumnModel.draw(poseStack, buffer, view, to, age, age - arg, size, style.zone, seed, LIGHT);
            case SCYTHE -> ScytheModel.draw(poseStack, buffer, view, age, age - arg, prop.getYRot(), size, ReapersScytheSpell.SWEEP, style.zone, seed, LIGHT);
            case MAIDEN -> MaidenModel.draw(poseStack, buffer, view, age, age - arg, prop.getYRot(), size, style.zone, seed, LIGHT);
            case KING -> KingModel.draw(poseStack, buffer, view, to, age, age - arg, prop.getYRot(), style.zone, seed, LIGHT);
            case CLOCK -> ClockModel.draw(poseStack, buffer, view, age, age - arg, prop.getYRot(), ClockOfFateSpell.SLICES, ClockOfFateSpell.STEP, size, style.zone,
                    seed, LIGHT);
            case LOTUS -> LotusModel.draw(poseStack, buffer, view, age, age - arg, size, prop.getYRot(), style.zone, seed, LIGHT);
            case BOARD -> BoardModel.draw(poseStack, buffer, view, age, age - arg, prop.getYRot(), InfernalCheckerboardSpell.CELL, InfernalCheckerboardSpell.GRID,
                    InfernalCheckerboardSpell.WAVE, new int[] {BossTelegraph.Style.CRIMSON.zone, BossTelegraph.Style.VOID.zone}, seed, LIGHT);
            case PENDULUM -> PendulumModel.draw(poseStack, buffer, view, from, age, age - arg, PendulumSpell.SWING, PendulumSpell.SWINGS, prop.getYRot(), size, style.zone,
                    seed, LIGHT);
            case COLLAPSE -> CollapseModel.draw(poseStack, buffer, view, from, age, age - arg, size, style.zone, seed, LIGHT);
            default -> {
            }
        }
    }

    @Override
    public boolean shouldRender(BossProp entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(BossProp entity) {
        return BLADE;
    }
}
