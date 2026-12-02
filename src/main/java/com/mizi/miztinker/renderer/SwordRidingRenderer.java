package com.mizi.miztinker.renderer;

import com.mizi.miztinker.entity.SwordRidingEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;

public class SwordRidingRenderer extends EntityRenderer<SwordRidingEntity> {
    private final ItemRenderer itemRenderer;

    public SwordRidingRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(SwordRidingEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (entity.getSwordStack().isEmpty()) {
            return;
        }

        poseStack.pushPose();
        float yaw = Mth.rotLerp(partialTicks, entity.yRotO, entity.getYRot());
        float attack = entity.getAttackAnimation(partialTicks);
        float swing = Mth.sin(attack * (float) Math.PI);

        poseStack.translate(0.0D, entity.getBbHeight() * 0.5D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
        poseStack.mulPose(Axis.ZP.rotationDegrees(315.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));

        if (attack > 0.001F) {
            float sweepTravel = Mth.sin((attack - 0.5F) * (float) Math.PI) * swing;
            switch (entity.getAttackType()) {
                case 0 -> {
                    poseStack.translate(0.0D, -0.45D * swing, -0.35D * swing);
                    poseStack.mulPose(Axis.XP.rotationDegrees(-65.0F * swing));
                }
                case 1 -> {
                    poseStack.translate(-0.38D * sweepTravel, -0.08D * swing, -0.35D * swing);
                    poseStack.mulPose(Axis.XP.rotationDegrees(88.0F * swing));
                    poseStack.mulPose(Axis.ZP.rotationDegrees(-115.0F * sweepTravel));
                }
                default -> {
                    poseStack.translate(0.38D * sweepTravel, -0.08D * swing, -0.35D * swing);
                    poseStack.mulPose(Axis.XP.rotationDegrees(88.0F * swing));
                    poseStack.mulPose(Axis.ZP.rotationDegrees(115.0F * sweepTravel));
                }
            }
        }

        poseStack.scale(1.45F, 1.45F, 1.45F);
        this.itemRenderer.renderStatic(
                entity.getSwordStack(),
                ItemDisplayContext.NONE,
                packedLight,
                OverlayTexture.NO_OVERLAY,
                poseStack,
                buffer,
                entity.level(),
                entity.getId()
        );
        poseStack.popPose();
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    protected int getBlockLightLevel(SwordRidingEntity entity, BlockPos pos) {
        return 15;
    }

    @Override
    protected int getSkyLightLevel(SwordRidingEntity entity, BlockPos pos) {
        return 15;
    }

    @Override
    public ResourceLocation getTextureLocation(SwordRidingEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
