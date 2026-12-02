package com.mizi.miztinker.network.packets;

import com.mizi.miztinker.util.UpchuckState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record UpchuckActionPacket(int action) {
    public static final int EAT_START = 0, EAT_STOP = 1, SPIT_START = 2, SPIT_STOP = 3;
    public UpchuckActionPacket(FriendlyByteBuf buffer) { this(buffer.readVarInt()); }
    public void encode(FriendlyByteBuf buffer) { buffer.writeVarInt(action); }
    public static void handle(UpchuckActionPacket packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            var player = context.get().getSender();
            if (player == null || !net.minecraftforge.fml.ModList.get().isLoaded("pehkui")) return;
            UpchuckState.action(player, packet.action);
        });
        context.get().setPacketHandled(true);
    }
}
