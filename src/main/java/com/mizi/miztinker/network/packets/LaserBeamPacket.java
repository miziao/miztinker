package com.mizi.miztinker.network.packets;

import com.mizi.miztinker.client.laser.ClientLaserBeams;
import com.mizi.miztinker.util.LaserBeamStyle;
import com.mizi.miztinker.util.LaserBeams;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

/** One packet describes an entire stack. No vanilla entity spawn/tracking packets are needed. */
public record LaserBeamPacket(ResourceLocation dimension, UUID id, Vec3 start, Vec3 end,
                              LaserBeamStyle style, int ticks) {
    public LaserBeamPacket {
        Objects.requireNonNull(dimension);
        Objects.requireNonNull(id);
        Objects.requireNonNull(style);
        ticks = ticks > 0 ? Math.max(2, Math.min(LaserBeams.MAX_LIFETIME, ticks)) : 0;
        if (!LaserBeams.validPosition(start) || !LaserBeams.validPosition(end) || !style.visible()
                || start.distanceToSqr(end) < 1.0e-8) ticks = 0;
        if (ticks == 0) {
            start = end = Vec3.ZERO;
        } else {
            end = LaserBeams.limitEnd(start, end);
            if (style.fadeOutTicks() > ticks) style = style.withFadeOut(ticks);
        }
    }

    public LaserBeamPacket(FriendlyByteBuf buffer) {
        this(buffer.readResourceLocation(), buffer.readUUID(), readPoint(buffer), readPoint(buffer),
                new LaserBeamStyle(buffer.readInt(), buffer.readFloat(), buffer.readFloat(), buffer.readVarInt(), buffer.readVarInt()),
                buffer.readVarInt());
    }

    public static LaserBeamPacket removal(ResourceLocation dimension, UUID id) {
        return new LaserBeamPacket(dimension, id, Vec3.ZERO, Vec3.ZERO, LaserBeamStyle.DEFAULT, 0);
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(dimension);
        buffer.writeUUID(id);
        buffer.writeDouble(start.x).writeDouble(start.y).writeDouble(start.z);
        buffer.writeDouble(end.x).writeDouble(end.y).writeDouble(end.z);
        buffer.writeInt(style.color());
        buffer.writeFloat(style.opacity());
        buffer.writeFloat(style.radius());
        buffer.writeVarInt(style.density());
        buffer.writeVarInt(style.fadeOutTicks());
        buffer.writeVarInt(ticks);
    }

    private static Vec3 readPoint(FriendlyByteBuf buffer) {
        return new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
    }

    public static void handle(LaserBeamPacket packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientLaserBeams.receive(packet)));
        context.get().setPacketHandled(true);
    }
}
