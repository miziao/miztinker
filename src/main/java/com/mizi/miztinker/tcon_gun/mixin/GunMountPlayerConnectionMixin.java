package com.mizi.miztinker.tcon_gun.mixin;

import com.mizi.miztinker.tcon_gun.GunMountHands;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class GunMountPlayerConnectionMixin {
    @Shadow public ServerPlayer player;

    @Inject(method = "handlePlayerAction", at = @At("HEAD"))
    private void gunMount$stopBeforeInventoryAction(ServerboundPlayerActionPacket packet, CallbackInfo info) {
        switch (packet.getAction()) {
            case SWAP_ITEM_WITH_OFFHAND, DROP_ITEM, DROP_ALL_ITEMS -> gunMount$stopUsing();
            default -> { }
        }
    }

    @Inject(method = "handleSetCarriedItem", at = @At("HEAD"))
    private void gunMount$stopBeforeHotbarChange(ServerboundSetCarriedItemPacket packet, CallbackInfo info) {
        if (packet.getSlot() != player.getInventory().selected) gunMount$stopUsing();
    }

    @Inject(method = "handleContainerClick", at = @At("HEAD"))
    private void gunMount$stopBeforeInventoryClick(ServerboundContainerClickPacket packet, CallbackInfo info) { gunMount$stopUsing(); }

    @Unique private void gunMount$stopUsing() {
        // Packet handlers first arrive on Netty, then repeat after vanilla's main-thread handoff.
        if (player.getServer().isSameThread() && GunMountHands.mount(player) != null) player.stopRiding();
    }
}
