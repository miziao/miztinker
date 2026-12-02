package com.mizi.miztinker.network.packets;

import com.mizi.miztinker.client.upchuck.UpchuckClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record UpchuckStatePacket(boolean enabled, double units, boolean eating, boolean spitting,
                                  int absorptionTicks, int cooldownTicks) {
    public UpchuckStatePacket(FriendlyByteBuf buffer) {
        this(buffer.readBoolean(), buffer.readDouble(), buffer.readBoolean(), buffer.readBoolean(),
                buffer.readVarInt(), buffer.readVarInt());
    }
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(enabled);
        buffer.writeDouble(units);
        buffer.writeBoolean(eating);
        buffer.writeBoolean(spitting);
        buffer.writeVarInt(absorptionTicks);
        buffer.writeVarInt(cooldownTicks);
    }
    public static void handle(UpchuckStatePacket packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> UpchuckClient.receive(packet)));
        context.get().setPacketHandled(true);
    }
}
