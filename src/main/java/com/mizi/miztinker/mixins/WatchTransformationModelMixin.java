package com.mizi.miztinker.mixins;

import com.mizi.miztinker.client.watch.WatchTransformationAnimations;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = HumanoidModel.class, priority = 900)
public abstract class WatchTransformationModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void miztinker$tapDial(LivingEntity entity, float swing, float amount, float age, float yaw, float pitch, CallbackInfo ci) {
        if (entity instanceof Player player) WatchTransformationAnimations.apply((HumanoidModel<?>) (Object) this,
                player, Math.max(0, Math.min(1, age - entity.tickCount)));
    }
}
