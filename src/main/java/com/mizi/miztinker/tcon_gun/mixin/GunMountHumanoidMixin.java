package com.mizi.miztinker.tcon_gun.mixin;

import com.mizi.miztinker.tcon_gun.GunMountHands;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class GunMountHumanoidMixin {
    @Shadow public ModelPart head, hat, body, leftArm, rightArm, leftLeg, rightLeg;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void gunMount$proneGrip(LivingEntity entity, float limbSwing, float limbSwingAmount, float age,
                                   float headYaw, float headPitch, CallbackInfo info) {
        // Vanilla renderHand uses age = 0; let the gun renderer handle first-person arms.
        if (age != 0 && entity instanceof Player player && GunMountHands.mount(player) != null) {
            body.xRot = body.yRot = body.zRot = 0;
            head.xRot = -Mth.HALF_PI + Mth.clamp(headPitch, -60F, 60F) * Mth.DEG_TO_RAD;
            head.yRot = head.zRot = 0;
            hat.copyFrom(head);
            // Reach forward and upward to the gun, instead of leaving both arms alongside the torso.
            rightArm.xRot = leftArm.xRot = -Mth.PI * 4F / 3F;
            rightArm.yRot = -0.2F;
            leftArm.yRot = 0.2F;
            rightArm.zRot = 0.15F;
            leftArm.zRot = -0.15F;
            rightLeg.xRot = leftLeg.xRot = 0;
            rightLeg.yRot = leftLeg.yRot = 0;
            rightLeg.zRot = 0.08F;
            leftLeg.zRot = -0.08F;
        }
    }
}
