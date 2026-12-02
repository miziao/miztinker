package com.mizi.miztinker.network.packets;

import com.mizi.miztinker.client.upchuck.UpchuckClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public record UpchuckVomitPacket(UUID owner, ResourceLocation dimension, Vec3 start, Vec3 end, int ticks) {
    public UpchuckVomitPacket(FriendlyByteBuf buffer) {
        this(buffer.readUUID(), buffer.readResourceLocation(), readPoint(buffer), readPoint(buffer), buffer.readVarInt());
    }
    private static Vec3 readPoint(FriendlyByteBuf buffer) {
        return new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
    }
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeUUID(owner);
        buffer.writeResourceLocation(dimension);
        buffer.writeDouble(start.x).writeDouble(start.y).writeDouble(start.z);
        buffer.writeDouble(end.x).writeDouble(end.y).writeDouble(end.z);
        buffer.writeVarInt(ticks);
    }
    public static void handle(UpchuckVomitPacket packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> UpchuckClient.vomit(packet)));
        context.get().setPacketHandled(true);
    }
}
