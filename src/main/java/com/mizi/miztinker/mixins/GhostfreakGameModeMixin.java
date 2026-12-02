package com.mizi.miztinker.mixins;

import com.mizi.miztinker.util.GhostfreakState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public abstract class GhostfreakGameModeMixin {
    @Inject(method = "isAlwaysFlying", at = @At("HEAD"), cancellable = true)
    private void miztinker$keepGhostFlying(CallbackInfoReturnable<Boolean> cir) {
        var player = Minecraft.getInstance().player;
        if (player != null && GhostfreakState.isEffective(player)) cir.setReturnValue(true);
    }
}
