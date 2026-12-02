package com.mizi.miztinker.client.watch;

import com.mizi.miztinker.network.MiztinkerNetwork;
import com.mizi.miztinker.network.packets.WatchTransformationPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.InteractionHand;

public final class WatchTransformationClient {
    private WatchTransformationClient() {}

    public static void requestToggle(InteractionHand hand) {
        // Survival/container screens already send their slot clicks to the server.
        if (Minecraft.getInstance().screen instanceof CreativeModeInventoryScreen) {
            MiztinkerNetwork.sendToServer(new WatchTransformationPacket(hand));
        }
    }
}
