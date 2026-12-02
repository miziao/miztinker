package com.mizi.miztinker.mixins;

import com.mizi.miztinker.client.RainbowToolTooltip;
import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Recolors the selected-item name before the HUD measures and draws it. */
@Mixin(Gui.class)
public abstract class RainbowHeldItemNameMixin {
    // Both the two-argument HUD method and getHighlightTip are Forge additions;
    // they keep these names in production and must not use vanilla SRG remapping.
    @Redirect(method = "renderSelectedItemName(Lnet/minecraft/client/gui/GuiGraphics;I)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;getHighlightTip(Lnet/minecraft/network/chat/Component;)Lnet/minecraft/network/chat/Component;",
                    remap = false),
            remap = false)
    private Component miztinker$rainbowHeldName(ItemStack stack, Component name) {
        return RainbowToolTooltip.colorToolName(stack, stack.getHighlightTip(name));
    }
}
