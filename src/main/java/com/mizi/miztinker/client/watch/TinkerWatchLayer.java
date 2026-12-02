package com.mizi.miztinker.client.watch;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.HumanoidArm;

public class TinkerWatchLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public TinkerWatchLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) { super(parent); }
    @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                                 float swing, float amount, float partialTick, float age, float yaw, float pitch) {
        TinkerWatchRenderer.render(pose, buffers, light, player, getParentModel().rightArm, HumanoidArm.RIGHT);
        TinkerWatchRenderer.render(pose, buffers, light, player, getParentModel().leftArm, HumanoidArm.LEFT);
    }
}
