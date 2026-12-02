package com.mizi.miztinker.mixins;

import com.mizi.miztinker.util.GhostfreakState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class GhostfreakEntityMixin {
    @Inject(method = "canEnterPose", at = @At("HEAD"), cancellable = true)
    private void miztinker$ignoreGhostPoseCollisions(Pose pose, CallbackInfoReturnable<Boolean> cir) {
        // noPhysics skips movement collisions, but vanilla still tests standing/crouching body shapes.
        if ((Object) this instanceof Player player && GhostfreakState.isEffective(player)) cir.setReturnValue(true);
    }
}
