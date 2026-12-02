package com.mizi.miztinker.network.packets;

import com.mizi.miztinker.client.FutureDiaryAfterimages;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public record FutureDiaryDodgePacket(UUID playerId, Vec3 from, Vec3 to) {
    public FutureDiaryDodgePacket(FriendlyByteBuf buffer) {
        this(buffer.readUUID(), new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()),
                new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()));
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeUUID(playerId);
        buffer.writeDouble(from.x).writeDouble(from.y).writeDouble(from.z);
        buffer.writeDouble(to.x).writeDouble(to.y).writeDouble(to.z);
    }

    public static void handle(FutureDiaryDodgePacket packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> FutureDiaryAfterimages.receive(packet.playerId, packet.from, packet.to)));
        context.get().setPacketHandled(true);
    }
}
