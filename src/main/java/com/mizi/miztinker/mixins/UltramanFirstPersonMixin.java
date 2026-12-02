package com.mizi.miztinker.mixins;

import com.mizi.miztinker.client.UltramanClientAnimation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class UltramanFirstPersonMixin {
    @Inject(method = "renderHandsWithItems", at = @At("HEAD"), cancellable = true)
    private void miztinker$renderAnimatedArms(float partialTick, PoseStack poses, MultiBufferSource.BufferSource buffers,
                                             LocalPlayer player, int light, CallbackInfo ci) {
        if (UltramanClientAnimation.renderFirstPerson(partialTick, poses, buffers, player, light)) {
            buffers.endBatch();
            ci.cancel();
        }
    }
}
