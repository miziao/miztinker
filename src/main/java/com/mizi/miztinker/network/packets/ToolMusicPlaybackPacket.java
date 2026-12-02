package com.mizi.miztinker.network.packets;

import com.mizi.miztinker.client.ToolMusicPlayer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public record ToolMusicPlaybackPacket(UUID owner, ResourceLocation dimension, ResourceLocation sound,
                                      Vec3 origin, boolean playing) {
    public ToolMusicPlaybackPacket(FriendlyByteBuf buffer) {
        this(buffer.readUUID(), buffer.readResourceLocation(), buffer.readResourceLocation(),
                new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()), buffer.readBoolean());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeUUID(owner);
        buffer.writeResourceLocation(dimension);
        buffer.writeResourceLocation(sound);
        buffer.writeDouble(origin.x).writeDouble(origin.y).writeDouble(origin.z);
        buffer.writeBoolean(playing);
    }

    public static void handle(ToolMusicPlaybackPacket packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ToolMusicPlayer.receive(packet)));
        context.get().setPacketHandled(true);
    }
}
