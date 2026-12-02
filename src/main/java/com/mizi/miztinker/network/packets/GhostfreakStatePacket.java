package com.mizi.miztinker.network.packets;

import com.mizi.miztinker.util.GhostfreakState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public record GhostfreakStatePacket(UUID playerId, boolean enabled) {
    public GhostfreakStatePacket(FriendlyByteBuf buffer) { this(buffer.readUUID(), buffer.readBoolean()); }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeUUID(playerId);
        buffer.writeBoolean(enabled);
    }

    public static void handle(GhostfreakStatePacket packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> GhostfreakState.receiveClient(packet.playerId, packet.enabled));
        context.get().setPacketHandled(true);
    }
}
