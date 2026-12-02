package com.mizi.miztinker.mixins;

import com.mizi.miztinker.util.GhostfreakState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class GhostfreakClimbingMixin {
    @Inject(method = "onClimbable", at = @At("HEAD"), cancellable = true)
    private void miztinker$ignoreGhostClimbing(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Player player && GhostfreakState.isEffective(player)) cir.setReturnValue(false);
    }
}
