package com.mizi.miztinker.network.packets;

import com.mizi.miztinker.client.watch.WatchTransformationAnimations;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/** Negative elapsed ticks cancel a gesture; nonnegative ticks also support late observers. */
public record WatchTransformationAnimationPacket(UUID playerId, InteractionHand watchHand, int elapsedTicks) {
    public WatchTransformationAnimationPacket(FriendlyByteBuf buffer) { this(buffer.readUUID(), buffer.readEnum(InteractionHand.class), buffer.readVarInt()); }
    public void encode(FriendlyByteBuf buffer) { buffer.writeUUID(playerId); buffer.writeEnum(watchHand); buffer.writeVarInt(elapsedTicks); }
    public static void handle(WatchTransformationAnimationPacket packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> WatchTransformationAnimations.receive(packet.playerId, packet.watchHand, packet.elapsedTicks)));
        context.get().setPacketHandled(true);
    }
}
