package com.mizi.miztinker.mixins;

import com.mizi.miztinker.item.tool.TinkerWatchItem;
import com.mizi.miztinker.client.watch.WatchTransformationAnimations;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ItemInHandRenderer.class, priority = 1100)
public abstract class TinkerWatchFirstPersonMixin {
    @Inject(method = "renderHandsWithItems", at = @At("HEAD"), cancellable = true)
    private void miztinker$tapWatch(float partialTick, PoseStack pose, MultiBufferSource.BufferSource buffers,
                                   LocalPlayer player, int light, CallbackInfo ci) {
        if (WatchTransformationAnimations.renderFirstPerson(partialTick, pose, buffers, player, light)) {
            buffers.endBatch();
            ci.cancel();
        }
    }

    @Shadow private void renderPlayerArm(PoseStack pose, MultiBufferSource buffers, int light,
                                         float equipped, float swing, HumanoidArm arm) {
        throw new AssertionError("Mixin shadow was not applied");
    }
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void miztinker$punchWithWatch(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand,
                                        float swing, ItemStack stack, float equipped, PoseStack pose,
                                        MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (!(stack.getItem() instanceof TinkerWatchItem) || player.isScoping()) return;
        if (!player.isInvisible()) {
            pose.pushPose();
            renderPlayerArm(pose, buffers, light, equipped, swing,
                    hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite());
            pose.popPose();
        }
        ci.cancel();
    }
}
