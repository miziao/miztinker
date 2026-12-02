package com.mizi.miztinker.mixins;

import com.mizi.miztinker.client.GhostfreakClient;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(PlayerRenderer.class)
public abstract class GhostfreakPlayerRendererMixin {
    @ModifyVariable(method = "render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"), argsOnly = true)
    private MultiBufferSource miztinker$ghostBody(MultiBufferSource buffers, AbstractClientPlayer player,
                                                float yaw, float partialTick, PoseStack pose,
                                                MultiBufferSource original, int light) {
        return GhostfreakClient.buffers(player, buffers);
    }

    @ModifyVariable(method = "renderHand", at = @At("HEAD"), argsOnly = true)
    private MultiBufferSource miztinker$ghostHand(MultiBufferSource buffers, PoseStack pose,
                                                MultiBufferSource original, int light, AbstractClientPlayer player,
                                                ModelPart arm, ModelPart sleeve) {
        return GhostfreakClient.buffers(player, buffers);
    }
}
