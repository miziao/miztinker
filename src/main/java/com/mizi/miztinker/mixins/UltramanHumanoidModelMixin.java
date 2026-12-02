package com.mizi.miztinker.mixins;

import com.mizi.miztinker.client.UltramanArmBone;
import com.mizi.miztinker.client.UltramanClientAnimation;
import com.mizi.miztinker.client.UltramanPose;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class UltramanHumanoidModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
    private void miztinker$resetForearms(LivingEntity entity, float swing, float amount, float age, float yaw, float pitch, CallbackInfo ci) {
        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        ((UltramanArmBone) (Object) model.rightArm).miztinker$setForearm(null);
        ((UltramanArmBone) (Object) model.leftArm).miztinker$setForearm(null);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void miztinker$animateUltraman(LivingEntity entity, float swing, float amount, float age, float yaw, float pitch, CallbackInfo ci) {
        if (entity instanceof Player player) {
            UltramanClientAnimation.apply((HumanoidModel<?>) (Object) this, player, Math.max(0, Math.min(1, age - entity.tickCount)));
        }
    }

    @Inject(method = "translateToHand", at = @At("TAIL"))
    private void miztinker$moveHeldItemToWrist(HumanoidArm arm, PoseStack poses, CallbackInfo ci) {
        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        var bone = (UltramanArmBone) (Object) (arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm);
        var rotation = bone.miztinker$getForearm();
        if (rotation != null) {
            poses.translate(0, UltramanPose.ELBOW_Y / 16, 0);
            poses.mulPose(new org.joml.Quaternionf(rotation));
            poses.translate(0, -UltramanPose.ELBOW_Y / 16, 0);
        }
    }
}
