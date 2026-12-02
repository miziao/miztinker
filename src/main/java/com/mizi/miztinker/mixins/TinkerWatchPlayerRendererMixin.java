package com.mizi.miztinker.mixins;

import com.mizi.miztinker.client.watch.TinkerWatchRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerRenderer.class)
public abstract class TinkerWatchPlayerRendererMixin {
    @Inject(method = "renderHand", at = @At("TAIL"))
    private void miztinker$wearWatch(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                                    ModelPart arm, ModelPart sleeve, CallbackInfo ci) {
        PlayerRenderer renderer = (PlayerRenderer) (Object) this;
        TinkerWatchRenderer.render(pose, buffers, light, player, arm,
                arm == renderer.getModel().rightArm ? HumanoidArm.RIGHT : HumanoidArm.LEFT);
    }
}
