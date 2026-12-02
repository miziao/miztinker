package com.mizi.miztinker.tcon_gun.client;

import com.mizi.miztinker.tcon_gun.entity.TinkerGunMountEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.entity.LivingEntity;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfo;
import slimeknights.tconstruct.library.client.model.tools.MaterialModel;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Three separately textured cuboid models, each using its own Tinkers material variant. */
public final class TinkerGunMountRenderer extends EntityRenderer<TinkerGunMountEntity> {
    private static final String[] PARTS = {"left_leg", "right_leg", "top"};
    private static final Map<Key, PartModel> CACHE = new HashMap<>();

    public TinkerGunMountRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.35F;
    }

    public static ResourceLocation modelId(int part) {
        return ResourceLocation.fromNamespaceAndPath("miztinker", "tcon_gun/tinker_gun_mount/" + PARTS[part]);
    }

    public static void clearCache() { CACHE.clear(); }

    @Override
    public void render(TinkerGunMountEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        pose.pushPose();
        try {
            pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot())));
            pose.translate(-0.5, 0, -0.5);
            var vertices = buffers.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
            for (int part = 0; part < TinkerGunMountEntity.PART_COUNT; part++) {
                pose.pushPose();
                if (part == TinkerGunMountEntity.TOP) {
                    pose.translate(0.5, 0, 0.5);
                    pose.mulPose(Axis.YP.rotationDegrees(entity.getYRot() - entity.getAimYaw()));
                    pose.translate(-0.5, 0, -0.5);
                }
                PartModel model = CACHE.computeIfAbsent(new Key(part, entity.getMaterial(part)), TinkerGunMountRenderer::bake);
                int color = model.material.color();
                int emission = model.material.emissivity() << 4;
                int partLight = Math.max(light & 65535, emission) | Math.max(light >>> 16, emission) << 16;
                for (BakedQuad quad : model.quads) {
                    float shade = switch (quad.getDirection()) {
                        case UP -> 1.0F;
                        case DOWN -> 0.55F;
                        case NORTH, SOUTH -> 0.85F;
                        case EAST, WEST -> 0.7F;
                    };
                    if (emission > 0) shade = 1.0F;
                    vertices.putBulkData(pose.last(), quad, ((color >> 16) & 255) / 255.0F * shade,
                        ((color >> 8) & 255) / 255.0F * shade, (color & 255) / 255.0F * shade,
                        partLight, OverlayTexture.NO_OVERLAY);
                }
                pose.popPose();
            }
            renderGun(entity, partialTick, pose, buffers, light);
        } finally {
            pose.popPose();
        }
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    private void renderGun(TinkerGunMountEntity entity, float partialTick, PoseStack pose,
                           MultiBufferSource buffers, int light) {
        var gun = entity.getGun();
        if (gun.isEmpty()) return;
        Minecraft minecraft = Minecraft.getInstance();
        var passenger = entity.getFirstPassenger();
        if (passenger == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson()) return;
        pose.pushPose();
        pose.translate(0.5, TinkerGunMountEntity.GUN_HEIGHT, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(entity.getYRot() - entity.getAimYaw()));
        pose.mulPose(Axis.XP.rotationDegrees(entity.getAimPitch()));
        pose.mulPose(Axis.YP.rotationDegrees(-90));
        pose.scale(0.8F, 0.8F, 0.8F);
        minecraft.getItemRenderer().renderStatic(passenger instanceof LivingEntity living ? living : null,
            gun, ItemDisplayContext.FIXED, false, pose, buffers, entity.level(), light,
            OverlayTexture.NO_OVERLAY, entity.getId());
        pose.popPose();
    }

    private static PartModel bake(Key key) {
        Material texture = new Material(InventoryMenu.BLOCK_ATLAS,
            ResourceLocation.fromNamespaceAndPath("miztinker", "tcon_gun/tinker_gun_mount/" + PARTS[key.part]));
        var material = MaterialModel.getMaterialSprite(Material::sprite, texture, key.material);
        var model = Minecraft.getInstance().getModelManager().getModel(modelId(key.part));
        List<BakedQuad> quads = new ArrayList<>();
        for (BakedQuad quad : model.getQuads(null, null, RandomSource.create(0))) {
            quads.add(retexture(quad, material.sprite()));
        }
        return new PartModel(List.copyOf(quads), material);
    }

    private static BakedQuad retexture(BakedQuad quad, TextureAtlasSprite target) {
        int[] data = quad.getVertices().clone();
        int stride = data.length / 4;
        TextureAtlasSprite source = quad.getSprite();
        for (int vertex = 0; vertex < 4; vertex++) {
            int uv = vertex * stride + 4;
            float u = (Float.intBitsToFloat(data[uv]) - source.getU0()) / (source.getU1() - source.getU0());
            float v = (Float.intBitsToFloat(data[uv + 1]) - source.getV0()) / (source.getV1() - source.getV0());
            data[uv] = Float.floatToRawIntBits(target.getU(u * 16));
            data[uv + 1] = Float.floatToRawIntBits(target.getV(v * 16));
        }
        return new BakedQuad(data, quad.getTintIndex(), quad.getDirection(), target, quad.isShade(), quad.hasAmbientOcclusion());
    }

    @Override
    public ResourceLocation getTextureLocation(TinkerGunMountEntity entity) { return InventoryMenu.BLOCK_ATLAS; }

    private record Key(int part, MaterialVariantId material) {}
    private record PartModel(List<BakedQuad> quads, MaterialRenderInfo.TintedSprite material) {}
}
