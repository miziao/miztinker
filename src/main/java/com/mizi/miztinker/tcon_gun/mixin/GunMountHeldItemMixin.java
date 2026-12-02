package com.mizi.miztinker.tcon_gun.mixin;

import com.mizi.miztinker.tcon_gun.GunMountHands;
import com.mizi.miztinker.tcon_gun.GunMountStats;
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
public abstract class GunMountHeldItemMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void gunMount$oneWorldGun(LivingEntity entity, ItemStack stack, ItemDisplayContext context,
        HumanoidArm arm, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo info) {
        if (entity instanceof Player player && GunMountHands.mount(player) != null
                && arm == player.getMainArm() && GunMountStats.isEnhanced(stack)) info.cancel();
    }
}
