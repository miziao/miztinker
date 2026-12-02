package com.mizi.miztinker.mixins;

import com.mizi.miztinker.util.NativeEnchantments;
import com.mizi.miztinker.util.NativeAttackEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.tconstruct.library.tools.context.ToolAttackContext;
import slimeknights.tconstruct.library.tools.helper.ToolAttackUtil;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

@Mixin(value = ToolAttackUtil.class, remap = false)
public abstract class TinkerEnchantmentAttackMixin {
    @Inject(method = "performAttack", at = @At("HEAD"), cancellable = true)
    private static void miztinker$missingAttackEvent(IToolStackView tool, ToolAttackContext context, CallbackInfoReturnable<Boolean> cir) {
        if (!NativeAttackEvents.beforeToolAttack(tool, context)) cir.setReturnValue(false);
    }

    @ModifyVariable(method = "performAttack", ordinal = 1, at = @At(value = "LOAD", ordinal = 1))
    private static float miztinker$enchantmentDamage(float damage, IToolStackView tool, ToolAttackContext context) {
        return NativeEnchantments.addMeleeDamage(damage, tool, context);
    }

    @Inject(method = "performAttack", at = @At(value = "INVOKE",
            target = "Lslimeknights/tconstruct/library/tools/nbt/IToolStackView;getStats()Lslimeknights/tconstruct/library/tools/nbt/StatsNBT;", ordinal = 0))
    private static void miztinker$enchantmentAfterHit(IToolStackView tool, ToolAttackContext context, CallbackInfoReturnable<Boolean> cir) {
        NativeEnchantments.afterMeleeHit(tool, context);
    }
}
