package com.waylays.arcanes.client.render.terra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.WaterViews;
import com.waylays.arcanes.client.render.water.WaterMesh.View;
import com.waylays.arcanes.entity.terra.Ground;
import com.waylays.arcanes.entity.terra.TerraScene;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/** Draws each scene of Earth and Stone magic, on the ground as it lies and with the very blocks it is made of. */
public class TerraSceneRenderer extends EntityRenderer<TerraScene> {
    private final BlockRenderDispatcher blocks;

    public TerraSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public boolean shouldRender(TerraScene scene, Frustum frustum, double x, double y, double z) {
        // Far larger than its box
        return true;
    }

    @Override
    public void render(TerraScene s, float yaw, float pt, PoseStack ps, MultiBufferSource out, int light) {
        // The light of the air over the ground it stands on (the scene's own place may be in a block)
        light = LevelRenderer.getLightColor(s.level(), BlockPos.containing(s.getX(), s.getY() + 1, s.getZ()));
        SceneBuffers buffer = SceneBuffers.begin();
        View view = WaterViews.of(this.entityRenderDispatcher, s, pt);
        float age = s.age(pt), since = s.sinceFlash(pt);
        LivingEntity caster = s.caster();
        Vector3f feet = caster == null ? new Vector3f() : caster.getPosition(pt).subtract(s.getPosition(pt)).toVector3f();
        switch (s.getKind()) {
            case STRIKE -> TerraModels.strike(s, land(s, false), age, ps, buffer, view, light);
            case TREMOR -> TerraModels.tremor(s, land(s, false), age, ps, buffer, view, light);
            case BASTION -> TerraModels.bastion(s, age, since, feet, ps, buffer, view, light);
            case STRIDE -> TerraModels.stride(s, land(s, true), age, since, feet, ps, buffer, view, light);
            case LANCE -> TerraModels.lance(s, age, since, pt, ps, buffer, view, light);
            case SHARD -> TerraModels.shard(s, age, since, ps, buffer, view, light);
            case PRISON -> TerraModels.prison(s, land(s, false), age, ps, buffer, view, light);
            case DANCE -> TerraModels.dance(s, age, since, pt, feet, ps, buffer, view, light);
            case CATHEDRAL -> CathedralModel.cathedral(s, land(s, false), age, ps, buffer, view, light);
            case GROWTH -> CathedralModel.growth(s, land(s, false), age, ps, buffer, view, light);
            case JUDGMENT -> TitanModel.judgment(s, land(s, false), age, ps, buffer, view, light);
        }
        buffer.flush(out);
    }

    /** The ground under {@code s}: read once and kept with it; for one that goes with its caster, again as it moves. */
    private Land land(TerraScene s, boolean moves) {
        if (s.cache instanceof Read r && (!moves || r.place.equals(s.position()))) {
            return r;
        }
        Read r = new Read(s.level(), s.position(), blocks);
        s.cache = r;
        return r;
    }

    private static final class Read extends Land {
        private record Column(float y, BlockState top) {}

        private final Level level;
        private final Vec3 place;
        private final BlockRenderDispatcher blocks;
        private final Map<Long, Column> columns = new HashMap<>();

        Read(Level level, Vec3 place, BlockRenderDispatcher blocks) {
            super((float) (place.x - Mth.floor(place.x)), (float) (place.z - Mth.floor(place.z)));
            this.level = level;
            this.place = place;
            this.blocks = blocks;
        }

        private Column column(float x, float z) {
            int cx = Mth.floor(place.x) + Mth.floor(x + fx), cz = Mth.floor(place.z) + Mth.floor(z + fz);
            return columns.computeIfAbsent((long) cx << 32 | cz & 0xFFFFFFFFL, key -> {
                Vec3 at = Ground.at(level, new Vec3(cx + .5, place.y, cz + .5), 4, 6);
                if (at == null) {
                    return new Column(Float.NaN, Blocks.STONE.defaultBlockState());
                }
                BlockState top = level.getBlockState(BlockPos.containing(at.x, at.y - .05, at.z));
                return new Column((float) (at.y - place.y), top.getRenderShape() == RenderShape.MODEL && !top.hasBlockEntity() ? top : Blocks.STONE.defaultBlockState());
            });
        }

        @Override
        public float y(float x, float z) {
            return column(x, z).y;
        }

        @Override
        public void block(PoseStack ps, MultiBufferSource buffer, float x, float z, int light) {
            ps.pushPose();
            ps.translate(-.5f, -.5f, -.5f);
            blocks.renderSingleBlock(column(x, z).top, ps, buffer, light, OverlayTexture.NO_OVERLAY);
            ps.popPose();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(TerraScene s) {
        return TerraLook.STONE;
    }
}
