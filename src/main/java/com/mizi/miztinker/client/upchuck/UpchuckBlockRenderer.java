package com.mizi.miztinker.client.upchuck;

import com.mizi.miztinker.entity.UpchuckBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.client.RenderTypeHelper;
import net.minecraftforge.client.model.data.ModelData;

import java.util.Map;
import java.util.WeakHashMap;

/** Reuses real block models, biome tinting, liquid meshing and registered block-entity renderers. */
public final class UpchuckBlockRenderer extends EntityRenderer<UpchuckBlockEntity> {
    private final Map<UpchuckBlockEntity, Snapshot> snapshots = new WeakHashMap<>();

    public UpchuckBlockRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override
    public boolean shouldRender(UpchuckBlockEntity entity, net.minecraft.client.renderer.culling.Frustum frustum,
                                double x, double y, double z) {
        return frustum.isVisible(entity.getBoundingBoxForCulling());
    }

    @Override
    public void render(UpchuckBlockEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        Minecraft minecraft = Minecraft.getInstance();
        Snapshot snapshot = snapshots.computeIfAbsent(entity, Snapshot::new);
        BlockState state = entity.block();
        var dispatcher = minecraft.getBlockRenderer();
        pose.pushPose();
        float scale = entity.scale(partialTick);
        pose.scale(scale, scale, scale);
        pose.translate(-0.5, -0.5, -0.5);
        if (state.getRenderShape() == RenderShape.MODEL) {
            var model = dispatcher.getBlockModel(state);
            ModelData data = model.getModelData(snapshot, entity.origin(), state, snapshot.modelData);
            for (var type : model.getRenderTypes(state, RandomSource.create(state.getSeed(entity.origin())), data)) {
                var moving = RenderTypeHelper.getMovingBlockRenderType(type);
                dispatcher.getModelRenderer().tesselateBlock(snapshot, model, state, entity.origin(), pose,
                        buffers.getBuffer(moving), false, RandomSource.create(), state.getSeed(entity.origin()),
                        OverlayTexture.NO_OVERLAY, data, moving);
            }
        }
        if (snapshot.tile != null && !snapshot.tileFailed) {
            try {
                minecraft.getBlockEntityRenderDispatcher().renderItem(snapshot.tile, pose, buffers,
                        LevelRenderer.getLightColor(snapshot, state, entity.origin()), OverlayTexture.NO_OVERLAY);
            } catch (RuntimeException error) {
                snapshot.tileFailed = true;
                com.mojang.logging.LogUtils.getLogger().debug("Unable to render captured block entity {}", state, error);
            }
        }
        FluidState fluid = state.getFluidState();
        if (!fluid.isEmpty()) {
            pose.pushPose();
            BlockPos origin = entity.origin();
            pose.translate(-(origin.getX() & 15), -(origin.getY() & 15), -(origin.getZ() & 15));
            dispatcher.renderLiquid(origin, snapshot,
                    new TransformedVertices(buffers.getBuffer(ItemBlockRenderTypes.getRenderLayer(fluid)), pose.last()), state, fluid);
            pose.popPose();
        }
        pose.popPose();
    }

    private static final class Snapshot implements BlockAndTintGetter {
        final net.minecraft.client.multiplayer.ClientLevel level;
        final BlockPos origin;
        final BlockState state;
        final BlockEntity tile;
        final ModelData modelData;
        boolean tileFailed;

        Snapshot(UpchuckBlockEntity entity) {
            level = (net.minecraft.client.multiplayer.ClientLevel) entity.level();
            origin = entity.origin();
            state = entity.block();
            BlockEntity original = level.getBlockEntity(origin);
            tile = entity.blockData().isEmpty() ? null : BlockEntity.loadStatic(origin, state, entity.blockData());
            if (tile != null) {
                tile.setLevel(level);
                tile.handleUpdateTag(entity.blockData());
            }
            modelData = original != null ? original.getModelData() : tile != null ? tile.getModelData() : ModelData.EMPTY;
        }
        @Override public BlockState getBlockState(BlockPos pos) { return origin.equals(pos) ? state : level.getBlockState(pos); }
        @Override public FluidState getFluidState(BlockPos pos) { return getBlockState(pos).getFluidState(); }
        @Override public BlockEntity getBlockEntity(BlockPos pos) { return origin.equals(pos) ? tile : level.getBlockEntity(pos); }
        @Override public float getShade(Direction direction, boolean shade) { return level.getShade(direction, shade); }
        @Override public LevelLightEngine getLightEngine() { return level.getLightEngine(); }
        @Override public int getBlockTint(BlockPos pos, ColorResolver resolver) { return level.getBlockTint(pos, resolver); }
        @Override public int getHeight() { return level.getHeight(); }
        @Override public int getMinBuildHeight() { return level.getMinBuildHeight(); }
    }

    private record TransformedVertices(VertexConsumer delegate, PoseStack.Pose pose) implements VertexConsumer {
        @Override public VertexConsumer vertex(double x, double y, double z) { delegate.vertex(pose.pose(), (float) x, (float) y, (float) z); return this; }
        @Override public VertexConsumer color(int r, int g, int b, int a) { delegate.color(r, g, b, a); return this; }
        @Override public VertexConsumer uv(float u, float v) { delegate.uv(u, v); return this; }
        @Override public VertexConsumer overlayCoords(int u, int v) { delegate.overlayCoords(u, v); return this; }
        @Override public VertexConsumer uv2(int u, int v) { delegate.uv2(u, v); return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { delegate.normal(pose.normal(), x, y, z); return this; }
        @Override public void endVertex() { delegate.endVertex(); }
        @Override public void defaultColor(int r, int g, int b, int a) { delegate.defaultColor(r, g, b, a); }
        @Override public void unsetDefaultColor() { delegate.unsetDefaultColor(); }
    }

    @Override public ResourceLocation getTextureLocation(UpchuckBlockEntity entity) { return TextureAtlas.LOCATION_BLOCKS; }
}
