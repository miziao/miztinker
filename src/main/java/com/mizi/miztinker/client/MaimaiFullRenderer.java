package com.mizi.miztinker.client;

import com.mizi.miztinker.block.MaimaiFullBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

public class MaimaiFullRenderer extends GeoBlockRenderer<MaimaiFullBlockEntity> {
    public MaimaiFullRenderer() {
        super(new DefaultedBlockGeoModel<>(ResourceLocation.fromNamespaceAndPath("miztinker", "maimai_full")));
    }

    @Override
    protected void rotateBlock(Direction facing, PoseStack poseStack) {
        super.rotateBlock(facing, poseStack);
        // GeckoLib starts at the origin block's centre; the machine spans four floor blocks.
        poseStack.translate(0.5, 0, 0.5);
    }
}
