package com.mizi.miztinker.mixins;

import com.mizi.miztinker.client.MomsKnifeClientExtension;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Apply the held-item pose before the lower-priority transformation animation blends it.
@Mixin(value = HumanoidModel.class, priority = 1100)
public abstract class MomsKnifeHumanoidModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void miztinker$pointKnife(LivingEntity entity, float swing, float amount, float age,
                                     float yaw, float pitch, CallbackInfo ci) {
        MomsKnifeClientExtension.applyArmPose((HumanoidModel<?>) (Object) this, entity);
    }
}
