package com.mizi.miztinker.mixins;

import com.mizi.miztinker.util.NativeAttackEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Player.class)
public abstract class NativePlayerAttackMixin {
    @Redirect(method = "attack", at = @At(value = "INVOKE", remap = false, target =
            "Lnet/minecraftforge/common/ForgeHooks;onPlayerAttackTarget(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean miztinker$nativeAttackScope(Player player, Entity target) {
        return NativeAttackEvents.vanillaAttack(player, () -> ForgeHooks.onPlayerAttackTarget(player, target));
    }
}
