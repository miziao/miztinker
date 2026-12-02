package com.mizi.miztinker.tcon_gun.mixin;

import com.mizi.miztinker.tcon_gun.GunMountHands;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class GunMountPlayerMixin {
    @Inject(method = "getItemBySlot", at = @At("HEAD"), cancellable = true)
    private void gunMount$heldGun(EquipmentSlot slot, CallbackInfoReturnable<ItemStack> result) {
        ItemStack held = GunMountHands.get((Player)(Object)this, slot);
        if (held != null) result.setReturnValue(held);
    }

    @Inject(method = "setItemSlot", at = @At("HEAD"), cancellable = true)
    private void gunMount$keepInventoryOwnership(EquipmentSlot slot, ItemStack stack, CallbackInfo result) {
        if (GunMountHands.set((Player)(Object)this, slot, stack)) result.cancel();
    }
}
