package com.mizi.miztinker.network.packets;

import com.mizi.miztinker.client.UltramanClientAnimation;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public record UltramanAnimationPacket(UUID playerId, int chargeTicks) {
    public UltramanAnimationPacket(FriendlyByteBuf buffer) {
        this(buffer.readUUID(), buffer.readVarInt());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeUUID(playerId);
        buffer.writeVarInt(chargeTicks);
    }

    public static void handle(UltramanAnimationPacket packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> UltramanClientAnimation.receive(packet.playerId, packet.chargeTicks)));
        context.get().setPacketHandled(true);
    }
}
