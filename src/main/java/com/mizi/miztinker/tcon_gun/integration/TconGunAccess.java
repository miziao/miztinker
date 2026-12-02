package com.mizi.miztinker.tcon_gun.integration;

import com.kirisamey.tconguns.syncing.gun.TicgGunShootingServerHandler;
import com.kirisamey.tconguns.tools.tools.guns.GunTool;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Only reached when TconGunCompat has enabled this integration. */
public final class TconGunAccess {
    private TconGunAccess() {}
    public static boolean isGun(ItemStack stack) { return stack.getItem() instanceof GunTool; }
    public static void stopShooting(Player player) { TicgGunShootingServerHandler.stopShooting(player); }
}
