package com.mizi.miztinker.mixins;

import com.mizi.miztinker.item.tool.TinkerWatchItem;
import com.mizi.miztinker.client.watch.WatchTransformationAnimations;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
public abstract class TinkerWatchHeldItemMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void miztinker$hideHeldWatch(LivingEntity entity, ItemStack stack, ItemDisplayContext display, HumanoidArm arm,
                                        PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (entity instanceof Player player && (stack.getItem() instanceof TinkerWatchItem || WatchTransformationAnimations.isPlaying(player))) ci.cancel();
    }
}
