package com.mizi.miztinker.tcon_gun.mixin;

import com.kirisamey.tconguns.entity.projectiles.BulletProjectile;
import com.kirisamey.tconguns.attacking.BulletAttackUtils;
import com.mizi.miztinker.tcon_gun.GunMountHands;
import com.mizi.miztinker.tcon_gun.GunMountStats;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

@Pseudo
@Mixin(targets = "com.kirisamey.tconguns.entity.projectiles.BulletProjectile", remap = false)
public abstract class MountedBulletMixin {
    @ModifyVariable(method = "shot", at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false)
    private static ItemStack gunMount$snapshot(ItemStack gun) {
        return GunMountStats.isEnhanced(gun) ? gun.copy() : gun;
    }

    @Redirect(method = {"onHitEntity", "m_5790_"}, at = @At(value = "INVOKE", target =
        "Lcom/kirisamey/tconguns/attacking/BulletAttackUtils;performBulletAttack(Lcom/kirisamey/tconguns/entity/projectiles/BulletProjectile;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lslimeknights/tconstruct/library/tools/nbt/IToolStackView;Lslimeknights/tconstruct/library/tools/nbt/IToolStackView;F)V",
        remap = false), remap = false)
    private void gunMount$temporaryHands(BulletProjectile projectile, LivingEntity owner, Entity target,
        ItemStack gun, ItemStack ammo, IToolStackView gunTool, IToolStackView ammoTool, float damage) {
        if (owner != null && GunMountStats.isEnhanced(gun)) {
            try (var ignored = GunMountHands.attack(owner)) {
                BulletAttackUtils.performBulletAttack(projectile, owner, target, gun, ammo, gunTool, ammoTool, damage);
            }
        } else {
            BulletAttackUtils.performBulletAttack(projectile, owner, target, gun, ammo, gunTool, ammoTool, damage);
        }
    }
}
