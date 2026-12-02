package com.mizi.miztinker.mixins;

import com.mizi.miztinker.util.NativeEnchantments;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import slimeknights.tconstruct.library.tools.helper.ToolDamageUtil;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

@Mixin(value = ToolDamageUtil.class, remap = false)
public abstract class TinkerEnchantmentDurabilityMixin {
    @Redirect(method = "damage", at = @At(value = "INVOKE", target =
            "Lslimeknights/tconstruct/library/tools/helper/ToolDamageUtil;directDamage(Lslimeknights/tconstruct/library/tools/nbt/IToolStackView;ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)Z"))
    private static boolean miztinker$nativeWear(IToolStackView tool, int damage, LivingEntity holder, ItemStack stack) {
        return ToolDamageUtil.directDamage(tool, NativeEnchantments.reduceDurability(tool, damage, holder, stack), holder, stack);
    }
}
